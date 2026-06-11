# 阶段 3.5 执行计划：DropRollResult 到奖励发放契约适配

## 一、阶段 3.5 目标

本阶段只设计并实现适配契约：

```text
DropRollResult
-> RewardGrantTargetCommand
```

目标是让后续业务链路可以把 `DropService.roll()` 的结果交给奖励发放系统消费，但阶段 3.5 不调用 `RewardService`，不发放奖励，不写库。

阶段 3.5 产物：

- 新增纯转换模型。
- 新增 `DropRewardAdapter`。
- 保留掉落来源追踪字段。
- 新增单元测试验证转换行为。

## 二、现有 RewardService 分析

当前文件：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java
```

公开方法：

```java
RewardSummary grant(Long playerId, String rewardJson, String sourceType, String sourceId)
RewardSummary grant(Long playerId, String rewardJson, String sourceType, String sourceId, BigDecimal rewardMultiplier)
void addItem(Long playerId, ItemTemplate template, int quantity)
JsonNode parseReward(String rewardJson)
```

当前奖励 JSON 结构：

```json
{
  "exp": 100,
  "spiritStone": 20,
  "items": [
    { "code": "IRONWOOD_SWORD", "quantity": 1 }
  ]
}
```

当前物品发放：

- `RewardService.grant()` 解析 `items[].code/quantity`。
- 通过 `ItemTemplateMapper` 按 `code + enabled = 1` 查模板。
- 调用 `addItem(playerId, template, quantity)`。
- `addItem()` 调 `PlayerItemMapper.upsertQuantity(..., bindStatus = "BOUND")`。
- 当前绑定状态固定为 `BOUND`，奖励 JSON 不支持 bindType。

当前货币/灵石发放：

- `RewardService.grant()` 读取 `spiritStone` 字段。
- 调用 `PlayerMapper.addRewardStats(playerId, exp, spiritStone)`。
- 当前没有通用货币模型，只有玩家表 `spirit_stone`。

当前奖励记录：

- `RewardService.grant()` 总是写 `reward_record`。
- `RewardRecord` 字段：
  - `id`
  - `playerId`
  - `sourceType`
  - `sourceId`
  - `rewardJson`
  - `createdAt`

当前提示文本：

- `RewardSummary`：
  - `exp`
  - `spiritStone`
  - `items`
  - `messages`
- `RewardService.grant()` 内部生成：
  - `获得修为 x`
  - `获得灵石 x`
  - `获得物品 name xquantity`

当前批量奖励：

- `grant()` 支持同一次 JSON 中多个物品。
- 没有结构化 command。
- 没有按 targetType 的统一奖励目标。

当前来源追踪：

- 只有 `sourceType/sourceId` 写入 `reward_record`。
- 不记录 `drop_rule_id/drop_rule_item_id/drop_mode`。
- 不记录 ownerType/ownerId/ownerCode。

## 三、现有奖励调用链分析

当前主要调用方：

- 战斗：
  - `BattleRewardResolver.grantWinner()`
  - 先由 `BattleRewardResolver.buildRewardJson()` 解析旧 `npc_template.drop_table_json` 并拼成 reward JSON。
  - 再调用 `RewardService.grant(playerId, rewardJson, "BATTLE", npcTemplate.getCode(), multiplier)`。
- 地图/探索：
  - `WorldMapService.settleDelve()`
  - `WorldMapService.executeNodeAction()`
  - 当前把临时 haul 或 action outcome 转成 reward JSON 后调用 `RewardService.grant()`。
- 长任务：
  - `LongTaskService.claim()` 调 `RewardService.grant(playerId, task.getRewardJson(), "LONG_TASK", taskId)`。
- 每日目标：
  - `GoalService.claim()` 调 `RewardService.grant(playerId, template.getRewardJson(), "DAILY_TASK", taskCode)`。
- 宗门任务：
  - `SectService.completeTask()` 调 `RewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", taskCode)`。
  - `SectService` 还有 `rewardService.addItem(playerId, template, 1)` 的直接物品发放。
- 成就：
  - `AchievementService.completeAchievement()` 调 `RewardService.grant(..., "ACHIEVEMENT", template.getCode())`。
- 秘境：
  - `SecretRealmService` 多处调 `RewardService.grant(..., "SECRET_REALM_STEP"/"SECRET_REALM_FIRST_CLEAR", ...)`。
- 世界 Boss：
  - `WorldBossService.claimReward()` 调 `RewardService.grant(..., "WORLD_BOSS", spawnId + ":" + tier.code())`。
- 事件链：
  - `EventChainService.choose()` 调 `RewardService.grant(..., "EVENT_CHAIN", ...)`。

结论：

