# 收敛审计阶段结果：开关、fallback、覆盖率与删除条件核对

> 审计日期：2026-06-11
> 审计范围：4.7-J 后所有已落地 `drop_rule`、`reward_rule`、`cost_rule`、`effect_rule` 链路。
> 审计方式：真实 MySQL 8.4 验证库只读 SQL + 代码依赖 `rg` 盘点。

## 一、审计结论

本轮结论：

```text
不需要继续新增 reward_rule / cost_rule 按模块迁移阶段。
不应继续追加 4.7-K、4.7-L 等细分迁移计划。
reward_rule / cost_rule 当前主要问题不是缺少新表回填，而是开关默认 false、fallback 仍存在、线上观测和删除条件尚未完成。
如果后续审计发现 reward_rule / cost_rule 仍有缺口，必须合并为一个收敛型阶段统一处理，不能再按 daily/sect/long/achievement/secret/world 模块继续拆分。
该收敛型阶段也不能再拆成 reward_rule 和 cost_rule 两份计划；如确需迁移，统一放入同一个 reward/cost 收敛阶段计划。
```

当前最必要的下一步不是继续建表或迁移 JSON，而是：

```text
进入开关预发默认开启与 fallback 观测阶段。
按风险从低到高逐项开启配置。
记录新链路命中、fallback 命中、异常 fallback 和 reward_record / reward_record_target 结果。
完成观测后再判断哪些旧 JSON、旧表、旧 DTO 能进入删除阶段。
```

仍必须暂缓的大项：

```text
item_template.effect_json 实际执行迁移。
secret_realm_template.drop_table_json 秘境步骤结构化。
ItemCatalogSourceResponse / ItemCatalogSourceService 统一替换。
reward_record.reward_json 最终删除。
player_long_task 成本/奖励实例快照结构化。
```

## 二、开关当前状态

真实 MySQL 8.4 审计结果显示，以下开关均存在，`enabled=1`，当前值均为 `false`：

```text
cost.long-task.enabled
cost.secret-realm-entry.enabled
cost.sect-task.enabled
drop.map_node.enabled
drop.npc.enabled
reward.achievement.enabled
reward.daily-task.enabled
reward.long-task.enabled
reward.secret-realm-first-clear.enabled
reward.secret-realm-step.enabled
reward.sect-task.enabled
reward.world-boss-tier.enabled
```

含义：

```text
新链路已经具备灰度入口。
线上默认仍走旧链路或旧 fallback。
旧 JSON / 旧表不能仅因为新表已回填就删除。
```

## 三、rule 表覆盖摘要

### drop_rule

```text
MAP_NODE / GATHER：63，enabled 63
MAP_NODE / LEGACY_MIXED：63，enabled 0
MAP_NODE / SKILL_MANUAL：3，enabled 3
NPC / BATTLE：26，enabled 26
```

### drop_rule_item

```text
MAP_NODE / GATHER / ITEM：71，enabled 71
MAP_NODE / LEGACY_MIXED / ITEM：197，enabled 0
MAP_NODE / SKILL_MANUAL / ITEM：126，enabled 126
NPC / BATTLE / CURRENCY：26，enabled 26
NPC / BATTLE / ITEM：68，enabled 68
```

### reward_rule

```text
ACHIEVEMENT：93
DAILY_TASK：48
LONG_TASK：26
SECRET_REALM_FIRST_CLEAR：8
SECRET_REALM_STEP：28
SECT_TASK：21
WORLD_BOSS_TIER：15
```

以上 `enabled` 数量均等于总数。

### reward_rule_item

```text
ACHIEVEMENT：CURRENCY 92，ITEM 71，STAT 93
DAILY_TASK：CURRENCY 48，ITEM 47，STAT 48
LONG_TASK：CURRENCY 17，ITEM 36，STAT 26
SECRET_REALM_FIRST_CLEAR：ITEM 16，STAT 8
SECRET_REALM_STEP：CURRENCY 10，ITEM 22，STAT 28
SECT_TASK：CURRENCY 16，ITEM 22，STAT 21
WORLD_BOSS_TIER：CURRENCY 15，ITEM 26，STAT 15
```

以上 `enabled` 数量均等于总数。

### cost_rule / cost_rule_item

