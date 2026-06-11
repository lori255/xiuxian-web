# 阶段 4.7-I 实现结果：long_task_template.reward_json 长期任务奖励规则化

## 本次修改文件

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
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceSectTaskTest.java
backend/src/test/java/com/xiuxian/game/longtask/service/LongTaskServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V80__long_task_reward_rule.sql
```

## 迁移范围

本阶段只迁移：

```text
long_task_template.reward_json
-> reward_rule / reward_rule_item(owner_type = LONG_TASK)
```

本阶段不迁移：

```text
achievement_template.reward_json
其它任务或活动奖励 JSON
```

本阶段不删除：

```text
long_task_template.reward_json
player_long_task.reward_json
LongTaskService.scaleRewardJson
RewardService.grant(rewardJson) fallback
```

## long_task_template.reward_json 数据分布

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

当前长期任务奖励只出现：

```text
exp
spiritStone
items[].code
items[].quantity
```

## Flyway 回填策略

新增配置开关：

```text
reward.long-task.enabled=false
```

回填 `reward_rule`：

```text
owner_type = LONG_TASK
owner_id = long_task_template.id
owner_code = long_task_template.code
name = long_task_template.name + '长期任务奖励'
reward_mode = GRANT_ALL
priority = long_task_template.id
enabled = 1
```

回填 `reward_rule_item`：

```text
reward_json.exp -> target_type=STAT,target_code=EXP
reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
reward_json.items[] -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code),bind_type=BOUND
quantity_min = quantity_max = 模板基础奖励数量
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

## 核心逻辑说明

新增 `LongTaskRewardRuleProvider`：

```text
读取 enabled reward_rule(owner_type=LONG_TASK, owner_code=taskCode)。
读取 enabled reward_rule_item。
转换为 RewardGrantTargetCommand。
保留 dropOwnerType/dropOwnerId/dropOwnerCode = LONG_TASK / template.id / template.code。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
跳过空 target、quantity <= 0 的非法条目。
```

长期任务奖励有 `durationTier` 缩放：

```text
BASIC：1/1
GARRISON：215/100
EXPEDITION：460/100
```

新 provider 按传入的 `rewardNumerator / rewardDenominator` 对基础奖励缩放：

```text
STAT/CURRENCY：Math.round(quantity * rewardNumerator / rewardDenominator)
ITEM：Math.max(1, Math.round(quantity * rewardNumerator / rewardDenominator))
```

扩展 `RewardRuleGrantService`：

```text
新增 grantLongTask(playerId, template, task, rewardNumerator, rewardDenominator)。
读取 game_config reward.long-task.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时构造 RewardGrantCommand。
sourceType = LONG_TASK。
sourceId = player_long_task.id。
reason = Long task reward。
provider 或 executor 抛 RuntimeException 时 warning + Optional.empty()，由上层 fallback 旧 rewardJson。
```

修改 `LongTaskService.claim()`：

```text
markClaimed 成功后先调用 RewardRuleGrantService.grantLongTask。
根据 player_long_task.durationTier 传入 rewardNumerator/rewardDenominator。
如果 Optional<RewardSummary> 存在，则不调用旧 RewardService.grant(rewardJson)。
如果 Optional.empty()，fallback 到旧 RewardService.grant(playerId, task.rewardJson, "LONG_TASK", taskId)。
goalService.recordAction、玩家资料刷新、realtime 行为保持不变。
```

## 兼容策略

继续保留：

```text
long_task_template.reward_json
player_long_task.reward_json
LongTaskService.scaleRewardJson
RewardService.grant(rewardJson) fallback
```

临时存在原因：

```text
reward.long-task.enabled 默认 false。
线上默认仍走旧 player_long_task.reward_json 链路。
GM/配置侧仍可能依赖旧字段。
player_long_task.reward_json 仍是长期任务实例奖励快照。
```

删除条件：

```text
LONG_TASK reward_rule / reward_rule_item 完整覆盖 long_task_template.reward_json。
reward.long-task.enabled 默认开启并完成线上验证。
LongTaskService.claim 不再 fallback 旧 RewardService.grant(rewardJson)。
GM/配置侧不再写 long_task_template.reward_json。
已设计并落地长期任务实例级 reward_rule snapshot 或确认不再需要 player_long_task.reward_json。
mvn test 和 npm run build 通过。
```

## fallback 策略

长期任务领取奖励顺序：

```text
reward.long-task.enabled=true
-> LONG_TASK reward_rule 存在且有有效 targets
-> RewardGrantExecutor 发放按 durationTier 缩放后的奖励

否则：
-> player_long_task.reward_json
-> RewardService.grant(rewardJson)
```

