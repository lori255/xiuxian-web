# 阶段 3.5 实现结果：DropRollResult 到奖励目标转换契约

## 本次修改文件

新增：

- `backend/src/main/java/com/xiuxian/game/reward/model/RewardGrantTargetCommand.java`
- `backend/src/main/java/com/xiuxian/game/reward/service/DropRewardAdapter.java`
- `backend/src/test/java/com/xiuxian/game/reward/service/DropRewardAdapterTest.java`

未修改：

- `RewardService`
- `BattleEngine`
- `BattleRewardResolver`
- `WorldMapService`
- Flyway 迁移脚本
- 前端页面
- Controller / HTTP 接口

## RewardGrantTargetCommand 结构

```text
RewardGrantTargetCommand
- dropOwnerType
- dropOwnerId
- dropOwnerCode
- targetType
- targetId
- targetCode
- quantity
- bindType
- sourceRuleId
- sourceRuleItemId
- sourceDropMode
```

字段命名说明：

- `dropOwnerType/dropOwnerId/dropOwnerCode` 表示掉落规则归属，例如 NPC、MAP_NODE。
- 后续如果新增 `RewardGrantCommand.sourceType/sourceId`，可表示业务来源，例如 BATTLE、MAP_NODE_ACTION、DAILY_TASK，不会和 drop owner 混淆。
- `sourceRuleId/sourceRuleItemId/sourceDropMode` 用于追踪具体命中的 `drop_rule/drop_rule_item`。

## DropRewardAdapter 转换规则

新增：

```text
DropRewardAdapter.toRewardTargets(DropRollResult result)
```

规则：

- `result == null` 返回空列表。
- `result.rewards() == null/empty` 返回空列表。
- 输出顺序保持与 `DropRollResult.rewards()` 一致。
- 只支持 `targetType = ITEM / CURRENCY`。
- `targetType` 在 adapter 内集中定义常量，不在多处散落硬编码。
- `quantity == null || quantity <= 0` 跳过并 warning。
- `targetCode == null/blank` 跳过并 warning。
- 未知 `targetType` 跳过并 warning。
- `bindType` 原样保留，不在 adapter 内强行改为 `BOUND`。
- 不把 `CURRENCY/SPIRIT_STONE` 转回旧 `rewardJson.spiritStone`。

## ITEM 转换结果

输入：

```text
DropRollItemResult
- targetType = ITEM
- targetId = 6101
- targetCode = IRONWOOD_SWORD
- quantity = 2
- bindType = BOUND
```

输出：

```text
RewardGrantTargetCommand
- targetType = ITEM
- targetId = 6101
- targetCode = IRONWOOD_SWORD
- quantity = 2
- bindType = BOUND
```

说明：

- `targetId` 可为空，迁移期允许仅靠 `targetCode`。
- adapter 不校验物品是否存在，不查库。

## CURRENCY 转换结果

输入：

```text
DropRollItemResult
- targetType = CURRENCY
- targetId = null
- targetCode = SPIRIT_STONE
- quantity = 30
```

输出：

```text
RewardGrantTargetCommand
- targetType = CURRENCY
- targetId = null
- targetCode = SPIRIT_STONE
- quantity = 30
```

说明：

- 阶段 3.5 仅保留通用货币目标。
- 不转换为旧 `rewardJson.spiritStone`。
- 后续执行层再决定如何映射到 `PlayerMapper.addRewardStats()`。

## 非法数据过滤策略

跳过并记录 warning：

- `reward == null`
- `quantity == null`
- `quantity <= 0`
- `targetCode == null`
- `targetCode` 为空白
- `targetType` 不是 `ITEM/CURRENCY`

不让单条非法 reward 影响其他合法 reward 转换。

测试不依赖 warning 文案，warning 只作为运行时排查信息。

## 是否依赖 RewardService

不依赖。

`DropRewardAdapter`：

- 无构造器依赖。
- 不注入 `RewardService`。
- 不注入 Mapper。
- 不调用任何发放逻辑。

测试 `adapterDoesNotDependOnRewardServiceOrMappers` 已通过，检查 adapter 无实例字段、无构造参数。

## 是否写数据库

不写数据库。

阶段 3.5：

- 不写玩家背包。
- 不写货币账户。
- 不写 `reward_record`。
- 不启动 Spring。
- 单元测试不连接数据库。

## 测试覆盖

新增 `DropRewardAdapterTest`，覆盖：

```text
1. ITEM 掉落转换为 ITEM 奖励目标
2. CURRENCY/SPIRIT_STONE 转换为货币奖励目标
3. 多个 rewards 顺序保持
4. quantity <= 0 被跳过
5. targetCode 为空被跳过
6. 未知 targetType 被跳过
7. 来源字段被保留：
   - dropOwnerType
   - dropOwnerId
   - dropOwnerCode
   - sourceRuleId
   - sourceRuleItemId
   - sourceDropMode
8. 空 DropRollResult 转换为空列表
9. null DropRollResult 转换为空列表
10. DropRewardAdapter 不依赖 RewardService、不注入 Mapper、不写数据库
```

TDD 红灯：

```bash
cd backend
mvn -q -Dtest=DropRewardAdapterTest test
```

结果：

```text
编译失败：RewardGrantTargetCommand / DropRewardAdapter 不存在
```

绿灯：

```bash
cd backend
mvn -q -Dtest=DropRewardAdapterTest test
```

结果：

```text
通过
```

关联回归：

```bash
cd backend
mvn -q -Dtest=DropRewardAdapterTest,DropServiceTest,DropRuleSourceProviderTest,ItemSourceAggregationServiceTest test
```

结果：

```text
通过
```

## 禁止范围是否有 diff

检查命令：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java \
  backend/src/main/java/com/xiuxian/game/inventory/source/MapNodeDropRelationProvider.java \
  frontend/src/views/ItemCodexView.vue \
  backend/src/main/resources/db/migration/V63__npc_drop_rule_tables.sql \
  backend/src/main/resources/db/migration/V64__map_node_drop_rule_backfill.sql
```

结果：

```text
输出为空
```

## 验证命令和结果

后端完整测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 577, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
vue-tsc --noEmit && vite build
✓ built in 1.84s
```

## 未完成事项

- 尚未新增 `RewardGrantCommand`。
- 尚未新增 `RewardGrantExecutor`。
- 尚未修改 `RewardService` 新命令入口。
- 尚未把 `DropRewardAdapter` 接入 `BattleEngine`、`BattleRewardResolver` 或地图/探索执行链路。
- 尚未写玩家背包、货币账户、`reward_record`。
- `CURRENCY/SPIRIT_STONE` 仍只是新命令目标，尚未映射到旧玩家灵石字段。
- `bindType` 仅保留，不执行默认绑定策略。

## 下一阶段建议

建议阶段 3.6 继续保持小步：

```text
3.6：设计 RewardGrantExecutor / RewardService 新命令入口，但不切 BattleEngine
```

阶段 3.6 可做：

- `RewardGrantCommand` 增加 `playerId/sourceType/sourceId/reason/targets`。
- `RewardGrantExecutor` 消费 `RewardGrantTargetCommand`。
- 支持 ITEM 和 CURRENCY/SPIRIT_STONE 的真实发放。
- 写 `RewardSummary` 和 `reward_record`。
- 仍不接入战斗/地图实际链路，先用单元测试和集成测试验证。

之后再进入：

```text
3.7：NPC 战斗掉落试点接入 DropService + DropRewardAdapter + RewardGrantExecutor
3.8：MAP_NODE 掉落执行接入前，先补 drop_channel/drop_type
```
