# 阶段 4.7-D 实现结果：secret_realm_template.entry_cost_json 入场成本规则化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/cost/entity/CostRule.java
backend/src/main/java/com/xiuxian/game/cost/entity/CostRuleItem.java
backend/src/main/java/com/xiuxian/game/cost/mapper/CostRuleMapper.java
backend/src/main/java/com/xiuxian/game/cost/mapper/CostRuleItemMapper.java
backend/src/main/java/com/xiuxian/game/cost/model/CostConsumeTargetCommand.java
backend/src/main/java/com/xiuxian/game/cost/model/CostConsumeSummary.java
backend/src/main/java/com/xiuxian/game/cost/service/SecretRealmEntryCostRuleProvider.java
backend/src/main/java/com/xiuxian/game/cost/service/CostRuleConsumeService.java
backend/src/main/resources/db/migration/V76__secret_realm_entry_cost_rule.sql
backend/src/test/java/com/xiuxian/game/cost/service/SecretRealmEntryCostRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/cost/service/CostRuleConsumeServiceTest.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceCostRuleTest.java
docs/phase-4-7-d-secret-realm-entry-cost-rule-plan.md
docs/phase-4-7-d-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceTest.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceRewardRuleTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V76__secret_realm_entry_cost_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
secret_realm_template.entry_cost_json
-> cost_rule / cost_rule_item(owner_type = SECRET_REALM_ENTRY)
```

本阶段不迁移：

```text
sect_task_template.cost_json
long_task_template.cost_json
secret_realm_template.drop_table_json（4.7-A 已做奖励第一轮）
secret_realm_template.first_clear_reward_json（4.7-B 已做奖励第一轮）
world_boss_template.contribution_reward_json（4.7-C 已做奖励第一轮）
```

本阶段不删除：

```text
secret_realm_template.entry_cost_json
旧 entry_cost_json fallback
PlayerMapper.spendSpiritStone 旧入口扣费路径
```

## Flyway 回填策略

新增表：

```text
cost_rule
cost_rule_item
```

`cost_rule` 字段：

```text
id
owner_type
owner_id
owner_code
name
cost_mode
condition_rule_group_id
priority
enabled
created_at
updated_at
```

`cost_rule_item` 字段：

```text
id
cost_rule_id
target_type
target_id
target_code
quantity
bind_type
condition_rule_group_id
priority
enabled
created_at
updated_at
```

新增配置开关：

```text
cost.secret-realm-entry.enabled=false
```

回填 `cost_rule`：

```text
owner_type = SECRET_REALM_ENTRY
owner_id = secret_realm_template.id
owner_code = secret_realm_template.code
name = secret_realm_template.name + '入场成本'
cost_mode = CONSUME_ALL
priority = secret_realm_template.id
enabled = 1
```

回填 `cost_rule_item`：

```text
entry_cost_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE,quantity=spiritStone
```

回填规则：

```text
只处理 enabled=1 的 secret_realm_template。
只处理 entry_cost_json 为 object 的模板。
只处理 spiritStone > 0 的模板。
只为还没有 SECRET_REALM_ENTRY cost_rule 的 realmCode 创建规则。
只插入不存在的默认 cost_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 secret_realm_template.entry_cost_json。
```

ID 段：

```text
cost_rule.id：7600000000000000000 + ROW_NUMBER()
cost_rule_item.id：7610000000000000000 + ROW_NUMBER()
```

## 核心逻辑说明

新增 `SecretRealmEntryCostRuleProvider`：

```text
读取 enabled cost_rule(owner_type=SECRET_REALM_ENTRY, owner_code=realmCode)。
读取 enabled cost_rule_item。
转换为 CostConsumeTargetCommand。
保留 costOwnerType/costOwnerId/costOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceCostMode。
跳过空 targetCode、quantity <= 0 的非法条目。
```

新增 `CostRuleConsumeService`：

```text
读取 game_config cost.secret-realm-entry.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时执行成本扣除。
CURRENCY/SPIRIT_STONE 调用 PlayerMapper.spendSpiritStone。
未知 targetType / 未知 currency / 非法 quantity 记录 warning 并跳过。
全部 targets 无有效成本时返回 Optional.empty()。
灵石不足时抛出 BusinessException("灵石不足，无法进入秘境")。
```

修改 `SecretRealmService.start()`：

```text
入场成本扣除优先尝试 CostRuleConsumeService.consumeSecretRealmEntry。
如果返回 Optional.empty()，fallback 旧 entry_cost_json + PlayerMapper.spendSpiritStone。
扣费仍发生在 consumeAttempt 和 PlayerSecretRun insert 之前。
扣费失败不会消耗探索次数，不会创建秘境 run。
成功后 SecretRealmResponse.messages 仍包含“消耗灵石 X”。
```

## 兼容策略

继续保留：

```text
secret_realm_template.entry_cost_json
SecretRealmService 旧 entrySpiritStoneCost(template)
旧 PlayerMapper.spendSpiritStone 入场扣费 fallback
```

临时兼容原因：

```text
4.7-D 只完成秘境入场成本第一轮迁移。
线上默认不能立即切换秘境入场成本执行链路。
cost_rule 尚未覆盖 sect_task_template.cost_json / long_task_template.cost_json。
成本消费记录 cost_record / cost_record_target 尚未建立。
```

删除条件：

```text
SECRET_REALM_ENTRY cost_rule 完整覆盖 secret_realm_template.entry_cost_json。
cost.secret-realm-entry.enabled 默认开启并线上验证稳定。
SecretRealmService.start() 不再 fallback 旧 entry_cost_json。
GM/配置侧不再写 secret_realm_template.entry_cost_json。
后续 cost_record / cost_record_target 或等价审计链路已建立，如业务需要审计成本消耗。
mvn test 和 npm run build 通过。
线上数据和接口验证完成。
```

## fallback 策略

秘境入场成本扣除顺序：

```text
cost.secret-realm-entry.enabled=true
-> SECRET_REALM_ENTRY cost_rule 存在且可转换为非空有效 targets
-> CostRuleConsumeService 扣除 SPIRIT_STONE

