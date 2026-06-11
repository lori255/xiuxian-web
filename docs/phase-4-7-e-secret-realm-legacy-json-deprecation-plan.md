# 阶段 4.7-E 执行计划：秘境旧 JSON 降级与删除准备

## 一、阶段 4.7-E 目标

阶段 4.7-E 只做：

```text
secret_realm_template.drop_table_json / first_clear_reward_json / entry_cost_json
降级为迁移期残留，并建立删除前校验体系。
```

本阶段不是删除阶段，不新增表，不切换开关默认值。

目标状态：

```text
SECRET_REALM_STEP reward_rule 是步骤奖励目标模型。
SECRET_REALM_FIRST_CLEAR reward_rule 是首通奖励目标模型。
SECRET_REALM_ENTRY cost_rule 是入场成本目标模型。
旧 JSON 只作为开关关闭、规则缺失或迁移验证期 fallback。
```

关键边界：

```text
drop_table_json 仍承载步骤结构：step/title/type/npcTemplateId/reward。
4.7-A 只迁移 step.reward，未迁移步骤结构。
删除 drop_table_json 前还需要 secret_realm_step 或等价结构化模型。
```

## 二、当前旧逻辑依赖分析

`SecretRealmService.stepSpec(...)` 当前仍读取：

```text
secret_realm_template.drop_table_json
```

当前用途：

```text
查找当前秘境 step。
读取步骤 title/type。
判断 BATTLE/BOSS。
读取步骤 npcTemplateId 或 fallback 默认 NPC。
读取 step.reward 并在新规则不可用时 fallback 旧 RewardService.grant。
```

`SecretRealmService.grantStepReward(...)` 当前顺序：

```text
RewardRuleGrantService.grantSecretRealmStep(...)
-> Optional.empty() 时 fallback RewardService.grant(step.reward JSON)
```

`SecretRealmService.grantFirstClearReward(...)` 当前顺序：

```text
RewardRuleGrantService.grantSecretRealmFirstClear(...)
-> Optional.empty() 时 fallback RewardService.grant(first_clear_reward_json)
```

`SecretRealmService.consumeEntryCost(...)` 当前顺序：

```text
CostRuleConsumeService.consumeSecretRealmEntry(...)
-> Optional.empty() 时 fallback entry_cost_json + PlayerMapper.spendSpiritStone
```

默认开关仍为：

```text
reward.secret-realm-step.enabled=false
reward.secret-realm-first-clear.enabled=false
cost.secret-realm-entry.enabled=false
```

## 三、本阶段允许做

允许：

```text
给 SecretRealmTemplate 的旧 JSON 字段标记 @Deprecated，并写明删除条件。
给 SecretRealmService 中旧 JSON fallback 添加迁移说明注释。
新增秘境旧 JSON 覆盖率校验 SQL 文档。
新增测试证明旧 JSON 字段已标记为迁移残留。
更新路线文档。
新增 4.7-E 实现结果文档。
```

新增校验 SQL：

```text
docs/sql/phase-4-7-e-secret-realm-legacy-json-coverage-check.sql
```

## 四、本阶段禁止做

禁止：

```text
不删除 secret_realm_template.drop_table_json
不删除 secret_realm_template.first_clear_reward_json
不删除 secret_realm_template.entry_cost_json
不删除 SecretRealmService fallback
不把 reward.secret-realm-step.enabled 改成 true
不把 reward.secret-realm-first-clear.enabled 改成 true
不把 cost.secret-realm-entry.enabled 改成 true
不新增 Flyway
不新增 HTTP 接口
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 RewardService
不修改 WorldMapService
不修改 WorldBossService
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不迁移 sect_task / long_task / achievement JSON
```

## 五、覆盖率校验 SQL 设计

校验目标：

