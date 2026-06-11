# 阶段 4.5 执行计划：reward_rule / cost_rule 第一轮迁移

## 一、阶段 4.5 目标

阶段 4.5 的总方向是替换任务、成就、长任务、宗门任务、秘境等旧奖励/消耗 JSON。

但本阶段第一轮只做最小闭环：

```text
daily_task_template.reward_json
-> reward_rule / reward_rule_item
-> DailyTaskRewardRuleProvider
-> RewardGrantTargetCommand
```

本阶段只迁移每日任务奖励模型，不迁移 cost，不迁移其他模块。

本阶段可以让每日任务奖励领取在开关开启且新规则存在时走：

```text
reward_rule/reward_rule_item
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

但必须保留旧 `RewardService.grant(rewardJson)` fallback。

## 二、当前旧 rewardJson / costJson 分析

已确认旧 `daily_task_template` 字段：

```text
id
code
name
task_type
target_count
realm_required
condition_json
reward_json
recommendation_title
route_target
short_desc
enabled
created_at
updated_at
```

`GoalService.claim(playerId, taskCode)` 当前发放链路：

```java
RewardSummary reward = rewardService.grant(playerId, template.getRewardJson(), "DAILY_TASK", taskCode);
```

当前 `daily_task_template.reward_json` 样例：

```json
{
  "exp": 80,
  "spiritStone": 20,
  "items": [
    {
      "code": "LOW_HEAL_PILL",
      "quantity": 1
    }
  ]
}
```

已观察字段语义：

```text
exp：经验奖励
spiritStone：灵石奖励
items[].code：物品 code
items[].quantity：物品数量
```

本阶段不处理：

```text
sect_task_template.cost_json / reward_json
long_task_template.cost_json / reward_json
achievement_template.reward_json
secret_realm_template.entry_cost_json / first_clear_reward_json
world_boss_template.contribution_reward_json
WorldMapService 中临时 rewardJson
```

## 三、表结构设计

新增：

```text
reward_rule
reward_rule_item
```

`reward_rule` 建议字段：

```text
id BIGINT PRIMARY KEY
owner_type VARCHAR(32) NOT NULL
owner_id BIGINT NULL
owner_code VARCHAR(128) NOT NULL
name VARCHAR(128) NOT NULL
reward_mode VARCHAR(32) NOT NULL DEFAULT 'GRANT_ALL'
condition_rule_group_id BIGINT NULL
priority INT NOT NULL DEFAULT 0
enabled TINYINT NOT NULL DEFAULT 1
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

`reward_rule_item` 建议字段：

```text
id BIGINT PRIMARY KEY
reward_rule_id BIGINT NOT NULL
target_type VARCHAR(32) NOT NULL
target_id BIGINT NULL
target_code VARCHAR(128) NOT NULL
quantity_min INT NOT NULL DEFAULT 1
quantity_max INT NOT NULL DEFAULT 1
bind_type VARCHAR(32) NULL
condition_rule_group_id BIGINT NULL
priority INT NOT NULL DEFAULT 0
enabled TINYINT NOT NULL DEFAULT 1
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

初始 owner：

```text
owner_type = DAILY_TASK
owner_id = daily_task_template.id
owner_code = daily_task_template.code
```

初始 target：

```text
EXP：target_type = STAT, target_code = EXP, target_id = NULL
SPIRIT_STONE：target_type = CURRENCY, target_code = SPIRIT_STONE, target_id = NULL
ITEM：target_type = ITEM, target_id = item_template.id, target_code = item_template.code
```

索引建议：

```text
UNIQUE KEY uk_reward_rule_owner (owner_type, owner_code)
KEY idx_reward_rule_owner_enabled (owner_type, owner_code, enabled, priority)
KEY idx_reward_rule_item_rule (reward_rule_id, enabled, priority)
KEY idx_reward_rule_item_target (target_type, target_code, enabled)
```

外键策略：

```text
reward_rule_item.reward_rule_id 可外键引用 reward_rule(id)。
target_id 不强制外键，后续 target_type 会扩展到 ITEM / CURRENCY / STAT / RESOURCE。
owner_id 不强制外键，后续 owner_type 会扩展到不同业务表。
```

## 四、旧 JSON 到新表迁移策略

新增 Flyway，版本号使用当前最大版本之后：

```text
V71__daily_task_reward_rule.sql
```

迁移规则：

```text
只回填 owner_type = DAILY_TASK。
只为还没有 DAILY_TASK reward_rule 的 daily_task_template 创建默认规则。
只插入不存在的默认 reward_rule_item。
不覆盖人工调整过的新规则。
不使用 ON DUPLICATE KEY UPDATE。
不删除 daily_task_template.reward_json。
```

MySQL 8 可以使用 `JSON_TABLE` 解析：

```text
$.items[*].code
$.items[*].quantity
```

字段映射：

```text
daily_task_template.id -> reward_rule.owner_id
daily_task_template.code -> reward_rule.owner_code
daily_task_template.name + '奖励' -> reward_rule.name
reward_json.exp -> reward_rule_item target_type=STAT,target_code=EXP
reward_json.spiritStone -> reward_rule_item target_type=CURRENCY,target_code=SPIRIT_STONE
reward_json.items[*].code -> reward_rule_item target_type=ITEM,target_code=item_template.code
reward_json.items[*].quantity -> quantity_min / quantity_max
```

无法完整迁移项：

```text
如果旧 JSON 后续出现非固定数量、随机奖励、条件化奖励，本阶段表结构可承载部分字段，但回填脚本只迁移当前已观察固定格式。
未知 item code 保留 target_type=ITEM,target_id=NULL,target_code=UPPER(raw code)，并输出校验 SQL。
```

## 五、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/entity/RewardRule.java
backend/src/main/java/com/xiuxian/game/reward/entity/RewardRuleItem.java
backend/src/main/java/com/xiuxian/game/reward/mapper/RewardRuleMapper.java
backend/src/main/java/com/xiuxian/game/reward/mapper/RewardRuleItemMapper.java
backend/src/main/java/com/xiuxian/game/reward/service/DailyTaskRewardRuleProvider.java
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/resources/db/migration/V71__daily_task_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/DailyTaskRewardRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/progression/service/GoalServiceRewardRuleTest.java
```

