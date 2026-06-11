# 阶段 4.7-F 执行计划：sect_task_template.cost_json 宗门任务成本规则化

## 一、阶段 4.7-F 目标

阶段 4.7-F 只迁移：

```text
sect_task_template.cost_json
-> cost_rule / cost_rule_item(owner_type = SECT_TASK)
```

本阶段只切换宗门任务“成本扣除”的新规则入口，不迁移宗门任务奖励。

阶段完成后：

```text
SectService.completeTask()
-> CostRuleConsumeService.consumeSectTask()
-> cost_rule/cost_rule_item(owner_type=SECT_TASK)
-> PlayerMapper.spendSpiritStone
```

如果新开关关闭、规则不存在或规则无有效目标，则继续 fallback 旧 `cost_json`。

## 二、当前 sect_task_template.cost_json 分析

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

旧成本扣除逻辑：

```text
completeTask()
-> markTaskCompleted(...)
-> spendTaskCost(playerId, task.getCostJson())
-> RewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", task.getCode())
```

`spendTaskCost(...)` 当前只读取：

```text
cost_json.spiritStone
```

并调用：

```text
PlayerMapper.spendSpiritStone(playerId, spiritStone)
```

真实 MySQL 8.4 当前数据：

```text
enabled sect_task_template：21
cost_json JSON_TYPE=OBJECT：21
cost_json key 分布：
  spiritStone：13
空对象成本：8
```

当前不存在 ITEM 成本或其它 currency/resource 成本。

## 三、本阶段范围

允许：

```text
新增 V77__sect_task_cost_rule.sql。
复用 cost_rule / cost_rule_item 表。
新增 SectTaskCostRuleProvider。
扩展 CostRuleConsumeService.consumeSectTask(...)。
修改 SectService.completeTask() 成本扣除入口：
  新 cost_rule 优先
  Optional.empty() 时 fallback 旧 cost_json
补充测试。
新增结果文档和覆盖率 SQL。
更新路线文档。
```

禁止：

```text
不迁移 sect_task_template.reward_json
不修改 RewardService.grant(rewardJson) 行为
不删除 sect_task_template.cost_json
不删除 SectService.spendTaskCost(...)
不把 cost.sect-task.enabled 默认改成 true
不新增 cost_record
不迁移 long_task_template.cost_json
不迁移 achievement_template.reward_json
不迁移 daily_task_template.condition_json
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 WorldBossService
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
```

## 四、Flyway 回填策略

新增：

```text
backend/src/main/resources/db/migration/V77__sect_task_cost_rule.sql
```

不建表，只回填：

```text
cost_rule(owner_type=SECT_TASK)
cost_rule_item(target_type=CURRENCY,target_code=SPIRIT_STONE)
game_config(cost.sect-task.enabled=false)
```

`cost_rule` 映射：

```text
owner_type = SECT_TASK
owner_id = sect_task_template.id
owner_code = sect_task_template.code
name = sect_task_template.name + '任务成本'
cost_mode = CONSUME_ALL
priority = sect_task_template.id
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
只处理 enabled=1 的 sect_task_template。
只处理 cost_json 为 object 的模板。
只处理 spiritStone > 0 的模板。
只为还没有 SECT_TASK cost_rule 的 taskCode 创建规则。
只插入不存在的默认 cost_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新表数据。
不删除 sect_task_template.cost_json。
```

ID 段：

```text
cost_rule.id：7700000000000000000 + ROW_NUMBER()
cost_rule_item.id：7710000000000000000 + ROW_NUMBER()
```

## 五、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/cost/service/SectTaskCostRuleProvider.java
backend/src/main/resources/db/migration/V77__sect_task_cost_rule.sql
backend/src/test/java/com/xiuxian/game/cost/service/SectTaskCostRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/sect/service/SectServiceCostRuleTest.java
docs/phase-4-7-f-sect-task-cost-rule-plan.md
docs/phase-4-7-f-implementation-result.md
docs/sql/phase-4-7-f-sect-task-cost-rule-coverage-check.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/cost/service/CostRuleConsumeService.java
backend/src/main/java/com/xiuxian/game/sect/service/SectService.java
backend/src/test/java/com/xiuxian/game/cost/service/CostRuleConsumeServiceTest.java
backend/src/test/java/com/xiuxian/game/sect/service/SectServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 六、来源读取和执行切换策略

宗门任务成本扣除顺序：

```text
cost.sect-task.enabled=true
-> SECT_TASK cost_rule 存在且可转换为非空有效 targets
-> CostRuleConsumeService 扣除 SPIRIT_STONE

否则：
-> sect_task_template.cost_json.spiritStone
-> PlayerMapper.spendSpiritStone
```

要求：

```text
开关默认 false。
新链路规则缺失时 fallback 旧 cost_json。
新链路余额不足时抛出旧错误文案：灵石不足，无法完成供奉。
不能在余额不足时 fallback 旧 cost_json 二次尝试。
旧 reward_json 发放仍保持 RewardService.grant。
```

## 七、测试设计

新增/补充测试：

```text
SectTaskCostRuleProviderTest
  - enabled SECT_TASK cost_rule_item 转换为 CostConsumeTargetCommand
  - 无 enabled rule 时返回空
  - 非法 item 被跳过

CostRuleConsumeServiceTest
  - cost.sect-task.enabled=false 返回 Optional.empty()
  - 开关 true + SECT_TASK rule 存在时扣 SPIRIT_STONE
  - 宗门任务灵石不足时抛出“灵石不足，无法完成供奉”

SectServiceCostRuleTest
  - 新链路返回 summary 时 completeTask 不读取旧 cost_json 扣费
  - 新链路 Optional.empty() 时 fallback 旧 cost_json
  - 新链路余额不足异常不 fallback 旧 cost_json
```

## 八、验证方式

定向测试：

```bash
cd backend
mvn -q -Dtest=SectTaskCostRuleProviderTest,CostRuleConsumeServiceTest,SectServiceCostRuleTest,SectServiceTest test
```

真实 MySQL 8.4 Flyway：

```text
新建验证库，启动后端让 V77 实际执行。
```

校验 SQL：

```text
docs/sql/phase-4-7-f-sect-task-cost-rule-coverage-check.sql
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
completeTask() 当前先 markTaskCompleted 再扣成本；本阶段不改事务顺序，只替换成本扣除入口。
cost_json 当前只含 spiritStone，后续如果出现 ITEM/RESOURCE 成本，需要扩展 CostRuleConsumeService。
sect_task_template.reward_json 未迁移，完成任务仍走旧 RewardService.grant。
cost.sect-task.enabled 默认 false，旧 JSON 仍是线上默认路径。
```

## 十、完成后进入下一阶段的条件

4.7-F 完成条件：

```text
V77 在真实 MySQL 8.4 执行成功。
SECT_TASK cost_rule/cost_rule_item 回填数量正确。
覆盖率 SQL 缺失项为 0，或已记录数据清理项。
开关 false 时旧 cost_json fallback 可用。
开关 true 且规则存在时新链路扣费可用。
mvn test 通过。
npm run build 通过。
禁止范围无非预期修改。
```

下一阶段建议：

```text
4.7-G：sect_task_template.reward_json -> reward_rule/reward_rule_item。
```
