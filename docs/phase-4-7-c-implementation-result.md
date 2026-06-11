# 阶段 4.7-C 实现结果：world_boss_template.contribution_reward_json 世界 Boss 贡献档位奖励规则化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/worldboss/entity/WorldBossRewardTier.java
backend/src/main/java/com/xiuxian/game/worldboss/mapper/WorldBossRewardTierMapper.java
backend/src/main/java/com/xiuxian/game/reward/service/WorldBossTierRewardRuleProvider.java
backend/src/main/resources/db/migration/V75__world_boss_tier_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/WorldBossTierRewardRuleProviderTest.java
docs/phase-4-7-c-world-boss-reward-rule-plan.md
docs/phase-4-7-c-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/java/com/xiuxian/game/worldboss/service/WorldBossService.java
backend/src/test/java/com/xiuxian/game/worldboss/service/WorldBossServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V75__world_boss_tier_reward_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
world_boss_template.contribution_reward_json
-> world_boss_reward_tier
-> reward_rule / reward_rule_item(owner_type = WORLD_BOSS_TIER)
```

本阶段不迁移：

```text
secret_realm_template.entry_cost_json
secret_realm_template.drop_table_json / first_clear_reward_json（4.7-A/B 已做奖励第一轮）
世界 Boss 战斗伤害登记逻辑
```

本阶段不删除：

```text
world_boss_template.contribution_reward_json
RewardService.grant(rewardJson)
旧世界 Boss 贡献奖励 fallback
```

## Flyway 回填策略

新增表：

```text
world_boss_reward_tier
```

字段：

```text
id
boss_template_id
boss_code
tier_code
label
min_damage
min_percent
reward_rule_id
priority
enabled
created_at
updated_at
```

索引和约束：

```text
PRIMARY KEY (id)
UNIQUE KEY uk_world_boss_reward_tier (boss_code, tier_code)
KEY idx_world_boss_reward_tier_boss (boss_code, enabled, priority)
KEY idx_world_boss_reward_tier_rule (reward_rule_id)
FOREIGN KEY reward_rule_id -> reward_rule(id)
```

新增配置开关：

```text
reward.world-boss-tier.enabled=false
```

回填 `reward_rule`：

```text
owner_type = WORLD_BOSS_TIER
owner_id = world_boss_template.id
owner_code = world_boss_template.code + ':' + tier.code
name = world_boss_template.name + tier.label + '奖励'
reward_mode = GRANT_ALL
priority = tier ordinality
enabled = 1
```

回填 `world_boss_reward_tier`：

```text
boss_template_id = world_boss_template.id
boss_code = world_boss_template.code
tier_code = contribution_reward_json[*].code
label = contribution_reward_json[*].label
min_damage = contribution_reward_json[*].minDamage
min_percent = contribution_reward_json[*].minPercent
reward_rule_id = reward_rule.id
priority = tier ordinality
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
只处理 enabled=1 的 world_boss_template。
只处理 contribution_reward_json 为 array 且档位 reward 为 object 的模板。
只为还没有 WORLD_BOSS_TIER reward_rule 的 bossCode:tierCode 创建规则。
只插入还不存在的 world_boss_reward_tier。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 world_boss_template.contribution_reward_json。
```

ID 段：

```text
reward_rule.id：7540000000000000000 + ROW_NUMBER()
world_boss_reward_tier.id：7550000000000000000 + ROW_NUMBER()
reward_rule_item.id：7560000000000000000 + ROW_NUMBER()
```

## MySQL 8.4 修复记录

第一次真实 MySQL 8.4 Flyway 验证失败：

```text
Migration V75__world_boss_tier_reward_rule.sql failed
SQL State: HY000
Error Code: 1267
Illegal mix of collations (utf8mb4_unicode_ci,IMPLICIT) and (utf8mb4_bin,NONE)
```

根因：

```text
JSON_TABLE 从 JSON 字段取出的字符串参与 CONCAT / = 比较时使用 utf8mb4_bin。
业务表字段使用 utf8mb4_unicode_ci。
```

修复：

```text
V75 中 tier_spec.tier_code / tier_spec.label 参与拼接、比较、插入时显式 COLLATE utf8mb4_unicode_ci。
```

## 核心逻辑说明

新增 `WorldBossTierRewardRuleProvider`：

```text
读取 enabled world_boss_reward_tier。
按 priority / id 排序。
根据 max(minDamage, ceil(maxHp * minPercent / 100)) 计算档位阈值。
选择玩家伤害可领取的最高档位。
读取对应 reward_rule / reward_rule_item。
转换为 RewardGrantTargetCommand。
```

追踪字段：

```text
dropOwnerType = WORLD_BOSS_TIER
dropOwnerId = world_boss_template.id
dropOwnerCode = bossCode + ':' + tierCode
sourceRuleId = reward_rule.id
sourceRuleItemId = reward_rule_item.id
sourceDropMode = reward_rule.reward_mode 或 GRANT_ALL
```

扩展 `RewardRuleGrantService`：

```text
读取 game_config reward.world-boss-tier.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时调用 RewardGrantExecutor。
新链路异常时记录 warning 并返回 Optional.empty()，由 WorldBossService fallback 旧 rewardJson。
```

修改 `WorldBossService.claim()`：

```text
贡献档位选择仍保持旧 contribution_reward_json 逻辑。
奖励发放时，优先尝试 RewardRuleGrantService.grantWorldBossTier。
如果新链路返回 Optional.empty()，继续调用旧 RewardService.grant(tier.rewardJson)。
```

说明：

```text
4.7-C 已建立 world_boss_reward_tier 规则表与奖励发放新链路。
档位展示和档位选择仍暂时读旧 contribution_reward_json，避免同阶段同时切换展示、选择和发放。
后续阶段可在开关验证稳定后，把 WorldBossService.rewardTiers/bestEligibleTier 切到 world_boss_reward_tier。
```

## 兼容策略

继续保留：

```text
world_boss_template.contribution_reward_json
RewardService.grant(playerId, rewardJson, sourceType, sourceId)
旧世界 Boss 贡献奖励 fallback
```

临时兼容原因：

```text
4.7-C 只完成世界 Boss 贡献档位奖励规则化第一轮。
线上默认不能立即切换世界 Boss 领奖执行链路。
档位展示和选择尚未默认切到 world_boss_reward_tier。
secret_realm_template.entry_cost_json 尚未迁移。
```

删除条件：

```text
WORLD_BOSS_TIER reward_rule 完整覆盖 world_boss_template.contribution_reward_json。
reward.world-boss-tier.enabled 默认开启并线上验证稳定。
WorldBossService 档位展示和档位选择不再读取 contribution_reward_json。
WorldBossService 不再 fallback 旧 RewardService.grant(tier.rewardJson)。
GM/配置侧不再写 world_boss_template.contribution_reward_json。
mvn test 和 npm run build 通过。
线上数据和接口验证完成。
```

## fallback 策略

世界 Boss 贡献档位奖励发放顺序：

```text
reward.world-boss-tier.enabled=true
-> WORLD_BOSS_TIER reward_rule 存在且可转换为非空 targets
-> RewardGrantExecutor.grant()