修改：

```text
backend/src/main/java/com/xiuxian/game/progression/service/GoalService.java
backend/src/main/resources/application.yml
```

`application.yml` 新增迁移期开关：

```text
reward.daily-task.enabled=false
```

默认 false，避免上线后立即切实际每日任务发放。

## 六、读取 / 发放切换策略

每日任务领取顺序：

```text
if reward.daily-task.enabled=true
   and enabled reward_rule(owner_type=DAILY_TASK, owner_code=taskCode) exists
   and provider can build non-empty targets:
       RewardGrantExecutor.grant(new RewardGrantCommand(...))
else:
       RewardService.grant(playerId, template.rewardJson, "DAILY_TASK", taskCode)
```

`RewardGrantCommand`：

```text
playerId = 当前玩家
sourceType = DAILY_TASK
sourceId = taskCode
reason = 每日任务奖励
targets = reward_rule_item 转换结果
```

来源追踪：

```text
RewardGrantTargetCommand.dropOwnerType = DAILY_TASK
dropOwnerId = daily_task_template.id
dropOwnerCode = daily_task_template.code
sourceRuleId = reward_rule.id
sourceRuleItemId = reward_rule_item.id
sourceDropMode = reward_rule.reward_mode
```

注意：

```text
字段名 sourceDropMode 是 3.5 已有契约，为避免本阶段扩大模型，暂时复用填 reward_mode。
后续可重命名为 sourceRuleMode 或新增 reward-specific trace 字段。
```

## 七、不修改范围

本阶段禁止：

```text
不迁移 sect_task_template
不迁移 long_task_template
不迁移 achievement_template
不迁移 secret_realm_template
不迁移 world_boss_template
不新增 cost_rule / cost_rule_item，除非计划重新确认
不删除 daily_task_template.reward_json
不删除 RewardService.grant(rewardJson)
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 RewardService 旧行为
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
```

## 八、验证方式

Flyway：

```text
真实 MySQL 8.4 执行 V71 成功。
reward_rule WHERE owner_type='DAILY_TASK' 数量等于 enabled daily_task_template 覆盖数量。
reward_rule_item 能覆盖 EXP / CURRENCY / ITEM。
未知 ITEM code 校验为空或输出数据清理项。
```

后端测试：

```bash
cd backend
mvn -q -Dtest=DailyTaskRewardRuleProviderTest test
mvn -q -Dtest=GoalServiceRewardRuleTest test
mvn test
```

前端验证：

```bash
cd frontend
npm run build
```

行为验证：

```text
开关 false：DailyTask claim 继续走旧 RewardService.grant(rewardJson)。
开关 true + reward_rule 存在：DailyTask claim 走 RewardGrantExecutor。
开关 true + reward_rule 不存在：fallback 到旧 rewardJson。
新链路 ITEM / EXP / SPIRIT_STONE 奖励结果与旧 rewardJson 等价。
reward_record / reward_record_target 正常写入。
```

## 九、风险点

```text
RewardGrantTargetCommand 当前字段以 dropOwner/sourceDropMode 命名，迁移 reward_rule 时语义略有偏差。
RewardGrantExecutor 已支持 STAT/EXP 与 CURRENCY/SPIRIT_STONE，但必须通过测试确认每日任务链路等价。
daily_task_template.reward_json 当前格式较规整，但历史迁移可能出现空 items、缺 quantity 或未匹配 item code。
GoalService.claim() 已有事务和 claimed 状态更新，新链路异常时必须明确 fallback 或抛错策略，避免重复领取。
```

## 十、完成后进入下一阶段的条件

```text
V71 在真实 MySQL 8.4 通过。
DailyTask reward_rule 覆盖旧 reward_json。
reward.daily-task.enabled=false 时旧链路行为不变。
reward.daily-task.enabled=true 且新规则存在时发放结果与旧 rewardJson 等价。
fallback 可用。
mvn test 通过。
npm run build 通过。
禁止范围无新增 diff。
```

完成后再评估：

```text
4.6：effect_rule 替换 item_template.effect_json
或继续拆分 4.5-B：achievement_template.reward_json 迁移到 reward_rule
```

不建议在 4.5 同时迁移宗门任务、长任务、成就和秘境。
