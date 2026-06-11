# 开关预发默认开启与 fallback 观测阶段执行计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. This is an observation and verification phase, not a schema or business-code migration phase.

**Goal:** 在不新增迁移批次、不删除旧字段的前提下，在预发或受控验证环境按顺序开启已落地的新链路开关，观察新链路命中、fallback 命中、奖励/成本/掉落写入结果和删除条件状态。

**Architecture:** 本阶段只处理配置开关、验证脚本、只读 SQL、接口/业务流程验证和结果文档。除非观测证明缺少必要日志或统计能力，否则不改业务代码。即使需要补观测能力，也必须单独说明原因、范围和删除/保留策略。

**Tech Stack:** Markdown、MySQL 8 只读 SQL、`game_config` 受控更新、Spring Boot 业务接口验证、后端测试、前端 build。

---

## 一、阶段目标

本阶段只回答：

```text
哪些新链路可以在预发默认开启。
开启后是否真实命中新链路。
哪些场景仍 fallback 到旧 JSON / 旧表。
fallback 是预期兜底、配置缺口，还是代码异常。
RewardGrantExecutor / CostRuleConsumeService / DropService 写入结果是否稳定。
哪些旧字段已经接近删除条件。
哪些旧字段仍必须保留。
```

本阶段不解决：

```text
不迁移新的 reward_rule / cost_rule。
不修 effect_json 实际执行。
不做秘境步骤结构化。
不替换 ItemCatalogSourceResponse。
不删除旧 JSON / 旧表 / 旧 DTO。
```

阶段产物：

```text
docs/phase-toggle-preprod-observation-result.md
```

可选产物：

```text
docs/sql/phase-toggle-preprod-observation-check.sql
```

如果现有审计 SQL 已足够，可以复用：

```text
docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

## 二、是否需要本阶段

需要。

理由：

```text
收敛审计已确认 reward_rule / cost_rule 覆盖缺口为 0。
所有新链路开关当前仍为 false。
旧字段和旧表仍不能删除，因为默认链路尚未切换且 fallback 仍可能被调用。
继续新增迁移阶段会扩大范围，不能证明旧逻辑可删除。
```

本阶段完成后，才能判断：

```text
是否进入旧 reward_json / cost_json 删除准备。
是否先处理 effect_json 实际执行迁移。
是否先处理秘境步骤结构化。
是否先处理旧来源 DTO 替换。
```

## 三、开关开启顺序

只在预发或受控验证库开启，不直接修改生产默认值。

建议顺序：

```text
1. reward.daily-task.enabled
2. reward.achievement.enabled
3. cost.sect-task.enabled
4. reward.sect-task.enabled
5. cost.long-task.enabled
6. reward.long-task.enabled
7. reward.secret-realm-first-clear.enabled
8. cost.secret-realm-entry.enabled
9. reward.secret-realm-step.enabled
10. reward.world-boss-tier.enabled
11. drop.npc.enabled
12. drop.map_node.enabled
```

每次只开启一个或一个强相关组合。

强相关组合允许：

```text
cost.sect-task.enabled + reward.sect-task.enabled 可以在单项验证通过后组合验证。
cost.long-task.enabled + reward.long-task.enabled 可以在单项验证通过后组合验证。
cost.secret-realm-entry.enabled + reward.secret-realm-first-clear.enabled + reward.secret-realm-step.enabled 可以在单项验证通过后组合验证。
```

## 四、执行步骤

### Step 1：验证开关初始状态

执行只读 SQL：

```sql
SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key IN (
  'reward.daily-task.enabled',
  'reward.achievement.enabled',
  'cost.sect-task.enabled',
  'reward.sect-task.enabled',
  'cost.long-task.enabled',
  'reward.long-task.enabled',
  'reward.secret-realm-first-clear.enabled',
  'cost.secret-realm-entry.enabled',
  'reward.secret-realm-step.enabled',
  'reward.world-boss-tier.enabled',
  'drop.npc.enabled',
  'drop.map_node.enabled'
)
ORDER BY config_key;
```

预期：

```text
所有开关存在。
config_value 初始为 false。
enabled = 1。
```

### Step 2：执行覆盖率核对

执行：

```bash
docker exec -i <mysql-container> mysql -u<user> -p<password> <database> < docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