否则：
-> RewardService.grant(playerId, tier.rewardJson, "WORLD_BOSS", spawnId + ":" + tierCode)
```

注意：

```text
fallback 只属于迁移期脚手架。
contribution_reward_json 不作为新奖励规则主模型。
```

## TDD 过程

RED：

```bash
cd backend
mvn -q -Dtest=WorldBossTierRewardRuleProviderTest,WorldBossServiceTest test
```

预期失败：

```text
cannot find symbol: class WorldBossRewardTier
cannot find symbol: class WorldBossRewardTierMapper
cannot find symbol: class WorldBossTierRewardRuleProvider
constructor WorldBossService cannot be applied to given types
```

GREEN：

```bash
cd backend
mvn -q -Dtest=WorldBossTierRewardRuleProviderTest,WorldBossServiceTest test
```

结果：

```text
通过。
```

## 测试覆盖

新增 `WorldBossTierRewardRuleProviderTest`：

```text
enabled world_boss_reward_tier 可按 priority 加载。
按 max(minDamage, minPercent 阈值) 选择最高可领取档位。
reward_rule_item 转换为 RewardGrantTargetCommand。
支持 STAT/EXP、CURRENCY/SPIRIT_STONE、ITEM。
保留 dropOwnerType/dropOwnerId/dropOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
跳过空 targetCode、quantity <= 0 的非法条目。
quantity_max < quantity_min 时按 quantity_min。
```

扩展 `WorldBossServiceTest`：

```text
默认 reward.world-boss-tier.enabled=false 时仍走旧 RewardService.grant(rewardJson)。
新链路返回 RewardSummary 时 claim() 使用 RewardRuleGrantService，不调用旧 RewardService。
新链路返回 Optional.empty() 时 claim() fallback 旧 RewardService.grant(rewardJson)。
并发标记领取失败时不发放奖励。
已领取贡献不发放奖励。
```

## 真实 MySQL Flyway 验证

验证环境：

```text
MySQL 8.4
数据库：xiuxian_game_phase47c_v75
Redis：127.0.0.1:6380
```

执行方式：

```bash
docker exec xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e \
"DROP DATABASE IF EXISTS xiuxian_game_phase47c_v75; CREATE DATABASE xiuxian_game_phase47c_v75 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47c_v75 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 120s mvn spring-boot:run
```

结果：

```text
Successfully applied 75 migrations to schema `xiuxian_game_phase47c_v75`, now at version v75
```

校验 SQL 结果：

```text
flyway_schema_history:
74 secret realm first clear reward rule success=1
75 world boss tier reward rule success=1

