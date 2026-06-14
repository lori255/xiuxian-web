# 地图节点掉落分渠道展示设计

日期：2026-06-14
状态：待评审

## 背景与目标

当前 `GET /world/node/{nodeId}/drops` 返回扁平的物品列表（`NodeDropResponse`），且只查 GATHER 一个渠道。玩家无法从地图节点看到「这个地方通过哪些途径能拿到哪些东西」。

**目标**：把节点的物品产出按**真实可获取渠道**分类展示。包含采集、搜寻、探幽、核心守关、敌踪、秘境六个渠道。

**核心约束（最高优先级）**：
> 展示必须是**执行路径同源数据的实时反映**。运营在 GM 后台改爆率/权重、增删掉落物、启停规则、启用新秘境后，下次查询立即生效。**零硬编码物品列表、不缓存掉落规则。展示 ≡ 实际可获取。**

## 真实渠道清单（基于执行路径核实，非推测）

| 渠道 code | 展示名 | 执行入口 | 物品来源（执行真实读取） |
|-----------|--------|---------|----------------------|
| `GATHER` | 采集 | `GATHER` action → `grantWithDropRules(...,"GATHER",...)` | `drop_rule(MAP_NODE, owner_id=节点, drop_channel=GATHER)` |
| `SEARCH` | 搜寻 | `SEARCH` action → `grantWithDropRules(...,"SKILL_MANUAL",...)` | `drop_rule(MAP_NODE, owner_id=节点, drop_channel=SKILL_MANUAL)` |
| `DELVE` | 探幽 | 探幽逐层 → `buildDelveContext` | 与 GATHER 同底池（`nodeResourceDrops`） |
| `CORE` | 核心守关 | `WORLD_NODE_CORE` 战斗 | 守关 NPC 的 `drop_rule(NPC, drop_channel=BATTLE)` |
| `ENCOUNTER` | 敌踪 | `CHALLENGE`/`TRACK` → `WORLD_NODE` 战斗 | 敌踪 NPC 的 `drop_rule(NPC, drop_channel=BATTLE)` |
| `SECRET_REALM` | 秘境 | 节点匹配的秘境 | 秘境 `reward_rule(SECRET_REALM_STEP / SECRET_REALM_FIRST_CLEAR)` |

**不纳入物品掉落展示的 action**：IDENTIFY_HERB / NEGOTIATE / CAMP / REGISTER / SCOUT / BREAK_ARRAY / ENTER_LOCATION —— 这些走 `nodeActionOutcome`，只产出 exp/灵石/情报，不发实物物品。

## API 设计

### 升级 `GET /world/node/{nodeId}/drops`

直接升级响应结构（旧扁平格式废弃；前端同步改造）。

**响应：`List<NodeDropChannelResponse>`**
```json
[
  {
    "channel": "GATHER",
    "channelLabel": "采集",
    "items": [
      {"itemCode": "SPIRIT_HERB", "itemName": "灵草", "chancePercent": 60},
      {"itemCode": "BLACK_IRON_ORE", "itemName": "玄铁矿", "chancePercent": 40}
    ]
  },
  {
    "channel": "DELVE",
    "channelLabel": "探幽",
    "items": [ /* 同 GATHER 底池 */ ]
  },
  {
    "channel": "CORE",
    "channelLabel": "核心守关",
    "items": [
      {"itemCode": "RUIN_SWORD_FRAGMENT", "itemName": "残剑碎片", "chancePercent": 25}
    ]
  },
  {
    "channel": "SECRET_REALM",
    "channelLabel": "秘境",
    "items": [
      {"itemCode": "SPIRIT_HERB", "itemName": "灵草", "chancePercent": 100}
    ]
  }
]
```

**规则**：
- **空渠道不返回**（节点没核心守关 → 不返回 CORE；没匹配秘境 → 不返回 SECRET_REALM）。
- 渠道顺序固定：GATHER → SEARCH → DELVE → CORE → ENCOUNTER → SECRET_REALM。
- 同一物品在不同渠道可重复出现（各渠道独立计算）。

### DTO

```java
// 新增
public record NodeDropChannelResponse(
    String channel,
    String channelLabel,
    List<NodeDropResponse> items
) {}

// 复用现有（itemCode, itemName, chancePercent）
public record NodeDropResponse(String itemCode, String itemName, int chancePercent) {}
```

## chancePercent 计算口径

各渠道独立，均按**该渠道实际抽取算法**折算，不写死：

