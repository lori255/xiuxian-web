# 阶段 4.8：旧 JSON / 旧表 / 旧 DTO / legacy adapter 删除阶段执行结果

执行计划：`docs/phase-4-8-legacy-deletion-plan.md`

执行日期：2026-06-11

## 一、阶段结论

```text
迁移期脚手架已全部删除。
drop_rule / reward_rule / cost_rule + RewardGrantExecutor / CostRuleConsumeService /
DirectRewardGrantService 成为奖励、成本、掉落的唯一执行路径；
展示与来源聚合全部读取规则表；记录查询全部读取 reward_record_target。
12 个迁移开关连同全部 fallback 代码与旧 JSON 列一并删除。
```

## 二、审计修正

删除条件审计文档（phase-default-on-observation-deletion-audit-result.md 第九节）中
"MarketView.vue 仍调用 api.itemCatalog()" 有误：MarketView 实际调用
`/api/market/catalog`（含价格估算的市场专用接口）。`api.itemCatalog()` 与
`ItemCatalogItem` 前端零引用，旧 catalog 链已直接删除。

另外侦察发现审计未覆盖的两个真实依赖，已在本阶段一并处理：

```text
1. WORLD_NODE_ACTION 动态奖励不止 GATHER：SCOUT/SEARCH/BREAK_ARRAY 等十余种
   动作的奖励为运行时计算，已统一接入 DirectRewardGrantService。
2. SkillManualProvisioningService 启动时仍向 map_node_item_drop 写入功法书投放，
   已改写为 upsert drop_rule(MAP_NODE, SKILL_MANUAL) + drop_rule_item。
```

## 三、本次删除清单

```text
类 / 方法：
  RewardService（grant/addItem/parseReward 全部）
  DropTableParser、BattleRewardResolver.buildRewardJson
  LegacyNpcDropSourceAdapter、MapNodeDropRelationProvider
  LongTaskCostParser、LongTaskService.scaleCostJson/scaleRewardJson
  InventoryService.itemCatalog、InventoryController /api/items/catalog、ItemCatalogResponse
  MapNodeItemDrop 实体、MapNodeItemDropMapper
  RewardGrantExecutor 的 reward_json 双写（toRewardJson/appendTrace）
  RewardRuleGrantService / CostRuleConsumeService / BattleNpcDropRewardService /
  MapNodeDropRewardService 的 12 处开关检查、Optional fallback 信号与异常吞噬

数据库（V83__drop_legacy_reward_cost_json.sql）：
  列删除：reward_record.reward_json、daily_task_template.reward_json、
    sect_task_template.cost_json/reward_json、long_task_template.cost_json/reward_json、
    player_long_task.cost_json/reward_json（实例快照，可由规则+档位重现）、
    achievement_template.reward_json、secret_realm_template.entry_cost_json/
    first_clear_reward_json、world_boss_template.contribution_reward_json、
    npc_template.drop_table_json
  表删除：map_node_item_drop
  配置删除：12 个 reward.*/cost.*/drop.* 迁移开关

前端：
  api.itemCatalog、ItemCatalogItem
  format.ts：sourceTypeLabels、formatSourceType、formatRewardJson、formatRewardLines

测试：
  RewardServiceTest、DropTableParserTest、SecretRealmTemplateTest（@Deprecated 注解断言，
  字段已删使命结束）及各 fallback/开关用例
```

## 四、本次新增 / 改造

```text
新增（批次 1 基建）：
  DirectRewardGrantService：动态奖励直接发放（EVENT_CHAIN、WORLD_NODE_ACTION、
    WORLD_NODE_DELVE），exp/灵石/物品 → targets → RewardGrantExecutor。
  RewardCostRulePreviewService + RulePreviewItem：规则预览统一出口
    （按 owner 批量、按 ruleId、档位缩放、reward_record_target 渲染）。
  MapNodeGatherDropProvider：drop_rule(MAP_NODE,GATHER) 读取，
    供采集产物/探幽物产/动作可用性判定使用。

执行链路改造：
  GoalService/AchievementService/SectService/LongTaskService/SecretRealmService/
  WorldBossService/BattleRewardResolver/WorldMapService 摘除全部 orElseGet fallback。
  新语义：无规则 = 空奖励/零成本（NPC 战斗无规则仍发基础经验/灵石；
  GATHER 无规则抛"此地暂未配置采集产物"）；新链路异常直接传播，不再静默回退。
  SectService 商店兑换内联为 playerItemMapper.upsertQuantity（不写 reward_record，与原行为一致）。
  WorldBossService 档位定义从 contribution_reward_json 解析切换为读 world_boss_reward_tier 表。

展示改造（旧 JSON 透传 → 结构化预览 List<RulePreviewItem>）：
  SectTaskResponse、DailyTaskResponse、AchievementResponse、
  LongTaskTemplateResponse/LongTaskDurationOptionResponse/PlayerLongTaskResponse、
  WorldBossRewardTierResponse、RewardRecordResponse(targets)。
  RecordsService REWARD 时间线 detail 改为 targets 渲染文本。
  ItemCatalogSourceService 五类来源（NPC 掉落/秘境/每日/宗门/长期任务/地图采集）
  全部改读 reward_rule_item / drop_rule_item（秘境步骤标题仍读 drop_table_json 步骤结构）。

前端改造：
  api.ts 新增 RulePreviewItem 类型，8 个接口类型切换为预览字段；
  format.ts 新增 formatPreviewItems/formatPreviewLines；
  MainLayout/LongTasksView/AchievementsView/SectView/WorldBossView/RecordsView 切换渲染。

V83 兼容处理：
  历史 reward_record（旧链路写入、无 target）按 {exp,spiritStone,items[]} 回填
  reward_record_target（验证库回填 30 条，回填后无 target 记录数 = 0）。
```

