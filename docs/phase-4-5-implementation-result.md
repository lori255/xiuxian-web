# 阶段 4.5 实现结果：daily_task reward_rule 第一轮迁移

## 本次修改文件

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
docs/phase-4-5-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/progression/service/GoalService.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V71__daily_task_reward_rule.sql
```

## DDL 说明

新增：

```text
reward_rule
reward_rule_item
```

`reward_rule` 承载奖励规则归属：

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

索引和约束：

```text
UNIQUE KEY uk_reward_rule_owner (owner_type, owner_code)
KEY idx_reward_rule_owner_enabled (owner_type, owner_code, enabled, priority)
```

`reward_rule_item` 承载奖励目标：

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

索引和约束：

```text
KEY idx_reward_rule_item_rule (reward_rule_id, enabled, priority)
KEY idx_reward_rule_item_target (target_type, target_code, enabled)
CONSTRAINT fk_reward_rule_item_rule FOREIGN KEY (reward_rule_id) REFERENCES reward_rule(id)
```

本阶段未新增 `cost_rule / cost_rule_item`，未迁移每日任务以外的模块。

## 迁移策略

本阶段只迁移：

```text
daily_task_template.reward_json
-> reward_rule / reward_rule_item(owner_type = DAILY_TASK)
```

回填规则：

```text
只为 enabled=1 的 daily_task_template 创建 DAILY_TASK reward_rule。
只为还没有 DAILY_TASK reward_rule 的任务创建默认规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 daily_task_template.reward_json。
```

字段映射：

```text
daily_task_template.id -> reward_rule.owner_id
daily_task_template.code -> reward_rule.owner_code
daily_task_template.name + '奖励' -> reward_rule.name
reward_json.exp -> reward_rule_item target_type=STAT,target_code=EXP
reward_json.spiritStone -> reward_rule_item target_type=CURRENCY,target_code=SPIRIT_STONE
reward_json.items[*].code -> reward_rule_item target_type=ITEM,target_code=UPPER(code)
reward_json.items[*].quantity -> quantity_min / quantity_max
```

ID 段：

```text
reward_rule.id：7300000000000000000 + ROW_NUMBER()
reward_rule_item.id：7310000000000000000 + ROW_NUMBER()
```

## 核心逻辑说明

新增 `DailyTaskRewardRuleProvider`：

```text
读取 enabled reward_rule(owner_type=DAILY_TASK, owner_code=taskCode)。
读取 enabled reward_rule_item。
转换为 RewardGrantTargetCommand。
保留 dropOwnerType/dropOwnerId/dropOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
跳过空 targetCode、quantity <= 0 的非法条目。
quantity_max < quantity_min 时按 quantity_min。
```

新增 `RewardRuleGrantService`：

```text
读取 game_config reward.daily-task.enabled。
开关为 false 时返回 Optional.empty()。
开关为 true 且 provider 产出 targets 时调用 RewardGrantExecutor。
新链路异常时记录 warning 并返回 Optional.empty()，由 GoalService fallback 旧 rewardJson。
```

修改 `GoalService.claim()`：

```text
优先尝试 RewardRuleGrantService.grantDailyTaskReward(playerId, template)。
如果没有新规则结果，则继续调用旧 RewardService.grant(playerId, template.getRewardJson(), "DAILY_TASK", taskCode)。
保留旧构造函数以兼容现有单元测试。
Spring 构造函数使用 @Autowired 注入 RewardRuleGrantService。
```

## 兼容策略

继续保留：

```text
daily_task_template.reward_json
RewardService.grant(playerId, rewardJson, sourceType, sourceId)
旧每日任务 rewardJson fallback
```

临时兼容原因：

```text
4.5 只完成每日任务 reward_rule 第一轮迁移。
线上默认不能立即切换每日任务发放执行链路。
后续任务、成就、长任务、宗门任务等 reward_json 仍未迁移。
```

删除条件：

```text
daily_task_template.reward_json 已被 reward_rule 完整覆盖。
reward.daily-task.enabled 默认开启并线上验证稳定。
GoalService 不再 fallback 旧 RewardService.grant(rewardJson)。
GM/配置侧不再写 daily_task_template.reward_json。
reward_rule 后续模块迁移稳定。
mvn test 和 npm run build 通过。
线上数据和接口验证完成。
```

## fallback 策略

每日任务领取顺序：

```text
reward.daily-task.enabled=true
-> DAILY_TASK reward_rule 存在且可转换为非空 targets
-> RewardGrantExecutor.grant()

