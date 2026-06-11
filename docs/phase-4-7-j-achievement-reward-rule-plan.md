# 阶段 4.7-J 执行计划：achievement_template.reward_json 成就奖励规则化

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `achievement_template.reward_json` 第一轮迁移到 `reward_rule / reward_rule_item(owner_type=ACHIEVEMENT)`，并让成就完成奖励优先用新奖励规则发放，缺失时 fallback 旧 `RewardService.grant(rewardJson)`。

**Architecture:** 复用已落地的 `reward_rule/reward_rule_item`、`RewardGrantTargetCommand`、`RewardGrantCommand`、`RewardGrantExecutor` 和 `RewardRuleGrantService`。本阶段只替换成就奖励发放入口，不改变成就进度、称号发放、履历记录、实时通知和前端展示。

**Tech Stack:** Java 17、Spring Boot、MyBatis-Plus、Flyway SQL、MySQL 8、JUnit 5、Mockito、AssertJ、Vue/Vite build 验证。

---

## 一、阶段 4.7-J 目标

本阶段只迁移：

```text
achievement_template.reward_json
-> reward_rule / reward_rule_item(owner_type = ACHIEVEMENT)
```

阶段完成后：

```text
AchievementService.completeAchievement()
-> RewardRuleGrantService.grantAchievement(playerId, template)
-> AchievementRewardRuleProvider.targetsForAchievement(template)
-> RewardGrantExecutor.grant()
```

如果新开关关闭、规则不存在、规则无有效目标或新链路异常，则继续 fallback：

```text
RewardService.grant(playerId, template.rewardJson, "ACHIEVEMENT", template.code)
```

## 二、当前 achievement_template.reward_json 分析

当前表：

```text
achievement_template
```

字段：

```text
id
code
name
achievement_type
condition_json
reward_json
title_code
enabled
created_at
updated_at
```

旧执行位置：

```text
backend/src/main/java/com/xiuxian/game/achievement/service/AchievementService.java
```

旧奖励发放逻辑：

```text
completeAchievement(player, template)
-> title grant
-> RewardService.grant(playerId, template.rewardJson, "ACHIEVEMENT", template.code)
-> world chronicle
-> achievement realtime notification
```

真实 MySQL 8.4 当前数据：

```text
enabled achievement_template：93
reward_json JSON_TYPE=OBJECT：93
reward_json key 分布：
  exp：93
  spiritStone：92
  items：69
items 展开行数：71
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
新增 V81__achievement_reward_rule.sql。
复用 reward_rule / reward_rule_item 表。
新增 AchievementRewardRuleProvider。
扩展 RewardRuleGrantService.grantAchievement(...)。
修改 AchievementService.completeAchievement() 奖励发放入口：
  新 reward_rule 优先
  Optional.empty() 时 fallback 旧 template.rewardJson
补充测试。
新增结果文档和覆盖率 SQL。
更新路线文档。
```

禁止：

```text
不迁移其他 reward_json / cost_json。
不修改成就进度判定逻辑。
不修改称号发放逻辑。
不修改世界履历记录逻辑。
不修改实时通知逻辑。
不修改 RewardService.grant(rewardJson) 行为。
不删除 achievement_template.reward_json。
不把 reward.achievement.enabled 默认改成 true。
不修改 BattleEngine。
不修改 BattleRewardResolver。
不修改 WorldMapService。
不修改 WorldBossService。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
```

## 四、Flyway 回填策略

新增：

```text
backend/src/main/resources/db/migration/V81__achievement_reward_rule.sql
```

不建表，只回填：

```text
reward_rule(owner_type=ACHIEVEMENT)
reward_rule_item(target_type=STAT/CURRENCY/ITEM)
game_config(reward.achievement.enabled=false)
```

`reward_rule` 映射：

```text
owner_type = ACHIEVEMENT
owner_id = achievement_template.id
owner_code = achievement_template.code
name = achievement_template.name + '成就奖励'
reward_mode = GRANT_ALL
priority = achievement_template.id
enabled = 1
```

`reward_rule_item` 映射：

```text
reward_json.exp -> target_type=STAT,target_code=EXP
reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
reward_json.items[] -> target_type=ITEM,target_id=item_template.id,target_code=UPPER(code),bind_type=BOUND
quantity_min = quantity_max = 奖励数量
```

回填规则：

```text
只处理 enabled=1 的 achievement_template。
只处理 reward_json 为 object 的模板。
只为还没有 ACHIEVEMENT reward_rule 的 achievement code 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新表数据。
不删除 achievement_template.reward_json。
```

