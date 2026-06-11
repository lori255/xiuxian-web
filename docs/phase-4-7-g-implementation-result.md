# 阶段 4.7-G 实现结果：sect_task_template.reward_json 宗门任务奖励规则化

## 本次修改文件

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

## 新增 Flyway 版本号

```text
V78__sect_task_reward_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
sect_task_template.reward_json
-> reward_rule / reward_rule_item(owner_type = SECT_TASK)
```

本阶段不迁移：

```text
long_task_template.reward_json
long_task_template.cost_json
achievement_template.reward_json
其它任务或活动奖励 JSON
```

本阶段不删除：

```text
sect_task_template.reward_json
RewardService.grant(rewardJson) fallback
```

本阶段不改变：

```text
sect_task_template.cost_json（4.7-F 已第一轮迁移）
CostRuleConsumeService.consumeSectTask(...)
宗门任务贡献 / 宗门资金 / 目标记录 / 排行榜刷新逻辑
```

## sect_task_template.reward_json 数据分布

真实 MySQL 8.4 当前数据：

```text
enabled sect_task_template：21
reward_json JSON_TYPE=OBJECT：21
reward_json key 分布：
  exp：21
  items：19
  spiritStone：16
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

## Flyway 回填策略

新增配置开关：

```text
reward.sect-task.enabled=false
```

回填 `reward_rule`：

```text
owner_type = SECT_TASK
owner_id = sect_task_template.id
owner_code = sect_task_template.code
name = sect_task_template.name + '任务奖励'
reward_mode = GRANT_ALL
priority = sect_task_template.id
enabled = 1
```

回填 `reward_rule_item`：

```text
reward_json.exp -> target_type=STAT,target_code=EXP
reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
reward_json.items[] -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code),bind_type=BOUND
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

## 核心逻辑说明

新增 `SectTaskRewardRuleProvider`：

```text
读取 enabled reward_rule(owner_type=SECT_TASK, owner_code=taskCode)。
读取 enabled reward_rule_item。
转换为 RewardGrantTargetCommand。
保留 dropOwnerType/dropOwnerId/dropOwnerCode = SECT_TASK / task.id / task.code。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
跳过空 targetCode、quantity <= 0 的非法条目。
quantity_max < quantity_min 时按 quantity_min。
```

扩展 `RewardRuleGrantService`：

```text
新增 grantSectTask(playerId, template)。
读取 game_config reward.sect-task.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时构造 RewardGrantCommand。
sourceType = SECT_TASK。
sourceId = task.code。
reason = Sect task reward。
provider 或 executor 抛 RuntimeException 时 warning + Optional.empty()，由上层 fallback 旧 rewardJson。
```

修改 `SectService.completeTask()`：

```text
完成宗门任务时先调用 CostRuleConsumeService.consumeSectTask，保持 4.7-F 成本行为。
奖励发放优先尝试 RewardRuleGrantService.grantSectTask。
如果 Optional<RewardSummary> 存在，则不调用旧 RewardService.grant(rewardJson)。
如果 Optional.empty()，fallback 到旧 RewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", task.getCode())。
宗门贡献、宗门资金、goal、ranking、realtime 行为保持不变。
```

## 兼容策略

继续保留：

```text
sect_task_template.reward_json
RewardService.grant(rewardJson) fallback
```

临时存在原因：

```text
reward.sect-task.enabled 默认 false。
线上默认仍走旧 reward_json 链路。
GM/配置侧仍可能依赖旧字段。
宗门任务成本虽然已第一轮迁移，但 cost.sect-task.enabled 仍默认 false。
```

删除条件：

```text
SECT_TASK reward_rule / reward_rule_item 完整覆盖 sect_task_template.reward_json。
reward.sect-task.enabled 默认开启并完成线上验证。
SectService.completeTask 不再 fallback 旧 RewardService.grant(rewardJson)。
GM/配置侧不再写 sect_task_template.reward_json。
sect_task_template.cost_json 已完成默认切换并不再 fallback。
mvn test 和 npm run build 通过。
```

## fallback 策略

宗门任务奖励发放顺序：

```text
reward.sect-task.enabled=true
-> SECT_TASK reward_rule 存在且有有效 targets
-> RewardGrantExecutor 发放奖励

否则：
-> sect_task_template.reward_json
-> RewardService.grant(rewardJson)
```

fallback 只属于迁移期脚手架，不是最终架构。

