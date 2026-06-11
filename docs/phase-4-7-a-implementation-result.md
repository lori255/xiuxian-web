# 阶段 4.7-A 实现结果：secret_realm_template.drop_table_json 秘境步骤奖励规则化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/service/SecretRealmStepRewardRuleProvider.java
backend/src/main/resources/db/migration/V73__secret_realm_step_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/SecretRealmStepRewardRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceRewardRuleTest.java
docs/phase-4-7-a-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V73__secret_realm_step_reward_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
secret_realm_template.drop_table_json
-> reward_rule / reward_rule_item(owner_type = SECRET_REALM_STEP)
```

本阶段不迁移：

```text
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
```

本阶段不删除：

```text
secret_realm_template.drop_table_json
RewardService.grant(rewardJson)
旧秘境步骤 rewardJson fallback
```

## Flyway 回填策略

新增配置开关：

```text
reward.secret-realm-step.enabled=false
```

回填 `reward_rule`：

```text
owner_type = SECRET_REALM_STEP
owner_id = secret_realm_template.id
owner_code = secret_realm_template.code + ':' + step
name = secret_realm_template.name + '第' + step + '层奖励'
reward_mode = GRANT_ALL
priority = step
enabled = 1
```

回填 `reward_rule_item`：

```text
reward.exp -> target_type=STAT,target_code=EXP
reward.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
reward.items[*].code -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code)
reward.items[*].quantity -> quantity_min / quantity_max
ITEM bind_type = BOUND
```

回填规则：

```text
只处理 enabled=1 的 secret_realm_template。
只处理 drop_table_json 中带 object reward 的 step。
只为还没有 SECRET_REALM_STEP reward_rule 的 realmCode:step 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 secret_realm_template.drop_table_json。
```

ID 段：

```text
reward_rule.id：7500000000000000000 + ROW_NUMBER()
reward_rule_item.id：7510000000000000000 + ROW_NUMBER()
```

## 核心逻辑说明

新增 `SecretRealmStepRewardRuleProvider`：

```text
读取 enabled reward_rule(owner_type=SECRET_REALM_STEP, owner_code=realmCode:step)。
读取 enabled reward_rule_item。
转换为 RewardGrantTargetCommand。
保留 dropOwnerType/dropOwnerId/dropOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
跳过空 targetCode、quantity <= 0 的非法条目。
quantity_max < quantity_min 时按 quantity_min。
```

扩展 `RewardRuleGrantService`：

```text
读取 game_config reward.secret-realm-step.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时调用 RewardGrantExecutor。
新链路异常时记录 warning 并返回 Optional.empty()，由 SecretRealmService fallback 旧 rewardJson。
```

修改 `SecretRealmService`：

```text
非战斗步骤 advance() 发放 step.reward 时，优先尝试 RewardRuleGrantService.grantSecretRealmStep。
战斗步骤完成 completeStep() 发放 step.reward 时，优先尝试 RewardRuleGrantService.grantSecretRealmStep。
如果新链路返回 Optional.empty()，继续调用旧 RewardService.grant(rewardJson)。
claim() 的 first_clear_reward_json 仍走旧 RewardService.grant。
```

## 兼容策略

继续保留：

```text
secret_realm_template.drop_table_json
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
RewardService.grant(playerId, rewardJson, sourceType, sourceId)
旧秘境步骤 rewardJson fallback
```

临时兼容原因：

```text
4.7-A 只完成秘境步骤奖励第一轮迁移。
线上默认不能立即切换秘境步骤奖励执行链路。
首通奖励、入场成本、世界 Boss 贡献奖励尚未迁移。
```

删除条件：

```text
SECRET_REALM_STEP reward_rule 完整覆盖 secret_realm_template.drop_table_json 中所有 step.reward。
reward.secret-realm-step.enabled 默认开启并线上验证稳定。
SecretRealmService 不再 fallback 旧 RewardService.grant(rewardJson)。
secret_realm_template.first_clear_reward_json / entry_cost_json 已完成后续规则化迁移。
GM/配置侧不再写 secret_realm_template.drop_table_json。
mvn test 和 npm run build 通过。
线上数据和接口验证完成。
```

## fallback 策略

秘境步骤奖励发放顺序：

```text
reward.secret-realm-step.enabled=true
-> SECRET_REALM_STEP reward_rule 存在且可转换为非空 targets
-> RewardGrantExecutor.grant()

