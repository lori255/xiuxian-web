# 阶段 4.7-H 实现结果：long_task_template.cost_json 长期任务成本规则化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/cost/service/LongTaskCostRuleProvider.java
backend/src/main/resources/db/migration/V79__long_task_cost_rule.sql
backend/src/test/java/com/xiuxian/game/cost/service/LongTaskCostRuleProviderTest.java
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

## 新增 Flyway 版本号

```text
V79__long_task_cost_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
long_task_template.cost_json
-> cost_rule / cost_rule_item(owner_type = LONG_TASK)
```

本阶段不迁移：

```text
long_task_template.reward_json
achievement_template.reward_json
其它任务或活动奖励 JSON
```

本阶段不删除：

```text
long_task_template.cost_json
LongTaskCostParser
LongTaskService.scaleCostJson
```

## long_task_template.cost_json 数据分布

真实 MySQL 8.4 当前数据：

```text
enabled long_task_template：26
cost_json key 分布：
  spiritStone：24
空对象成本：2
```

当前长期任务成本只出现：

```text
spiritStone
```

## Flyway 回填策略

新增配置开关：

```text
cost.long-task.enabled=false
```

回填 `cost_rule`：

```text
owner_type = LONG_TASK
owner_id = long_task_template.id
owner_code = long_task_template.code
name = long_task_template.name + '长期任务成本'
cost_mode = CONSUME_ALL
priority = long_task_template.id
enabled = 1
```

回填 `cost_rule_item`：

```text
cost_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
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

## 核心逻辑说明

新增 `LongTaskCostRuleProvider`：

```text
读取 enabled cost_rule(owner_type=LONG_TASK, owner_code=taskCode)。
读取 enabled cost_rule_item。
转换为 CostConsumeTargetCommand。
保留 costOwnerType/costOwnerId/costOwnerCode = LONG_TASK / task.id / task.code。
保留 sourceRuleId/sourceRuleItemId/sourceCostMode。
跳过空 targetCode、空 targetType、quantity <= 0 的非法条目。
```

长期任务有 `durationTier` 成本缩放：

```text
BASIC：1/1
GARRISON：2/1
EXPEDITION：4/1
```

新 provider 按传入的 `costNumerator / costDenominator` 对基础成本缩放：

```text
quantity = Math.round(cost_rule_item.quantity * costNumerator / costDenominator)
```

扩展 `CostRuleConsumeService`：

```text
新增 consumeLongTask(playerId, template, costNumerator, costDenominator)。
读取 game_config cost.long-task.enabled。
开关为 false 时返回 Optional.empty()。
provider 查询异常时 warning + Optional.empty()，由上层 fallback 旧 plan.costJson。
存在有效 targets 时复用 consumeTargets 扣除 SPIRIT_STONE。
余额不足时抛出 BusinessException("灵石不足，无法开始长期任务")，不 fallback。
```

修改 `LongTaskService.start()`：

```text
继续先生成 LongTaskPlan，保持 durationTier 对 costJson/rewardJson 的现有缩放。
优先调用 CostRuleConsumeService.consumeLongTask。
如果 Optional<CostConsumeSummary> 存在，则不走旧 LongTaskCostParser + PlayerMapper.spendSpiritStone。
如果 Optional.empty()，fallback 到旧 plan.costJson 扣费。
player_long_task.cost_json 仍保存缩放后的 plan.costJson。
claim() 奖励发放路径未修改。
```

## 兼容策略

继续保留：

```text
long_task_template.cost_json
LongTaskCostParser
LongTaskService.scaleCostJson
旧 plan.costJson 扣费 fallback
```

临时存在原因：

```text
cost.long-task.enabled 默认 false。
线上默认仍走旧 cost_json 链路。
GM/配置侧仍可能依赖旧字段。
长期任务 reward_json 尚未规则化。
```

删除条件：

```text
LONG_TASK cost_rule / cost_rule_item 完整覆盖 long_task_template.cost_json。
cost.long-task.enabled 默认开启并完成线上验证。
LongTaskService.start 不再 fallback 旧 plan.costJson 扣费。
GM/配置侧不再写 long_task_template.cost_json。
long_task_template.reward_json 已完成独立规则化迁移并稳定。
mvn test 和 npm run build 通过。
```

## fallback 策略

长期任务成本扣除顺序：

```text
cost.long-task.enabled=true
-> LONG_TASK cost_rule 存在且有有效 targets
-> 按 durationTier 缩放后扣除 SPIRIT_STONE

