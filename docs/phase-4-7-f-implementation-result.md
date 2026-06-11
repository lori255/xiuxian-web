# 阶段 4.7-F 实现结果：sect_task_template.cost_json 宗门任务成本规则化

## 本次修改文件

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

## 新增 Flyway 版本号

```text
V77__sect_task_cost_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
sect_task_template.cost_json
-> cost_rule / cost_rule_item(owner_type = SECT_TASK)
```

本阶段不迁移：

```text
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
daily_task_template 其它 JSON
```

本阶段不删除：

```text
sect_task_template.cost_json
SectService.spendTaskCost(...)
旧 cost_json fallback
```

## sect_task_template.cost_json 数据分布

真实 MySQL 8.4 当前数据：

```text
enabled sect_task_template：21
cost_json JSON_TYPE=OBJECT：21
cost_json key 分布：
  spiritStone：13
空对象成本：8
```

当前没有 ITEM 成本、RESOURCE 成本或其它 currency 成本。

## Flyway 回填策略

新增配置开关：

```text
cost.sect-task.enabled=false
```

回填 `cost_rule`：

```text
owner_type = SECT_TASK
owner_id = sect_task_template.id
owner_code = sect_task_template.code
name = sect_task_template.name + '任务成本'
cost_mode = CONSUME_ALL
priority = sect_task_template.id
enabled = 1
```

回填 `cost_rule_item`：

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

## 核心逻辑说明

新增 `SectTaskCostRuleProvider`：

```text
读取 enabled cost_rule(owner_type=SECT_TASK, owner_code=taskCode)。
读取 enabled cost_rule_item。
转换为 CostConsumeTargetCommand。
保留 costOwnerType/costOwnerId/costOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceCostMode。
跳过空 targetCode、quantity <= 0 的非法条目。
```

扩展 `CostRuleConsumeService`：

```text
新增 consumeSectTask(playerId, task)。
读取 game_config cost.sect-task.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时执行成本扣除。
CURRENCY/SPIRIT_STONE 调用 PlayerMapper.spendSpiritStone。
未知 targetType / 未知 currency / 非法 quantity 记录 warning 并跳过。
全部 targets 无有效成本时返回 Optional.empty()。
灵石不足时抛出 BusinessException("灵石不足，无法完成供奉")。
```

修改 `SectService.completeTask()`：

```text
完成宗门任务时先调用 CostRuleConsumeService.consumeSectTask。
如果 Optional<CostConsumeSummary> 存在，则不再读取旧 cost_json 扣费。
如果 Optional.empty()，fallback 到旧 spendTaskCost。
如果新链路抛出余额不足异常，不 fallback 到旧 cost_json 二次扣费。
任务奖励仍保持 RewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", task.getCode())。
```

## 兼容策略

继续保留：

```text
sect_task_template.cost_json
SectService.spendTaskCost(...)
旧 cost_json fallback
```

临时存在原因：

```text
cost.sect-task.enabled 默认 false。
线上默认仍走旧 cost_json 链路。
本阶段只迁移成本，不迁移 sect_task_template.reward_json。
GM/配置侧仍可能依赖旧字段。
```

删除条件：

```text
SECT_TASK cost_rule / cost_rule_item 完整覆盖 sect_task_template.cost_json。
cost.sect-task.enabled 默认开启并完成线上验证。
SectService.completeTask 不再 fallback 旧 spendTaskCost。
GM/配置侧不再写 sect_task_template.cost_json。
sect_task_template.reward_json 已完成独立规则化迁移并稳定。
mvn test 和 npm run build 通过。
```

## fallback 策略

宗门任务成本扣除顺序：

```text
cost.sect-task.enabled=true
-> SECT_TASK cost_rule 存在且有有效目标
-> CostRuleConsumeService 扣除 SPIRIT_STONE

否则：
-> sect_task_template.cost_json.spiritStone
-> PlayerMapper.spendSpiritStone
```