- 当前奖励系统是 `rewardJson -> RewardService.grant()` 中心化发放。
- 阶段 3.5 不应直接改 `RewardService`，否则会影响大量玩法。
- 新适配层应先独立存在，后续再设计 `RewardService.grant(RewardGrantCommand)` 或 `RewardGrantExecutor`。

## 四、适配层模型设计

建议新增包：

```text
backend/src/main/java/com/xiuxian/game/reward/model
backend/src/main/java/com/xiuxian/game/reward/service
```

不放在 `inventory` 包内，原因：

- 新契约后续不只服务背包，还包括货币、资源、记录、来源追踪。
- 这是从旧 `inventory.RewardService` 过渡到统一 reward domain 的第一步。

### RewardGrantTargetCommand

```java
public record RewardGrantTargetCommand(
        String ownerType,
        Long ownerId,
        String ownerCode,
        String targetType,
        Long targetId,
        String targetCode,
        Integer quantity,
        String bindType,
        Long sourceRuleId,
        Long sourceRuleItemId,
        String sourceDropMode
) {}
```

说明：

- 阶段 3.5 不包含 `playerId`。
- 这是纯奖励目标转换，不代表已经可执行发放。
- 后续如要接 `RewardService`，再包一层 `RewardGrantCommand`。

### RewardGrantCommand（阶段 3.5 可先不实现）

后续建议：

```java
public record RewardGrantCommand(
        Long playerId,
        String reason,
        String sourceType,
        String sourceId,
        List<RewardGrantTargetCommand> targets
) {}
```

阶段 3.5 先不引入 `playerId`，避免过早绑定玩家上下文。

### DropRewardAdapter

```java
@Service
public class DropRewardAdapter {
    public List<RewardGrantTargetCommand> toRewardTargets(DropRollResult result) {
        ...
    }
}
```

职责：

- 只读转换 `DropRollResult.rewards()`。
- 过滤非法结果。
- 记录 warning。
- 不调用 `RewardService`。
- 不注入 Mapper。
- 不写数据库。

## 五、DropRollResult 转换规则

通用规则：

- `DropRollResult == null` 返回空列表。
- `result.rewards() == null/empty` 返回空列表。
- `quantity == null || quantity <= 0` 跳过并 warning。
- `targetCode == null/blank` 跳过并 warning。
- 顺序保持与 `DropRollResult.rewards()` 一致。
- 每个 `RewardGrantTargetCommand` 保留：
  - `ownerType`
  - `ownerId`
  - `ownerCode`
  - `sourceRuleId`
  - `sourceRuleItemId`
  - `sourceDropMode`
  - `targetType`
  - `targetCode`
  - `quantity`

### ITEM

规则：

- `targetType = ITEM`
- `targetCode` 必须有值。
- `targetId` 可为空，迁移期允许仅靠 code。
- `quantity > 0`。
- 转为 `RewardGrantTargetCommand.targetType = ITEM`。
- `bindType` 原样保留；为空时不在 adapter 内强行改为 `BOUND`。

原因：

- 当前旧 `RewardService.addItem()` 固定 `BOUND`，但新模型已有 `bindType` 字段。
- 阶段 3.5 只保留契约，不提前决定默认绑定策略。

### CURRENCY

规则：

- `targetType = CURRENCY`
- `targetCode = SPIRIT_STONE` 时代表灵石。
- 其他 currency code 先保留为通用货币目标。
- `targetId` 可为空。
- `quantity > 0`。

说明：

- 阶段 3.5 不把 `SPIRIT_STONE` 直接转换成旧 `rewardJson.spiritStone`。
- 后续执行层再决定是否映射到 `PlayerMapper.addRewardStats()`。

### 未知 targetType

规则：

- 跳过。
- 记录 warning。
- 不让整批转换失败。

### EXP/RESOURCE

阶段 3.5 不主动支持。

- `EXP` 后续需要决定是否作为 `targetType = EXP` 或沿用 RewardService `exp` 字段。
- `RESOURCE` 后续需要资源账户模型后再接。

## 六、后端新增/修改文件清单

新增文件：

```text
backend/src/main/java/com/xiuxian/game/reward/model/RewardGrantTargetCommand.java
backend/src/main/java/com/xiuxian/game/reward/service/DropRewardAdapter.java
backend/src/test/java/com/xiuxian/game/reward/service/DropRewardAdapterTest.java
```

可选但建议暂不做：

```text
backend/src/main/java/com/xiuxian/game/reward/model/RewardGrantCommand.java
```

