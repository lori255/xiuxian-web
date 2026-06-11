# 阶段 3.6 执行计划：RewardGrantExecutor / RewardGrantCommand

## 一、阶段 3.6 目标

阶段 3.6 目标：

```text
RewardGrantCommand
-> RewardGrantExecutor.grant(command)
-> RewardSummary
-> 玩家背包 / 灵石 / reward_record
```

阶段 3.6 只新增新命令入口和 executor，并通过测试直接调用。不得接入战斗、地图、探索等实际业务链路。

当前已有链路：

```text
DropService.roll()
-> DropRollResult
-> DropRewardAdapter.toRewardTargets()
-> List<RewardGrantTargetCommand>
```

本阶段补齐：

```text
List<RewardGrantTargetCommand>
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

边界：

- 可以真实写玩家背包、灵石、reward_record。
- 只能通过测试或后续独立调用验证。
- 不修改任何现有业务调用方。
- 不修改旧 `RewardService.grant(Long playerId, String rewardJson, ...)` 行为。

## 二、现有 RewardService / Mapper / Record 分析

### RewardService 公开方法

文件：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java
```

公开方法：

```java
@Transactional
public RewardSummary grant(Long playerId, String rewardJson, String sourceType, String sourceId)

@Transactional
public RewardSummary grant(Long playerId, String rewardJson, String sourceType, String sourceId, BigDecimal rewardMultiplier)

public void addItem(Long playerId, ItemTemplate template, int quantity)

public JsonNode parseReward(String rewardJson)
```

包级方法：

```java
RewardSpec parseRewardSpec(String rewardJson)
```

### 旧 RewardService.grant() 如何构造 RewardSummary

旧 `grant()` 逻辑：

1. `parseRewardSpec(rewardJson)` 解析旧 JSON。
2. `applyMultiplier()` 处理倍率。
3. `playerService.requirePlayer(playerId)` 校验玩家存在。
4. 若 `exp/spiritStone != 0`：
   - 调 `playerMapper.addRewardStats(playerId, exp, spiritStone)`。
   - 生成消息：
     - `获得修为 x`
     - `获得灵石 x`
5. 遍历 `items`：
   - 按 code 查询启用 `ItemTemplate`。
   - 调 `addItem(playerId, template, quantity)`。
   - 生成 itemMessages：`物品名 x数量`
   - 生成 messages：`获得物品 物品名 x数量`
6. 写 `RewardRecord`。
7. `rankingService.evictAll()`。
8. `realtimeEventService.sendPlayerInventoryChanged(playerId, RealtimeEventService.RANKING_UPDATED)`。
9. 返回：

```java
new RewardSummary(exp, spiritStone, itemMessages, messages)
```

### 旧 RewardService.grant() 如何写 reward_record

当前写入：

```java
RewardRecord record = new RewardRecord();
record.setId(IdWorker.getId());
record.setPlayerId(playerId);
record.setSourceType(sourceType);
record.setSourceId(sourceId);
record.setRewardJson(toRewardJson(reward));
record.setCreatedAt(LocalDateTime.now());
rewardRecordMapper.insert(record);
```

### RewardService.addItem() 是否可以安全复用

`addItem()` 当前：

```java
public void addItem(Long playerId, ItemTemplate template, int quantity) {
    if (quantity <= 0) {
        throw new BusinessException("奖励物品数量必须大于 0");
    }
    int updated = playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
    if (updated < 1) {
        throw new BusinessException("奖励物品发放失败");
    }
    rankingService.evict("power");
}
```

结论：

- 可以复用“背包 upsert 思路”。
- 不建议 3.6 直接调用 `RewardService.addItem()`，因为：
  - 它固定 `bindStatus = BOUND`，会吞掉 `RewardGrantTargetCommand.bindType`。
  - 它会单独 evict `power`，新 executor 后面还需要统一 evict。
  - 阶段目标是新 executor 独立成型，避免新模型又依赖旧 RewardService。
- 建议 `RewardGrantExecutor` 直接注入 `PlayerItemMapper`，按 `bindType` 或默认 `BOUND` upsert。

### PlayerMapper.addRewardStats() 参数和行为

签名：

```java
int addRewardStats(Long playerId, long exp, long spiritStone)
```

SQL：

```sql
UPDATE player
SET exp = exp + #{exp},
    spirit_stone = spirit_stone + #{spiritStone},
    updated_at = CURRENT_TIMESTAMP
WHERE id = #{playerId}
  AND deleted = 0
```

