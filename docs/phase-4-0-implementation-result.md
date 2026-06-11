# 阶段 4.0 实现结果：地图节点实际掉落执行切换

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/world/service/MapNodeDropRewardResult.java
backend/src/main/java/com/xiuxian/game/world/service/MapNodeDropRewardService.java
backend/src/main/resources/db/migration/V67__map_node_drop_execution_switch.sql
docs/phase-4-0-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
backend/src/test/java/com/xiuxian/game/world/service/MapNodeDropRewardServiceTest.java
backend/src/test/java/com/xiuxian/game/world/service/WorldMapServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

说明：

```text
WorldMapService 是 4.0 允许修改范围。
BattleRewardResolver 在禁止范围 diff 中仍有变更，但这是 3.7/3.8 已完成的 NPC 试点与 deprecated 标记，不属于 4.0 新增修改。
```

## 新增 Flyway 版本号

```text
V67__map_node_drop_execution_switch.sql
```

内容：

```sql
INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'drop.map_node.enabled', 'false', '地图节点掉落是否启用 drop_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'drop.map_node.enabled'
);
```

策略：

```text
只插入缺失配置。
不覆盖已有人工配置。
默认关闭，保证上线后地图节点仍走旧 map_node_item_drop 执行。
```

## 核心逻辑说明

新增 `MapNodeDropRewardService.grantWithDropRules(...)`：

```text
读取 drop.map_node.enabled。
检查 MAP_NODE + drop_channel 是否存在 enabled drop_rule。
调用 DropService.roll(ownerType=MAP_NODE, ownerId=mapNode.id, context.dropChannel=GATHER/SKILL_MANUAL)。
调用 DropRewardAdapter.toRewardTargets()。
追加基础修为 STAT/EXP。
构造 RewardGrantCommand(sourceType=WORLD_NODE_ACTION, sourceId=nodeId:actionCode)。
调用 RewardGrantExecutor.grant() 完成真实奖励发放。
```

`WorldMapService` 接入范围：

```text
仅 GATHER 动作尝试新链路。
新链路成功时跳过旧 RewardService.grant(rewardJson)。
新链路失败、开关关闭或无 channel rule 时继续走旧 nodeGatherOutcome + RewardService.grant(rewardJson)。
仍保留地点探明、宗门资源点登记、goal 记录、resultCard 构建等后续逻辑。
```

`SKILL_MANUAL`：

```text
MapNodeDropRewardService 已支持 dropChannel=SKILL_MANUAL。
4.0 不新增玩家动作，不修改前端。
SKILL_MANUAL 仅通过 service 测试验证可发放，实际入口留到后续阶段。
```

## 兼容策略

保留：

```text
map_node_item_drop
MapNodeDropRelationProvider
WorldMapService 旧 GATHER rewardJson fallback
```

原因：

```text
4.0 是地图节点实际掉落试点接入，不是旧表删除阶段。
drop.map_node.enabled 默认关闭。
即使开关开启，只要 channel rule 不存在或新链路异常，仍回退旧逻辑。
```

删除前置条件：

```text
地图实际掉落默认走 DropService。
GATHER/SKILL_MANUAL 语义已完整建模并有实际入口。
线上验证无异常。
旧表无写入。
所有来源展示和执行链路均不依赖 map_node_item_drop。
```

## fallback 策略

```text
drop.map_node.enabled=false -> 旧逻辑
MAP_NODE + channel 无 enabled drop_rule -> 旧逻辑
DropService / DropRewardAdapter / RewardGrantExecutor 任一异常 -> 记录 warning 并旧逻辑
```

注意：

```text
DropService 本身仍不做 legacy fallback。
fallback 被限制在 MapNodeDropRewardService / WorldMapService 接入层。
```

## 测试覆盖

新增 `MapNodeDropRewardServiceTest` 覆盖：

```text
开关关闭时返回 empty，不调用 DropService / RewardGrantExecutor。
开关开启但无 channel rule 时返回 empty。
GATHER rule 存在时调用 DropService，并传入 dropChannel=GATHER。
基础修为以 STAT/EXP 形式前置到 RewardGrantCommand。
DropRewardAdapter 产出的 ITEM target 保留 dropOwner/sourceRule 追踪。
SKILL_MANUAL channel 可在 service 层发放。
新链路异常时返回 empty，供 WorldMapService fallback。
```

扩展 `WorldMapServiceTest` 覆盖：

```text
GATHER 新链路成功时不调用旧 RewardService.grant(rewardJson)。
新链路成功后仍推进地点探明。
新链路成功后仍记录 goal action。
```

## 真实 MySQL Flyway 验证

验证环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase40_v67
```

启动验证命令：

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
    REDIS_PASSWORD= \
    REDIS_DATABASE=0 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18082 \
    timeout 60s mvn -q spring-boot:run
```

结果：

```text
Successfully applied 67 migrations to schema `xiuxian_game_phase40_v67`, now at version v67。
```

校验 SQL 结果：

```text
version  description                       success
66       drop rule channel                 1
67       map node drop execution switch    1

config_key             config_value  enabled
drop.map_node.enabled  false         1

drop_channel  enabled  rules
GATHER        1        63
LEGACY_MIXED  0        63
SKILL_MANUAL  1        3
```

## 验证命令和结果

定向测试：

```bash
cd backend
mvn -q -Dtest=MapNodeDropRewardServiceTest,WorldMapServiceTest test
```

结果：

```text
通过。
```

后端完整测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 607, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
成功。
```

禁止范围检查：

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

输出：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
```

说明：

```text
WorldMapService 是 4.0 允许修改范围。
BattleRewardResolver 是 3.7/3.8 已存在变更，不是 4.0 新增修改。
BattleEngine、RewardService、/api/items/catalog、ItemCatalogResponse、前端页面未在 4.0 修改。
```

## 未完成事项

```text
drop.map_node.enabled 默认仍为 false，线上默认不改变旧行为。
SKILL_MANUAL 尚无玩家动作入口。
map_node_item_drop 未删除。
MapNodeDropRelationProvider 未删除。
地图旧表降级与删除准备尚未开始。
reward_record 仍是 JSON 兼容记录，尚未结构化。
```

## 下一阶段建议

进入阶段 4.1：

```text
地图旧表降级与删除准备。
只做 deprecated 标记、覆盖率校验 SQL、删除条件文档和测试。
不直接删除 map_node_item_drop。
不直接删除 MapNodeDropRelationProvider。
不切换新的业务范围。
```
