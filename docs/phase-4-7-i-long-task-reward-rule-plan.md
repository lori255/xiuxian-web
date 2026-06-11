# 阶段 4.7-I 执行计划：long_task_template.reward_json 长期任务奖励规则化

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `long_task_template.reward_json` 第一轮迁移到 `reward_rule / reward_rule_item(owner_type=LONG_TASK)`，并让长期任务领取奖励时优先用新奖励规则发放，缺失时 fallback 旧 `player_long_task.reward_json`。

**Architecture:** 复用已落地的 `reward_rule/reward_rule_item`、`RewardGrantTargetCommand`、`RewardGrantCommand`、`RewardGrantExecutor` 和 `RewardRuleGrantService`。长期任务有 `durationTier` 动态缩放奖励，本阶段新表承载模板基础奖励，执行时由 `LongTaskService.claim()` 根据 `PlayerLongTask.durationTier` 传入奖励倍率，由新 provider 生成本次实例奖励。

**Tech Stack:** Java 17、Spring Boot、MyBatis-Plus、Flyway SQL、MySQL 8、JUnit 5、Mockito、AssertJ、Vue/Vite build 验证。

---

## 一、阶段 4.7-I 目标

本阶段只迁移：

```text
long_task_template.reward_json
-> reward_rule / reward_rule_item(owner_type = LONG_TASK)
```

阶段完成后：

```text
LongTaskService.claim()
-> RewardRuleGrantService.grantLongTask(playerId, template, task)
-> LongTaskRewardRuleProvider.targetsForLongTask(template, rewardNumerator, rewardDenominator)
-> RewardGrantExecutor.grant()
```

如果新开关关闭、规则不存在或规则无有效目标，则继续 fallback：

```text
RewardService.grant(playerId, task.rewardJson, "LONG_TASK", taskId)
```

## 二、当前 long_task_template.reward_json 分析

当前表：

```text
long_task_template
```

字段：

```text
id
code
name
task_type
duration_minutes
cost_json
reward_json
slot_type
enabled
created_at
updated_at
```

旧执行位置：

```text
backend/src/main/java/com/xiuxian/game/longtask/service/LongTaskService.java
```

旧奖励发放逻辑：

```text
start()
-> taskPlan(template, tier)
-> scaleRewardJson(template.rewardJson, tier)
-> player_long_task.reward_json = plan.rewardJson

claim()
-> RewardService.grant(playerId, task.rewardJson, "LONG_TASK", taskId)
```

真实 MySQL 8.4 当前数据：

```text
enabled long_task_template：26
reward_json JSON_TYPE=OBJECT：26
reward_json key 分布：
  exp：26
  items：25
  spiritStone：17
items 展开行数：36
未匹配 enabled item_template 的 item code：0
```

当前不存在除以下语义外的奖励：

```text
exp
spiritStone
items[].code
items[].quantity
```

## 三、本阶段范围

允许：

```text
新增 V80__long_task_reward_rule.sql。
复用 reward_rule / reward_rule_item 表。
新增 LongTaskRewardRuleProvider。
扩展 RewardRuleGrantService.grantLongTask(...)。
修改 LongTaskService.claim() 奖励发放入口：
  新 reward_rule 优先
  Optional.empty() 时 fallback 旧 task.rewardJson
补充测试。
新增结果文档和覆盖率 SQL。
更新路线文档。
```

禁止：

```text
不迁移 achievement_template.reward_json。
不迁移 long_task_template.cost_json（4.7-H 已完成第一轮迁移）。
不修改 RewardService.grant(rewardJson) 行为。
不删除 long_task_template.reward_json。
不删除 player_long_task.reward_json。
不删除 scaleRewardJson。
不把 reward.long-task.enabled 默认改成 true。
不修改 LongTaskService.start() 的 rewardJson 快照写入逻辑。
不修改 BattleEngine。
不修改 BattleRewardResolver。
不修改 WorldMapService。
不修改 WorldBossService。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
```

## 四、长期任务 durationTier 奖励缩放策略

长期任务奖励会随 `durationTier` 缩放。

当前档位：

```text
BASIC：rewardNumerator=1，rewardDenominator=1
GARRISON：rewardNumerator=215，rewardDenominator=100
EXPEDITION：rewardNumerator=460，rewardDenominator=100
```

本阶段要求：

```text
reward_rule_item.quantity_min/quantity_max 存储模板基础奖励。
LongTaskService.claim() 根据 task.durationTier 计算奖励倍率。
新链路发放时，对 reward_rule_item.quantity 按 tier rewardNumerator/rewardDenominator 缩放。
缩放公式沿用 LongTaskService.scalePositiveInt / scaleLong：
  STAT/CURRENCY：value=0 则 0，否则 Math.round(value * numerator / denominator)
  ITEM：Math.max(1, Math.round(value * numerator / denominator))
player_long_task.reward_json 继续保留并写入旧的缩放后 JSON，作为迁移期实例快照和 fallback。
```

