# 阶段 4.7-H 执行计划：long_task_template.cost_json 长期任务成本规则化

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `long_task_template.cost_json` 第一轮迁移到 `cost_rule / cost_rule_item(owner_type=LONG_TASK)`，并让长期任务启动时优先用新成本规则扣费，缺失时 fallback 旧 `cost_json`。

**Architecture:** 复用 4.7-D/4.7-F 已落地的 `cost_rule/cost_rule_item`、`CostConsumeTargetCommand`、`CostRuleConsumeService` 和 `PlayerMapper.spendSpiritStone`。长期任务有 `durationTier` 动态缩放成本，本阶段新表承载基础成本，执行时由 `LongTaskService` 保持现有 `LongTaskPlan` 缩放逻辑，并将缩放倍率传入新 provider/service 生成本次实例成本。

**Tech Stack:** Java 17、Spring Boot、MyBatis-Plus、Flyway SQL、MySQL 8、JUnit 5、Mockito、AssertJ、Vue/Vite build 验证。

---

## 一、阶段 4.7-H 目标

本阶段只迁移：

```text
long_task_template.cost_json
-> cost_rule / cost_rule_item(owner_type = LONG_TASK)
```

阶段完成后：

```text
LongTaskService.start()
-> LongTaskPlan taskPlan(template, tier)
-> CostRuleConsumeService.consumeLongTask(playerId, template, tier cost numerator/denominator)
-> cost_rule/cost_rule_item(owner_type=LONG_TASK)
-> PlayerMapper.spendSpiritStone
```

如果新开关关闭、规则不存在或规则无有效目标，则继续 fallback：

```text
LongTaskCostParser.parse(plan.costJson())
-> PlayerMapper.spendSpiritStone(playerId, scaledSpiritStone)
```

## 二、当前 long_task_template.cost_json 分析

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

旧成本扣除逻辑：

```text
start(playerId, templateCode, durationTier)
-> LongTaskDurationTier.from(durationTier)
-> taskPlan(template, tier)
-> scaleCostJson(template.costJson, tier)
-> LongTaskCostParser.parse(plan.costJson)
-> PlayerMapper.spendSpiritStone(playerId, scaledSpiritStone)
-> player_long_task.cost_json = plan.costJson
```

真实 MySQL 8.4 当前数据：

```text
enabled long_task_template：26
cost_json JSON_TYPE=OBJECT：26
cost_json key 分布：
  spiritStone：24
空对象成本：2
```

当前不存在 ITEM 成本、RESOURCE 成本或其它 currency 成本。

## 三、本阶段范围

允许：

```text
新增 V79__long_task_cost_rule.sql。
复用 cost_rule / cost_rule_item 表。
新增 LongTaskCostRuleProvider。
扩展 CostRuleConsumeService.consumeLongTask(...)。
修改 LongTaskService.start() 成本扣除入口：
  新 cost_rule 优先
  Optional.empty() 时 fallback 旧 plan.costJson
补充测试。
新增结果文档和覆盖率 SQL。
更新路线文档。
```

禁止：

```text
不迁移 long_task_template.reward_json。
不修改 RewardService.grant(rewardJson) 行为。
不删除 long_task_template.cost_json。
不删除 LongTaskCostParser。
不删除 scaleCostJson。
不把 cost.long-task.enabled 默认改成 true。
不新增 cost_record。
不迁移 achievement_template.reward_json。
不迁移 sect_task_template 以外更多模块。
不修改 BattleEngine。
不修改 BattleRewardResolver。
不修改 WorldMapService。
不修改 WorldBossService。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
```

## 四、长期任务 durationTier 成本缩放策略

长期任务和宗门任务不同：启动长期任务时，成本会随 `durationTier` 缩放。

当前档位：

```text
BASIC：costNumerator=1，costDenominator=1
GARRISON：costNumerator=2，costDenominator=1
EXPEDITION：costNumerator=4，costDenominator=1
```

本阶段要求：

```text
cost_rule_item.quantity 存储模板基础成本。
LongTaskService.start() 继续先计算 LongTaskDurationTier。
新链路扣费时，对 cost_rule_item.quantity 按 tier costNumerator/costDenominator 缩放。
缩放公式沿用 LongTaskService.scaleLong：value=0 则 0，否则 Math.round(value * numerator / denominator)。
player_long_task.cost_json 继续写入 plan.costJson，保持前端和记录兼容。
```

不允许：

```text
直接按模板基础 quantity 扣费而忽略 durationTier。
把 durationTier 写入 cost_rule_item。
删除 plan.costJson 或 player_long_task.cost_json。
```

## 五、Flyway 回填策略

新增：

```text
backend/src/main/resources/db/migration/V79__long_task_cost_rule.sql
```

不建表，只回填：

```text
cost_rule(owner_type=LONG_TASK)
cost_rule_item(target_type=CURRENCY,target_code=SPIRIT_STONE)
game_config(cost.long-task.enabled=false)
```

`cost_rule` 映射：