必须记录：

```text
reward_rule 缺口。
cost_rule 缺口。
drop_rule 缺口。
effect_rule 缺口。
legacy JSON / 旧表非空数量。
```

如果 reward_rule / cost_rule 出现新增缺口：

```text
停止开关开启。
先记录到结果文档。
不得直接追加 4.7-K。
如确需修复，只能进入合并型 reward/cost 收敛阶段。
```

### Step 3：逐项开启开关并验证新链路

每个开关按同一模板执行：

```sql
UPDATE game_config
SET config_value = 'true',
    updated_at = NOW()
WHERE config_key = '<switch-key>';
```

注意：

```text
该 UPDATE 只允许在预发或受控验证库执行。
不得作为 Flyway 提交。
不得直接修改生产默认值。
```

每项验证必须记录：

```text
开关名称。
开启前值。
开启后值。
触发的业务动作或接口。
新链路是否命中。
fallback 是否命中。
reward_record 是否写入。
reward_record_target 是否写入。
玩家背包 / 灵石 / 成本扣除是否符合预期。
异常日志。
是否需要回滚开关。
```

### Step 4：fallback 观测

每个开关至少验证两类场景：

```text
1. 有 enabled rule：应命中新链路。
2. 无 enabled rule 或临时禁用对应 rule：应 fallback 到旧链路，且业务不中断。
```

fallback 必须分类：

```text
EXPECTED_NO_RULE：规则不存在或被禁用，按设计 fallback。
CONFIG_DISABLED：开关关闭，按设计走旧链路。
NEW_CHAIN_ERROR：新链路异常后 fallback，必须记录为风险。
LEGACY_ONLY_PATH：业务入口尚未接入新链路，必须记录为暂缓项。
```

### Step 5：组合验证

单项开关通过后，执行组合验证：

```text
sect task：cost + reward。
long task：cost + reward。
secret realm：entry cost + step reward + first clear reward。
drop：NPC battle + MAP_NODE gather / skill manual。
```

组合验证目标：

```text
确认多项新链路同时开启时不会重复发放、重复扣费或漏写 reward_record_target。
```

### Step 6：回滚验证

每个开关必须验证回滚：

```sql
UPDATE game_config
SET config_value = 'false',
    updated_at = NOW()
WHERE config_key = '<switch-key>';
```

回滚后必须确认：

```text
业务重新走旧链路。
旧 fallback 可用。
无残留配置造成混合执行。
```

### Step 7：输出结果文档

新增：

```text
docs/phase-toggle-preprod-observation-result.md
```

结果文档必须包含：

```text
一、执行环境
二、开关初始状态
三、覆盖率复核结果
四、逐项开启验证结果
五、组合验证结果
六、fallback 命中分类
七、reward_record / reward_record_target 验证
八、回滚验证结果
九、可以进入默认开启候选的开关
十、仍不应默认开启的开关
十一、仍不应删除的旧字段/旧表/旧 DTO
十二、下一阶段必要性判断
```

## 五、每项开关验证清单

### reward.daily-task.enabled

验证：

```text
领取每日任务奖励。
命中 DAILY_TASK reward_rule。
RewardGrantExecutor 写入背包 / 灵石 / exp。
reward_record_target 有结构化记录。
关闭或禁用规则后 fallback 旧 reward_json。
```

### reward.achievement.enabled

验证：

```text
领取成就奖励。
命中 ACHIEVEMENT reward_rule。
title / item / stat / currency 发放符合预期。
禁用规则后 fallback 旧 reward_json。
```

### cost.sect-task.enabled / reward.sect-task.enabled

验证：

```text
完成宗门任务。
成本命中 SECT_TASK cost_rule。
奖励命中 SECT_TASK reward_rule。
组合开启时不重复扣费、不重复发奖。
禁用规则后 fallback 旧 cost_json / reward_json。
```

### cost.long-task.enabled / reward.long-task.enabled

验证：