不允许：

```text
直接按模板基础 quantity 发放而忽略 durationTier。
把 durationTier 写入 reward_rule_item。
删除 player_long_task.reward_json。
```

## 五、Flyway 回填策略

新增：

```text
backend/src/main/resources/db/migration/V80__long_task_reward_rule.sql
```

不建表，只回填：

```text
reward_rule(owner_type=LONG_TASK)
reward_rule_item(target_type=STAT/CURRENCY/ITEM)
game_config(reward.long-task.enabled=false)
```

`reward_rule` 映射：

```text
owner_type = LONG_TASK
owner_id = long_task_template.id
owner_code = long_task_template.code
name = long_task_template.name + '长期任务奖励'
reward_mode = GRANT_ALL
priority = long_task_template.id
enabled = 1
```

`reward_rule_item` 映射：

```text
reward_json.exp -> target_type=STAT,target_code=EXP
reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
reward_json.items[] -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code),bind_type=BOUND
quantity_min = quantity_max = 基础奖励数量
```

回填规则：

```text
只处理 enabled=1 的 long_task_template。
只处理 reward_json 为 object 的模板。
只为还没有 LONG_TASK reward_rule 的 taskCode 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新表数据。
不删除 long_task_template.reward_json。
```

ID 段：

```text
reward_rule.id：8000000000000000000 + ROW_NUMBER()
reward_rule_item.id：8010000000000000000 + ROW_NUMBER()
```

## 六、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/service/LongTaskRewardRuleProvider.java
backend/src/main/resources/db/migration/V80__long_task_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/LongTaskRewardRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceLongTaskTest.java
docs/phase-4-7-i-long-task-reward-rule-plan.md
docs/phase-4-7-i-implementation-result.md
docs/sql/phase-4-7-i-long-task-reward-rule-coverage-check.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/java/com/xiuxian/game/longtask/service/LongTaskService.java
backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 七、奖励读取和执行切换策略

长期任务领取奖励顺序：

```text
reward.long-task.enabled=true
-> LONG_TASK reward_rule 存在且可转换为非空有效 targets
-> RewardGrantExecutor 发放 scaled reward

否则：
-> task.rewardJson
-> RewardService.grant(rewardJson)
```

要求：

```text
开关默认 false。
新链路规则缺失时 fallback 旧 task.rewardJson。
新链路查询异常或 executor 异常时 fallback 旧 task.rewardJson。
新链路发放成功时不调用旧 RewardService.grant(rewardJson)。
goalService.recordAction、玩家资料刷新、realtime 行为保持不变。
```

## 八、测试设计

### Task 1: LongTaskRewardRuleProvider

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/reward/service/LongTaskRewardRuleProviderTest.java
Create: backend/src/main/java/com/xiuxian/game/reward/service/LongTaskRewardRuleProvider.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
enabled LONG_TASK reward_rule_item 转换为 RewardGrantTargetCommand。
传入 rewardNumerator/rewardDenominator 后 STAT/CURRENCY/ITEM quantity 正确缩放。
ITEM quantity 缩放后至少为 1。
无 enabled rule 时返回空。
非法 target 或 quantity <= 0 被跳过。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=LongTaskRewardRuleProviderTest test
```

预期：

```text
编译失败，找不到 LongTaskRewardRuleProvider。
```

- [ ] Step 3: 实现 provider

实现要求：

```text
owner_type 固定 LONG_TASK。
按 owner_code 查 enabled reward_rule。
按 priority/id 读取 enabled reward_rule_item。
输出 RewardGrantTargetCommand。
dropOwnerType/dropOwnerId/dropOwnerCode 使用 LONG_TASK / template.id / template.code。
sourceDropMode 使用 reward_rule.reward_mode，空值默认 GRANT_ALL。
quantity = scale(item.quantity, rewardNumerator, rewardDenominator)。
STAT/CURRENCY 允许 0 后跳过。
ITEM 最小为 1。
quantity <= 0、空 targetCode、空 targetType 跳过并 warning。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=LongTaskRewardRuleProviderTest test
```

### Task 2: RewardRuleGrantService long task

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceLongTaskTest.java
Modify: backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
reward.long-task.enabled=false 返回 Optional.empty()。
开关开启且 provider 有 targets 时调用 RewardGrantExecutor。
RewardGrantCommand.sourceType = LONG_TASK。
sourceId = player_long_task.id。
reason = Long task reward。
provider 空 targets 返回 Optional.empty()。
provider/executor 抛 RuntimeException 返回 Optional.empty() 供上层 fallback。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=RewardRuleGrantServiceLongTaskTest test
```

