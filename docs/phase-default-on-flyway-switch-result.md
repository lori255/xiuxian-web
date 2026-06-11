# 默认开启落地阶段执行结果（V82）

执行计划：`docs/phase-default-on-flyway-switch-plan.md`

执行日期：2026-06-11

## 一、本次修改文件

```text
backend/src/main/resources/db/migration/V82__default_on_new_reward_chain.sql（新增）
docs/phase-default-on-flyway-switch-plan.md（新增）
docs/phase-default-on-flyway-switch-result.md（本文件）
docs/xiuxian_next_phases_roadmap.md（执行位置更新）
```

无 Java 代码修改，无前端代码修改。

## 二、新增 Flyway 版本号

```text
V82__default_on_new_reward_chain.sql
内容：UPDATE game_config，将 12 个新链路开关 config_value 翻为 'true'。
```

## 三、是否修改禁止范围

本阶段未修改任何禁止范围文件。

```text
git diff 显示 BattleRewardResolver.java / WorldMapService.java / ItemCodexView.vue 存在 diff，
均为会话开始前已存在的未提交改动（来自此前已完成且当时允许修改它们的
3.7 / 4.0 / 4.4 等阶段，见会话起始 git status 快照），非本阶段产生。
```

## 四、核心逻辑说明

```text
新链路（drop_rule / reward_rule / cost_rule + RewardGrantExecutor / CostRuleConsumeService）
自 V82 起成为默认执行路径，覆盖：
NPC 战斗掉落、地图节点 GATHER、每日任务、成就、宗门任务成本/奖励、
长期任务成本/奖励、秘境入场/步骤/首通、世界 Boss 贡献档位。
```

## 五、兼容与回滚策略

```text
旧 JSON fallback 全部保留不动（删除属 4.8 阶段）。
运行时回滚：UPDATE game_config SET config_value='false' WHERE config_key='<key>'，
60 秒缓存窗口内生效，无需发版、无需回滚 Flyway。
```

## 六、验证结果

```text
真实 MySQL 8.4 验证库 xiuxian_game_phase47j_v81：
  Flyway Successfully validated 82 migrations，
  Migrating schema to version "82 - default on new reward chain"，Successfully applied。
  flyway_schema_history 最新行：version=82, success=1。
  12 个开关 config_value 全部为 'true'。

纯默认配置烟测（未做任何手工配置变更，新注册玩家 2065004540996820994）：
  POST /api/world/action GATHER 成功，
  reward_record_target 写入 WORLD_NODE_ACTION 15001:GATHER（STAT EXP、ITEM BRINE_SPIRIT_INK）
  并联动 ACHIEVEMENT FIRST_EXPLORE（STAT EXP、CURRENCY SPIRIT_STONE）。
  证明默认配置即走新链路。

mvn test：Tests run: 707, Failures: 0, Errors: 0（surefire 汇总）。
npm run build：成功（✓ built in 1.03s）。
```

## 七、未完成事项

```text
1. 生产环境部署 V82 后建议保留一个真实使用周期的关注期（运行时开关即回滚手段）。
2. 4.8 删除阶段未开始（前置已满足条件推进：A/B/C 分级清单见
   docs/phase-default-on-observation-deletion-audit-result.md 第九/十三节）。
3. effect_json 实际执行迁移、秘境步骤结构化、SKILL_MANUAL 入口确认仍为独立大项。
```

## 八、下一阶段建议

```text
默认开启稳定一个真实使用周期后，设计 4.8 删除阶段计划（单独计划、单独验证、可回滚）：
  A 类：摘除 10 个模板 JSON fallback、npc_template.drop_table_json、map_node_item_drop、
        LegacyNpcDropSourceAdapter、MapNodeDropRelationProvider、前端旧映射。
  B 类：MarketView 切 /api/codex 系接口、记录查询切 reward_record_target、
        EVENT_CHAIN / WORLD_NODE_DELVE 接入 RewardGrantExecutor、ItemCatalogSource* 重定位。
  C 类（不进 4.8）：effect_json 执行迁移（建议作为删除阶段后的下一个大项）。
```
