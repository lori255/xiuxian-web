# 阶段 4.7-J 实现结果：achievement_template.reward_json 成就奖励规则化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/service/AchievementRewardRuleProvider.java
backend/src/main/resources/db/migration/V81__achievement_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/AchievementRewardRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceAchievementTest.java
docs/phase-4-7-j-achievement-reward-rule-plan.md
docs/phase-4-7-j-implementation-result.md
docs/sql/phase-4-7-j-achievement-reward-rule-coverage-check.sql
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardRuleGrantService.java
backend/src/main/java/com/xiuxian/game/achievement/service/AchievementService.java
backend/src/test/java/com/xiuxian/game/achievement/service/AchievementServiceTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceLongTaskTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceSectTaskTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V81__achievement_reward_rule.sql
```

## 核心逻辑说明

本阶段只迁移：

```text
achievement_template.reward_json
-> reward_rule / reward_rule_item(owner_type = ACHIEVEMENT)
```

新增 `AchievementRewardRuleProvider`，负责读取 enabled `ACHIEVEMENT` reward_rule 和 reward_rule_item，并转换为 `RewardGrantTargetCommand`。

新增 `RewardRuleGrantService.grantAchievement(playerId, template)`：

```text
reward.achievement.enabled=true
-> AchievementRewardRuleProvider.targetsForAchievement(template)
-> RewardGrantExecutor.grant(RewardGrantCommand)
```

`AchievementService.completeAchievement()` 的奖励入口改为：

```text
先尝试 RewardRuleGrantService.grantAchievement(...)
Optional.empty() 时 fallback RewardService.grant(playerId, template.rewardJson, "ACHIEVEMENT", template.code)
```

成就称号发放、world chronicle、实时通知保持原流程。

## 兼容策略

`achievement_template.reward_json` 本阶段仍保留，作为迁移期 fallback。

保留原因：

```text
reward.achievement.enabled 默认 false。
线上启用新链路前需要验证所有成就奖励规则完整覆盖。
新规则缺失或异常时仍需安全回退旧发放。
```

删除条件：

```text
reward.achievement.enabled 已在线上默认开启。
ACHIEVEMENT reward_rule 完整覆盖全部 enabled achievement_template.reward_json。
成就完成奖励线上验证无异常。
RewardService.grant(..., "ACHIEVEMENT", ...) 不再被成就链路 fallback 调用。
GM/配置侧不再写 achievement_template.reward_json。
mvn test 和 npm run build 通过。
完成备份和回滚方案。
```

最终替代：

```text
reward_rule(owner_type = ACHIEVEMENT)
reward_rule_item
RewardRuleGrantService.grantAchievement(...)
RewardGrantExecutor
```

## fallback 策略

`AchievementService.completeAchievement()` 中：

```text
新开关关闭 -> fallback 旧 RewardService.grant(rewardJson)
新规则不存在 -> fallback 旧 RewardService.grant(rewardJson)
新规则无有效 target -> fallback 旧 RewardService.grant(rewardJson)
新链路异常 -> RewardRuleGrantService 返回 Optional.empty()，调用方 fallback 旧 RewardService.grant(rewardJson)
```

## Flyway / 数据回填说明

V81 不建表，只回填：

```text
game_config(reward.achievement.enabled=false)
reward_rule(owner_type=ACHIEVEMENT)
reward_rule_item(target_type=STAT/CURRENCY/ITEM)
```

字段映射：

```text
reward_json.exp -> STAT / EXP
reward_json.spiritStone -> CURRENCY / SPIRIT_STONE
reward_json.items[].code -> ITEM / UPPER(code)
reward_json.items[].quantity -> quantity_min = quantity_max
items bind_type -> BOUND
```

回填策略：

```text
只处理 enabled=1 的 achievement_template。
只处理 reward_json 为 object 的模板。
只为还没有 ACHIEVEMENT reward_rule 的 achievement code 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新表数据。
不删除 achievement_template.reward_json。
```

## 真实 MySQL Flyway 验证

验证环境：

```text
MySQL 8.4
database = xiuxian_game_phase47j_v81
```

执行结果：

```text
Flyway V81 applied success = 1
```

覆盖率 SQL：

```text
docs/sql/phase-4-7-j-achievement-reward-rule-coverage-check.sql
```

结果：

```text
enabled achievement_template：93
reward_json key 分布：
  exp：93
  items：69
  spiritStone：92
ACHIEVEMENT reward_rule：93，enabled：93
ACHIEVEMENT reward_rule_item：256，enabled：256
target_type 分布：
  STAT：93
  CURRENCY：92
  ITEM：71
legacy exp 未覆盖：0
legacy spiritStone 未覆盖：0
legacy items 未覆盖：0
未匹配 ITEM target：0
unsupported target：0
reward.achievement.enabled=false
```

## 测试覆盖

新增/调整测试覆盖：

```text
AchievementRewardRuleProviderTest
RewardRuleGrantServiceAchievementTest
AchievementServiceTest
```

覆盖点：

```text
ACHIEVEMENT reward_rule_item 转换为 RewardGrantTargetCommand。
保留 dropOwnerType/dropOwnerId/dropOwnerCode/sourceRuleId/sourceRuleItemId/sourceDropMode。
无 enabled rule 时返回空。
跳过空 targetType、空 targetCode、非法 quantity。
reward.achievement.enabled=false 时返回 Optional.empty()。
开关开启且 provider 有 targets 时调用 RewardGrantExecutor。
provider 无 targets 或异常时返回 empty 供 fallback。
AchievementService 新链路可用时不调用旧 RewardService.grant。
AchievementService 新链路不可用时 fallback 旧 RewardService.grant。
称号发放、world chronicle、实时通知行为保持。
```

## 验证命令和结果

阶段定向测试：

```bash
cd backend
mvn -q -Dtest=AchievementRewardRuleProviderTest,RewardRuleGrantServiceAchievementTest,AchievementServiceTest test
```

结果：

```text
通过
```

后端全量测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 707, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
成功
```

代码空白检查：

```bash
git diff --check
```

结果：

```text
通过
```

## 是否修改禁止范围

本阶段未修改以下禁止范围：

```text
BattleEngine
BattleRewardResolver
RewardService
WorldMapService
ItemCatalogResponse
InventoryController
前端页面
/api/items/catalog
```

按路线文档命令检查禁止范围 diff 时仍输出历史改动：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

这些文件不是 4.7-J 本阶段改动，属于进入本阶段前已存在的工作区历史差异。

## 未完成事项

```text
achievement_template.reward_json 尚未删除。
reward.achievement.enabled 仍默认 false。
成就称号仍由 AchievementService 直接发放，没有纳入 reward_rule target。
需要线上验证后再考虑将 ACHIEVEMENT 新链路默认开启。
```

## 下一阶段建议

建议下一阶段先做 remaining legacy reward/cost JSON 的覆盖盘点和阶段拆分确认，再进入新的迁移批次。仍需遵守：

```text
先计划
再 TDD 实现
真实 MySQL Flyway 验证
不在同一阶段同时做迁移、执行切换和删除旧字段
```