## 五、是否修改禁止范围

本阶段计划明确允许修改并已修改/删除：BattleRewardResolver.java、RewardService.java（删除）、
WorldMapService.java、ItemCatalogResponse.java（删除）、InventoryController.java。
BattleEngine.java、ItemCodexView.vue 未修改。

## 六、验证结果

```text
mvn test：Tests run: 650, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
  （由 707 降至 650：删除 fallback/开关用例与三个过时测试类，新增无规则/异常传播等新语义用例。）
npm run build：成功。

真实 MySQL 8.4 验证库 xiuxian_game_phase47j_v81：
  执行前 mysqldump 备份：/tmp/xiuxian_game_phase47j_v81_pre_v83_backup.sql.gz。
  V83 首次执行失败：JSON_TABLE 输出列排序规则(utf8mb4_0900_ai_ci)与
    item_template.code(utf8mb4_unicode_ci)不一致；DML 自动回滚，无脏数据。
    修复：JSON_TABLE 列显式 COLLATE utf8mb4_unicode_ci，清理失败历史后重跑成功。
  最终状态：schema version = 83；回填 target 30 条；无 target 记录 = 0；
    迁移开关剩余 0；map_node_item_drop 不存在；
    剩余 *_json 列仅为设计内保留：condition_json（任务/成就条件）、
    decision_tree_json（NPC 行为）、entrance_rule_json/drop_table_json（秘境结构，C 类）。

端到端烟测（纯默认配置，新注册玩家）：
  每日任务列表：rewardPreview = ['修为 +80', '灵石 +20', '小还丹 x1']（结构化预览）。
  MAP_NODE GATHER：写入 WORLD_NODE_ACTION（EXP+物品）+ 联动 ACHIEVEMENT FIRST_EXPLORE。
  NPC 战斗 WILD_WOLF_DEMON：BATTLE 写入 EXP 179 + 灵石 55（基础奖励含世界倍率）
    + 联动 FIRST_BATTLE_WIN。
  奖励历史 /api/rewards/history：返回结构化 targets（含中文 label）。
  记录时间线 /api/records/timeline：REWARD detail = "修为 +90、灵石 +20"（targets 渲染）。
  长期任务列表：cost=['灵石 -30']，reward 结构化，3 个档位缩放预览。
  烟测期间后端日志：ERROR 0、fallback 0、NEW_CHAIN_ERROR 0。
```

## 七、行为变化点（有意为之）

```text
1. 无规则即无奖励/零成本，不再回退旧 JSON；新链路异常直接失败并回滚事务，不再静默吞掉。
2. 空奖励（全部目标非法或无规则）不再写 reward_record（旧 RewardService 总是写一条）。
3. 展示数值来源从模板 JSON 改为规则表，数值与实际发放完全同口径
   （回填时两者一致，无玩家可感知变化）。
4. 长期任务实例不再保存 cost/reward 快照；展示与领取均由规则 × 档位实时计算。
5. docs/sql/phase-convergence-toggle-and-fallback-audit.sql 等旧审计 SQL 引用已删列，
   已被本阶段验证 SQL 取代，不再可执行（历史文档保留不改）。
```

## 八、未完成事项（C 类独立大项，按计划不在本阶段）

```text
1. effect_json 实际执行迁移：item_template.effect_json 仍被 InventoryService.useItem、
   EquipmentEffectParser、ItemPresentationService 直读；LegacyItemEffectAdapter 仍为展示 fallback。
2. 秘境步骤结构化：secret_realm_template.drop_table_json 仍承载步骤结构
   （step/title/type/npcTemplateId），ItemCatalogSourceService 的步骤标题也读它。
3. SKILL_MANUAL 玩家动作入口：drop_rule 已有规则与投放写入，玩家侧入口仍待确认。
4. ItemCatalogSourceService/ItemCatalogSourceResponse 改名重定位（纯整容，延后）。
```

## 九、下一步建议

```text
效仿本阶段路径处理最后的大项：effect_json 实际执行迁移
（effect_rule 已承载展示，下一步切 useItem/装备属性执行链，再删 effect_json 与
 LegacyItemEffectAdapter）。秘境步骤结构化可与其后串行。
完成这两项后，"一切可配置化"重构闭环：所有玩法数值均由规则表驱动，
game_config 承载全部调参开关。
```