world_boss_reward_tier：15
reward_rule(owner_type=WORLD_BOSS_TIER)：15
reward_rule_item for WORLD_BOSS_TIER：56

target_type 分布：
STAT/EXP：15
CURRENCY/SPIRIT_STONE：15
ITEM：26

ITEM target_id IS NULL：0

reward.world-boss-tier.enabled=false
```

## 验证命令和结果

目标测试：

```bash
cd backend
mvn -q -Dtest=WorldBossTierRewardRuleProviderTest,WorldBossServiceTest test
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
Tests run: 652, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
vue-tsc --noEmit && vite build
✓ built
```

## 禁止范围检查

检查命令：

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
frontend/src/views/ItemCodexView.vue
```

说明：

```text
这些是前序阶段已有历史 diff，不是 4.7-C 新增修改。
4.7-C 未修改 BattleEngine、BattleRewardResolver、RewardService、WorldMapService、/api/items/catalog、ItemCatalogResponse、前端页面。
4.7-C 按计划修改 WorldBossService。
```

## 未完成事项

```text
WorldBossService.rewardTiers() / bestEligibleTier() 仍暂时读取 contribution_reward_json。
世界 Boss 档位展示仍返回旧 rewardJson。
reward.world-boss-tier.enabled 默认 false，线上默认仍走旧 rewardJson 链路。
world_boss_template.contribution_reward_json 未删除。
secret_realm_template.entry_cost_json 尚未迁移到 cost_rule。
```

## 下一阶段建议

建议下一步不要直接进入旧字段删除。

推荐进入：

```text
4.7-D：secret_realm_template.entry_cost_json -> cost_rule/cost_rule_item
```

原因：

```text
秘境奖励已完成 step 和 first_clear 两条奖励链路第一轮迁移。
秘境仍剩 entry_cost_json 作为稳定业务 JSON。
先补成本规则模型，再考虑秘境旧 JSON 降级和删除准备。
```