- [ ] Step 3: 实现 service

实现要求：

```text
新增 config reward.long-task.enabled。
新增 LongTaskRewardRuleProvider 注入。
新增 grantLongTask(playerId, template, task, rewardNumerator, rewardDenominator)。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=RewardRuleGrantServiceLongTaskTest test
```

### Task 3: LongTaskService.claim 接入

**Files:**

```text
Modify: backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceTest.java
Modify: backend/src/main/java/com/xiuxian/game/longtask/service/LongTaskService.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
新链路返回 RewardSummary 时，不调用旧 RewardService.grant。
新链路 Optional.empty() 时 fallback 旧 task.rewardJson。
新链路异常在 RewardRuleGrantService 内转换为 Optional.empty()，LongTaskService fallback。
EXPEDITION 传入 460/100 奖励倍率。
goalService.recordAction、realtime 行为保持。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=LongTaskServiceTest test
```

- [ ] Step 3: 实现接入

实现要求：

```text
LongTaskService 注入 RewardRuleGrantService。
claim() 在 markClaimed 成功后先调用 RewardRuleGrantService.grantLongTask。
根据 task.durationTier 计算 rewardNumerator/rewardDenominator。
Optional.empty() 时调用旧 RewardService.grant(playerId, task.rewardJson, "LONG_TASK", taskId)。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=LongTaskServiceTest test
```

### Task 4: Flyway 和覆盖 SQL

**Files:**

```text
Create: backend/src/main/resources/db/migration/V80__long_task_reward_rule.sql
Create: docs/sql/phase-4-7-i-long-task-reward-rule-coverage-check.sql
```

- [ ] Step 1: 确认版本号

```bash
cd backend
ls src/main/resources/db/migration | sort | tail -30
```

预期：

```text
V80 不存在。
```

- [ ] Step 2: 新增 V80

要求：

```text
不建表。
不修改 V79。
不使用 ON DUPLICATE KEY UPDATE。
只回填 LONG_TASK reward_rule/reward_rule_item。
reward.long-task.enabled 默认 false。
```

- [ ] Step 3: 新增覆盖 SQL

校验：

```text
enabled long_task_template 总数。
reward_json key 分布。
LONG_TASK reward_rule / reward_rule_item 数量。
legacy exp/spiritStone/items 缺失覆盖。
ITEM target_id 未解析。
unsupported target。
reward.long-task.enabled。
```

### Task 5: 验证

- [ ] Step 1: 定向测试

```bash
cd backend
mvn -q -Dtest=LongTaskRewardRuleProviderTest,RewardRuleGrantServiceLongTaskTest,LongTaskServiceTest test
```

- [ ] Step 2: 真实 MySQL Flyway

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e \
  "DROP DATABASE IF EXISTS xiuxian_game_phase47i_v80; CREATE DATABASE xiuxian_game_phase47i_v80 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 MYSQL_PORT=3307 MYSQL_DATABASE=xiuxian_game_phase47i_v80 \
MYSQL_USERNAME=root MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 REDIS_PORT=6380 REDIS_PASSWORD= REDIS_DATABASE=0 \
SERVER_PORT=0 timeout 180s mvn spring-boot:run
```

- [ ] Step 3: 覆盖 SQL

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47i_v80 \
  < docs/sql/phase-4-7-i-long-task-reward-rule-coverage-check.sql
```

预期：

```text
LONG_TASK reward_rule = 26
LONG_TASK reward_rule_item = exp 26 + spiritStone 17 + items 36 = 79
legacy exp/spiritStone/items 缺失覆盖 = 0
ITEM target_id 未解析 = 0
unsupported target = 0
reward.long-task.enabled=false
```

- [ ] Step 4: 全量验证

```bash
cd backend
mvn test

cd frontend
npm run build

git diff --check

git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

## 九、风险点

```text
长期任务新链路按当前 reward_rule 缩放发放；历史已开始任务仍保存 player_long_task.reward_json 作为 fallback 快照。
如果领取前规则被人工调整，开启新链路后可能与任务开始时的旧快照不完全一致。
本阶段不删除 player_long_task.reward_json，后续若要保证实例级规则快照，需要设计 reward_rule snapshot 或 player_long_task_reward 表。
reward.long-task.enabled 默认 false，线上默认仍走旧链路。
```

## 十、完成后进入下一阶段的条件

```text
V80 在真实 MySQL 8.4 执行成功。
覆盖 SQL 无缺失项和未解析 item。
长期任务领取新链路测试通过。
旧 fallback 测试通过。
mvn test 通过。
npm run build 通过。
结果文档写入 docs。
路线文档更新到 4.7-I 已完成。
```
