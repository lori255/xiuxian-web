# 阶段 3.9 执行计划：drop_channel / drop_type 建模

## 一、阶段 3.9 目标

阶段 3.9 目标：

```text
补齐 drop_rule 对地图节点掉落通道的结构化表达，使 MAP_NODE 的 GATHER / SKILL_MANUAL 可以被新掉落模型区分。
```

本阶段只做建模、数据修正、DropService 通道过滤能力和测试，不切换地图/探索实际掉落执行。

阶段 3.9 完成后应达到：

```text
drop_rule 新增 drop_channel 字段。
NPC 规则标记为 drop_channel = BATTLE。
MAP_NODE 规则按 map_node_item_drop.drop_type 拆分为 GATHER / SKILL_MANUAL。
DropService.roll(...) 可通过 DropRollContext 限定 channel。
不传 channel 时保持现有查询行为，避免破坏 3.7 NPC 试点和 3.3 来源展示。
来源展示仍能展示 MAP_NODE_DROP。
地图/探索实际执行仍使用旧 map_node_item_drop。
```

## 二、当前结构分析

### drop_rule

当前建表来自：

```text
backend/src/main/resources/db/migration/V63__npc_drop_rule_tables.sql
```

当前字段：

```text
id
owner_type
owner_id
owner_code
name
drop_mode
roll_count_min
roll_count_max
condition_rule_group_id
priority
enabled
created_at
updated_at
```

当前问题：

```text
没有 drop_channel / drop_type 字段。
MAP_NODE 只能表达“某个地图节点有一个 WEIGHTED 掉落池”，不能区分 GATHER 与 SKILL_MANUAL。
```

### map_node_item_drop

当前实体：

```text
backend/src/main/java/com/xiuxian/game/world/entity/MapNodeItemDrop.java
```

字段：

```text
id
map_node_id
item_template_id
drop_type
quantity_min
quantity_max
weight
enabled
created_at
updated_at
```

当前语义：

```text
drop_type = GATHER：普通采集/资源掉落。
drop_type = SKILL_MANUAL：功法书获取通道。
```

V64 已知问题：

```text
V64__map_node_drop_rule_backfill.sql 将 map_node_item_drop 回填为 owner_type = MAP_NODE。
但 V64 明确没有迁移 drop_type，导致同一地图节点的 GATHER / SKILL_MANUAL 被混在同一个 drop_rule 中。
```

## 三、字段和模型设计

### drop_rule 新增字段

新增字段：

```text
drop_channel VARCHAR(32) NULL
```

字段语义：

```text
drop_channel 表示同一 owner 下的掉落通道。
NPC 战斗掉落：BATTLE
地图采集掉落：GATHER
地图功法书掉落：SKILL_MANUAL
```

DDL 建议：

```sql
ALTER TABLE drop_rule
ADD COLUMN drop_channel VARCHAR(32) NULL COMMENT '掉落通道：BATTLE/GATHER/SKILL_MANUAL 等' AFTER drop_mode;
```

索引建议：

```sql
ALTER TABLE drop_rule
ADD KEY idx_drop_rule_owner_channel (owner_type, owner_id, drop_channel, enabled);
```

说明：

```text
drop_channel 暂时允许 NULL，是为了兼容已有数据和未来 owner 的迁移过程。
3.9 会回填现有 NPC / MAP_NODE 数据。
后续旧数据清理完成后，可再评估是否改为 NOT NULL。
```

### Java 实体

修改：

```text
backend/src/main/java/com/xiuxian/game/drop/entity/DropRule.java
```

新增：

```java
private String dropChannel;
```

### DropRollContext

修改：

```text
backend/src/main/java/com/xiuxian/game/drop/model/DropRollContext.java
```

新增字段：

```java
String dropChannel
```

建议构造：

```java
public record DropRollContext(
        Long playerId,
        String playerRealm,
        String dropChannel,
        DropRandomSource randomSource
) {
    public static DropRollContext empty() {
        return new DropRollContext(null, null, null, null);
    }

    public DropRollContext withDropChannel(String dropChannel) {
        return new DropRollContext(playerId, playerRealm, dropChannel, randomSource);
    }
}
```