fallback 只属于迁移期脚手架，不是最终架构。

## 覆盖率 SQL 执行结果

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47i_v80
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47i_v80 \
  < docs/sql/phase-4-7-i-long-task-reward-rule-coverage-check.sql
```

结果：

```text
enabled long_task_template：26
reward_json key 分布：exp 26，items 25，spiritStone 17
LONG_TASK reward_rule：26，enabled 26
LONG_TASK reward_rule_item：79，enabled 79
target_type 分布：STAT 26，CURRENCY 17，ITEM 36
legacy exp 缺失覆盖：0
legacy spiritStone 缺失覆盖：0
legacy items 缺失覆盖：0
LONG_TASK ITEM target_id 未解析：0
unsupported enabled LONG_TASK reward target：0
reward.long-task.enabled=false
```

## TDD 记录

RED：

```text
mvn -q -Dtest=LongTaskRewardRuleProviderTest test
失败原因：cannot find symbol LongTaskRewardRuleProvider。

mvn -q -Dtest=RewardRuleGrantServiceLongTaskTest test
失败原因：RewardRuleGrantService 构造参数不匹配，缺少 grantLongTask。

mvn -q -Dtest=LongTaskServiceTest test
失败原因：LongTaskService 构造器缺少 RewardRuleGrantService。
```

GREEN：

```text
mvn -q -Dtest=LongTaskRewardRuleProviderTest,RewardRuleGrantServiceLongTaskTest,LongTaskServiceTest test
通过。
```

## 测试覆盖

新增/扩展测试覆盖：

```text
LongTaskRewardRuleProviderTest
- enabled LONG_TASK reward_rule_item 转换为 RewardGrantTargetCommand
- quantity 按 durationTier 奖励倍率缩放
- ITEM 缩放后至少为 1
- 无 enabled rule 返回空
- 非法 target / quantity <= 0 被跳过

RewardRuleGrantServiceLongTaskTest
- reward.long-task.enabled=false 返回 Optional.empty()
- 新规则存在时调用 RewardGrantExecutor
- RewardGrantCommand.sourceType/sourceId/reason 正确
- provider 空 targets 返回 Optional.empty()
- provider 异常返回 Optional.empty() 供上层 fallback

LongTaskServiceTest
- 新奖励规则可用时不调用旧 RewardService.grant
- EXPEDITION 传入 460/100 奖励倍率
- Optional.empty() fallback 旧 player_long_task.reward_json
- goalService.recordAction 行为保持
```

## 真实 MySQL Flyway 验证

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase47i_v80
```

执行命令：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e \
  "DROP DATABASE IF EXISTS xiuxian_game_phase47i_v80; CREATE DATABASE xiuxian_game_phase47i_v80 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 MYSQL_PORT=3307 MYSQL_DATABASE=xiuxian_game_phase47i_v80 \
MYSQL_USERNAME=root MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 REDIS_PORT=6380 REDIS_PASSWORD= REDIS_DATABASE=0 \
SERVER_PORT=0 timeout 180s mvn spring-boot:run
```

结果：

```text
Flyway successfully applied 80 migrations。
当前版本：80 long task reward rule。
```

MySQL 8.4 输出了历史迁移中的 `VALUES()` deprecated warning，不是 V80 新增问题。

## 验证命令和结果

```bash
cd backend
mvn -q -Dtest=LongTaskRewardRuleProviderTest,RewardRuleGrantServiceLongTaskTest,LongTaskServiceTest test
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
Tests run: 699, Failures: 0, Errors: 0, Skipped: 9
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

这些是本阶段开始前已存在的历史 diff；4.7-I 未修改禁止范围文件。

## 未完成事项

```text
reward.long-task.enabled 仍默认 false，线上默认仍走旧 player_long_task.reward_json。
long_task_template.reward_json 未删除。
player_long_task.reward_json 未删除。
LongTaskService.scaleRewardJson 未删除。
achievement_template.reward_json 尚未迁移。
```

## 下一阶段建议

建议进入：

```text
4.7-J：achievement_template.reward_json -> reward_rule / reward_rule_item(owner_type = ACHIEVEMENT)
```

建议边界：

```text
只迁移成就奖励。
新增 reward.achievement.enabled=false。
成就领取奖励优先走 RewardRuleGrantService，Optional.empty() fallback 旧 RewardService.grant(rewardJson)。
不删除 achievement_template.reward_json。
不修改前端页面。
```
