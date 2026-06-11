# 阶段 4.0 执行计划：地图节点实际掉落执行切换

## 一、阶段 4.0 目标

阶段 4.0 目标：

```text
将地图节点实际掉落执行试点接入 drop_rule/drop_rule_item + DropService + RewardGrantExecutor。
```

本阶段只处理：

```text
owner_type = MAP_NODE
drop_channel = GATHER / SKILL_MANUAL
```

本阶段仍不删除旧表、不删除旧 provider、不迁移秘境/世界 Boss/任务奖励。

目标新链路：

```text
WorldMapService
-> MapNodeDropRewardService
-> DropService.roll(ownerType=MAP_NODE, ownerId=mapNode.id, context.dropChannel=GATHER/SKILL_MANUAL)
-> DropRewardAdapter.toRewardTargets()
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
-> RewardSummary
```

必须保留 fallback：

```text
新开关关闭 -> 旧 map_node_item_drop + RewardService.grant(rewardJson)
新 channel rule 不存在 -> 旧 map_node_item_drop + RewardService.grant(rewardJson)
新链路异常 -> 旧 map_node_item_drop + RewardService.grant(rewardJson)
```

## 二、当前地图掉落执行链路分析

当前实际执行入口：

```text
WorldMapService.act(playerId, actionCode)
-> executeNodeAction(...)
-> nodeActionOutcome(node, actionCode)
-> GATHER 时调用 nodeGatherOutcome(node)
```

当前 GATHER 旧链路：

```text
nodeGatherOutcome(node)
-> nodeGatherReward(node)
-> nodeResourceDrops(node)
-> mapNodeItemDropMapper.selectEnabledDropsByNodeId(node.id)
-> selectWeightedDrop(...)
-> ActionOutcome.rewardJson
-> RewardService.grant(playerId, rewardJson, "WORLD_NODE_ACTION", nodeId + ":GATHER")
```

旧 rewardJson：

```text
{
  "exp": 8 + nodeSpirit / 10,
  "items": [
    {"code": "...", "quantity": ...}
  ]
}
```

旧行为特点：

```text
GATHER 会从 map_node_item_drop 读取所有 enabled drop。
MapNodeItemDropMapper.selectEnabledDropsByNodeId 当前不按 drop_type 过滤。
因此旧 GATHER 可能抽到 drop_type = SKILL_MANUAL 的功法书。
```

3.9 后的新模型状态：

```text
drop_rule(owner_type=MAP_NODE, drop_channel=GATHER) 已有采集规则。
drop_rule(owner_type=MAP_NODE, drop_channel=SKILL_MANUAL) 已有功法书规则。
V64 混合规则已降级为 drop_channel=LEGACY_MIXED, enabled=0。
```

关键语义风险：

```text
当前前端/后端没有独立的 SKILL_MANUAL 玩家动作。
如果 4.0 只把 GATHER 切到 drop_channel=GATHER，那么功法书将不再通过 GATHER 旧混合池随机掉出。
如果要继续让玩家获得 SKILL_MANUAL，必须明确它的触发入口：
  1. 继续临时允许 GATHER fallback 到旧表处理功法书；
  2. 或新增后端动作/意图承载 SKILL_MANUAL；
  3. 或把 SKILL_MANUAL 留到后续阶段单独接入。
```

阶段 4.0 计划默认选择：

```text
先实现 MapNodeDropRewardService 对 GATHER / SKILL_MANUAL 两个 channel 的服务级支持。
WorldMapService 只接入当前已有玩家动作 GATHER -> drop_channel=GATHER。
SKILL_MANUAL 不新增玩家入口，不修改前端；只通过 service 测试证明新 channel 可发放。
如果需要保持“GATHER 也可能掉功法书”的旧体验，必须在实现前明确是否允许 GATHER 同时 roll GATHER + SKILL_MANUAL，或保留旧 fallback。
```

## 三、新增服务设计

新增：

```text
backend/src/main/java/com/xiuxian/game/world/service/MapNodeDropRewardService.java
```

建议接口：

```java
public Optional<MapNodeDropRewardResult> grantWithDropRules(
        Long playerId,
        MapNode node,
        String actionCode,
        String dropChannel,
        int baseExp
)
```

职责：

```text
读取开关。
检查 node.id。
检查是否存在 enabled MAP_NODE + channel drop_rule。
调用 DropService.roll("MAP_NODE", node.id, DropRollContext.withDropChannel(channel))。
将 DropRollResult 转成 RewardGrantTargetCommand。
追加基础经验 STAT/EXP。
构造 RewardGrantCommand。
调用 RewardGrantExecutor.grant(command)。
返回 RewardSummary 和展示消息所需的目标信息。
```

不做：