否则：
-> LongTaskCostParser.parse(plan.costJson)
-> PlayerMapper.spendSpiritStone
```

fallback 只属于迁移期脚手架，不是最终架构。

## 覆盖率 SQL 执行结果

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47h_v79
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47h_v79 \
  < docs/sql/phase-4-7-h-long-task-cost-rule-coverage-check.sql
```

结果：

```text
enabled long_task_template：26
cost_json key 分布：spiritStone 24
LONG_TASK cost_rule：24，enabled 24
LONG_TASK cost_rule_item：24，enabled 24
legacy spiritStone 缺失覆盖：0
unsupported enabled LONG_TASK cost target：0
cost.long-task.enabled=false
```

## TDD 记录

RED：

```text
mvn -q -Dtest=LongTaskCostRuleProviderTest test
失败原因：cannot find symbol LongTaskCostRuleProvider。

mvn -q -Dtest=CostRuleConsumeServiceTest test
失败原因：CostRuleConsumeService 构造器缺少 LongTaskCostRuleProvider，consumeLongTask 不存在。

mvn -q -Dtest=LongTaskServiceTest test
失败原因：LongTaskService 构造器缺少 CostRuleConsumeService。
```

GREEN：

```text
mvn -q -Dtest=LongTaskCostRuleProviderTest,CostRuleConsumeServiceTest,LongTaskServiceTest test
通过。
```

## 测试覆盖

新增/扩展测试覆盖：

```text
LongTaskCostRuleProviderTest
- enabled LONG_TASK cost_rule_item 转换为 CostConsumeTargetCommand
- quantity 按 durationTier 成本倍率缩放
- 无 enabled rule 返回空
- 非法 target / quantity <= 0 被跳过

CostRuleConsumeServiceTest
- cost.long-task.enabled=false 返回 Optional.empty()
- 新规则存在时扣除缩放后的 SPIRIT_STONE
- 余额不足抛出长期任务旧错误文案
- provider 异常返回 Optional.empty() 供上层 fallback

LongTaskServiceTest
- 新成本规则可用时不调用旧 playerMapper.spendSpiritStone fallback
- EXPEDITION 传入 4/1 成本倍率
- 规则链路余额不足时不 fallback
- player_long_task.cost_json 仍保存缩放后的 plan.costJson
- 旧 Optional.empty() fallback 行为保持
```

## 真实 MySQL Flyway 验证

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47h_v79
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e \
  "DROP DATABASE IF EXISTS xiuxian_game_phase47h_v79; CREATE DATABASE xiuxian_game_phase47h_v79 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 MYSQL_PORT=3307 MYSQL_DATABASE=xiuxian_game_phase47h_v79 \
MYSQL_USERNAME=root MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 REDIS_PORT=6380 REDIS_PASSWORD= REDIS_DATABASE=0 \
SERVER_PORT=0 timeout 180s mvn spring-boot:run
```

结果：

```text
Flyway successfully applied 79 migrations。
当前版本：79 long task cost rule。
```

补充查询：

```text
LONG_TASK cost_rule：24
LONG_TASK cost_rule_item：24
target_type 分布：CURRENCY 24
cost.long-task.enabled=false
```

MySQL 8.4 输出了历史迁移中的 `VALUES()` deprecated warning，不是 V79 新增问题。

## 验证命令和结果

```bash
cd backend
mvn -q -Dtest=LongTaskCostRuleProviderTest,CostRuleConsumeServiceTest,LongTaskServiceTest test
```

结果：

```text
通过。
```

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 691, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

```bash
cd frontend
npm run build
```

结果：

```text
vue-tsc --noEmit && vite build
built successfully
```

```bash
git diff --check
```

结果：

```text
通过，无 whitespace error。
```

禁止范围 diff：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

这些是本阶段开始前已存在的历史 diff；4.7-H 未修改禁止范围文件。

## 未完成事项

```text
cost.long-task.enabled 仍默认 false，线上默认仍走旧 long_task_template.cost_json。
long_task_template.cost_json 未删除。
LongTaskCostParser / scaleCostJson 未删除。
long_task_template.reward_json 尚未迁移。
长期任务 reward_record 仍由后续 reward_rule 切换阶段处理。
```

## 下一阶段建议

建议进入：

```text
4.7-I：long_task_template.reward_json -> reward_rule / reward_rule_item(owner_type = LONG_TASK)
```

建议边界：

```text
只迁移长期任务领取奖励。
新增 reward.long-task.enabled=false。
claim() 奖励优先走 RewardRuleGrantService，Optional.empty() fallback 旧 RewardService.grant(rewardJson)。
继续保留 player_long_task.reward_json 的缩放后实例快照。
不删除 long_task_template.reward_json。
不修改前端页面。
```
