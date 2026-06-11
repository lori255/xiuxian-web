# 阶段 4.7-B 实现结果：secret_realm_template.first_clear_reward_json 首通奖励规则化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/service/SecretRealmFirstClearRewardRuleProvider.java
backend/src/main/resources/db/migration/V74__secret_realm_first_clear_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/SecretRealmFirstClearRewardRuleProviderTest.java
docs/phase-4-7-b-secret-realm-first-clear-reward-rule-plan.md
docs/phase-4-7-b-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceRewardRuleTest.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V74__secret_realm_first_clear_reward_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
secret_realm_template.first_clear_reward_json
-> reward_rule / reward_rule_item(owner_type = SECRET_REALM_FIRST_CLEAR)
```

本阶段不迁移：

```text
secret_realm_template.drop_table_json（4.7-A 已处理）
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
```

本阶段不删除：

```text
secret_realm_template.first_clear_reward_json
RewardService.grant(rewardJson)
旧秘境首通 rewardJson fallback
```

## Flyway 回填策略

新增配置开关：

```text
reward.secret-realm-first-clear.enabled=false
```

回填 `reward_rule`：

```text
owner_type = SECRET_REALM_FIRST_CLEAR
owner_id = secret_realm_template.id
owner_code = secret_realm_template.code
name = secret_realm_template.name + '首通奖励'
reward_mode = GRANT_ALL
priority = secret_realm_template.id
enabled = 1
```

回填 `reward_rule_item`：

```text
first_clear_reward_json.exp -> target_type=STAT,target_code=EXP
first_clear_reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
first_clear_reward_json.items[*].code -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code)
first_clear_reward_json.items[*].quantity -> quantity_min / quantity_max
ITEM bind_type = BOUND
```

回填规则：

```text
只处理 enabled=1 的 secret_realm_template。
只处理 first_clear_reward_json 为 object 的模板。
只为还没有 SECRET_REALM_FIRST_CLEAR reward_rule 的 realmCode 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 secret_realm_template.first_clear_reward_json。
```

ID 段：

```text
reward_rule.id：7520000000000000000 + ROW_NUMBER()
reward_rule_item.id：7530000000000000000 + ROW_NUMBER()
```

## 核心逻辑说明

新增 `SecretRealmFirstClearRewardRuleProvider`：

```text
读取 enabled reward_rule(owner_type=SECRET_REALM_FIRST_CLEAR, owner_code=realmCode)。
读取 enabled reward_rule_item。
转换为 RewardGrantTargetCommand。
保留 dropOwnerType/dropOwnerId/dropOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
跳过空 targetCode、quantity <= 0 的非法条目。
quantity_max < quantity_min 时按 quantity_min。
```

扩展 `RewardRuleGrantService`：

```text
读取 game_config reward.secret-realm-first-clear.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时调用 RewardGrantExecutor。
新链路异常时记录 warning 并返回 Optional.empty()，由 SecretRealmService fallback 旧 rewardJson。
```

修改 `SecretRealmService.claim()`：

```text
firstClear 判定保持不变。
首通奖励发放时，优先尝试 RewardRuleGrantService.grantSecretRealmFirstClear。
如果新链路返回 Optional.empty()，继续调用旧 RewardService.grant(first_clear_reward_json)。
非首通 claim 不触发首通新链路。
```

## 兼容策略

继续保留：

```text
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
RewardService.grant(playerId, rewardJson, sourceType, sourceId)
旧秘境首通 rewardJson fallback
```

临时兼容原因：

```text
4.7-B 只完成秘境首通奖励第一轮迁移。
线上默认不能立即切换秘境首通奖励执行链路。
入场成本和世界 Boss 贡献奖励尚未迁移。
```

删除条件：

```text
SECRET_REALM_FIRST_CLEAR reward_rule 完整覆盖 secret_realm_template.first_clear_reward_json。
reward.secret-realm-first-clear.enabled 默认开启并线上验证稳定。
SecretRealmService 不再 fallback 旧 RewardService.grant(first_clear_reward_json)。
secret_realm_template.entry_cost_json 已完成后续成本规则化迁移。
GM/配置侧不再写 secret_realm_template.first_clear_reward_json。
mvn test 和 npm run build 通过。
线上数据和接口验证完成。
```

## fallback 策略

秘境首通奖励发放顺序：

```text
reward.secret-realm-first-clear.enabled=true
-> SECRET_REALM_FIRST_CLEAR reward_rule 存在且可转换为非空 targets
-> RewardGrantExecutor.grant()