```text
1. 统计 enabled secret_realm_template 总数。
2. 统计 drop_table_json 中带 reward object 的 step 数。
3. 校验 SECRET_REALM_STEP reward_rule 是否覆盖每个 step.reward。
4. 校验 step.reward 的 EXP / SPIRIT_STONE / ITEM 是否被 reward_rule_item 覆盖。
5. 校验 SECRET_REALM_FIRST_CLEAR reward_rule 是否覆盖 first_clear_reward_json。
6. 校验 first_clear_reward_json 的 EXP / SPIRIT_STONE / ITEM 是否被 reward_rule_item 覆盖。
7. 校验 SECRET_REALM_ENTRY cost_rule 是否覆盖 entry_cost_json.spiritStone。
8. 找出 ITEM target_id 为空或关联不到 enabled item_template 的记录。
9. 输出三类开关当前值。
10. 输出 drop_table_json 步骤结构仍依赖旧 JSON 的统计。
```

执行要求：

```text
SQL 只读，不修改数据。
MySQL 8 可执行。
缺失项输出不应被忽略，必须进入数据清理清单。
```

## 六、deprecated 标记策略

`SecretRealmTemplate.entryCostJson`：

```text
标记 @Deprecated(since = "4.7-E", forRemoval = true)。
替代模型：cost_rule / cost_rule_item(owner_type=SECRET_REALM_ENTRY)。
删除条件：新成本链路默认启用且 SecretRealmService 不再 fallback entry_cost_json。
```

`SecretRealmTemplate.firstClearRewardJson`：

```text
标记 @Deprecated(since = "4.7-E", forRemoval = true)。
替代模型：reward_rule / reward_rule_item(owner_type=SECRET_REALM_FIRST_CLEAR)。
删除条件：新首通奖励链路默认启用且 SecretRealmService 不再 fallback first_clear_reward_json。
```

`SecretRealmTemplate.dropTableJson`：

```text
标记 @Deprecated(since = "4.7-E", forRemoval = true)。
替代模型分两部分：
  step.reward -> reward_rule / reward_rule_item(owner_type=SECRET_REALM_STEP)
  step/title/type/npcTemplateId -> 后续 secret_realm_step 或等价结构化模型
删除条件：奖励与步骤结构均已迁移，SecretRealmService.stepSpec 不再读取旧 JSON。
```

## 七、测试设计

新增单元测试：

```text
SecretRealmTemplateTest.legacyJsonFieldsAreMarkedAsMigrationResiduals
```

测试内容：

```text
dropTableJson / firstClearRewardJson / entryCostJson 均有 @Deprecated。
since = 4.7-E。
forRemoval = true。
```

不新增数据库测试。

## 八、验证方式

执行：

```bash
cd backend
mvn -q -Dtest=SecretRealmTemplateTest test

cd backend
mvn test

cd frontend
npm run build
```

执行覆盖率 SQL：

```text
在真实 MySQL 8.4 验证库执行：
docs/sql/phase-4-7-e-secret-realm-legacy-json-coverage-check.sql
```

执行禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/worldboss/service/WorldBossService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

## 九、风险点

```text
drop_table_json 不是纯奖励 JSON，不能因为 SECRET_REALM_STEP reward_rule 覆盖就删除。
三个新链路开关默认 false，旧 JSON fallback 仍在运行路径上。
RewardRuleGrantService / CostRuleConsumeService 异常时仍会返回 Optional.empty() 触发 fallback。
如果 GM/配置侧继续写旧 JSON，新旧规则可能漂移，需要覆盖率 SQL 持续校验。
```

## 十、完成后进入下一阶段的条件

4.7-E 完成条件：

```text
旧 JSON 字段已标记为迁移残留。
fallback 边界和删除条件已文档化。
覆盖率 SQL 已落地并执行。
缺失项为 0，或已记录为数据清理任务。
mvn test 通过。
npm run build 通过。
禁止范围无非预期修改。
```

下一阶段建议：

```text
继续 sect_task_template.cost_json -> cost_rule/cost_rule_item。
或单独规划 secret_realm_step 结构化，彻底替代 drop_table_json 的步骤结构。
```