```text
owner_type = LONG_TASK
owner_id = long_task_template.id
owner_code = long_task_template.code
name = long_task_template.name + '长期任务成本'
cost_mode = CONSUME_ALL
priority = long_task_template.id
enabled = 1
```

`cost_rule_item` 映射：

```text
target_type = CURRENCY
target_id = NULL
target_code = SPIRIT_STONE
quantity = cost_json.spiritStone
priority = 10
enabled = 1
```

回填规则：

```text
只处理 enabled=1 的 long_task_template。
只处理 cost_json 为 object 的模板。
只处理 spiritStone > 0 的模板。
只为还没有 LONG_TASK cost_rule 的 taskCode 创建规则。
只插入不存在的默认 cost_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新表数据。
不删除 long_task_template.cost_json。
```

ID 段：

```text
cost_rule.id：7900000000000000000 + ROW_NUMBER()
cost_rule_item.id：7910000000000000000 + ROW_NUMBER()
```

## 六、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/cost/service/LongTaskCostRuleProvider.java
backend/src/main/resources/db/migration/V79__long_task_cost_rule.sql
backend/src/test/java/com/xiuxian/game/cost/service/LongTaskCostRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceCostRuleTest.java
docs/phase-4-7-h-long-task-cost-rule-plan.md
docs/phase-4-7-h-implementation-result.md
docs/sql/phase-4-7-h-long-task-cost-rule-coverage-check.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/cost/service/CostRuleConsumeService.java
backend/src/main/java/com/xiuxian/game/longtask/service/LongTaskService.java
backend/src/test/java/com/xiuxian/game/cost/service/CostRuleConsumeServiceTest.java
backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 七、成本读取和执行切换策略

长期任务成本扣除顺序：

```text
cost.long-task.enabled=true
-> LONG_TASK cost_rule 存在且可转换为非空有效 targets
-> CostRuleConsumeService 按 durationTier 缩放后扣除 SPIRIT_STONE

否则：
-> LongTaskCostParser.parse(plan.costJson).spiritStone
-> PlayerMapper.spendSpiritStone
```

要求：

```text
开关默认 false。
新链路规则缺失时 fallback 旧 plan.costJson。
新链路查询异常时 fallback 旧 plan.costJson。
新链路余额不足时抛出旧错误文案：灵石不足，无法开始长期任务。
新链路余额不足时不能 fallback 旧 plan.costJson 二次尝试。
player_long_task.cost_json 仍保存 plan.costJson。
```

## 八、测试设计