否则：
-> RewardService.grant(playerId, first_clear_reward_json, "SECRET_REALM_FIRST_CLEAR", realmCode)
```

注意：

```text
fallback 只属于迁移期脚手架。
first_clear_reward_json 不作为新奖励规则主模型。
```

## TDD 过程

RED：

```bash
cd backend
mvn -q -Dtest=SecretRealmFirstClearRewardRuleProviderTest,SecretRealmServiceRewardRuleTest test
```

预期失败：

```text
cannot find symbol: class SecretRealmFirstClearRewardRuleProvider
cannot find symbol: method grantSecretRealmFirstClear(...)
```

GREEN：

```bash
cd backend
mvn -q -Dtest=SecretRealmFirstClearRewardRuleProviderTest,SecretRealmServiceRewardRuleTest,SecretRealmServiceTest test
```

结果：

```text
通过。
```

## 测试覆盖

新增 `SecretRealmFirstClearRewardRuleProviderTest`：

```text
enabled SECRET_REALM_FIRST_CLEAR reward_rule_item 转换为 RewardGrantTargetCommand。
无 enabled reward_rule 时返回空列表。
跳过非法 rule item。
quantity_max < quantity_min 时按 quantity_min。
```

扩展 `SecretRealmServiceRewardRuleTest`：

```text
开关 true 且规则存在时，claim() 首通奖励走新链路。
新规则缺失时，claim() fallback 旧 RewardService.grant(first_clear_reward_json)。
非首通 claim 不触发首通奖励新旧链路。
4.7-A 秘境步骤奖励新链路测试保持通过。
```

补充既有测试：

```text
SecretRealmServiceTest 默认打桩 RewardRuleGrantService 首通新链路返回 Optional.empty()，保持旧链路测试稳定。
```

## 真实 MySQL 8.4 Flyway 验证

验证库：

```text
xiuxian_game_phase47b_v74
```

验证命令：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47b_v74 \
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
Successfully applied 74 migrations to schema `xiuxian_game_phase47b_v74`, now at version v74
```

校验结果：

```text
flyway 73 success=1
flyway 74 success=1
SECRET_REALM_FIRST_CLEAR reward_rule = 8
SECRET_REALM_FIRST_CLEAR reward_rule_item = 24
未匹配 ITEM target_id：无输出
reward.secret-realm-first-clear.enabled = false
```

target_type / target_code 分布：

```text
STAT EXP = 8
ITEM ASH_HEART_CINDER = 1
ITEM BLACK_IRON_AXE = 1
ITEM CHAOS_SOURCE_CORE = 1
ITEM CHARRED_BONE_ARMGUARD = 1
ITEM CLEAR_TOXIN_PILL = 1
ITEM CORE_LIGHT_CHARM = 1
ITEM CORE_LIGHT_FRAGMENT = 1
ITEM EMBER_EDGE_RING = 1
ITEM FLAME_BONE_ARMOR = 1
ITEM HEAVEN_MARROW_CRYSTAL = 1
ITEM MYSTIC_ICE_CORE = 1
ITEM NASCENT_STARTREAD_BOOTS = 1
ITEM PURE_JADE_MARROW = 1
ITEM RUIN_SWORD_FRAGMENT = 1
ITEM STREAM_CLOUD_BOOTS = 1
ITEM VOID_SOUL_CRYSTAL = 1
```

## 验证命令和结果

目标测试：

```bash
cd backend
mvn -q -Dtest=SecretRealmFirstClearRewardRuleProviderTest,SecretRealmServiceRewardRuleTest,SecretRealmServiceTest test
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
Tests run: 647, Failures: 0, Errors: 0, Skipped: 9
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
4.7-B 未新增修改 BattleEngine / BattleRewardResolver / RewardService / WorldMapService / WorldBossService / ItemCatalogResponse / InventoryController / 前端页面。
```

## 未完成事项

```text
secret_realm_template.first_clear_reward_json 未删除。
secret_realm_template.entry_cost_json 未迁移。
world_boss_template.contribution_reward_json 未迁移。
RewardRuleGrantService 仍保留 first_clear_reward_json fallback。
```

## 下一阶段建议

下一阶段进入：

```text
4.7-C：world_boss_template.contribution_reward_json -> reward_rule + 贡献档位条件建模
```