```text
LONG_TASK cost_rule：24
SECRET_REALM_ENTRY cost_rule：8
SECT_TASK cost_rule：13

LONG_TASK cost_rule_item：CURRENCY 24
SECRET_REALM_ENTRY cost_rule_item：CURRENCY 8
SECT_TASK cost_rule_item：CURRENCY 13
```

以上 `enabled` 数量均等于总数。

### effect_rule

```text
ITEM effect_rule：177，enabled 177

effect_rule_item：
ADD_EXP 12
CLEAR_PILL_TOXIN 1
EQUIPMENT_SLOT 30
HEAL_HP 7
REDUCE_PILL_TOXIN 1
RESTORE_MP 16
STAT_BONUS 77
UNLOCK_SKILL 126
```

## 四、legacy JSON / 旧表非空摘要

仍有数据的 legacy 字段或旧表：

```text
achievement_template.reward_json：93
daily_task_template.reward_json：48
item_template.effect_json：202
long_task_template.cost_json：24
long_task_template.reward_json：26
map_node_item_drop：197
npc_template.drop_table_json：26
secret_realm_template.drop_table_json：8
secret_realm_template.entry_cost_json：8
secret_realm_template.first_clear_reward_json：8
sect_task_template.cost_json：13
sect_task_template.reward_json：21
world_boss_template.contribution_reward_json：3
reward_record.reward_json：0
```

解释：

```text
legacy 非空不等于还需要继续迁移。
reward/cost/drop 多数已完成规则覆盖，但因为开关默认 false 和 fallback 仍存在，所以旧字段仍是迁移期保底数据。
item_template.effect_json 仍是独立大项，不能混入 reward_rule/cost_rule 收尾。
```

## 五、fallback 依赖摘要

### 仍真实执行依赖

```text
RewardService.grant(rewardJson) 仍承担旧奖励 JSON fallback。
BattleRewardResolver 在 drop.npc.enabled=false、新 drop_rule 不存在或新链路异常时仍走旧 NPC rewardJson。
WorldMapService 在 drop.map_node.enabled=false、新 MAP_NODE rule 不存在或异常时仍走旧 map_node_item_drop / 旧 reward 解析。
GoalService、SecretRealmService、WorldBossService、SectService、LongTaskService、AchievementService 已接入 rewardRuleGrantService / costRuleConsumeService，但默认开关仍为 false。
InventoryService 使用 item_template.effect_json 执行物品使用、装备穿戴和效果解析。
PlayerService / EquipmentEffectParser 仍使用 effectJson 计算装备效果。
```

### 只读展示依赖

```text
ItemDetailVO / CodexItemEntryVO / ItemUsageVO 已优先使用新来源、新用途、新 effect_rule 展示。
CodexItemService、ItemDetailService、ItemUsageAggregationService 仍保留 LegacyItemEffectAdapter 作为展示 fallback。
ItemCodexView.vue 已不再调用 api.itemCatalog()，但旧 catalog 后端接口仍存在。
```

### 旧来源 DTO 依赖

```text
ItemCatalogSourceResponse / ItemCatalogSourceService 仍被多个业务 DTO 和服务复用。
受影响范围包括 PlayerService、InventoryService、MerchantService、MarketService、BreakthroughRequirementService、GameObjectiveService、SectService、ProfessionService、SpiritRootChangeService 等。
/api/items/catalog 和 InventoryService.itemCatalog() 仍存在。
```

这部分不应和 reward/cost 收尾混在一起，应作为旧来源 DTO 替换独立大项处理。

## 六、可以优先进入预发默认开启的候选项

候选顺序建议按风险从低到高推进，先在预发或受控环境开启，不直接删除 fallback：

```text
1. reward.daily-task.enabled
2. reward.achievement.enabled
3. cost.sect-task.enabled
4. reward.sect-task.enabled
5. cost.long-task.enabled
6. reward.long-task.enabled
7. reward.secret-realm-first-clear.enabled
8. cost.secret-realm-entry.enabled
9. reward.secret-realm-step.enabled
10. reward.world-boss-tier.enabled
11. drop.npc.enabled
12. drop.map_node.enabled
```

排序理由：