fallback 只属于迁移期脚手架，不是最终架构。

## 覆盖率 SQL 执行结果

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47f_v77
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47f_v77 \
  < docs/sql/phase-4-7-f-sect-task-cost-rule-coverage-check.sql
```

结果：

```text
enabled sect_task_template：21
cost_json key 分布：spiritStone 13
SECT_TASK cost_rule：13，enabled 13
SECT_TASK cost_rule_item：13，enabled 13
legacy spiritStone 缺失覆盖：0
unsupported enabled SECT_TASK cost target：0
cost.sect-task.enabled=false
```

## 测试覆盖

新增/补充：

```text
SectTaskCostRuleProviderTest
  - enabled SECT_TASK cost_rule_item 转换为 CostConsumeTargetCommand
  - 无 enabled rule 时返回空
  - 非法 rule item 被跳过

CostRuleConsumeServiceTest
  - cost.sect-task.enabled=false 返回 Optional.empty()
  - 开关 true + SECT_TASK rule 存在时扣 SPIRIT_STONE
  - 宗门任务灵石不足时抛出“灵石不足，无法完成供奉”

SectServiceCostRuleTest
  - 新链路返回 summary 时 completeTask 不读取旧 cost_json 扣费
  - 新链路 Optional.empty() 时 fallback 旧 cost_json
  - 新链路余额不足异常不 fallback 旧 cost_json

SectServiceTest
  - 适配 SectService 新构造参数
  - 默认 mock consumeSectTask 返回 Optional.empty()，保持旧测试走 fallback
```

定向测试：

```bash
cd backend
mvn -q -Dtest=SectTaskCostRuleProviderTest,CostRuleConsumeServiceTest,SectServiceCostRuleTest,SectServiceTest test
```

结果：

```text
通过。
```

## 真实 MySQL Flyway 验证

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47f_v77
```

执行命令：

```bash
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47f_v77 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 150s mvn spring-boot:run
```

结果：

```text
Successfully applied 77 migrations ... now at version v77。
```

追加校验：

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version = '77';
```

结果：

```text
version=77，description=sect task cost rule，success=1。
```

## 禁止范围检查

4.7-F 禁止修改：

```text
BattleEngine
BattleRewardResolver
WorldMapService
WorldBossService
RewardService
/api/items/catalog
ItemCatalogResponse
前端页面
```

本阶段计划内修改不包含上述文件。

当前工作树执行禁止范围 diff 检查时，仍能看到历史阶段遗留差异：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
backend/src/main/java/com/xiuxian/game/worldboss/service/WorldBossService.java
frontend/src/views/ItemCodexView.vue
```

这些不是 4.7-F 的新增修改；4.7-F 实际代码改动集中在 `cost` 与 `sect` 模块。

## 验证命令和结果

后端：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 672, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
```

前端：

```bash
cd frontend
npm run build
```

结果：

```text
成功。
```

格式检查：

```bash
git diff --check
```

结果：

```text
无输出。
```

## 未完成事项

```text
sect_task_template.reward_json 仍未迁移。
sect_task_template.cost_json 仍保留为迁移期 fallback。
cost.sect-task.enabled 仍默认 false，线上默认仍走旧成本链路。
宗门任务成本只支持 CURRENCY/SPIRIT_STONE；后续若出现 ITEM/RESOURCE 成本，需要先扩展 CostRuleConsumeService。
```

## 下一阶段建议

建议进入：

```text
4.7-G：sect_task_template.reward_json -> reward_rule/reward_rule_item(owner_type=SECT_TASK)
```

边界建议：

```text
只迁移宗门任务奖励。
新增 reward.sect-task.enabled=false。
SectService.completeTask 奖励发放优先走 RewardRuleGrantService，缺失时 fallback RewardService.grant(rewardJson)。
不删除 sect_task_template.reward_json。
不默认开启 cost.sect-task.enabled。
```