否则：
-> RewardService.grant(playerId, daily_task_template.reward_json, "DAILY_TASK", taskCode)
```

注意：

```text
fallback 只属于迁移期脚手架。
rewardJson 不作为新奖励规则主模型。
```

## 真实 MySQL 8.4 Flyway 验证

验证库：

```text
xiuxian_game_phase45_v71
```

启动后端执行 Flyway：

```text
Successfully applied 71 migrations to schema `xiuxian_game_phase45_v71`, now at version v71
```

校验结果：

```text
flyway 70 success=1
flyway 71 success=1
reward_rule table exists
reward_rule_item table exists
enabled_daily_task_templates = 48
daily_task_reward_rules = 48
reward_rule_items = 143
reward.daily-task.enabled = false, enabled=1
```

target_type 分布：

```text
CURRENCY SPIRIT_STONE = 48
STAT EXP = 48
ITEM total = 47
```

ITEM 明细：

```text
ASH_BONE_DUST 1
ASH_GUARD_POWDER 1
BLACK_IRON_ORE 10
BRINE_SPIRIT_INK 14
CLEAR_TOXIN_PILL 1
CORE_LIGHT_FRAGMENT 3
CORE_PATTERN_TALISMAN 1
IRONWOOD_SWORD 1
LOW_HEAL_PILL 1
LOW_QI_PILL 2
RUIN_SWORD_FRAGMENT 5
SCORCHED_BONE_PLATE 1
SPIRIT_HERB 1
STONE_VEIN_SAND 1
VAULT_STILLNESS_PILL 2
WARM_JADE_DEW 1
WATER_SPIRIT_SHELL 1
```

未知 ITEM：

```text
无。
```

## 测试覆盖

新增 `DailyTaskRewardRuleProviderTest`：

```text
DAILY_TASK reward_rule_item 可转换为 RewardGrantTargetCommand。
ITEM / CURRENCY / STAT 目标保留 targetType、targetCode、quantity。
保留 dropOwnerType/dropOwnerId/dropOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
quantity_max < quantity_min 时按 quantity_min。
非法 targetCode、quantity <= 0 被跳过。
无 enabled rule 时返回空列表。
```

新增 `GoalServiceRewardRuleTest`：

```text
reward.daily-task.enabled=false 时继续走旧 RewardService.grant(rewardJson)。
reward.daily-task.enabled=true 且新规则存在时走 RewardGrantExecutor。
新规则不存在时 fallback 旧 rewardJson。
新链路异常时 fallback 旧 rewardJson。
```

## 验证命令和结果

定向测试：

```bash
cd backend
mvn -q -Dtest=DailyTaskRewardRuleProviderTest test
mvn -q -Dtest=GoalServiceRewardRuleTest test
```

结果：

```text
通过。
```

后端全量测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 628, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
成功。
```

禁止范围 diff 检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue \
  backend/src/main/java/com/xiuxian/game/records/service/RecordsService.java
```

输出：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

说明：

```text
BattleRewardResolver.java 和 WorldMapService.java 是前序阶段历史 diff。
frontend/src/views/ItemCodexView.vue 是 4.4 允许修改的历史 diff。
4.5 未新增修改这些禁止范围文件。
RewardService、ItemCatalogResponse、InventoryController、RecordsService 无 diff。
```

## 未完成事项

```text
reward.daily-task.enabled 默认仍为 false，线上默认走旧每日任务 rewardJson。
daily_task_template.reward_json 未删除。
sect_task_template / long_task_template / achievement_template / secret_realm_template / world_boss_template 尚未迁移。
cost_rule / cost_rule_item 尚未落地。
RewardGrantTargetCommand 的 sourceDropMode 字段在 reward_rule 场景暂存 reward_mode，后续可重命名或扩展 reward-specific trace 字段。
```

## 下一阶段建议

下一阶段按路线进入：

```text
4.6：effect_rule 替换 item_template.effect_json
```

建议继续保持小闭环：

```text
先做展示迁移。
新增 effect_rule/effect_rule_item。
ItemDetailVO / CodexItemEntryVO 的 effectText 优先读取新表。
InventoryService.useItem() 和装备执行逻辑暂不切换。
LegacyItemEffectAdapter 继续作为新表缺失时的临时 fallback。
```