### Task 1: LongTaskCostRuleProvider

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/cost/service/LongTaskCostRuleProviderTest.java
Create: backend/src/main/java/com/xiuxian/game/cost/service/LongTaskCostRuleProvider.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
enabled LONG_TASK cost_rule_item 转换为 CostConsumeTargetCommand。
传入 costNumerator/costDenominator 后 quantity 按 Math.round 缩放。
无 enabled rule 时返回空。
非法 target 或 quantity <= 0 被跳过。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=LongTaskCostRuleProviderTest test
```

预期：

```text
编译失败，找不到 LongTaskCostRuleProvider。
```

- [ ] Step 3: 实现 provider

实现要求：

```text
owner_type 固定 LONG_TASK。
按 owner_code 查 enabled cost_rule。
按 priority/id 读取 enabled cost_rule_item。
输出 CostConsumeTargetCommand。
costOwnerType/costOwnerId/costOwnerCode 使用 LONG_TASK / template.id / template.code。
sourceCostMode 使用 cost_rule.cost_mode，空值默认 CONSUME_ALL。
quantity = scale(item.quantity, costNumerator, costDenominator)。
quantity <= 0、空 targetCode、空 targetType 跳过并 warning。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=LongTaskCostRuleProviderTest test
```

### Task 2: CostRuleConsumeService.consumeLongTask

**Files:**

```text
Modify: backend/src/main/java/com/xiuxian/game/cost/service/CostRuleConsumeService.java
Modify: backend/src/test/java/com/xiuxian/game/cost/service/CostRuleConsumeServiceTest.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
cost.long-task.enabled=false 返回 Optional.empty。
开关 true + LONG_TASK rule 存在时扣缩放后的 SPIRIT_STONE。
长期任务灵石不足时抛出“灵石不足，无法开始长期任务”。
provider 查询异常时返回 Optional.empty 用于 fallback。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=CostRuleConsumeServiceTest test
```

预期：

```text
编译失败或测试失败，缺少 consumeLongTask。
```

- [ ] Step 3: 实现 service 扩展

实现要求：

```text
新增 CONFIG_LONG_TASK_ENABLED = "cost.long-task.enabled"。
构造函数注入 LongTaskCostRuleProvider。
consumeLongTask(playerId, template, costNumerator, costDenominator) 遵循 consumeSectTask 模式。
查询异常 warning + Optional.empty。
余额不足抛 BusinessException("灵石不足，无法开始长期任务")。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=CostRuleConsumeServiceTest test
```

### Task 3: LongTaskService 成本入口切换

**Files:**

```text
Create: backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceCostRuleTest.java
Modify: backend/src/main/java/com/xiuxian/game/longtask/service/LongTaskService.java
Modify: backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceTest.java
```

- [ ] Step 1: 写失败测试

测试点：

```text
新链路返回 summary 时 start 不读取旧 parser 扣费。
新链路 Optional.empty() 时 fallback 旧 plan.costJson。
新链路余额不足异常不 fallback 旧 plan.costJson。
EXPEDITION 档位调用 consumeLongTask 时传入 costNumerator=4,costDenominator=1。
player_long_task.cost_json 仍写入缩放后的 plan.costJson。
```

- [ ] Step 2: 执行 RED

```bash
cd backend
mvn -q -Dtest=LongTaskServiceCostRuleTest,LongTaskServiceTest test
```

预期：

```text
编译失败或测试失败，因为 LongTaskService 尚未注入 CostRuleConsumeService。
```

- [ ] Step 3: 实现 LongTaskService 切换

实现要求：

```text
构造函数新增 CostRuleConsumeService。
start() 中 taskPlan(template, tier) 后优先尝试 costRuleConsumeService.consumeLongTask(playerId, template, tier.costNumerator(), tier.costDenominator())。
Optional.empty() 时 fallback 旧 LongTaskCostParser.parse(plan.costJson) + PlayerMapper.spendSpiritStone。
不修改 taskPlan / scaleCostJson / scaleRewardJson。
不修改 claim() 奖励发放。
```

- [ ] Step 4: 执行 GREEN

```bash
cd backend
mvn -q -Dtest=LongTaskServiceCostRuleTest,LongTaskServiceTest test
```

### Task 4: Flyway 与覆盖率 SQL

**Files:**

```text
Create: backend/src/main/resources/db/migration/V79__long_task_cost_rule.sql
Create: docs/sql/phase-4-7-h-long-task-cost-rule-coverage-check.sql
```

- [ ] Step 1: 新增 Flyway

要求：

```text
不建表。
不修改 V76/V77/V78。
不使用 ON DUPLICATE KEY UPDATE。
只回填 owner_type=LONG_TASK。
```

- [ ] Step 2: 新增覆盖率 SQL

校验：

```text
enabled long_task_template 总数。
cost_json key 分布。
LONG_TASK cost_rule / cost_rule_item 数量。
legacy spiritStone 缺失覆盖。
unsupported enabled LONG_TASK cost target。
cost.long-task.enabled 当前值。
```

- [ ] Step 3: 真实 MySQL 8.4 Flyway 验证

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e "DROP DATABASE IF EXISTS xiuxian_game_phase47h_v79; CREATE DATABASE xiuxian_game_phase47h_v79 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47h_v79 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 180s mvn spring-boot:run
```

预期：

```text
Successfully applied 79 migrations ... now at version v79。
```

- [ ] Step 4: 执行覆盖率 SQL

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47h_v79 \
  < docs/sql/phase-4-7-h-long-task-cost-rule-coverage-check.sql
```

预期：

```text
LONG_TASK cost_rule = 24。
LONG_TASK cost_rule_item = 24。
legacy spiritStone 缺失覆盖 = 0。
cost.long-task.enabled=false。
```

### Task 5: 最终验证与文档

**Files:**

```text
Create: docs/phase-4-7-h-implementation-result.md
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
durationTier 缩放处理说明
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

## 九、验证方式

定向测试：

```bash
cd backend
mvn -q -Dtest=LongTaskCostRuleProviderTest,CostRuleConsumeServiceTest,LongTaskServiceCostRuleTest,LongTaskServiceTest test
```

真实 MySQL 8.4 Flyway：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47h_v79 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 180s mvn spring-boot:run
```

完整验证：

```bash
cd backend
mvn test

cd frontend
npm run build
```

## 十、风险点

```text
长期任务的成本会在启动时随 durationTier 缩放；如果新链路只按模板基础成本扣费，会破坏 GARRISON/EXPEDITION 行为。
player_long_task.cost_json 是任务实例快照，本阶段不能删除或停止写入。
LongTaskCostParser 仍是 fallback 和 plan.costJson 校验的迁移期脚手架。
cost.long-task.enabled 默认 false，线上默认不走新链路。
```

## 十一、完成后进入下一阶段的条件

```text
V79 在真实 MySQL 8.4 执行成功。
覆盖率 SQL 确认 LONG_TASK cost_rule 完整覆盖旧 cost_json.spiritStone。
LongTaskService.start 在新规则存在时可使用 CostRuleConsumeService。
新规则缺失、开关关闭或查询异常时可 fallback 旧 plan.costJson。
新链路余额不足不 fallback。
durationTier 缩放行为与旧逻辑一致。
不修改奖励链路和禁止范围。
mvn test 通过。
npm run build 通过。
docs/phase-4-7-h-implementation-result.md 已新增。
docs/xiuxian_next_phases_roadmap.md 已更新。
```
