# 阶段 4.7-G 执行计划：sect_task_template.reward_json 宗门任务奖励规则化

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `sect_task_template.reward_json` 第一轮迁移到 `reward_rule / reward_rule_item(owner_type=SECT_TASK)`，并让 `SectService.completeTask()` 的奖励发放优先尝试新规则，缺失时 fallback 旧 `reward_json`。

**Architecture:** 复用 4.5 已落地的 `reward_rule/reward_rule_item`、`RewardGrantTargetCommand`、`RewardRuleGrantService` 和 `RewardGrantExecutor`。本阶段只新增宗门任务奖励 provider、V78 回填和 `SectService` 奖励入口切换，不删除旧 JSON，不改变宗门任务成本链路。

**Tech Stack:** Java 17、Spring Boot、MyBatis-Plus、Flyway SQL、MySQL 8 `JSON_TABLE`、JUnit 5、Mockito、AssertJ、Vue/Vite build 验证。

---

## 一、阶段 4.7-G 目标

本阶段只迁移：

```text
sect_task_template.reward_json
-> reward_rule / reward_rule_item(owner_type = SECT_TASK)
```

阶段完成后：

```text
SectService.completeTask()
-> RewardRuleGrantService.grantSectTask()
-> SectTaskRewardRuleProvider
-> reward_rule/reward_rule_item(owner_type=SECT_TASK)
-> RewardGrantExecutor
```

如果新开关关闭、规则不存在或规则无有效目标，则继续 fallback：

```text
RewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", task.getCode())
```

## 二、当前 sect_task_template.reward_json 分析

当前表：

```text
sect_task_template
```

字段：

```text
id
code
name
task_type
cost_json
reward_json
contribution
enabled
created_at
updated_at
```

旧执行位置：

```text
backend/src/main/java/com/xiuxian/game/sect/service/SectService.java
```

旧奖励发放逻辑：

```text
completeTask()
-> consumeTaskCost(...)
-> RewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", task.getCode())
-> contribution / fund / goal / ranking 更新
```

真实 MySQL 8.4 当前数据：

```text
enabled sect_task_template：21
reward_json JSON_TYPE=OBJECT：21
reward_json key 分布：
  exp：21
  spiritStone：16
  items：19
items 展开行数：22
未匹配 enabled item_template 的 item code：0
```

当前 `reward_json` 只出现：

```text
exp
spiritStone
items[].code
items[].quantity
```

## 三、本阶段范围

允许：

```text
新增 V78__sect_task_reward_rule.sql。
复用 reward_rule / reward_rule_item 表。
新增 SectTaskRewardRuleProvider。
扩展 RewardRuleGrantService.grantSectTask(...)。
修改 SectService.completeTask() 奖励发放入口：
  新 reward_rule 优先
  Optional.empty() 时 fallback 旧 reward_json
补充测试。
新增结果文档和覆盖率 SQL。
更新路线文档。
```

禁止：

```text
不迁移 sect_task_template.cost_json（4.7-F 已第一轮迁移，本阶段不改）。
不修改 CostRuleConsumeService 行为。
不删除 sect_task_template.reward_json。
不删除旧 RewardService.grant(rewardJson) fallback。
不修改 RewardService.grant(rewardJson) 行为。
不默认开启 reward.sect-task.enabled。
不新增 reward_record 字段或表。
不迁移 long_task_template.reward_json。
不迁移 achievement_template.reward_json。
不迁移 sect task 以外模块。
不修改 BattleEngine。
不修改 BattleRewardResolver。
不修改 WorldMapService。
不修改 WorldBossService。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
```

## 四、Flyway 回填策略

新增：

```text
backend/src/main/resources/db/migration/V78__sect_task_reward_rule.sql
```

不建表，只回填：

```text
reward_rule(owner_type=SECT_TASK)
reward_rule_item(target_type=STAT,target_code=EXP)
reward_rule_item(target_type=CURRENCY,target_code=SPIRIT_STONE)
reward_rule_item(target_type=ITEM,target_code=item_template.code)
game_config(reward.sect-task.enabled=false)
```

`reward_rule` 映射：

```text
owner_type = SECT_TASK
owner_id = sect_task_template.id
owner_code = sect_task_template.code
name = sect_task_template.name + '任务奖励'
reward_mode = GRANT_ALL
priority = sect_task_template.id
enabled = 1
```

`reward_rule_item` 映射：

```text
reward_json.exp -> target_type=STAT,target_code=EXP,quantity_min=exp,quantity_max=exp,priority=10
reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE,quantity_min=spiritStone,quantity_max=spiritStone,priority=20
reward_json.items[] -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code),quantity_min=quantity,quantity_max=quantity,bind_type=BOUND,priority=100+ordinality
```

回填规则：

```text
只处理 enabled=1 的 sect_task_template。
只处理 reward_json 为 object 的模板。
只为还没有 SECT_TASK reward_rule 的 taskCode 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新表数据。
不删除 sect_task_template.reward_json。
```

