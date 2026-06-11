# 阶段 4.8：旧 JSON / 旧表 / 旧 DTO / legacy adapter 删除阶段执行计划

> 前置已满足：V82 已将 12 个开关默认开启（docs/phase-default-on-flyway-switch-result.md）；
> 删除条件审计已输出 A/B/C 分级（docs/phase-default-on-observation-deletion-audit-result.md）。
> 本阶段处理 A 类 + B 类；C 类（effect_json 执行迁移、秘境步骤结构化、SKILL_MANUAL 入口）不在本阶段。

**Goal:** 摘除全部迁移期 fallback 与开关，删除旧 JSON 模板列、map_node_item_drop、
旧 catalog 接口/DTO、legacy 展示 adapter 和前端旧映射，使
drop_rule / reward_rule / cost_rule + RewardGrantExecutor / CostRuleConsumeService
成为唯一执行路径，展示与来源聚合全部读取规则表。

**回滚方案:** 代码层 git revert；数据层执行前对验证库 mysqldump 备份
（被删列均可由规则表数据反推，备份仅为兜底）。

## 一、审计修正

删除条件审计文档第九节中"MarketView.vue 仍调用 api.itemCatalog()"有误：
MarketView 实际调用 `/api/market/catalog`（含价格估算的市场专用接口），
局部变量名 itemCatalog 造成误判。`api.itemCatalog()` 与 `ItemCatalogItem` 在前端
零引用，旧 catalog 链可直接删除。

## 二、侦察确认的全部依赖（删除前必须替换）

```text
1. 发放/扣费 fallback（12 处开关 + orElseGet）：
   开关检查全部位于 RewardRuleGrantService(7)/CostRuleConsumeService(3)/
   BattleNpcDropRewardService/MapNodeDropRewardService 方法入口；
   fallback 位于 GoalService/AchievementService/SectService/LongTaskService/
   SecretRealmService/WorldBossService/BattleRewardResolver/WorldMapService。
2. RewardService.grant 主路径（动态奖励，规则表不适用）：
   EventChainService choice.reward；WorldMapService WORLD_NODE_ACTION
   （SCOUT/SEARCH/BREAK_ARRAY 等十余种动作 JsonText.of 动态构造）；
   WorldMapService settleDelve（DelveHaul 运行时累积）。
3. RewardService.addItem：SectService 宗门商店兑换 1 处。
4. 展示透传 JSON：SectTaskResponse(costJson/rewardJson)、GoalService 每日任务
   rewardJson、LongTaskService 模板/实例/档位 costJson/rewardJson、
   AchievementService rewardJson、WorldBossRewardTierResponse.rewardJson、
   SecretRealmService.entrySpiritStoneCost(entry_cost_json)。
   前端解析点：SectView/LongTasksView/MainLayout/AchievementsView/WorldBossView/
   RecordsView + format.ts(formatRewardJson/formatRewardLines/sourceTypeLabels)。
5. 物品来源聚合：ItemCatalogSourceService 直接解析 daily/sect/long task
   reward_json、secret realm first_clear/drop_table_json、npc drop_table_json。
6. WorldBossService.rewardTiers() 仍从 contribution_reward_json 解析档位定义
   （world_boss_reward_tier 表已有数据但未被读取）。
7. map_node_item_drop 仍喂养：WorldMapService 旧 GATHER、delve 物品产出
   （L600/L722）、动作可用性判定（L1438）、MapNodeDropRelationProvider 展示。
8. 记录查询：RecordsService / InventoryService.recentRewards 读 reward_record.reward_json。
9. 30+ 条历史 reward_record 无 reward_record_target（旧链路写入），删列前需回填。
```

## 三、执行批次

单一阶段，按依赖顺序分批，每批保持编译与受影响测试可过，全量验证在批次 8。