- **GATHER / DELVE**：按 `weight` 在渠道内归一化：`round(weight / sumWeight * 100)`，最低 1%。沿用现有 `nodeDrops()` 算法。
- **SEARCH**：同上，按 SKILL_MANUAL 渠道内 weight 归一化。
- **CORE / ENCOUNTER**：NPC 掉落每条 `drop_rule` 按其 `drop_mode` 决定算法。展示折算口径与 `DropService.roll` 一致：
  - 若 `drop_rule_item.probability` 非空 → 该项为独立概率，`chancePercent = round(probability * 100)`。
  - 若 `probability` 为空（走权重）→ 按同规则内 `weight` 归一化：`round(weight / sumWeight * 100)`，最低 1%。
  - 多个守关 NPC / 多条规则命中同一物品 → 合并去重，取较高 `chancePercent`。
- **SECRET_REALM**：步骤/首通奖励是确定发放（非随机），`chancePercent = 100`。

## 数据来源实现（全部实时查询，复用执行路径）

新建 `NodeDropChannelService`（放 `world/service`），聚合六个渠道：

### GATHER
- 复用 `MapNodeGatherDropProvider.enabledGatherDrops(nodeId)`（采集执行同方法）。

### SEARCH
- `DropRuleMapper.selectEnabledRulesByOwnerAndChannel("MAP_NODE", nodeId, "SKILL_MANUAL")`
- → 每条规则 `DropRuleItemMapper.selectEnabledItemsByRuleId(ruleId)`
- → item 名称查 `item_template`（enabled=1）。

### DELVE
- 与 GATHER 同底池：复用 `nodeResourceDrops(node)` / `enabledGatherDrops`。

### CORE
- 守关 NPC：复用 `npcTemplateIdForNode` 同逻辑 —— 查 `map_node_npc_encounter(map_node_id, source_type=WORLD_NODE_CORE)`，空则回退 `WORLD_NODE`。
- 对每个 NPC：`DropRuleMapper.selectEnabledRulesByOwnerAndChannel("NPC", npcId, "BATTLE")` → `selectEnabledItemsByRuleId`。

### ENCOUNTER
- 敌踪 NPC：查 `map_node_npc_encounter(map_node_id, source_type=WORLD_NODE)`。
- 掉落读取同 CORE。
- 注：若 CORE 回退到了 WORLD_NODE（节点无独立核心 NPC），CORE 与 ENCOUNTER 可能是同一 NPC，此时合并为 ENCOUNTER 一个渠道，避免重复展示。

### SECRET_REALM
- 把 `SecretRealmService.entranceMatches(template, node)` 提取为可复用方法（当前是 private）。
- 遍历 `secret_realm_template(enabled=1)`，匹配当前节点的所有秘境。
- 对每个匹配秘境，读 `SecretRealmStepRewardRuleProvider.targetsForStep(...)`（所有步骤）+ `SecretRealmFirstClearRewardRuleProvider`，汇总物品项。

## 关键不变式（写入实现与测试）

1. **同源**：每个渠道读取的规则表，必须是执行路径实际使用的同一张表 + 同一过滤条件（`enabled=1`）。
2. **无缓存**：`NodeDropChannelService` 每次调用都查库，不持有掉落列表缓存（`GameConfigService` 的 60 秒缓存只影响数值参数，不影响掉落规则表）。
3. **动态生效**：新增/修改/禁用任意渠道的规则或物品，下次查询自动反映，无需改代码或重启。

## 测试计划

### 单元/契约测试
- `NodeDropChannelServiceTest`：
  - GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM 各渠道正确读取并折算。
  - 空渠道不返回。
  - CORE 回退 WORLD_NODE 时与 ENCOUNTER 合并去重。
  - **动态性测试**：插入新 drop_rule_item → 重新查询能看到新物品；禁用某 item → 查询不再返回它。
- `NodeDropResponse` / `NodeDropChannelResponse` 序列化契约测试。

### 冒烟测试（真实 DB）
1. 选一个同时有采集+核心+秘境入口的节点，调 `/world/node/{id}/drops`，验证返回多个渠道且物品与 DB 规则一致。
2. 在 DB 改某 drop_rule_item 的 weight → 再查，验证 chancePercent 变化。
3. 给某 NPC 新增一条 BATTLE 掉落 → 再查 CORE/ENCOUNTER，验证新物品出现。

## 前端改造（WorldView.vue）

- `nodeDrops` 类型从 `NodeDrop[]` 改为 `NodeDropChannel[]`。
- drops 抽屉按渠道分组渲染：每组标题 = `channelLabel`，下面列物品 + `chancePercent`。
- 简洁展示，不堆文字说明（用户明确要求）。

## 不做（YAGNI）

- 不做玩家个性化（按玩家境界/已解锁过滤）—— 展示节点客观可获取渠道。
- 不做掉落概率的玩家增益叠加展示（天象/装备加成）—— 只展示规则基础值。
- 不保留旧扁平 API。
