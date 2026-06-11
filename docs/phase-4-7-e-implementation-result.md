# 阶段 4.7-E 实现结果：秘境旧 JSON 降级与删除准备

## 本次修改文件

新增：

```text
backend/src/test/java/com/xiuxian/game/exploration/entity/SecretRealmTemplateTest.java
docs/phase-4-7-e-secret-realm-legacy-json-deprecation-plan.md
docs/phase-4-7-e-implementation-result.md
docs/sql/phase-4-7-e-secret-realm-legacy-json-coverage-check.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/exploration/entity/SecretRealmTemplate.java
backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
无。
```

4.7-E 只做旧 JSON 降级与删除准备，不改数据库结构。

## 核心逻辑说明

`SecretRealmTemplate`：

```text
entryCostJson 标记 @Deprecated(since = "4.7-E", forRemoval = true)。
dropTableJson 标记 @Deprecated(since = "4.7-E", forRemoval = true)。
firstClearRewardJson 标记 @Deprecated(since = "4.7-E", forRemoval = true)。
```

`SecretRealmService`：

```text
只补充迁移期注释。
说明 drop_table_json 的奖励已迁移，但步骤结构仍在旧 JSON。
说明 SECRET_REALM_STEP / SECRET_REALM_FIRST_CLEAR / SECRET_REALM_ENTRY fallback 删除条件。
未改变 start / advance / claim / battle finished 的执行逻辑。
```

覆盖率 SQL：

```text
新增 docs/sql/phase-4-7-e-secret-realm-legacy-json-coverage-check.sql。
用于校验秘境步骤奖励、首通奖励、入场成本是否被新 rule 表覆盖。
```

## 兼容策略

继续保留：

```text
secret_realm_template.drop_table_json
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
SecretRealmService 旧 rewardJson fallback
SecretRealmService 旧 entry_cost_json fallback
```

临时存在原因：

```text
reward.secret-realm-step.enabled 默认 false。
reward.secret-realm-first-clear.enabled 默认 false。
cost.secret-realm-entry.enabled 默认 false。
线上默认仍走旧链路。
drop_table_json 仍承载步骤结构，不只是奖励数据。
```

删除条件：

```text
SECRET_REALM_STEP reward_rule 完整覆盖 step.reward。
SECRET_REALM_FIRST_CLEAR reward_rule 完整覆盖 first_clear_reward_json。
SECRET_REALM_ENTRY cost_rule 完整覆盖 entry_cost_json。
三类新链路默认开启并完成线上验证。
SecretRealmService 不再 fallback 旧 RewardService.grant(rewardJson) 或 entry_cost_json。
drop_table_json 的 step/title/type/npcTemplateId 已迁移到 secret_realm_step 或等价结构化模型。
GM/配置侧不再写 secret_realm_template 三类旧 JSON。
mvn test 和 npm run build 通过。
```

## fallback 策略

4.7-E 未改变 fallback：

```text
步骤奖励：
reward.secret-realm-step.enabled=true 且规则存在 -> RewardGrantExecutor
否则 -> RewardService.grant(step.reward JSON)

首通奖励：
reward.secret-realm-first-clear.enabled=true 且规则存在 -> RewardGrantExecutor
否则 -> RewardService.grant(first_clear_reward_json)

入场成本：
cost.secret-realm-entry.enabled=true 且规则存在 -> CostRuleConsumeService
否则 -> entry_cost_json + PlayerMapper.spendSpiritStone
```

fallback 只属于迁移期脚手架，不是最终架构。

## 覆盖率 SQL 执行结果

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47d_v76
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47d_v76 \
  < docs/sql/phase-4-7-e-secret-realm-legacy-json-coverage-check.sql
```

结果：

```text
enabled secret_realm_template：8

drop_table_json 步骤结构仍在旧 JSON：
BATTLE：5
BOSS：8
EVENT：7
GATHER：7
TRAP：1

SECRET_REALM_STEP reward_rule：28
SECRET_REALM_STEP reward_rule_item：60
step.reward 缺失覆盖：无输出，缺失 0

SECRET_REALM_FIRST_CLEAR reward_rule：8
SECRET_REALM_FIRST_CLEAR reward_rule_item：24
first_clear_reward_json 缺失覆盖：无输出，缺失 0

SECRET_REALM_ENTRY cost_rule：8
SECRET_REALM_ENTRY cost_rule_item：8
entry_cost_json.spiritStone 缺失覆盖：无输出，缺失 0

秘境 reward_rule ITEM target_id 为空或关联不到 enabled item_template：无输出，缺失 0

开关：
cost.secret-realm-entry.enabled=false
reward.secret-realm-first-clear.enabled=false
reward.secret-realm-step.enabled=false
```

SQL 初次执行时发现 JSON_TABLE 字符串被 MySQL 判为 latin1，直接 `COLLATE utf8mb4_unicode_ci` 会报错。已修正为先 `CONVERT(... USING utf8mb4)` 再 COLLATE。

## 测试覆盖

新增测试：

```text
SecretRealmTemplateTest.legacyJsonFieldsAreMarkedAsMigrationResiduals
```

覆盖：

```text
dropTableJson / firstClearRewardJson / entryCostJson 均有 @Deprecated。
since = 4.7-E。
forRemoval = true。
```

TDD 过程：

```text
RED：mvn -q -Dtest=SecretRealmTemplateTest test
失败原因：旧 JSON 字段缺少 @Deprecated。

GREEN：给三个字段添加 @Deprecated 和迁移说明注释。
定向测试通过。
```

## 验证命令和结果

定向测试：

```bash
cd backend
mvn -q -Dtest=SecretRealmTemplateTest test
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
Tests run: 663, Failures: 0, Errors: 0, Skipped: 9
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

## 禁止范围是否有 diff

检查命令：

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

输出：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
backend/src/main/java/com/xiuxian/game/worldboss/service/WorldBossService.java
frontend/src/views/ItemCodexView.vue
```

说明：

```text
这些是前序阶段已有历史 diff，不是 4.7-E 新增修改。
4.7-E 未修改 BattleEngine / BattleRewardResolver / RewardService / WorldMapService / WorldBossService / /api/items/catalog / ItemCatalogResponse / 前端页面。
```

## 未完成事项

```text
secret_realm_template.drop_table_json 未删除。
secret_realm_template.first_clear_reward_json 未删除。
secret_realm_template.entry_cost_json 未删除。
三类秘境新链路开关仍默认 false。
SecretRealmService fallback 仍保留。
drop_table_json 的步骤结构尚未迁移到结构化表。
sect_task_template / long_task_template / achievement_template 的 reward_json / cost_json 尚未迁移。
```

## 下一阶段建议

优先二选一：

```text
4.7-F：sect_task_template.cost_json -> cost_rule/cost_rule_item。
```

或：

```text
单独规划 secret_realm_step 结构化，彻底替代 drop_table_json 的步骤结构。
```

如果继续推进“删除旧 JSON”的主线，建议先做 `secret_realm_step` 结构化；如果继续扩大 `cost_rule` 覆盖面，建议做宗门任务成本迁移。
