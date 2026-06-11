# 阶段 3.6 实现结果：RewardGrantExecutor / RewardGrantCommand

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/model/RewardGrantCommand.java
backend/src/main/java/com/xiuxian/game/reward/service/RewardGrantExecutor.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
docs/phase-3-6-implementation-result.md
```

未新增 Flyway。

未新增 Controller / HTTP 接口。

## RewardGrantCommand 结构

```java
public record RewardGrantCommand(
        Long playerId,
        String sourceType,
        String sourceId,
        String reason,
        List<RewardGrantTargetCommand> targets
) {}
```

字段语义：

```text
playerId：奖励接收玩家
sourceType/sourceId：业务发放来源，例如 DROP_RULE_PREVIEW_TEST、后续 BATTLE、MAP_NODE_ACTION
reason：可选说明，当前不参与发放逻辑
targets：阶段 3.5 产出的 RewardGrantTargetCommand 列表
```

注意：

```text
sourceType/sourceId 表示业务发放来源。
dropOwnerType/dropOwnerId/dropOwnerCode 表示掉落规则归属。
两者没有混用。
```

## RewardGrantExecutor 规则

新增：

```text
RewardGrantExecutor.grant(RewardGrantCommand command)
```

边界：

```text
可以真实写玩家背包
可以真实写玩家灵石
可以真实写 reward_record
不调用旧 RewardService.grant(rewardJson)
不接入 BattleEngine / BattleRewardResolver / WorldMapService
不接入任何实际战斗、地图、探索业务链路
```

事务：

```text
RewardGrantExecutor.grant() 使用 @Transactional。
一次命令内的背包、灵石、reward_record 写入应整体成功或整体回滚。
```

空结果策略：

```text
command == null：返回空 RewardSummary
targets 为空：返回空 RewardSummary
全部 target 非法：返回空 RewardSummary
空结果不写 reward_record
空结果不发送 realtime event
空结果不刷新 ranking cache
```

## ITEM 发放结果

`targetType = ITEM` 时：

```text
targetCode 必须非空
quantity 必须大于 0
使用 ItemTemplateMapper 按 targetCode 查询 enabled item
targetId 不作为强制条件
bindType 为空时默认 BOUND
使用 PlayerItemMapper.upsertQuantity 写入背包
写入 RewardSummary.items
写入 RewardSummary.messages
写入 reward_record.rewardJson.items[]
```

未知或未启用物品：

```text
记录 warning
跳过该 target
不影响其他合法 target
```

## CURRENCY/SPIRIT_STONE 发放结果

`targetType = CURRENCY` 时：

```text
阶段 3.6 只支持 targetCode = SPIRIT_STONE
quantity 必须大于 0
使用 PlayerMapper.addRewardStats(playerId, 0, spiritStone) 发放灵石
写入 RewardSummary.spiritStone
写入 RewardSummary.messages
写入 reward_record.rewardJson.spiritStone
写入 reward_record.rewardJson.currencies[]
```

未知 currency：

```text
记录 warning
跳过该 target
不影响其他合法 target
```

## reward_record JSON 兼容策略

本阶段不改表，继续写：

```text
reward_record.reward_json
```

写入格式保留旧查看逻辑常用字段：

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
      "dropOwnerId": 3001,
      "dropOwnerCode": "WILD_WOLF_DEMON"
    }
  ],
  "currencies": [
    {
      "code": "SPIRIT_STONE",
      "quantity": 30,
      "sourceRuleId": 6300000000000000001,
      "sourceRuleItemId": 6310000000000000003,
      "sourceDropMode": "INDEPENDENT",
      "dropOwnerType": "NPC",
      "dropOwnerId": 3001,
      "dropOwnerCode": "WILD_WOLF_DEMON"
    }
  ]
}
```

兼容说明：

```text
旧字段 exp、spiritStone、items 继续保留。
新追踪字段放在 items[] / currencies[] 对象内。
不新增 reward_record 表字段。
后续 reward_record 结构化阶段再拆表。
```

## 是否修改旧 RewardService.grant

否。

本阶段没有修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java
```

`RewardGrantExecutor` 也没有注入或调用 `RewardService`。

## 是否接入 BattleEngine / BattleRewardResolver / WorldMapService

否。

本阶段没有修改：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
```

## 非法数据过滤策略

以下 target 会被跳过：

```text
target == null
quantity == null
quantity <= 0
targetCode 为空
未知 targetType
未知 currency code
未知或未启用 ITEM
```

跳过策略：

```text
记录 warning
不让整批发放失败
不影响其他合法 target
```

会抛出异常的情况：

```text
playerId 为空
玩家不存在
背包 upsert 失败
灵石 addRewardStats 失败
reward_record JSON 构造失败
```

## 测试覆盖

新增：

```text
RewardGrantExecutorTest
```

覆盖：

```text
ITEM 奖励能写入背包
SPIRIT_STONE 能调用玩家灵石增加逻辑
ITEM + CURRENCY 能合并为一个 RewardSummary
reward_record 只写一次
reward_record.rewardJson 保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerId/dropOwnerCode
未知 targetType 被跳过
未知 currency code 被跳过
quantity <= 0 被跳过
空 targets 返回空 RewardSummary 且不写 reward_record
RewardGrantExecutor 不依赖旧 RewardService
```

测试方式：

```text
单元测试直接构造 RewardGrantExecutor。
不启动 Spring。
不连接数据库。
使用 Mockito 验证 mapper 调用和禁止调用。
```

## 禁止范围是否有 diff

禁止范围检查命令：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue \
  backend/src/main/resources/db/migration/V63__npc_drop_rule_tables.sql \
  backend/src/main/resources/db/migration/V64__map_node_drop_rule_backfill.sql
```

结果：

```text
无输出。
```

结论：

```text
禁止范围无 diff。
```

## 验证命令和结果

阶段完成前执行：

```bash
cd backend
mvn -q -Dtest=RewardGrantExecutorTest test
```

结果：

```text
通过。
```

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 586, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

```bash
cd frontend
npm run build
```

结果：

```text
构建成功。
```

## 未完成事项

阶段 3.6 按计划不做：

```text
不接入 BattleEngine / BattleRewardResolver
不接入 WorldMapService
不切换战斗实际掉落
不切换地图/探索实际掉落
不修改旧 RewardService.grant(rewardJson)
不删除旧 rewardJson 逻辑
不删除 npc_template.drop_table_json
不删除 map_node_item_drop
不删除 LegacyNpcDropSourceAdapter
不删除 MapNodeDropRelationProvider
不新增 HTTP 接口
不新增 Flyway
```

## 下一阶段建议

进入阶段 3.7 前，应先输出计划并再次分析：

```text
BattleRewardResolver.grantWinner()
BattleRewardResolver.buildRewardJson()
BattleEngine 当前奖励调用方式
npc_template.drop_table_json 当前如何生成 rewardJson
rewardMultiplier 当前是否影响 exp / spiritStone / item quantity / item probability
```

阶段 3.7 建议只做 NPC 战斗掉落试点接入，并必须引入开关：

```text
drop.npc.enabled=true/false
```

接入策略：

```text
开关开启且存在 enabled NPC drop_rule：走 DropService + DropRewardAdapter + RewardGrantExecutor
开关关闭或新规则不存在：继续走旧 BattleRewardResolver + RewardService.grant(rewardJson)
```

不得在 3.7 删除旧逻辑。