兼容策略：

```text
这是编译期模型变更，不保留旧 record 构造器作为长期 API。
需要同步修改当前测试和调用点。
```

## 四、Flyway 迁移策略

新增 Flyway：

```text
V66__drop_rule_channel.sql
```

开始实现前必须执行：

```bash
cd backend
mvn clean
ls src/main/resources/db/migration | sort | tail -30
```

如果已有 `V66__*.sql`，使用当前最大版本之后的新版本。

### 迁移步骤

1. 新增 `drop_rule.drop_channel`
2. 新增 `idx_drop_rule_owner_channel`
3. 回填 NPC：

```text
owner_type = NPC -> drop_channel = BATTLE
```

4. 修正 MAP_NODE：

```text
根据 map_node_item_drop.drop_type，生成 owner_type = MAP_NODE 且 drop_channel = GATHER / SKILL_MANUAL 的规则。
```

### MAP_NODE 修正策略

由于 V64 已经创建了“不区分通道”的 MAP_NODE 规则，本阶段需要谨慎处理。

推荐策略：

```text
1. 保留 V64 生成的原始 MAP_NODE drop_rule 行，不物理删除。
2. 将 V64 原始 MAP_NODE 规则标记为迁移残留：
   - drop_channel = 'LEGACY_MIXED'
   - enabled = 0
3. 按 map_node_item_drop 的实际 drop_type，为每个 map_node + drop_type 创建新的 enabled MAP_NODE drop_rule。
4. 将 drop_rule_item 重新按 drop_type 回填到对应 channel rule。
5. 不修改 map_node_item_drop，不影响旧地图/探索实际执行。
```

选择该策略的原因：

```text
V64 的 MAP_NODE rule 已混合 GATHER / SKILL_MANUAL，无法可靠地原地改成某一个 channel。
禁用 LEGACY_MIXED 可以避免 DropService 不传 channel 时重复命中旧混合池和新 channel 池。
保留行可以支持审计和回滚。
```

### ID 策略

沿用高位段 ID 风格：

```text
drop_rule 新 MAP_NODE channel rule：6600000000000000000 + ROW_NUMBER()
drop_rule_item 新 MAP_NODE channel item：6610000000000000000 + ROW_NUMBER()
```

要求：

```text
不使用 ON DUPLICATE KEY UPDATE 做覆盖式同步。
只插入缺失的 MAP_NODE channel rule。
只插入缺失的 drop_rule_item。
不覆盖人工调整过的 channel rule。
```

### 回填匹配

MAP_NODE channel rule 字段：

```text
owner_type = MAP_NODE
owner_id = map_node.id
owner_code = map_node.code
name = map_node.name + ' ' + drop_type + ' 掉落'
drop_mode = WEIGHTED
drop_channel = map_node_item_drop.drop_type
roll_count_min = 1
roll_count_max = 1
priority = map_node.sort_order
enabled = map_node.enabled
```

drop_rule_item 字段：

```text
target_type = ITEM
target_id = item_template.id
target_code = item_template.code
probability = NULL
weight = map_node_item_drop.weight
quantity_min = map_node_item_drop.quantity_min
quantity_max = map_node_item_drop.quantity_max
priority = 按 rule 和 weight/id 排序
enabled = map_node_item_drop.enabled
```

## 五、后端新增/修改文件清单

新增：

```text
backend/src/main/resources/db/migration/V66__drop_rule_channel.sql
docs/phase-3-9-drop-channel-modeling-plan.md
docs/phase-3-9-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/drop/entity/DropRule.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRollContext.java
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
backend/src/main/java/com/xiuxian/game/drop/service/DropService.java
backend/src/test/java/com/xiuxian/game/drop/service/DropServiceTest.java
backend/src/test/java/com/xiuxian/game/drop/source/DropRuleSourceProviderTest.java
docs/xiuxian_next_phases_roadmap.md
```