ID 段：

```text
reward_rule.id：7800000000000000000 + ROW_NUMBER()
reward_rule_item.id：7810000000000000000 + ROW_NUMBER()
```

## 五、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/service/SectTaskRewardRuleProvider.java
backend/src/main/resources/db/migration/V78__sect_task_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/SectTaskRewardRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceSectTaskTest.java
backend/src/test/java/com/xiuxian/game/sect/service/SectServiceRewardRuleTest.java
docs/phase-4-7-g-sect-task-reward-rule-plan.md
docs/phase-4-7-g-implementation-result.md
docs/sql/phase-4-7-g-sect-task-reward-rule-coverage-check.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/java/com/xiuxian/game/sect/service/SectService.java
backend/src/test/java/com/xiuxian/game/sect/service/SectServiceTest.java
backend/src/test/java/com/xiuxian/game/sect/service/SectServiceCostRuleTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 六、奖励读取和执行切换策略

宗门任务奖励发放顺序：

```text
reward.sect-task.enabled=true
-> SECT_TASK reward_rule 存在且可转换为非空有效 targets
-> RewardGrantExecutor 发放奖励

否则：
-> sect_task_template.reward_json
-> RewardService.grant(rewardJson)
```

要求：

```text
开关默认 false。
新链路规则缺失时 fallback 旧 reward_json。
新链路异常时记录 warning 并 fallback 旧 reward_json。
旧 cost_json / cost_rule 成本扣除逻辑保持 4.7-F 状态。
宗门贡献、宗门资金、目标记录、排行榜更新逻辑保持不变。
```

## 七、测试设计

### Task 1: SectTaskRewardRuleProvider

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/reward/service/SectTaskRewardRuleProviderTest.java
Create: backend/src/main/java/com/xiuxian/game/reward/service/SectTaskRewardRuleProvider.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
convertsEnabledSectTaskRewardRuleItemsToGrantTargets
returnsEmptyWhenNoEnabledRuleExists
skipsInvalidRuleItemsAndUsesQuantityMinWhenMaxIsSmaller
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=SectTaskRewardRuleProviderTest test
```

预期：

```text
编译失败，找不到 SectTaskRewardRuleProvider。
```

- [ ] Step 3: 实现 provider

实现要求：

```text
owner_type 固定 SECT_TASK。
按 owner_code 查 enabled reward_rule。
按 priority/id 读取 enabled reward_rule_item。
输出 RewardGrantTargetCommand。
dropOwnerType/dropOwnerId/dropOwnerCode 使用 SECT_TASK / task.id / task.code。
sourceDropMode 使用 reward_rule.reward_mode，空值默认 GRANT_ALL。
quantity 使用 quantity_max；quantity_max < quantity_min 时使用 quantity_min。
空 targetCode 或 quantity <= 0 跳过并 warning。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=SectTaskRewardRuleProviderTest test
```

预期：

```text
测试通过。
```

### Task 2: RewardRuleGrantService.grantSectTask

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceSectTaskTest.java
Modify: backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
reward.sect-task.enabled=false 时返回 Optional.empty 且不调用 provider/executor。
开关 true 且 provider 返回 targets 时调用 RewardGrantExecutor.grant。
provider 返回空 targets 时返回 Optional.empty。
provider 或 executor 抛 RuntimeException 时返回 Optional.empty 用于 fallback。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=RewardRuleGrantServiceSectTaskTest test
```

预期：

```text
编译失败，找不到 grantSectTask 或构造参数不匹配。
```

- [ ] Step 3: 实现 service 扩展

实现要求：

```text
新增 CONFIG_SECT_TASK_ENABLED = "reward.sect-task.enabled"。
新增 SOURCE_TYPE_SECT_TASK = "SECT_TASK"。
构造函数注入 SectTaskRewardRuleProvider。
grantSectTask(playerId, template) 遵循现有 grantDailyTask 模式。
RewardGrantCommand.sourceType = SECT_TASK。
RewardGrantCommand.sourceId = template.code。
reason = "Sect task reward"。
异常时 warning + Optional.empty。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=RewardRuleGrantServiceSectTaskTest test
```

预期：

```text
测试通过。
```

