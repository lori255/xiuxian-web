# 阶段 3.8 实现结果：NPC 旧 JSON 降级与删除准备

## 本次修改文件

新增：

```text
docs/phase-3-8-implementation-result.md
docs/sql/phase-3-8-npc-drop-rule-coverage.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/battle/service/DropTableParser.java
backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleRewardResolverTest.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleNpcDropRewardServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
无。
```

阶段 3.8 不改数据库结构，不新增迁移脚本，不删除 `npc_template.drop_table_json`。

## 核心逻辑说明

阶段 3.8 只做降级和删除准备：

```text
LegacyNpcDropSourceAdapter 标记为 deprecated 迁移期 fallback。
BattleRewardResolver.buildRewardJson(...) 标记为 deprecated 旧 rewardJson fallback。
DropTableParser 增加迁移说明，明确只服务旧 npc_template.drop_table_json fallback。
新增 NPC drop_rule 覆盖率校验 SQL。
补充测试证明新表覆盖时不依赖 legacy，且存在 drop_rule 但本次 roll 为空时不回退旧 JSON。
```

本阶段没有删除旧逻辑，也没有改变默认执行链路。

## 兼容策略

保留的临时兼容：

```text
npc_template.drop_table_json
LegacyNpcDropSourceAdapter
DropTableParser
BattleRewardResolver.buildRewardJson(...)
BattleRewardResolver fallback 到 RewardService.grant(rewardJson)
```

保留原因：

```text
drop.npc.enabled 默认仍为 false。
NPC 战斗新链路仍处于试点接入阶段。
来源展示仍需要在 drop_rule 覆盖不完整时 fallback。
尚有 FOUNDATION_MANUAL_PAGE 未匹配 item_template 的数据清理项。
尚未完成线上战斗流程验证。
```

删除条件：

```text
所有 NPC drop_table_json 已迁移到 drop_rule/drop_rule_item。
NPC drop_rule 覆盖率 SQL 无阻塞差异。
NPC 战斗掉落默认走 DropService + RewardGrantExecutor。
BattleRewardResolver 不再 fallback 旧 buildRewardJson()。
LegacyNpcDropSourceAdapter 无调用。
GM/配置侧不再写 npc_template.drop_table_json。
线上战斗、reward_record、来源展示验证无异常。
mvn test 与 npm run build 通过。
```

## fallback 策略

来源展示 fallback 不变：

```text
DropRuleSourceProvider.npcDropSourcesFor(item)
-> 有 DROP_RULE 来源：返回新表来源
-> 无 DROP_RULE 来源：回退 LegacyNpcDropSourceAdapter
```

战斗执行 fallback 不变：

```text
BattleNpcDropRewardService.grantWithDropRules()
-> present：使用新链路
-> empty：回退 buildRewardJson() + RewardService.grant()
```

特别说明：

```text
存在 enabled NPC drop_rule 但本次 DropService.roll() 结果为空时，仍视为新链路已处理。
这种情况不能 fallback 旧 JSON 重抽。
```

## 覆盖率校验 SQL

新增：

```text
docs/sql/phase-3-8-npc-drop-rule-coverage.sql
```

校验内容：

```text
有旧 JSON 但没有 enabled NPC drop_rule 的 NPC。
旧 JSON 中未被 drop_rule_item 覆盖的普通 ITEM。
旧 JSON 中无法匹配启用 item_template 的普通 ITEM。
旧 JSON 中 SPIRIT_STONE 未迁移为 CURRENCY 的 NPC。
enabled NPC drop_rule 中 target_type=ITEM 但 target_id 为空的遗留数据。
SPIRIT_STONE 是否已按 CURRENCY 迁移。
```

真实 MySQL 8.4 验证：

```bash
docker exec -i xiuxian-mysql-test mysql -uxiuxian_it -pxiuxian_it_password xiuxian_game_phase37 < docs/sql/phase-3-8-npc-drop-rule-coverage.sql
```

