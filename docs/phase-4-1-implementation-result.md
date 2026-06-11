# 阶段 4.1 实现结果：地图旧表降级与删除准备

## 本次修改文件

新增：

```text
docs/sql/phase-4-1-map-node-drop-coverage-check.sql
docs/phase-4-1-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/MapNodeDropRelationProvider.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
无。
```

4.1 只做旧表降级与删除准备，不改数据库结构。

## 核心逻辑说明

`MapNodeDropRelationProvider`：

```text
标记 @Deprecated(since = "4.1", forRemoval = true)。
保留现有行为，仍可作为 ItemDetailVO 地图来源展示 fallback。
注释中明确当前读取旧表、临时存在原因、最终替代方案和删除条件。
```

`WorldMapService`：

```text
只给 nodeResourceDrops(...) 增加迁移期 fallback 注释。
说明当前读取 map_node_item_drop 并生成旧 rewardJson。
说明最终替代为 MapNodeDropRewardService + DropService(owner_type=MAP_NODE, drop_channel=GATHER/SKILL_MANUAL)。
未改变 GATHER 新旧切换逻辑。
```

覆盖率 SQL：

```text
新增 docs/sql/phase-4-1-map-node-drop-coverage-check.sql。
用于校验 map_node_item_drop enabled 数据是否被 drop_rule/drop_rule_item 按 owner/channel/item 覆盖。
```

## 兼容策略

保留：

```text
map_node_item_drop
MapNodeDropRelationProvider
WorldMapService 旧 GATHER rewardJson fallback
drop.map_node.enabled=false 默认配置
```

原因：

```text
4.1 不是删除阶段。
地图实际掉落新链路仍处于开关试点状态。
SKILL_MANUAL 尚无玩家动作入口。
旧表仍需作为 fallback 和数据核对来源。
```

删除条件：

```text
地图实际掉落默认走 DropService。
GATHER/SKILL_MANUAL 语义已完整建模并有实际入口。
线上验证无异常。
旧表无写入。
所有来源展示和执行链路均不依赖 map_node_item_drop。
mvn test 和 npm run build 通过。
```

## fallback 策略

```text
来源展示：
  DropRuleSourceProvider 有 MAP_NODE 来源 -> 使用 DROP_RULE。
  无新表来源 -> 回退 MapNodeDropRelationProvider。

实际执行：
  drop.map_node.enabled=false -> 旧 map_node_item_drop + RewardService.grant(rewardJson)。
  新 channel rule 不存在 -> 旧逻辑。
  新链路异常 -> warning 后旧逻辑。
```

4.1 未扩大 fallback，也未删除 fallback。

## 测试覆盖

新增/补充测试：

```text
ItemSourceAggregationServiceTest.legacyMapNodeDropRelationProviderIsMarkedDeprecated
```

既有测试继续覆盖：

```text
DropRule MAP_NODE 来源优先于 MapNodeDropRelationProvider。
无 DropRule MAP_NODE 来源时回退 MapNodeDropRelationProvider。
WorldMapService 新链路返回 empty 时仍走旧 RewardService.grant(rewardJson)。
WorldMapService 新链路成功时不调用旧 RewardService.grant(rewardJson)。
```

TDD 过程：

```text
RED：mvn -q -Dtest=ItemSourceAggregationServiceTest test
失败原因：MapNodeDropRelationProvider 缺少 @Deprecated。

GREEN：添加 @Deprecated(since = "4.1", forRemoval = true) 和删除条件注释。
定向测试通过。
```

## 覆盖率 SQL 执行结果

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase40_v67
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uxiuxian_it -pxiuxian_it_password xiuxian_game_phase40_v67 \
  < docs/sql/phase-4-1-map-node-drop-coverage-check.sql
```

结果：

```text
enabled map_node_item_drop total：197

enabled map_node_item_drop by drop_type：
GATHER：71
SKILL_MANUAL：126

enabled MAP_NODE drop_rule/drop_rule_item by channel：
GATHER enabled item rows：71
SKILL_MANUAL enabled item rows：126
LEGACY_MIXED disabled item rows：197

enabled legacy map_node_item_drop rows not covered by enabled drop_rule_item：
无输出，缺失 0。

enabled MAP_NODE drop_rule ITEM rows with null target_id or disabled/missing item_template：
无输出，缺失 0。

enabled LEGACY_MIXED MAP_NODE rules：
无输出，缺失 0。

LEGACY_MIXED MAP_NODE rules should remain disabled：
enabled=0，rules=63。
```

## 验证命令和结果

定向测试：

```bash
cd backend
mvn -q -Dtest=ItemSourceAggregationServiceTest,WorldMapServiceTest test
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
Tests run: 608, Failures: 0, Errors: 0, Skipped: 9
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
WorldMapService 是 4.1 允许增加 fallback 边界注释的文件，未改变执行逻辑。
BattleRewardResolver 是 3.7/3.8 已存在变更，不是 4.1 新增修改。
BattleEngine、RewardService、/api/items/catalog、ItemCatalogResponse、前端页面未在 4.1 修改。
```

## 未完成事项

```text
map_node_item_drop 未删除。
MapNodeDropRelationProvider 未删除。
drop.map_node.enabled 仍默认 false。
SKILL_MANUAL 尚无玩家动作入口。
reward_record 仍继续写 JSON，尚未结构化。
```

## 下一阶段建议

进入阶段 4.2：

```text
reward_record 结构化。
先新增 reward_record_target 表。
RewardGrantExecutor 双写 reward_json + reward_record_target。
旧 RecordsService 继续读 reward_json。
不删除 reward_json。
不修改前端记录页。
```