行为：

- 同时累加修为和灵石。
- 返回更新行数。
- 3.6 只使用 `exp = 0, spiritStone = quantity`。

### RewardRecord.rewardJson 当前格式

旧格式：

```json
{
  "exp": 80,
  "spiritStone": 20,
  "items": [
    { "code": "LOW_HEAL_PILL", "quantity": 1 }
  ]
}
```

`RewardService.parseRewardSpec()` 只允许旧字段：

- `exp`
- `spiritStone`
- `items`

但 `reward_record.rewardJson` 只是记录展示字段，`InventoryService` / `RecordsService` 目前主要把它作为字符串返回或做粗粒度文本识别。因此阶段 3.6 可以在新 executor 写入扩展 JSON，而不改旧 `RewardService.parseRewardSpec()`。

### 事务注解

旧 `RewardService.grant()` 有 `@Transactional`。

阶段 3.6 的 `RewardGrantExecutor.grant()` 必须加：

```java
@Transactional
```

原因：

- 一次命令可能同时写玩家灵石、背包和 reward_record。
- 任一失败应整体回滚。

### 现有 RewardService 测试

文件：

```text
backend/src/test/java/com/xiuxian/game/inventory/service/RewardServiceTest.java
```

覆盖：

- 解析合法 reward spec。
- 拒绝非法 reward spec。
- 未知物品在 parse 阶段失败。
- `addItem()` 使用 `PlayerItemMapper.upsertQuantity(..., "BOUND")`。
- `grant()` 使用 `PlayerMapper.addRewardStats()` 原子累加。
- 奖励倍率写入 reward_record。

阶段 3.6 新测试不应修改这些旧测试语义。

## 三、RewardGrantCommand 设计

新增：

```java
package com.xiuxian.game.reward.model;

import java.util.List;

public record RewardGrantCommand(
        Long playerId,
        String sourceType,
        String sourceId,
        String reason,
        List<RewardGrantTargetCommand> targets
) {
    public RewardGrantCommand {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }
}
```

字段说明：

- `playerId`：奖励接收玩家。
- `sourceType`：业务发放来源，例如 `BATTLE`、`DROP_RULE_PREVIEW_TEST`、`MAP_NODE_ACTION`。
- `sourceId`：业务来源 ID，例如 NPC code、map node code、任务 code。
- `reason`：可选说明，用于后续日志或提示。
- `targets`：阶段 3.5 产出的奖励目标列表。

语义边界：

- `sourceType/sourceId` 表示业务发放来源。
- `dropOwnerType/dropOwnerId/dropOwnerCode` 表示掉落规则归属。
- 两者不得混用。

## 四、RewardGrantExecutor 设计

新增：

```java
package com.xiuxian.game.reward.service;

@Service
public class RewardGrantExecutor {
    @Transactional
    public RewardSummary grant(RewardGrantCommand command) {
        ...
    }
}
```

依赖：

```text
PlayerService
PlayerMapper
ItemTemplateMapper
PlayerItemMapper
RewardRecordMapper
ObjectMapper
RankingService
RealtimeEventService
```

不依赖：

```text
RewardService
```

核心流程：

1. 校验 `command != null`。
2. 校验 `playerId != null`，调用 `playerService.requirePlayer(playerId)`。
3. 遍历 `targets`。
4. 过滤：
   - target 为 null 跳过 warning。
   - `quantity == null || quantity <= 0` 跳过 warning。
   - `targetCode` 空跳过 warning。
5. ITEM：
   - 用 `targetCode` 查询启用 `ItemTemplate`。
   - 未找到：warning + 跳过。
   - `bindType` 为空时默认 `BOUND`。
   - 调 `PlayerItemMapper.upsertQuantity(IdWorker.getId(), playerId, itemTemplate.id, quantity, bindType)`。
   - upsert 失败抛 `BusinessException`。
   - 累加 itemMessages / messages。
6. CURRENCY：
   - 仅支持 `targetCode = SPIRIT_STONE`。
   - 累加 spiritStone 总数。
   - 其他 currency code：warning + 跳过。
7. 未知 targetType：
   - warning + 跳过。
8. 如果 `spiritStone > 0`：
   - 调 `playerMapper.addRewardStats(playerId, 0, spiritStone)`。
   - 更新失败抛 `BusinessException`。
   - 生成 `获得灵石 x`。