结果：

```text
脚本执行成功。
发现已知非阻塞数据清理项：
ROGUE_CULTIVATOR / FOUNDATION_MANUAL_PAGE
该项在 drop_rule_item 中 target_type=ITEM、target_code=FOUNDATION_MANUAL_PAGE、target_id=NULL。
```

处理结论：

```text
FOUNDATION_MANUAL_PAGE 暂不阻塞 3.8。
后续需要补 item_template 或清理旧 NPC 掉落配置，再通过覆盖率 SQL 复查。
```

## 测试覆盖

新增或补充测试：

```text
ItemSourceAggregationServiceTest.legacyNpcDropSourceAdapterIsMarkedDeprecated
BattleRewardResolverTest.legacyBuildRewardJsonIsMarkedDeprecated
BattleNpcDropRewardServiceTest.existingNpcRuleWithEmptyRollStillUsesNewChain
```

覆盖点：

```text
LegacyNpcDropSourceAdapter 已标记 @Deprecated(since = "3.8", forRemoval = true)。
BattleRewardResolver.buildRewardJson(NpcTemplate, WorldStateResponse) 已标记 @Deprecated(since = "3.8", forRemoval = true)。
有 enabled NPC drop_rule 但本次 roll 为空时，BattleNpcDropRewardService 仍返回新链路结果，不触发旧 JSON fallback。
```

## 是否修改禁止范围

阶段 3.8 禁止修改：

```text
BattleEngine
WorldMapService
地图/探索实际掉落执行
MAP_NODE 执行切换
/api/items/catalog
ItemCatalogResponse
前端页面
Flyway 迁移脚本
```

禁止范围检查命令：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

结果：

```text
无输出。
```

说明：

```text
BattleRewardResolver 在 3.7 已被允许修改用于 NPC 战斗试点。
3.8 只在该类中给旧 fallback 方法补充 deprecated 标记和删除条件注释。
```

## 验证命令和结果

阶段定向测试：

```bash
cd backend
mvn -q -Dtest=ItemSourceAggregationServiceTest,BattleNpcDropRewardServiceTest,BattleRewardResolverTest test
```

结果：

```text
通过。
```

后端全量测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 598, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
构建成功。
```

## 未完成事项

阶段 3.8 按计划不做：

```text
不删除 npc_template.drop_table_json。
不删除 LegacyNpcDropSourceAdapter。
不删除 DropTableParser。
不删除 BattleRewardResolver.buildRewardJson()。
不删除 BattleRewardResolver fallback。
不把 drop.npc.enabled 默认值改为 true。
不修改地图/探索实际掉落执行。
不切换 MAP_NODE 执行。
不新增 reward_rule / cost_rule / condition_rule / effect_rule。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
不新增 Flyway。
```

遗留数据项：

```text
FOUNDATION_MANUAL_PAGE 未匹配启用 item_template，仍为 target_id=NULL。
```

后续处理建议：

```text
在进入 NPC 旧 JSON 真正删除前，补齐或清理 FOUNDATION_MANUAL_PAGE。
再次执行 docs/sql/phase-3-8-npc-drop-rule-coverage.sql。
确认覆盖率 SQL 无阻塞差异后，再考虑关闭 legacy fallback。
```

## 下一阶段建议

下一阶段进入：

```text
3.9：drop_channel/drop_type 建模
```

3.9 重点：

```text
给 drop_rule 增加 drop_channel。
补齐 NPC 的 BATTLE 通道。
把 MAP_NODE 的 GATHER / SKILL_MANUAL 从 map_node_item_drop.drop_type 结构化迁移到 drop_rule.drop_channel。
扩展 DropRollContext 或 DropService 查询能力，使后续地图实际执行能按 channel 选择规则。
不切换地图/探索实际掉落执行。
不删除 map_node_item_drop。
不删除 MapNodeDropRelationProvider。
```