```text
开启长期任务并领取奖励。
成本命中 LONG_TASK cost_rule。
奖励命中 LONG_TASK reward_rule。
tier 倍率或比例逻辑符合现有测试。
禁用规则后 fallback 旧 cost_json / reward_json。
```

### reward.secret-realm-first-clear.enabled / cost.secret-realm-entry.enabled / reward.secret-realm-step.enabled

验证：

```text
进入秘境。
完成秘境步骤。
领取首通奖励。
入场成本、步骤奖励、首通奖励分别命中新规则。
禁用规则后 fallback 旧 entry_cost_json / drop_table_json / first_clear_reward_json。
```

### reward.world-boss-tier.enabled

验证：

```text
领取世界 Boss 贡献档位奖励。
命中 WORLD_BOSS_TIER reward_rule。
多档位或已领取状态不被破坏。
禁用规则后 fallback 旧 contribution_reward_json。
```

### drop.npc.enabled

验证：

```text
完成 NPC 战斗。
命中 NPC / BATTLE drop_rule。
DropService + DropRewardAdapter + RewardGrantExecutor 链路完整。
rewardMultiplier 行为符合既有测试。
禁用规则后 fallback npc_template.drop_table_json。
```

### drop.map_node.enabled

验证：

```text
执行地图采集或节点动作。
命中 MAP_NODE / GATHER 或 MAP_NODE / SKILL_MANUAL drop_rule。
DropService + DropRewardAdapter + RewardGrantExecutor 链路完整。
禁用规则后 fallback map_node_item_drop。
```

## 六、本阶段明确不做

禁止：

```text
不新增 Flyway。
不新增 reward_rule / cost_rule 迁移。
不新增 4.7-K / 4.7-L。
不删除旧 JSON 字段。
不删除旧表。
不删除 legacy adapter/provider。
不删除 RewardService.grant(rewardJson)。
不删除 /api/items/catalog。
不删除 ItemCatalogResponse / ItemCatalogSourceResponse。
不修改前端页面。
不迁移 effect_json 实际执行。
不做秘境步骤结构化。
不把验证环境 UPDATE 写成正式迁移脚本。
```

## 七、验证方式

文档阶段必须执行：

```bash
git diff --check -- docs/phase-toggle-preprod-observation-plan.md docs/xiuxian_next_phases_roadmap.md
```

执行观测阶段时必须执行：

```bash
cd backend
mvn test

cd frontend
npm run build
```

如果没有改业务代码，`mvn test` 和 `npm run build` 可以作为观测阶段最终验证执行；计划文档阶段不强制执行。

执行观测阶段还必须检查禁止范围：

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

除非观测阶段明确允许补日志，否则输出应为空。

## 八、风险点

```text
把预发 UPDATE 误提交成 Flyway，导致生产默认开启。
用覆盖率为 0 代替真实业务验证。
只验证新链路，不验证 fallback 和回滚。
把 NEW_CHAIN_ERROR fallback 当作正常 fallback。
在开关未完成观测前删除旧 JSON。
继续拆 reward_rule/cost_rule 小阶段，偏离收敛目标。
```

## 九、完成条件

本阶段完成必须满足：

```text
所有候选开关至少在预发或受控环境按顺序验证。
每个开关都有新链路命中证据。
每个开关都有 fallback 或回滚证据。
reward_record / reward_record_target 写入已核对。
输出 docs/phase-toggle-preprod-observation-result.md。
明确哪些开关可以进入默认开启候选。
明确哪些旧字段仍不能删除。
明确下一步是否需要删除准备阶段或独立大项阶段。
```

## 十、阶段后决策

本阶段完成后只允许三类结论：

```text
1. 进入旧 reward_json / cost_json 删除准备阶段。
2. 暂缓删除，先补观测或修复新链路缺陷。
3. 转入独立大项：effect_json 实际执行迁移、秘境步骤结构化、旧来源 DTO 替换之一。
```

禁止结论：

```text
继续新增 reward_rule / cost_rule 迁移小阶段。
在没有预发观测结果的情况下删除旧字段。
在 fallback 仍有 NEW_CHAIN_ERROR 的情况下默认开启生产开关。
```