暂不修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java
```

原因：

- 当前 `RewardService` 真实发放职责很重，涉及玩家属性、背包、记录、排行榜、实时事件。
- 阶段 3.5 只建转换契约，不应碰真实发放。

## 七、不修改范围

阶段 3.5 严格不修改：

- `BattleEngine`
- `BattleRewardResolver`
- `RewardService`
- `WorldMapService`
- 地图/探索实际掉落执行
- 玩家背包写入逻辑
- 货币账户写入逻辑
- `reward_record` 写入逻辑
- `npc_template.drop_table_json`
- `map_node_item_drop`
- `LegacyNpcDropSourceAdapter`
- `MapNodeDropRelationProvider`
- `/api/items/catalog`
- `ItemCatalogResponse`
- 前端页面
- Flyway 迁移脚本
- Controller / HTTP 接口

## 八、测试设计

新增：

```text
backend/src/test/java/com/xiuxian/game/reward/service/DropRewardAdapterTest.java
```

测试 1：ITEM 掉落转换为 ITEM 奖励目标

- 输入 `DropRollResult` 包含 `targetType = ITEM`。
- 断言输出 1 条，targetCode/quantity/source 字段正确。

测试 2：CURRENCY/SPIRIT_STONE 转换为货币奖励目标

- 输入 `targetType = CURRENCY, targetCode = SPIRIT_STONE`。
- 断言输出保留 CURRENCY/SPIRIT_STONE，不丢失。

测试 3：多个 rewards 顺序保持

- 输入 ITEM、CURRENCY、ITEM。
- 断言输出顺序一致。

测试 4：quantity <= 0 被跳过

- 输入 quantity = 0 / -1。
- 断言输出为空或只保留合法项。

测试 5：未知 targetType 被跳过并 warning

- 输入 `targetType = UNKNOWN`。
- 断言不抛异常，输出跳过。

测试 6：来源字段被保留

- 断言：
  - ownerType
  - ownerId
  - ownerCode
  - sourceRuleId
  - sourceRuleItemId
  - sourceDropMode

测试 7：空 DropRollResult 转换为空列表

- 输入 `DropRollResult.empty(...)`。
- 断言输出空。

测试 8：不调用 RewardService

- 通过构造器确认 `DropRewardAdapter` 不依赖 `RewardService`。
- 测试中不 mock `RewardService`。

测试 9：不写数据库

- `DropRewardAdapter` 不注入 Mapper。
- 单元测试不启动 Spring，不连接数据库。

建议 TDD 红灯：

```bash
cd backend
mvn -q -Dtest=DropRewardAdapterTest test
```

预期失败：

```text
DropRewardAdapter / RewardGrantTargetCommand 不存在
```

绿灯后执行：

```bash
cd backend
mvn test
cd frontend
npm run build
```

## 九、风险点

### 1. 旧 RewardService 仍以 JSON 为核心

风险：

- 新 adapter 输出 command，但旧发放入口还不能直接消费。

处理：

- 3.5 不接业务。
- 后续单独设计 `RewardGrantExecutor` 或 `RewardService.grant(RewardGrantCommand)`。

### 2. SPIRIT_STONE 映射位置不能过早确定

风险：

- 如果 3.5 直接转成旧 JSON，会把新契约退回旧模型。

处理：

- 3.5 保留 `CURRENCY/SPIRIT_STONE`。
- 后续执行层再映射到 `PlayerMapper.addRewardStats()`。

### 3. bindType 当前旧系统不能表达

风险：

- 旧 `RewardService.addItem()` 固定 `BOUND`。

处理：

- 3.5 adapter 保留 bindType，不发放。
- 后续执行层决定默认绑定策略和兼容策略。

### 4. 来源追踪尚无落库字段

风险：

- 现有 `reward_record` 只有 `sourceType/sourceId/rewardJson`。

处理：

- 3.5 只保留 command 字段。
- 后续重构 `reward_record` 或新增 reward source detail 表。

## 十、完成后进入下一阶段的条件

完成条件：

- `DropRewardAdapter.toRewardTargets(DropRollResult)` 实现。
- `RewardGrantTargetCommand` 能承载 ITEM/CURRENCY 和来源追踪字段。
- 未知 targetType、非法数量跳过并 warning。
- 适配层不依赖 `RewardService`。
- 适配层不注入 Mapper，不写数据库。
- 单元测试覆盖 9 项要求。
- `mvn test` 通过。
- `npm run build` 通过。
- 禁止范围无 diff。
- 阶段结果写入 `docs/phase-3-5-implementation-result.md`。

下一阶段建议：

```text
3.6：设计 RewardGrantExecutor / RewardService 新命令入口，但仍不切 BattleEngine
```

再后续：

```text
3.7：NPC 战斗掉落试点接入 DropService + RewardGrantExecutor
3.8：MAP_NODE 掉落执行接入前，先补 drop_channel/drop_type
```