```text
先开相对独立、结构简单、交互少的奖励/成本。
再开秘境和世界 Boss 这类链路更复杂的奖励。
最后开掉落执行，因为它们与战斗、地图行为和玩家体验强相关。
```

每个开关开启前必须确认：

```text
规则覆盖缺口为 0。
目标 ITEM / CURRENCY / STAT 解析无异常。
已有测试覆盖新链路优先和旧 fallback。
reward_record / reward_record_target 写入符合预期。
有 fallback 命中日志或可查询证据。
```

## 七、仍不应开启或删除的项

当前不应删除：

```text
npc_template.drop_table_json
map_node_item_drop
daily_task_template.reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
secret_realm_template.entry_cost_json
secret_realm_template.first_clear_reward_json
world_boss_template.contribution_reward_json
RewardService.grant(rewardJson)
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider
LegacyItemEffectAdapter
/api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService
```

原因：

```text
相关开关仍默认 false。
fallback 仍是受控回滚手段。
线上默认开启和观测尚未完成。
旧来源 DTO 仍被多处业务接口复用。
effect_json 实际执行仍未迁移。
```

## 八、必须暂缓的大项

### item_template.effect_json 实际执行迁移

审计结果：

```text
item_template.effect_json 非空：202
ITEM effect_rule：177
effect_rule 覆盖缺口：25
```

并且执行链路仍依赖：

```text
InventoryService
ItemEffectParser
EquipmentEffectParser
ItemPresentationService
PlayerService
前端 InventoryView / ItemDetailModal / MarketView / utils/itemEffects.ts
```

结论：

```text
effect_json 不是 reward_rule/cost_rule 的剩余项。
它需要独立进入“效果执行迁移”阶段，不能混在本轮收敛或 reward/cost 计划中。
```

### secret_realm_template.drop_table_json 秘境步骤结构化

审计结果：

```text
secret_realm_template.drop_table_json 非空：8
SECRET_REALM_STEP reward_rule 覆盖缺口：0
```

结论：

```text
步骤奖励已规则化，但秘境步骤结构本身仍在旧 JSON 中。
后续需要单独设计 secret_realm_step / secret_realm_step_choice 等结构，不应强行塞进 reward_rule。
```

### ItemCatalogSourceResponse / ItemCatalogSourceService 替换

结论：

```text
图鉴列表已切到 codex_entry，但旧来源 DTO 仍被多个业务接口复用。
后续应做统一来源 VO 替换或按接口分批替换，但不属于 reward/cost 迁移。
```

## 九、是否需要继续 reward_rule/cost_rule 迁移

当前不需要继续新增 reward_rule/cost_rule 迁移阶段。

覆盖缺口摘要：

```text
ACHIEVEMENT reward_rule missing：0
DAILY_TASK reward_rule missing：0
LONG_TASK cost_rule missing：0
LONG_TASK reward_rule missing：0
SECRET_REALM_ENTRY cost_rule missing：0
SECRET_REALM_FIRST_CLEAR reward_rule missing：0
SECT_TASK cost_rule missing：0
SECT_TASK reward_rule missing：0
WORLD_BOSS_TIER reward_rule missing：0
```

如果后续发现 reward_rule/cost_rule 仍有必须处理的问题，只允许进入一个合并型收敛阶段，范围必须是：

```text
统一列出所有剩余缺口。
统一修复映射或开关问题。
统一补测试和真实 MySQL 校验。
统一输出删除条件。
禁止继续追加按模块拆分的 4.7-K / 4.7-L / 4.7-M。
禁止把 reward_rule 和 cost_rule 拆成两个阶段计划。
```

## 十、下一步建议

下一步建议只做一个阶段：

```text
开关预发默认开启与 fallback 观测阶段。
```

阶段目标：

```text
不新增表。
不新增 reward_rule/cost_rule 迁移。
不删除旧字段。
按候选顺序在预发开启开关。
记录新链路命中与 fallback 命中。
确认 RewardGrantExecutor / CostRuleConsumeService / DropService 写入结果稳定。
输出每个 legacy 字段的删除条件状态。
```

完成该阶段后，才能进入删除准备或独立大项：

```text
旧 reward_json / cost_json 删除准备。
effect_json 实际执行迁移。
秘境步骤结构化。
旧来源 DTO 替换。
reward_record.reward_json 最终删除。
```