ID 段：

```text
reward_rule.id：8100000000000000000 + ROW_NUMBER()
reward_rule_item.id：8110000000000000000 + ROW_NUMBER()
```

## 五、后端新增/修改文件清单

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
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceSectTaskTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardRuleGrantServiceLongTaskTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 六、来源读取和执行切换策略

成就完成时奖励读取顺序：

```text
reward.achievement.enabled=true
-> AchievementRewardRuleProvider 查询 owner_type=ACHIEVEMENT 的 enabled reward_rule/reward_rule_item
-> RewardGrantExecutor.grant()
-> 如果不存在有效 targets 或异常，fallback 旧 RewardService.grant(rewardJson)
```

成就称号发放不走 reward_rule，继续保持：

```text
template.titleCode
-> PlayerTitleMapper.grantTitle(...)
```

原因：

```text
title 是成就系统自身语义，不属于本阶段 reward_rule target_type。
后续如需统一称号奖励，应先新增明确 target_type=TITLE 或独立 title_rule，不在 4.7-J 强行塞入当前 reward_rule。
```

## 七、不修改范围

本阶段必须保持以下范围无本阶段改动：

```text
BattleEngine
BattleRewardResolver
WorldMapService
WorldBossService
RewardService.grant(rewardJson) 行为
/api/items/catalog
ItemCatalogResponse
前端页面
achievement_template.reward_json 删除逻辑
旧 reward_json 解析逻辑删除
```

## 八、测试设计

按 TDD 执行：

- [ ] `AchievementRewardRuleProviderTest`：
  - [ ] 将 enabled ACHIEVEMENT reward_rule_item 转换为 `RewardGrantTargetCommand`。
  - [ ] 保留 `dropOwnerType/dropOwnerId/dropOwnerCode/sourceRuleId/sourceRuleItemId/sourceDropMode`。
  - [ ] 没有 enabled rule 时返回空。
  - [ ] 跳过空 targetType、空 targetCode、非法 quantity。

- [ ] `RewardRuleGrantServiceAchievementTest`：
  - [ ] `reward.achievement.enabled=false` 时返回 `Optional.empty()`。
  - [ ] 开关开启且 provider 有 targets 时调用 `RewardGrantExecutor.grant()`。
  - [ ] 生成 `RewardGrantCommand(sourceType=ACHIEVEMENT, sourceId=template.code, reason=Achievement reward)`。
  - [ ] provider 无 targets 时返回 empty。
  - [ ] provider 异常时返回 empty，供调用方 fallback。

- [ ] `AchievementServiceTest`：
  - [ ] 新链路可用时不调用旧 `RewardService.grant(rewardJson)`。
  - [ ] 新链路不可用时 fallback 旧 `RewardService.grant(rewardJson)`。
  - [ ] 成就称号发放、world chronicle、realtime notification 仍执行。

## 九、真实 MySQL 8.4 验证

新建验证库：

```text
xiuxian_game_phase47j_v81
```

执行 Spring Boot/Flyway 后运行覆盖率 SQL：

```text
docs/sql/phase-4-7-j-achievement-reward-rule-coverage-check.sql
```

预期核心结果：

```text
ACHIEVEMENT reward_rule：93
ACHIEVEMENT reward_rule_item：256
target_type 分布：
  STAT：93
  CURRENCY：92
  ITEM：71
missing coverage：0
unresolved ITEM target：0
unsupported target：0
reward.achievement.enabled=false
```

## 十、风险点

```text
成就完成流程同时包含称号、奖励、履历和实时通知，改动奖励入口时不能短路后续流程。
AchievementServiceTest 现有用例大量断言旧 RewardService.grant，需要统一注入 RewardRuleGrantService 并明确 fallback。
achievement_template.reward_json 暂时仍保留，删除必须等新链路默认开启并线上验证后。
本阶段 titleCode 不进入 reward_rule，后续如果要统一奖励展示，需要另行设计 TITLE target。
```

## 十一、完成后进入下一阶段的条件

必须满足：

```text
V81 在真实 MySQL 8.4 验证库执行成功。
覆盖率 SQL 确认 ACHIEVEMENT reward_rule 完整覆盖当前 enabled reward_json。
成就完成时新链路优先，缺失时旧 rewardJson fallback。
称号发放、履历、实时通知行为不变。
mvn test 通过。
npm run build 通过。
git diff --check 通过。
禁止范围 diff 已检查并说明。
docs/phase-4-7-j-implementation-result.md 已补充。
docs/xiuxian_next_phases_roadmap.md 已更新。
```