可能修改：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleNpcDropRewardService.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleNpcDropRewardServiceTest.java
```

说明：

```text
NPC 战斗新链路可以继续不传 channel，保持现有行为。
如果实现中选择显式传 BATTLE，需要只影响新链路，不改变 fallback 语义。
```

## 六、DropService 通道过滤策略

新增 Mapper 查询：

```text
selectEnabledRulesByOwnerAndChannel(ownerType, ownerId, dropChannel)
countEnabledRulesByOwnerAndChannel(ownerType, ownerId, dropChannel)
```

DropService 规则：

```text
context.dropChannel 为空：
  使用 selectEnabledRulesByOwner(ownerType, ownerId)
  保持现有行为。

context.dropChannel 非空：
  使用 selectEnabledRulesByOwnerAndChannel(ownerType, ownerId, dropChannel)
  只计算指定 channel 的 enabled drop_rule。
```

查询约束：

```text
owner_type = ?
owner_id = ?
enabled = 1
drop_channel = ?
```

大小写策略：

```text
代码侧统一 trim + UPPER(dropChannel)。
数据库存储使用大写枚举值：BATTLE/GATHER/SKILL_MANUAL/LEGACY_MIXED。
```

不回退旧表：

```text
DropService 不做 legacy fallback。
如果指定 channel 没有 enabled drop_rule，返回空 DropRollResult。
```

## 七、来源展示策略

阶段 3.9 不改变 `ItemSourceVO` 结构。

`DropRuleSourceProvider.selectEnabledMapNodeItemSourcesByItemCode` 可继续查询所有 enabled MAP_NODE rule：

```text
owner_type = MAP_NODE
enabled = 1
target_type = ITEM
target_code = item.code
```

由于 3.9 会禁用 `LEGACY_MIXED` MAP_NODE rule，来源展示只会来自新的 GATHER / SKILL_MANUAL channel rule。

对外仍保持：

```text
sourceType = MAP_NODE_DROP
derivedFrom = DROP_RULE
```

可选但不强制：

```text
detail 或 tags 中增加 GATHER / SKILL_MANUAL 的展示名。
```

阶段 3.9 为避免前端变更，默认不改前端页面。

## 八、不修改范围

阶段 3.9 禁止修改：

```text
BattleEngine
BattleRewardResolver 的旧 fallback 行为
RewardService
WorldMapService 的地图/探索实际掉落执行
玩家背包写入逻辑
reward_record 写入逻辑
npc_template.drop_table_json 删除逻辑
map_node_item_drop 删除逻辑
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider 删除逻辑
/api/items/catalog
ItemCatalogResponse
前端页面
reward_rule / condition_rule / cost_rule / effect_rule
秘境、世界 Boss、任务、成就、长任务奖励
```

允许的例外：

```text
新增 Flyway V66 修改 drop_rule 表结构。
修改 DropService / DropRollContext / DropRuleMapper 以支持 channel 过滤。
```

## 九、测试设计

新增或补充测试：

```text
DropServiceTest
```

覆盖：

```text
不传 dropChannel 时保持原有 owner 查询行为。
传 dropChannel=GATHER 时只计算 GATHER rule。
传 dropChannel=SKILL_MANUAL 时只计算 SKILL_MANUAL rule。
指定 channel 无 rule 时返回空结果。
不同 channel 下同一 target 不互相污染。
非法 drop_mode 仍只跳过对应 rule。
WEIGHTED 规则在 channel 过滤后仍按 weight 抽取。
```

Mapper / source 测试：

```text
DropRuleSourceProviderTest
```

覆盖：

```text
MAP_NODE 来源展示仍返回 MAP_NODE_DROP。
derivedFrom 仍为 DROP_RULE。
不依赖 MapNodeDropRelationProvider。
```

Flyway / SQL 验证：

```text
真实 MySQL 8.4 执行 V66 成功。
drop_rule 有 drop_channel 字段。
NPC rule 均为 BATTLE。
MAP_NODE channel rule 存在 GATHER / SKILL_MANUAL。
LEGACY_MIXED MAP_NODE rule 已 disabled。
drop_rule_item 新 channel 数据数量与 map_node_item_drop enabled/total 数据可解释对应。
```

建议校验 SQL：

```sql
SHOW COLUMNS FROM drop_rule LIKE 'drop_channel';