9. 写 `reward_record`。
10. 执行缓存/实时事件：
    - 如果有物品：`rankingService.evict("power")` 或最后统一 `rankingService.evictAll()`。
    - 如果有任何实际奖励：`rankingService.evictAll()` 与旧 `RewardService.grant()` 对齐。
    - `realtimeEventService.sendPlayerInventoryChanged(playerId, RealtimeEventService.RANKING_UPDATED)`。
11. 返回 `RewardSummary(0, spiritStone, itemMessages, messages)`。

### 空 targets 策略

建议：

- `targets` 为空或全部被过滤后，返回空 `RewardSummary`：

```java
new RewardSummary(0, 0, List.of(), List.of())
```

- 不写 `reward_record`。
- 不发送实时事件。
- 不刷新排行榜。

理由：

- 没有实际奖励，不应产生历史记录噪音。
- 测试可明确验证 `rewardRecordMapper.insert()` 未调用。

## 五、reward_record 兼容 JSON 设计

阶段 3.6 不改表，继续写：

```text
reward_record.reward_json
```

建议新 executor 写入兼容 + 追踪 JSON：

```json
{
  "exp": 0,
  "spiritStone": 30,
  "items": [
    {
      "code": "IRONWOOD_SWORD",
      "quantity": 1,
      "targetType": "ITEM",
      "targetId": 6101,
      "bindType": "BOUND",
      "sourceRuleId": 6300000000000000001,
      "sourceRuleItemId": 6310000000000000003,
      "sourceDropMode": "INDEPENDENT",
      "dropOwnerType": "NPC",
      "dropOwnerId": 1001,
      "dropOwnerCode": "WILD_WOLF_DEMON"
    }
  ],
  "currencies": [
    {
      "code": "SPIRIT_STONE",
      "quantity": 30,
      "sourceRuleId": 6300000000000000001,
      "sourceRuleItemId": 6310000000000000001,
      "sourceDropMode": "INDEPENDENT",
      "dropOwnerType": "NPC",
      "dropOwnerId": 1001,
      "dropOwnerCode": "WILD_WOLF_DEMON"
    }
  ]
}
```

兼容策略：

- 保留旧顶层 `items`。
- 保留旧顶层 `spiritStone`。
- 顶层 `exp` 写 `0`，保持旧结构完整。
- 新追踪字段放在 `items[]` 和 `currencies[]` 对象内。
- 不调用旧 `RewardService.parseRewardSpec()` 解析这份新 JSON，因为旧解析器会拒绝 `items[].targetType` 等新字段。

后续重构：

- `reward_record` 应迁移为结构化 reward record detail 表，或新增 `reward_record_target`。
- 在结构化表落地前，新 JSON 是迁移期兼容记录。

## 六、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/model/RewardGrantCommand.java
backend/src/main/java/com/xiuxian/game/reward/service/RewardGrantExecutor.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
```

不修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java
backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
```

不新增：

```text
Flyway
Controller
HTTP API
前端文件
```

## 七、不修改范围

严格不修改：

- `BattleEngine`
- `BattleRewardResolver`
- `WorldMapService`
- 战斗实际掉落执行
- 地图/探索实际掉落执行
- 旧 `RewardService.grant(Long playerId, String rewardJson, ...)` 行为
- 旧 rewardJson 逻辑
- `npc_template.drop_table_json`
- `map_node_item_drop`
- legacy adapter/provider
- `/api/items/catalog`
- `ItemCatalogResponse`
- 前端页面
- Controller / HTTP 接口
- Flyway 迁移脚本

## 八、测试设计

新增：

```text
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
```

建议使用 Mockito，与现有 `RewardServiceTest` 风格一致。

### 测试 1：ITEM 奖励写入背包

输入：

- `RewardGrantCommand(playerId=42, sourceType="DROP_RULE_PREVIEW_TEST", sourceId="npc:3001")`
- targets 包含 `ITEM / IRONWOOD_SWORD / quantity=2 / bindType=BOUND`

mock：

- `playerService.requirePlayer(42L)` 返回玩家。
- `itemTemplateMapper.selectOne(any())` 返回 `ItemTemplate(id=6101, name="铁木剑")`。
- `playerItemMapper.upsertQuantity(anyLong(), 42L, 6101L, 2, "BOUND")` 返回 1。
- `rewardRecordMapper.insert(any())` 返回 1。

断言：

- 调用 upsert。
- `RewardSummary.items` 包含 `铁木剑 x2`。
- `RewardSummary.messages` 包含 `获得物品 铁木剑 x2`。

### 测试 2：CURRENCY/SPIRIT_STONE 增加灵石