否则：
-> RewardService.grant(playerId, step.reward JSON, "SECRET_REALM_STEP", realmCode + ":" + step)
```

注意：

```text
fallback 只属于迁移期脚手架。
drop_table_json 不作为新奖励规则主模型。
```

## TDD 过程

RED：

```bash
cd backend
mvn -q -Dtest=SecretRealmStepRewardRuleProviderTest,SecretRealmServiceRewardRuleTest test
```

预期失败：

```text
cannot find symbol: class SecretRealmStepRewardRuleProvider
cannot find symbol: method grantSecretRealmStep(...)
constructor SecretRealmService cannot be applied to given types
```

GREEN：

```bash
cd backend
mvn -q -Dtest=SecretRealmStepRewardRuleProviderTest,SecretRealmServiceRewardRuleTest,SecretRealmServiceTest,GoalServiceRewardRuleTest,DailyTaskRewardRuleProviderTest test
```

结果：

```text
通过。
```

## 测试覆盖

新增 `SecretRealmStepRewardRuleProviderTest`：

```text
enabled SECRET_REALM_STEP reward_rule_item 转换为 RewardGrantTargetCommand。
无 enabled reward_rule 时返回空列表。
跳过非法 rule item。
quantity_max < quantity_min 时按 quantity_min。
```

新增 `SecretRealmServiceRewardRuleTest`：

```text
开关 true 且规则存在时，advance() 非战斗步骤走新链路。
新规则缺失时，advance() fallback 旧 RewardService.grant(rewardJson)。
战斗步骤 completeStep() 走新链路。
claim() first_clear_reward_json 仍走旧 RewardService.grant。
```

补充既有测试：

```text
SecretRealmServiceTest 默认打桩 RewardRuleGrantService 返回 Optional.empty()，保持旧链路测试稳定。
```

## 真实 MySQL 8.4 Flyway 验证

验证库：

```text
xiuxian_game_phase47a_v73
```

验证命令：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47a_v73 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 90s mvn spring-boot:run
```

结果：

```text
Successfully applied 73 migrations to schema `xiuxian_game_phase47a_v73`, now at version v73
```

校验 SQL：

```sql
SELECT installed_rank, version, description, success
FROM flyway_schema_history
WHERE version IN ('72', '73')
ORDER BY installed_rank;

SHOW TABLES LIKE 'reward_rule';
SHOW TABLES LIKE 'reward_rule_item';

SELECT COUNT(*)
FROM reward_rule
WHERE owner_type = 'SECRET_REALM_STEP';

SELECT target_type, target_code, COUNT(*)
FROM reward_rule_item item
JOIN reward_rule rule ON rule.id = item.reward_rule_id
WHERE rule.owner_type = 'SECRET_REALM_STEP'
GROUP BY target_type, target_code
ORDER BY target_type, target_code;

SELECT item.target_code
FROM reward_rule_item item
JOIN reward_rule rule ON rule.id = item.reward_rule_id
WHERE rule.owner_type = 'SECRET_REALM_STEP'
  AND item.target_type = 'ITEM'
  AND item.target_id IS NULL
  AND item.enabled = 1;

SELECT config_key, config_value
FROM game_config
WHERE config_key = 'reward.secret-realm-step.enabled';
```

校验结果：

```text
flyway 72 success=1
flyway 73 success=1
reward_rule table exists
reward_rule_item table exists
SECRET_REALM_STEP reward_rule = 28
SECRET_REALM_STEP reward_rule_item = 60
未匹配 ITEM target_id：无输出
reward.secret-realm-step.enabled = false
```

target_type / target_code 分布：

```text
CURRENCY SPIRIT_STONE = 10
STAT EXP = 28
ITEM ASH_BONE_DUST = 1
ITEM ASH_GUARD_POWDER = 1
ITEM ASH_HEART_CINDER = 1
ITEM BLACK_IRON_ORE = 2
ITEM CORE_LIGHT_FRAGMENT = 2
ITEM CREATION_SPIRIT_DEW = 1
ITEM FIRE_BONE_CHIP = 2
ITEM FIVE_ELEMENT_ORIGIN = 1
ITEM LIGHTNING_MARROW = 1
ITEM LOW_QI_PILL = 1
ITEM NASCENT_REVIVE_PILL = 1
ITEM NASCENT_SOUL_CHARM = 1
ITEM RUIN_SWORD_FRAGMENT = 1
ITEM SCORCHED_BONE_PLATE = 1
ITEM SPIRIT_HERB = 1
ITEM VOID_SOUL_CRYSTAL = 2
ITEM WATER_SPIRIT_SHELL = 2
```

## 验证命令和结果

已执行：

```bash
cd backend
mvn -q -Dtest=SecretRealmStepRewardRuleProviderTest,SecretRealmServiceRewardRuleTest,SecretRealmServiceTest,GoalServiceRewardRuleTest,DailyTaskRewardRuleProviderTest test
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
Tests run: 642, Failures: 0, Errors: 0, Skipped: 9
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

禁止范围 diff 检查：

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

当前输出：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

说明：

```text
这些是前序阶段历史 diff。
4.7-A 未新增修改 BattleEngine / BattleRewardResolver / RewardService / WorldMapService / WorldBossService / ItemCatalogResponse / InventoryController / 前端页面。
```

## 未完成事项

```text
secret_realm_template.drop_table_json 未删除。
secret_realm_template.first_clear_reward_json 未迁移。
secret_realm_template.entry_cost_json 未迁移。
world_boss_template.contribution_reward_json 未迁移。
RewardRuleGrantService 仍保留 rewardJson fallback。
```

## 下一阶段建议

下一阶段进入：

```text
4.7-B：secret_realm_template.first_clear_reward_json -> reward_rule(owner_type=SECRET_REALM_FIRST_CLEAR)
```