SELECT owner_type, drop_channel, enabled, COUNT(*)
FROM drop_rule
GROUP BY owner_type, drop_channel, enabled
ORDER BY owner_type, drop_channel, enabled;

SELECT drop_type, COUNT(*)
FROM map_node_item_drop
GROUP BY drop_type;

SELECT dr.drop_channel, COUNT(*) AS item_count
FROM drop_rule dr
JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
WHERE dr.owner_type = 'MAP_NODE'
GROUP BY dr.drop_channel;

SELECT dr.owner_id, dr.owner_code, dr.drop_channel, COUNT(*) AS item_count
FROM drop_rule dr
JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
WHERE dr.owner_type = 'MAP_NODE'
  AND dr.enabled = 1
GROUP BY dr.owner_id, dr.owner_code, dr.drop_channel
ORDER BY dr.owner_id, dr.drop_channel;
```

标准验证命令：

```bash
cd backend
mvn test

cd frontend
npm run build
```

禁止范围 diff：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

预期：

```text
除非实现中明确选择给 BattleNpcDropRewardService 显式传 BATTLE，否则禁止范围 diff 应为空。
```

## 十、风险点

### V64 混合 MAP_NODE 规则处理

风险：

```text
如果不禁用 V64 的混合 MAP_NODE rule，DropService 不传 channel 时可能同时计算 LEGACY_MIXED 和新 channel rule，造成重复掉落。
```

控制：

```text
V66 将旧混合 MAP_NODE rule 标记为 drop_channel=LEGACY_MIXED 且 enabled=0。
```

### 来源展示数量变化

风险：

```text
同一物品可能同时存在 GATHER 和 SKILL_MANUAL 两个 channel 来源，列表数量可能增加。
```

控制：

```text
这是语义更准确的结果。
ItemSourceVO 结构不变，前端无需修改。
```

### 不传 channel 的 DropService 行为

风险：

```text
如果不传 channel 仍查询所有 enabled rule，未来 MAP_NODE 实际执行不能直接不传 channel 调用。
```

控制：

```text
4.0 地图实际执行切换必须显式传 GATHER 或 SKILL_MANUAL。
3.9 测试覆盖指定 channel 行为。
```

### 旧地图实际执行不变

风险：

```text
WorldMapService 仍使用 map_node_item_drop，和 drop_rule channel 数据可能短期双轨。
```

控制：

```text
3.9 不切执行，只为 4.0 做结构准备。
4.0 接入时必须保留旧 map_node_item_drop fallback。
```

## 十一、完成后进入下一阶段的条件

进入 4.0 前必须满足：

```text
V66 在真实 MySQL 8.4 执行成功。
drop_rule.drop_channel 已存在。
NPC rule 已回填 BATTLE。
MAP_NODE GATHER / SKILL_MANUAL rule 已按旧 drop_type 拆分。
DropService 指定 channel roll 的测试通过。
MAP_NODE 来源展示仍返回 DROP_RULE。
后端 mvn test 通过。
前端 npm run build 通过。
禁止范围 diff 符合阶段约束。
docs/phase-3-9-implementation-result.md 已写入。
```

下一阶段：

```text
4.0：地图节点实际掉落执行切换
```

4.0 才允许把地图/探索实际掉落执行接入：

```text
DropService.roll(ownerType=MAP_NODE, ownerId=mapNode.id, channel=GATHER/SKILL_MANUAL)
-> DropRewardAdapter
-> RewardGrantExecutor
```

4.0 仍必须保留旧 `map_node_item_drop` fallback，不能直接删除旧表。