mock：

- `playerMapper.addRewardStats(42L, 0L, 30L)` 返回 1。

断言：

- `RewardSummary.spiritStone = 30`
- messages 包含 `获得灵石 30`

### 测试 3：ITEM + CURRENCY 合并成一个 RewardSummary

输入包含物品和灵石。

断言：

- `items` 有物品消息。
- `spiritStone` 为总灵石。
- `messages` 同时有物品和灵石。
- `rewardRecordMapper.insert()` 调一次。

### 测试 4：reward_record 写入一次

断言：

- `RewardRecord.playerId = 42`
- `sourceType/sourceId` 来自 `RewardGrantCommand`
- `rewardJson` 包含 `items` 和 `currencies`

### 测试 5：reward_record.rewardJson 保留追踪字段

断言 `rewardJson` 包含：

- `sourceRuleId`
- `sourceRuleItemId`
- `sourceDropMode`
- `dropOwnerType`
- `dropOwnerId`
- `dropOwnerCode`

建议用 ObjectMapper 解析后断言字段，不依赖字符串顺序。

### 测试 6：未知 targetType 被跳过

输入 `targetType = RESOURCE`。

断言：

- 不抛异常。
- 不调用背包/灵石发放。
- 如没有其他合法奖励，不写 reward_record。

### 测试 7：未知 currency code 被跳过

输入 `targetType = CURRENCY, targetCode = GOLD_COIN`。

断言同上。

### 测试 8：quantity <= 0 被跳过

输入 0 / -1。

断言跳过。

### 测试 9：空 targets 返回空 RewardSummary

断言：

- `exp = 0`
- `spiritStone = 0`
- `items/messages` 为空
- 不写 reward_record
- 不发实时事件

### 测试 10：RewardGrantExecutor 不调用旧 RewardService.grant()

实现方式：

- `RewardGrantExecutor` 构造器不注入 `RewardService`。
- 测试通过反射断言字段类型中没有 `RewardService`。

### 测试 11：禁止范围无改动

通过最终 diff 检查，不写单元测试。

## 九、风险点

### 1. 新 rewardJson 扩展字段旧解析器不接受

风险：

- 旧 `RewardService.parseRewardSpec()` 会拒绝 `items[].targetType` 等新字段。

处理：

- 新 executor 写的新 `reward_record.rewardJson` 不交给旧解析器消费。
- 保留旧顶层 `items/spiritStone/exp` 便于展示兼容。

### 2. bindType 兼容

风险：

- 旧 `RewardService.addItem()` 固定 `BOUND`。

处理：

- 新 executor 直接调用 `PlayerItemMapper.upsertQuantity()`。
- `bindType` 空时默认 `BOUND`。
- 后续如有不绑定物品，再扩展 bind 策略。

### 3. RewardService 和 RewardGrantExecutor 短期并存

风险：

- 两套发放入口并存，可能造成维护成本。

处理：

- 阶段 3.6 不接业务，不改变旧行为。
- 后续逐步把旧 `RewardService.grant(rewardJson)` 迁移到新 command 后，再清理旧 JSON 发放。

### 4. reward_record 仍是 JSON

风险：

- 来源追踪仍非结构化查询。

处理：

- 阶段 3.6 不改表。
- 后续设计 `reward_record_target` 或统一 record detail 表。

## 十、完成后进入下一阶段的条件

完成条件：

- `RewardGrantCommand` 实现。
- `RewardGrantExecutor.grant(command)` 实现并加 `@Transactional`。
- 支持 ITEM 发放。
- 支持 CURRENCY/SPIRIT_STONE 发放。
- 写一条兼容扩展 `reward_record.rewardJson`。
- 返回 `RewardSummary`。
- 空 targets 不写 reward_record。
- 不注入、不调用旧 `RewardService`。
- 新 executor 测试覆盖至少 10 项要求。
- `mvn test` 通过。
- `npm run build` 通过。
- 禁止范围无 diff。
- 阶段结果写入 `docs/phase-3-6-implementation-result.md`。

建议下一阶段：

```text
3.7：NPC 战斗掉落试点接入 DropService + DropRewardAdapter + RewardGrantExecutor
```

但进入 3.7 前还需要先做接入计划，重点确认：

- 是否保留旧战斗基础 exp/spiritStone 计算。
- 世界状态 rewardMultiplier 如何作用于新 drop_rule。
- 旧 `npc_template.drop_table_json` fallback 删除条件。
- 新旧 reward_record 展示兼容。
