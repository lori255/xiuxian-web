# 4.7-J 后收敛盘点与下一步必要性判断

> 目的：阶段 4.7-J 之后，不再机械追加迁移阶段。先确认哪些工作仍有必要，哪些已经进入删除准备，哪些应暂停，避免继续扩张计划并陷入局部重构。

## 一、结论

当前不建议继续直接编写新的迁移阶段计划。

当前主要问题已经从“缺少新模型”转为：

```text
新链路已大量落地，但多数默认开关仍为 false。
旧 JSON / 旧表多数仍作为 fallback 或配置快照保留。
部分旧 DTO / 旧 source 服务仍被多个业务接口复用，不能因为图鉴页切走就直接删除。
item_template.effect_json 和秘境 drop_table_json 已超出普通 reward/cost 迁移边界，属于更大的执行模型重构。
```

下一步应该先做：

```text
开关与 fallback 调用盘点
覆盖率校验汇总
删除条件审计
线上/预发默认开启顺序判断
```

而不是继续新增 `4.7-K` 之类的迁移阶段。

## 二、当前已完成迁移范围

已具备新模型或新执行链路：

```text
drop_rule / drop_rule_item
DropService
DropRewardAdapter
RewardGrantCommand
RewardGrantExecutor
reward_record_target
meta_code_registry
codex_entry / player_codex_unlock
reward_rule / reward_rule_item
cost_rule / cost_rule_item
effect_rule / effect_rule_item
```

已完成第一轮规则化或切换试点：

```text
NPC 掉落来源和战斗掉落试点
MAP_NODE GATHER 掉落来源和执行试点
daily_task_template.reward_json
secret_realm_template.drop_table_json 中 step.reward
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
item_template.effect_json 展示读取
```

## 三、仍保留的旧 JSON / 旧表 / 旧 DTO / 旧 adapter

### 仍保留的旧 JSON / 旧表

```text
npc_template.drop_table_json
map_node_item_drop
daily_task_template.reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
player_long_task.cost_json
player_long_task.reward_json
achievement_template.reward_json
secret_realm_template.drop_table_json
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
item_template.effect_json
reward_record.reward_json
```

### 仍保留的旧 DTO / service / adapter

```text
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService
InventoryService.itemCatalog()
/api/items/catalog
frontend api.itemCatalog()
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider
LegacyItemEffectAdapter
DropTableParser
RewardService.grant(rewardJson)
```

## 四、每项当前是否仍被真实执行链路依赖

### 仍被执行链路依赖，不能删除

```text
RewardService.grant(rewardJson)
```

原因：

```text
多个 reward_rule 新链路默认开关仍为 false。
新链路 Optional.empty() 或异常时仍 fallback 到旧 rewardJson。
删除它会破坏灰度和回滚能力。
```

```text
item_template.effect_json
```

原因：

```text
背包物品使用、装备属性解析、前端物品效果展示、市集/商人/宗门 DTO 仍读取 effectJson。
effect_rule 目前主要完成展示读取，尚未替代所有实际效果执行。
```

```text
secret_realm_template.drop_table_json
```

原因：

```text
不仅承载 reward，还承载秘境步骤结构、类型、NPC、事件、陷阱、采集等流程语义。
这不是简单 reward_rule 迁移能删除的字段。
```

```text
ItemCatalogSourceService / ItemCatalogSourceResponse
```

原因：

```text
图鉴页已切到 codex，但突破、配方、市场、商人、宗门商店、技能来源等接口仍复用旧来源 DTO。
删除前必须先设计这些接口的新来源契约。
```

### 已有新模型替代，但仍作为 fallback / 快照保留

```text
npc_template.drop_table_json
map_node_item_drop
daily_task_template.reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
```

这些项不应继续做“第一轮迁移”，因为第一轮已经完成。后续重点是：

```text
确认新表覆盖率。
确认新链路线上默认开启。
统计 fallback 是否仍被调用。
满足删除条件后再删除字段或旧 service。
```

### 可以暂时保留，不需要立刻迁移

```text
player_long_task.cost_json
player_long_task.reward_json
reward_record.reward_json
```

原因：

```text
player_long_task.*_json 是长期任务实例快照，和模板配置 JSON 不完全相同。
reward_record.reward_json 已有 reward_record_target 双写，短期保留有利于旧查询兼容。
它们不是当前最值得继续拆阶段的瓶颈。
```

## 五、开关状态与收敛重点

当前真正应该收敛的是这些默认 false 的开关：

```text
drop.npc.enabled
drop.map_node.enabled
reward.daily-task.enabled
reward.secret-realm-step.enabled
reward.secret-realm-first-clear.enabled
cost.secret-realm-entry.enabled
reward.world-boss-tier.enabled
cost.sect-task.enabled
reward.sect-task.enabled
cost.long-task.enabled
reward.long-task.enabled
reward.achievement.enabled
```

这些开关的下一步不是新增表，而是判断是否可以：

```text
在预发环境默认开启。
按模块灰度开启。
记录 fallback 调用次数。
确认 reward_record / cost / 背包 / 灵石行为一致。
确认线上无异常后再考虑删除旧 JSON。
```

## 六、哪些只是删除准备问题

以下项已有替代模型，后续主要是删除条件审计：