### Task 3: SectService 奖励入口切换

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/sect/service/SectServiceRewardRuleTest.java
Modify: backend/src/main/java/com/xiuxian/game/sect/service/SectService.java
Modify: backend/src/test/java/com/xiuxian/game/sect/service/SectServiceTest.java
Modify: backend/src/test/java/com/xiuxian/game/sect/service/SectServiceCostRuleTest.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
RewardRuleGrantService 返回 summary 时 completeTask 使用新奖励，不调用 RewardService.grant。
RewardRuleGrantService 返回 Optional.empty 时 fallback 旧 RewardService.grant。
RewardRuleGrantService 抛异常时 fallback 旧 RewardService.grant。
成本链路仍调用 CostRuleConsumeService.consumeSectTask。
贡献/宗门资金/目标记录仍执行。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=SectServiceRewardRuleTest,SectServiceTest,SectServiceCostRuleTest test
```

预期：

```text
编译失败或新断言失败，因为 SectService 尚未注入 RewardRuleGrantService。
```

- [ ] Step 3: 实现 SectService 切换

实现要求：

```text
构造函数新增 RewardRuleGrantService。
新增 grantTaskReward(playerId, task) 私有方法。
completeTask 使用 grantTaskReward(...).orElseGet(() -> RewardService.grant(...))。
不修改成本扣除逻辑。
不修改贡献、宗门资金、goal、ranking、realtime 行为。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=SectServiceRewardRuleTest,SectServiceTest,SectServiceCostRuleTest test
```

预期：

```text
测试通过。
```

### Task 4: Flyway 与覆盖率 SQL

**Files:**

```text
Create: backend/src/main/resources/db/migration/V78__sect_task_reward_rule.sql
Create: docs/sql/phase-4-7-g-sect-task-reward-rule-coverage-check.sql
```

- [ ] Step 1: 新增 Flyway

要求：

```text
不建表。
不修改 V71/V77。
不使用 ON DUPLICATE KEY UPDATE。
使用 MySQL 8 JSON_TABLE。
只回填 owner_type=SECT_TASK。
```

- [ ] Step 2: 新增覆盖率 SQL

校验：

```text
enabled sect_task_template 总数。
reward_json key 分布。
SECT_TASK reward_rule / reward_rule_item 数量。
legacy exp/spiritStone/items 缺失覆盖。
未匹配 ITEM target_id。
unsupported enabled SECT_TASK reward target。
reward.sect-task.enabled 当前值。
```

- [ ] Step 3: 真实 MySQL 8.4 Flyway 验证

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e "DROP DATABASE IF EXISTS xiuxian_game_phase47g_v78; CREATE DATABASE xiuxian_game_phase47g_v78 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47g_v78 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 150s mvn spring-boot:run
```

预期：

```text
Successfully applied 78 migrations ... now at version v78。
```

- [ ] Step 4: 执行覆盖率 SQL

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47g_v78 \
  < docs/sql/phase-4-7-g-sect-task-reward-rule-coverage-check.sql
```

预期：

```text
SECT_TASK reward_rule = 21。
SECT_TASK reward_rule_item = 59。
legacy exp/spiritStone/items 缺失覆盖 = 0。
未匹配 ITEM target_id = 0。
reward.sect-task.enabled=false。
```

### Task 5: 最终验证与文档

**Files:**

```text
Create: docs/phase-4-7-g-implementation-result.md
Modify: docs/xiuxian_next_phases_roadmap.md
```

- [ ] Step 1: 完整后端测试

```bash
cd backend
mvn test
```

- [ ] Step 2: 前端 build

```bash
cd frontend
npm run build
```

- [ ] Step 3: 禁止范围 diff 检查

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

- [ ] Step 4: 格式检查

```bash
git diff --check
```

- [ ] Step 5: 写结果文档并更新路线

结果文档必须包含：

```text
本次修改文件
新增 Flyway 版本号
数据分布
DDL/回填说明
核心逻辑说明
兼容策略
fallback 策略
测试覆盖
真实 MySQL Flyway 验证
mvn test 结果
npm run build 结果
禁止范围是否有 diff
未完成事项
下一阶段建议
```

## 八、验证方式

定向测试：

```bash
cd backend
mvn -q -Dtest=SectTaskRewardRuleProviderTest,RewardRuleGrantServiceSectTaskTest,SectServiceRewardRuleTest,SectServiceTest,SectServiceCostRuleTest test
```

真实 MySQL 8.4 Flyway：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47g_v78 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 150s mvn spring-boot:run
```

完整验证：

```bash
cd backend
mvn test

cd frontend
npm run build
```

## 九、风险点

```text
RewardGrantExecutor 已支持 STAT/EXP、CURRENCY/SPIRIT_STONE、ITEM，但 reward_rule provider 的 trace 字段仍沿用 dropOwner/sourceDropMode 命名。
RewardRuleGrantService 异常 fallback 与既有 daily/secret/worldboss 模式一致；如果新链路部分写入后异常，依赖 @Transactional 回滚。
reward.sect-task.enabled 默认 false，线上默认不走新链路。
宗门任务 reward_json 本阶段不删除，后续必须在新链路默认开启并验证后再降级旧字段。
```

## 十、完成后进入下一阶段的条件

```text
V78 在真实 MySQL 8.4 执行成功。
覆盖率 SQL 确认 SECT_TASK reward_rule 完整覆盖旧 reward_json。
SectService.completeTask 在新规则存在时可使用 RewardGrantExecutor。
新规则缺失、开关关闭或异常时可 fallback 旧 RewardService.grant(rewardJson)。
不修改成本链路和禁止范围。
mvn test 通过。
npm run build 通过。
docs/phase-4-7-g-implementation-result.md 已新增。
docs/xiuxian_next_phases_roadmap.md 已更新。
```