```text
不读取 map_node_item_drop。
不做 legacy fallback。
不修改玩家位置/探索状态。
不记录 goal。
不记录 node discovery。
```

## 四、开关设计

新增 Flyway：

```text
V67__map_node_drop_execution_switch.sql
```

新增配置：

```text
drop.map_node.enabled=false
```

可选更细粒度配置：

```text
drop.map_node.gather.enabled=false
drop.map_node.skill_manual.enabled=false
```

阶段 4.0 推荐最小配置：

```text
drop.map_node.enabled=false
```

原因：

```text
本阶段是试点接入，默认不改变线上行为。
若后续需要单独灰度 GATHER / SKILL_MANUAL，可再拆分 channel 开关。
```

Flyway 策略：

```text
只插入缺失配置。
不覆盖已有人工配置。
不使用大范围 ON DUPLICATE KEY UPDATE。
```

## 五、WorldMapService 接入策略

当前方法：

```text
executeNodeAction(...)
nodeGatherOutcome(node)
nodeGatherReward(node)
nodeResourceDrops(node)
```

建议最小改造：

```text
executeNodeAction 中对 GATHER 增加新链路尝试。
如果 MapNodeDropRewardService 返回 present：
  使用新 RewardSummary 生成消息。
  不再调用 RewardService.grant(rewardJson)。
  仍继续执行 sectResourcePointService、advanceDepth、goalService、resultCard 等现有后续逻辑。
如果返回 empty 或异常：
  走旧 nodeGatherOutcome + RewardService.grant(rewardJson)。
```

为了减少侵入，建议新增内部结果：

```java
record NodeActionExecution(
    ActionOutcome outcome,
    boolean rewardAlreadyGranted
) {}
```

或在 `ActionOutcome` 中增加仅服务端内部字段：

```text
RewardSummary grantedReward
boolean rewardAlreadyGranted
```

但不建议把新字段暴露给前端 DTO。

更保守方案：

```text
新增 executeGatherAction(...)，只处理 GATHER 特例。
其他 action 保持原逻辑。
```

阶段 4.0 推荐更保守方案。

## 六、奖励语义设计

### GATHER

旧基础经验：

```text
exp = 8 + nodeSpirit / 10
```

新链路应保持：

```text
追加 RewardGrantTargetCommand(targetType=STAT, targetCode=EXP, quantity=旧基础经验)
```

物品：

```text
来自 DropService.roll(MAP_NODE, node.id, dropChannel=GATHER)
```

sourceType/sourceId：

```text
RewardGrantCommand.sourceType = WORLD_NODE_ACTION
RewardGrantCommand.sourceId = node.id + ":GATHER"
```

drop owner trace：

```text
RewardGrantTargetCommand.dropOwnerType = MAP_NODE
dropOwnerId = mapNode.id
dropOwnerCode = mapNode.code
sourceRuleId/sourceRuleItemId/sourceDropMode 来自 DropRollResult
```

### SKILL_MANUAL

服务级支持：

```text
DropService.roll(MAP_NODE, node.id, dropChannel=SKILL_MANUAL)
-> RewardGrantExecutor.grant(...)
```

玩家入口：

```text
当前不新增前端页面，不新增前端按钮。
当前 WorldMapService 没有独立 SKILL_MANUAL action。
```

因此 4.0 默认只做：

```text
MapNodeDropRewardServiceTest 覆盖 SKILL_MANUAL channel 可发放。
WorldMapService 不默认触发 SKILL_MANUAL。
```

如果实现前确认要保留旧“采集可能掉功法书”体验，则需要在 4.0 计划修订为：

```text
GATHER 动作在新链路中可同时 roll GATHER + SKILL_MANUAL。
或 GATHER 新链路只在 GATHER channel 存在且 SKILL_MANUAL 不参与时启用，否则 fallback 旧表。
```

## 七、新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/world/service/MapNodeDropRewardService.java
backend/src/main/java/com/xiuxian/game/world/service/MapNodeDropRewardResult.java
backend/src/main/resources/db/migration/V67__map_node_drop_execution_switch.sql
backend/src/test/java/com/xiuxian/game/world/service/MapNodeDropRewardServiceTest.java
docs/phase-4-0-map-node-drop-execution-switch-plan.md
docs/phase-4-0-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
backend/src/test/java/com/xiuxian/game/world/service/WorldMapServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

可能修改：

```text
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
backend/src/test/java/com/xiuxian/game/drop/service/DropServiceTest.java
```

说明：

```text
如果 3.9 的 countEnabledRulesByOwnerAndChannel 已满足需求，则无需再改 DropRuleMapper。
```

## 八、不修改范围

阶段 4.0 禁止：