```text
npc_template.drop_table_json -> drop_rule/drop_rule_item(owner_type=NPC)
map_node_item_drop -> drop_rule/drop_rule_item(owner_type=MAP_NODE, drop_channel)
daily_task_template.reward_json -> reward_rule/reward_rule_item(owner_type=DAILY_TASK)
sect_task_template.cost_json -> cost_rule/cost_rule_item(owner_type=SECT_TASK)
sect_task_template.reward_json -> reward_rule/reward_rule_item(owner_type=SECT_TASK)
long_task_template.cost_json -> cost_rule/cost_rule_item(owner_type=LONG_TASK)
long_task_template.reward_json -> reward_rule/reward_rule_item(owner_type=LONG_TASK)
achievement_template.reward_json -> reward_rule/reward_rule_item(owner_type=ACHIEVEMENT)
secret_realm_template.first_clear_reward_json -> reward_rule/reward_rule_item(owner_type=SECRET_REALM_FIRST_CLEAR)
secret_realm_template.entry_cost_json -> cost_rule/cost_rule_item(owner_type=SECRET_REALM_ENTRY)
world_boss_template.contribution_reward_json -> world_boss_reward_tier + reward_rule/reward_rule_item(owner_type=WORLD_BOSS_TIER)
```

删除准备必须先满足：

```text
新表覆盖率校验为 0 缺口。
新链路默认开启并线上验证稳定。
旧 fallback 调用计数为 0 或只剩可解释的异常回滚场景。
配置侧不再写旧 JSON。
有备份和回滚方案。
mvn test / npm run build 通过。
```

## 七、哪些还必须继续迁移或切换执行链路

### 必须继续，但不应马上拆成新阶段：开关默认开启与 fallback 观测

这是当前最必要工作。

原因：

```text
没有默认开启和 fallback 观测，旧 JSON 永远不能删除。
继续新增模型只会增加维护面，而不会减少 legacy 依赖。
```

建议只做一个收敛工作包：

```text
生成所有新旧链路覆盖率 SQL 汇总。
给关键 fallback 增加可观测日志/计数，或确认现有日志足够。
制定预发默认开启顺序。
制定每个开关的回滚方式。
```

### 必须继续，但应单独立项：item_template.effect_json 实际执行迁移

这是大项，不应混入 reward/cost 收尾。

原因：

```text
effect_json 仍参与物品使用、装备属性、前端展示和多个 DTO。
effect_rule 当前不足以替代所有实际执行。
```

只有当目标明确为“物品效果执行模型重构”时，才进入计划。

### 必须继续，但应单独立项：秘境步骤结构模型

这是大项，不应继续塞进 reward_rule。

原因：

```text
secret_realm_template.drop_table_json 不只是 reward。
它包含秘境 step/type/title/npc/event/trap/gather 等流程结构。
```

只有当目标明确为“秘境流程模型结构化”时，才进入计划。

### 必须继续，但应先评估收益：旧来源 DTO 统一替换

这是中型项。

原因：

```text
ItemDetailVO / CodexItemEntryVO 已建立新物品详情模型。
但多个业务页面仍使用 ItemCatalogSourceResponse。
删除旧来源 DTO 前，需要替换这些页面和接口的来源契约。
```

这项可以做，但不应和开关默认开启混在一个阶段。

## 八、哪些不建议继续投入

短期不建议继续拆：

```text
继续为每个已迁移 reward_json 再写单独迁移阶段。
继续扩展 legacy adapter。
把秘境步骤结构强行塞进 reward_rule。
把称号奖励强行塞进当前 reward_rule target。
为了删除 effect_json 而一次性改背包、装备、前端、市集、商人、宗门所有 DTO。
```

理由：

```text
这些工作会扩大风险面，但不会立刻减少 legacy fallback。
当前瓶颈不是缺表，而是缺默认切换、观测和删除条件验证。
```

## 九、是否确实需要下一阶段

需要，但下一阶段不应是新领域迁移。

下一阶段应该是：

```text
收敛审计阶段：开关、fallback、覆盖率、删除条件核对。
```

不应该是：

```text
继续新增 reward_rule/cost_rule 迁移批次。
继续扩大 effect_rule。
直接删除旧字段。
直接改所有前端来源 DTO。
```

如果盘点后仍确认存在必须继续迁移的 reward_rule / cost_rule 项，处理方式必须收敛：

```text
不再拆成 4.7-K、4.7-L、4.7-M 等按模块递增阶段。
统一放入一个合并阶段计划。
该计划只允许覆盖“剩余确实未迁移或未接入的 reward_rule/cost_rule 项”。
该计划必须同时列出哪些项只是开关默认开启、fallback 观测或删除准备问题，不能伪装成新迁移。
该计划完成后不得继续追加同类 reward_rule/cost_rule 迁移阶段，除非出现全新业务域。
```

## 十、建议的下一步输出

如果继续推进，下一份文档应该只回答：

```text
哪些开关可以优先在预发开启。
开启前需要执行哪些覆盖率 SQL。
开启后观察哪些 fallback 日志/计数。
每个开关的回滚方式是什么。
哪些旧字段在观察期结束后可进入删除准备。
```

建议命名：

```text
docs/phase-convergence-toggle-and-fallback-audit-plan.md
```

注意：这不是新模型计划，不新增 Flyway，不改业务逻辑，除非明确发现缺少必要观测能力。