```text
批次 1（新基建，reward/drop/world 模块）：
  DirectRewardGrantService：动态奖励直接发放（exp/spiritStone/items → targets →
    RewardGrantExecutor），含 legacy 格式 {exp,spiritStone,items[]} JSON 解析入口。
  RewardCostRulePreviewService：按 owner(+tier 缩放/ruleId) 输出结构化预览
    RewardPreviewItem(targetType, code, name, quantityMin, quantityMax)。
  MapNodeGatherDropProvider：从 drop_rule(MAP_NODE,GATHER)+drop_rule_item 读取
    ResourceDrop(code,name,weight,quantityMin/Max)，替代 map_node_item_drop 读取。

批次 2（动态奖励接入）：
  EventChainService、WorldMapService WORLD_NODE_ACTION、settleDelve
  → DirectRewardGrantService。

批次 3（开关与 fallback 摘除）：
  RewardRuleGrantService/CostRuleConsumeService：去开关、去 Optional、
    无规则=空奖励/零成本、异常不再吞掉改为传播。
  BattleNpcDropRewardService：去开关、无规则仍发基础经验/灵石、异常传播。
  MapNodeDropRewardService：去开关、无规则抛"此地暂未配置采集产物"。
  8 个调用方摘除 orElseGet fallback；BattleRewardResolver 简化；
  DropTableParser 删除；WorldMapService nodeResourceDrops 切 provider；
  SectService 内联 addItem；RewardService 整类删除。

批次 4（展示与来源聚合切规则表）：
  SectTaskResponse/每日任务/长期任务（模板+档位+实例）/成就/秘境入场费 →
    RewardCostRulePreviewService 结构化预览。
  WorldBossService.rewardTiers 切 world_boss_reward_tier 表；
    WorldBossRewardTierResponse.rewardJson → rewardPreview。
  ItemCatalogSourceService 来源聚合切 reward_rule_item / drop_rule_item。
  ItemSourceAggregationService 摘 legacy 分支；删除 LegacyNpcDropSourceAdapter、
    MapNodeDropRelationProvider。
  对应前端展示改造（SectView/LongTasksView/MainLayout/AchievementsView/WorldBossView）。

批次 5（记录结构化查询）：
  RewardRecordResponse/RecordsService 切 reward_record_target（带名称）；
  RewardGrantExecutor 停写 reward_json；前端 RecordsView 改造；
  删除 formatRewardJson/formatRewardLines/sourceTypeLabels。

批次 6（catalog 链删除）：
  /api/items/catalog endpoint、InventoryService.itemCatalog、ItemCatalogResponse、
  api.itemCatalog、ItemCatalogItem 删除（零调用方已确认）。

批次 7（Flyway V83 + 实体清理）：
  回填：无 target 的 reward_record 按 {exp,spiritStone,items[]} 解析回填
    reward_record_target。
  删列：reward_record.reward_json；daily_task_template.reward_json；
    sect_task_template.cost_json/reward_json；long_task_template.cost_json/
    reward_json；player_long_task.cost_json/reward_json（实例快照可由规则+档位
    重现，确认不再需要）；achievement_template.reward_json；
    secret_realm_template.entry_cost_json/first_clear_reward_json；
    world_boss_template.contribution_reward_json；npc_template.drop_table_json。
  删表：map_node_item_drop。
  删配置：12 个迁移开关 game_config 行。
  实体字段/Mapper 同步删除。

批次 8（验证与文档）：
  mvn test 全绿（含受影响测试改写）；npm run build；
  真实 MySQL 8.4 验证库 Flyway V83 + 默认配置烟测（战斗/采集/任务/记录页）；
  结果文档 docs/phase-4-8-implementation-result.md；roadmap/交接更新。
```

## 四、明确不做

```text
不迁移 item_template.effect_json 执行（C 类独立大项）。
不删除 secret_realm_template.drop_table_json（仍承载步骤结构，C 类）。
不删除 LegacyItemEffectAdapter / LegacyItemRelationJsonParser（effect 展示 fallback 仍需）。
不重命名 ItemCatalogSourceService/ItemCatalogSourceResponse（仅切换其数据源；
  改名属纯外科手术，延后到 effect 大项一并处理，避免本阶段 diff 失焦）。
不新增玩法、不改数值：所有预览/发放数值与规则表回填值一致，guide 攻略页无需更新。
```

## 五、本阶段明确允许修改的禁止范围文件

```text
BattleRewardResolver.java、RewardService.java（删除）、WorldMapService.java、
ItemCatalogResponse.java（删除）、InventoryController.java、BattleEngine.java（如需）。
ItemCodexView.vue 预计无需修改。
```

## 六、完成条件

```text
rewardService.grant / 旧 JSON 列 / map_node_item_drop / 12 个开关 / 旧 catalog 链 /
两个 legacy 展示 adapter / 前端 formatRewardJson 系全部不存在于代码与 schema。
V83 在真实 MySQL 8.4 验证库执行成功且历史记录回填完整（无 target 记录数=0）。
mvn test 全绿、npm run build 通过、默认配置烟测通过。
结果文档输出，注明审计修正与全部行为变化点。
```