否则：
-> entry_cost_json.spiritStone
-> PlayerMapper.spendSpiritStone
```

注意：

```text
fallback 只属于迁移期脚手架。
entry_cost_json 不作为新成本规则主模型。
```

## TDD 过程

RED：

```bash
cd backend
mvn -q -Dtest=SecretRealmEntryCostRuleProviderTest,CostRuleConsumeServiceTest,SecretRealmServiceCostRuleTest test
```

预期失败：

```text
package com.xiuxian.game.cost.* does not exist
cannot find symbol: class CostRuleConsumeService
cannot find symbol: class CostConsumeTargetCommand
```

GREEN：

```bash
cd backend
mvn -q -Dtest=SecretRealmEntryCostRuleProviderTest,CostRuleConsumeServiceTest,SecretRealmServiceCostRuleTest,SecretRealmServiceTest,SecretRealmServiceRewardRuleTest test
```

结果：

```text
通过。
```

## 测试覆盖

新增 `SecretRealmEntryCostRuleProviderTest`：

```text
enabled SECRET_REALM_ENTRY cost_rule_item 转换为 CostConsumeTargetCommand。
无 enabled cost_rule 时返回空列表。
跳过空 targetCode。
跳过 quantity <= 0。
保留 sourceRuleId/sourceRuleItemId/sourceCostMode。
```

新增 `CostRuleConsumeServiceTest`：

```text
开关 false 返回 Optional.empty()。
CURRENCY/SPIRIT_STONE 调用 PlayerMapper.spendSpiritStone。
扣除成功返回“消耗灵石 X”。
扣除失败抛出“灵石不足，无法进入秘境”。
未知 targetType 被跳过。
未知 currency code 被跳过。
全部非法返回 Optional.empty()。
不依赖 RewardService，不写 reward_record。
```

新增 `SecretRealmServiceCostRuleTest`：

```text
cost_rule 新链路可用时 start() 使用 CostRuleConsumeService，不调用旧 playerMapper.spendSpiritStone。
新链路返回 Optional.empty() 时 fallback 旧 entry_cost_json。
新链路扣除失败时不 consumeAttempt、不 insert run。
```

补充既有测试：

```text
SecretRealmServiceTest 默认打桩 CostRuleConsumeService 返回 Optional.empty()，保持旧 entry_cost_json 行为稳定。
SecretRealmServiceRewardRuleTest 默认打桩 CostRuleConsumeService 返回 Optional.empty()，保持奖励规则测试聚焦奖励链路。
```

## 真实 MySQL Flyway 验证

验证环境：

```text
MySQL 8.4
数据库：xiuxian_game_phase47d_v76
Redis：127.0.0.1:6380
```

执行方式：

```bash
docker exec xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e \
"DROP DATABASE IF EXISTS xiuxian_game_phase47d_v76; CREATE DATABASE xiuxian_game_phase47d_v76 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47d_v76 \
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
Successfully applied 76 migrations to schema `xiuxian_game_phase47d_v76`, now at version v76
```

校验 SQL 结果：

```text
flyway_schema_history:
75 world boss tier reward rule success=1
76 secret realm entry cost rule success=1

cost_rule 表存在。
cost_rule_item 表存在。

cost_rule(owner_type=SECRET_REALM_ENTRY)：8
cost_rule_item for SECRET_REALM_ENTRY：8

target_type 分布：
CURRENCY/SPIRIT_STONE：8

cost.secret-realm-entry.enabled=false
```

## 验证命令和结果

后端全量测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 662, Failures: 0, Errors: 0, Skipped: 9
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

当前输出仍包含前序阶段历史 diff：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

说明：

```text
这些不是 4.7-D 新增修改。
4.7-D 未修改 BattleEngine、BattleRewardResolver、RewardService、WorldMapService、/api/items/catalog、ItemCatalogResponse、前端页面。
```

## 未完成事项

```text
cost.secret-realm-entry.enabled 默认 false，线上默认仍走旧 entry_cost_json 链路。
secret_realm_template.entry_cost_json 未删除。
cost_rule 目前只接入 SECRET_REALM_ENTRY。
sect_task_template.cost_json / long_task_template.cost_json 尚未迁移。
成本消费审计表 cost_record / cost_record_target 尚未建立。
```

## 下一阶段建议

建议下一步进入：

```text
4.7-E：秘境旧 JSON 降级与删除准备
```

或如果继续扩大 cost_rule 覆盖面：

```text
4.7-E：sect_task_template.cost_json -> cost_rule/cost_rule_item
```

推荐优先做秘境旧 JSON 降级准备：

```text
secret_realm_template.drop_table_json / first_clear_reward_json / entry_cost_json 均已有新表第一轮迁移。
下一步应先补覆盖率校验 SQL、deprecated 标记和删除条件文档，而不是立刻删除字段。
```