```text
不删除 map_node_item_drop。
不删除 MapNodeDropRelationProvider。
不删除旧 nodeGatherOutcome / nodeResourceDrops fallback。
不迁移秘境掉落。
不迁移世界 Boss 掉落。
不迁移任务、成就、长任务奖励。
不新增 reward_rule / condition_rule / cost_rule / effect_rule。
不修改 BattleEngine。
不修改 BattleRewardResolver。
不修改 RewardService.grant(rewardJson) 行为。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
```

允许：

```text
修改 WorldMapService 的 GATHER 执行分支，加入新链路优先、旧链路 fallback。
新增 game_config 开关 Flyway。
新增 MapNodeDropRewardService。
```

## 九、测试设计

### MapNodeDropRewardServiceTest

覆盖：

```text
开关关闭时返回 empty，不调用 DropService / RewardGrantExecutor。
开关开启但无 MAP_NODE channel rule 时返回 empty。
开关开启且 GATHER channel rule 存在时调用 DropService.roll(..., dropChannel=GATHER)。
GATHER channel 的 ITEM 奖励转入 RewardGrantExecutor。
基础经验 STAT/EXP 被追加。
SKILL_MANUAL channel 可通过服务级调用发放。
DropService 抛异常时返回 empty 以便 WorldMapService fallback。
```

### WorldMapServiceTest

覆盖：

```text
开关关闭：GATHER 仍走旧 RewardService.grant(rewardJson)。
开关开启 + GATHER rule 存在：GATHER 走 MapNodeDropRewardService + RewardGrantExecutor，不调用旧 RewardService.grant(rewardJson)。
新链路返回 empty：GATHER fallback 旧 RewardService.grant(rewardJson)。
新链路异常：GATHER fallback 旧 RewardService.grant(rewardJson)。
GATHER 后仍 advanceDepth。
GATHER 后仍 recordAction。
GATHER resultCard 不破坏前端字段。
```

### 回归测试

```text
BattleNpcDropRewardServiceTest 保持通过。
DropServiceTest 保持通过。
WorldMapServiceTest 保持通过。
```

## 十、真实 MySQL 验证

新增 Flyway 后必须验证：

```text
V67 在真实 MySQL 8.4 执行成功。
game_config 存在 drop.map_node.enabled=false。
不覆盖已有配置。
```

建议命令：

```bash
cd backend
mvn clean

env MYSQL_HOST=127.0.0.1 \
    MYSQL_PORT=3307 \
    MYSQL_DATABASE=xiuxian_game_phase40_v67 \
    MYSQL_USERNAME=xiuxian_it \
    MYSQL_PASSWORD=xiuxian_it_password \
    REDIS_HOST=127.0.0.1 \
    REDIS_PORT=6380 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18082 \
    timeout 60s mvn -q spring-boot:run
```

校验 SQL：

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version IN ('66','67')
ORDER BY installed_rank;

SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key = 'drop.map_node.enabled';
```

## 十一、风险点

### SKILL_MANUAL 触发入口不明确

风险：

```text
旧 GATHER 可能掉 SKILL_MANUAL。
新 GATHER channel 默认只掉 GATHER。
如果直接开启 drop.map_node.enabled，玩家获得功法书的路径可能改变。
```

控制：

```text
默认开关 false。
4.0 实现前必须确认是否保持旧 GATHER 混合掉落体验。
不确认前，不应默认开启新链路。
```

### WorldMapService 职责继续膨胀

风险：

```text
WorldMapService 已经很大，直接塞入 DropService/RewardGrantExecutor 细节会继续扩大职责。
```

控制：

```text
新增 MapNodeDropRewardService 承接新链路。
WorldMapService 只负责选择新链路或 fallback，并维持原业务流程。
```

### 双写/双轨数据

风险：

```text
SkillManualProvisioningService 仍可能维护旧 map_node_item_drop。
drop_rule channel rule 不会自动随旧表变化。
```

控制：

```text
4.0 不删除旧表。
4.1 前需要设计旧表降级和配置侧写入切换。
```

## 十二、完成后进入下一阶段的条件

进入 4.1 前必须满足：

```text
V67 真实 MySQL 8.4 Flyway 验证通过。
drop.map_node.enabled 默认 false。
开关关闭时旧地图 GATHER 行为不变。
开关开启且 GATHER channel rule 存在时，GATHER 可走新链路发放。
新链路无规则或异常时 fallback 旧逻辑。
SKILL_MANUAL channel 服务级发放测试通过。
WorldMapServiceTest 通过。
mvn test 通过。
npm run build 通过。
禁止范围 diff 符合 4.0 允许范围。
docs/phase-4-0-implementation-result.md 已写入。
```

下一阶段：

```text
4.1：地图旧表降级与删除准备
```

4.1 仍不直接删除旧表，先做 deprecated 标记、覆盖率校验 SQL 和删除条件文档。