## 覆盖率 SQL 执行结果

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47g_v78
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47g_v78 \
  < docs/sql/phase-4-7-g-sect-task-reward-rule-coverage-check.sql
```

结果：

```text
enabled sect_task_template：21
reward_json key 分布：exp 21，items 19，spiritStone 16
SECT_TASK reward_rule：21，enabled 21
SECT_TASK reward_rule_item：59，enabled 59
legacy exp 缺失覆盖：0
legacy spiritStone 缺失覆盖：0
legacy items 缺失覆盖：0
SECT_TASK ITEM target_id 未解析：0
unsupported enabled SECT_TASK reward target：0
reward.sect-task.enabled=false
```

## TDD 记录

RED：

```text
mvn -q -Dtest=SectTaskRewardRuleProviderTest test
失败原因：cannot find symbol SectTaskRewardRuleProvider。

mvn -q -Dtest=RewardRuleGrantServiceSectTaskTest test
失败原因：RewardRuleGrantService 构造参数不匹配，缺少 grantSectTask。

mvn -q -Dtest=SectServiceRewardRuleTest,SectServiceTest,SectServiceCostRuleTest test
失败原因：SectService 构造参数不匹配，尚未注入 RewardRuleGrantService。
```

GREEN：

```text
mvn -q -Dtest=SectTaskRewardRuleProviderTest test
通过。

mvn -q -Dtest=RewardRuleGrantServiceSectTaskTest test
通过。

mvn -q -Dtest=SectServiceRewardRuleTest,SectServiceTest,SectServiceCostRuleTest test
通过。

mvn -q -Dtest=SectTaskRewardRuleProviderTest,RewardRuleGrantServiceSectTaskTest,SectServiceRewardRuleTest,SectServiceTest,SectServiceCostRuleTest test
通过。
```

## 测试覆盖

新增/补充：

```text
SectTaskRewardRuleProviderTest
  - enabled SECT_TASK reward_rule_item 转换为 RewardGrantTargetCommand
  - 无 enabled rule 时返回空
  - 非法 rule item 被跳过
  - quantity_max < quantity_min 时使用 quantity_min

RewardRuleGrantServiceSectTaskTest
  - reward.sect-task.enabled=false 返回 Optional.empty()
  - 开关 true + provider targets 存在时调用 RewardGrantExecutor
  - provider targets 为空时返回 Optional.empty()
  - provider 抛异常时返回 Optional.empty()

SectServiceRewardRuleTest
  - 新链路返回 summary 时 completeTask 不调用旧 RewardService.grant
  - 新链路 Optional.empty() 时 fallback 旧 RewardService.grant
  - 成本链路仍调用 CostRuleConsumeService.consumeSectTask
  - 宗门贡献、宗门资金、目标记录仍执行

SectServiceTest / SectServiceCostRuleTest
  - 适配 SectService 新构造参数
  - 默认 mock grantSectTask 返回 Optional.empty()，保持旧测试走 fallback
```

## 真实 MySQL Flyway 验证

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47g_v78
```

执行命令：

```bash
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
timeout 180s mvn spring-boot:run
```

结果：

```text
Successfully applied 78 migrations ... now at version v78。
```

追加校验：

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version = '78';
```

结果：

```text
version=78，description=sect task reward rule，success=1。
```

## 禁止范围检查

4.7-G 禁止修改：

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

这些不是 4.7-G 的新增修改；4.7-G 实际代码改动集中在 `reward` 与 `sect` 模块。

## 验证命令和结果

后端：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 681, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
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
sect_task_template.reward_json 仍保留为迁移期 fallback。
reward.sect-task.enabled 仍默认 false，线上默认仍走旧奖励链路。
sect_task_template.cost_json 虽已第一轮规则化，但 cost.sect-task.enabled 仍默认 false。
long_task_template.reward_json / cost_json 仍未迁移。
achievement_template.reward_json 仍未迁移。
```

## 下一阶段建议

建议进入：

```text
4.7-H：long_task_template.cost_json -> cost_rule/cost_rule_item(owner_type=LONG_TASK)
```

边界建议：

```text
只迁移长任务成本。
新增 cost.long-task.enabled=false。
LongTaskService 成本扣除优先走 CostRuleConsumeService，缺失时 fallback 旧 cost_json。
不删除 long_task_template.cost_json。
不迁移 long_task_template.reward_json。
```
