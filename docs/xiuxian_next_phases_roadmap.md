# xiuxian-web 后续阶段路线总文档

> 目标：把已落地的 `drop_rule/drop_rule_item`、`DropService`、`DropRewardAdapter` 继续推进到真实执行链路，最终删除旧 JSON、旧关系表、旧 DTO 和前端旧映射。
> 原则：每个阶段必须小闭环、可验证、可回滚；不允许在同一阶段同时做“新模型 + 执行切换 + 删除旧逻辑”。
> 阶段间规则：完成一个阶段后，不能一味继续新增计划。进入下一阶段计划前，必须先明确“是否还需要下一步”和“下一步还缺什么”。

> 当前更新时间：2026-06-11
> 当前执行位置：默认开启持续观察与删除条件审计阶段已完成，结果见 docs/phase-default-on-observation-deletion-audit-result.md。
> 审计结论：reward/cost 收敛阶段无启动条件；观察类阶段到此终止，不再追加观察轮次。
> 默认开启落地阶段（V82）已完成：12 个开关默认值已翻为 true，新链路成为默认执行路径。
> 计划见 docs/phase-default-on-flyway-switch-plan.md，结果见 docs/phase-default-on-flyway-switch-result.md。
> 阶段 4.8 删除阶段已完成（V83）：全部旧 JSON 列/旧表/旧 DTO/legacy adapter/12 个迁移开关/全部 fallback 已删除，规则表成为唯一执行与展示数据源。
> 计划见 docs/phase-4-8-legacy-deletion-plan.md，结果见 docs/phase-4-8-implementation-result.md。
> effect_json 实际执行迁移已完成（V84）：item_template.effect_json 已删除，物品使用/装备属性执行链切 effect_rule，功法书投放写规则不写 JSON，前端切 effectPreview。
> 计划见 docs/phase-effect-json-execution-migration-plan.md，结果见 docs/phase-effect-json-execution-migration-result.md。
> 【"一切可配置化"主线至此全部完成】：奖励/成本/掉落/物品效果均由规则表驱动，game_config 承载全部调参。
> 剩余独立小项：facility effect / 秘境步骤结构化 / SKILL_MANUAL 入口。
> 阶段 3.6 实现结果文档：`docs/phase-3-6-implementation-result.md`
> 阶段 3.7 执行计划文档：`docs/phase-3-7-npc-battle-drop-new-chain-plan.md`
> 阶段 3.7 实现结果文档：`docs/phase-3-7-implementation-result.md`
> 阶段 3.8 执行计划文档：`docs/phase-3-8-npc-legacy-drop-deprecation-plan.md`
> 阶段 3.8 实现结果文档：`docs/phase-3-8-implementation-result.md`
> 阶段 3.9 执行计划文档：`docs/phase-3-9-drop-channel-modeling-plan.md`
> 阶段 3.9 实现结果文档：`docs/phase-3-9-implementation-result.md`
> 阶段 4.0 执行计划文档：`docs/phase-4-0-map-node-drop-execution-switch-plan.md`
> 阶段 4.0 实现结果文档：`docs/phase-4-0-implementation-result.md`
> 阶段 4.1 执行计划文档：`docs/phase-4-1-map-node-legacy-deprecation-plan.md`
> 阶段 4.1 实现结果文档：`docs/phase-4-1-implementation-result.md`
> 阶段 4.2 执行计划文档：`docs/phase-4-2-reward-record-structure-plan.md`
> 阶段 4.2 实现结果文档：`docs/phase-4-2-implementation-result.md`
> 阶段 4.3 执行计划文档：`docs/phase-4-3-meta-code-registry-plan.md`
> 阶段 4.3 实现结果文档：`docs/phase-4-3-implementation-result.md`
> 阶段 4.4 执行计划文档：`docs/phase-4-4-codex-entry-plan.md`
> 阶段 4.4 实现结果文档：`docs/phase-4-4-implementation-result.md`
> 阶段 4.5 执行计划文档：`docs/phase-4-5-reward-cost-rule-plan.md`
> 阶段 4.5 实现结果文档：`docs/phase-4-5-implementation-result.md`
> 阶段 4.6 执行计划文档：`docs/phase-4-6-effect-rule-plan.md`
> 阶段 4.6 实现结果文档：`docs/phase-4-6-implementation-result.md`
> 阶段 4.7 执行计划文档：`docs/phase-4-7-secret-realm-world-boss-rule-plan.md`
> 阶段 4.7-A 实现结果文档：`docs/phase-4-7-a-implementation-result.md`
> 阶段 4.7-B 执行计划文档：`docs/phase-4-7-b-secret-realm-first-clear-reward-rule-plan.md`
> 阶段 4.7-B 实现结果文档：`docs/phase-4-7-b-implementation-result.md`
> 阶段 4.7-C 执行计划文档：`docs/phase-4-7-c-world-boss-reward-rule-plan.md`
> 阶段 4.7-C 实现结果文档：`docs/phase-4-7-c-implementation-result.md`
> 阶段 4.7-D 执行计划文档：`docs/phase-4-7-d-secret-realm-entry-cost-rule-plan.md`
> 阶段 4.7-D 实现结果文档：`docs/phase-4-7-d-implementation-result.md`
> 阶段 4.7-E 执行计划文档：`docs/phase-4-7-e-secret-realm-legacy-json-deprecation-plan.md`
> 阶段 4.7-E 实现结果文档：`docs/phase-4-7-e-implementation-result.md`
> 阶段 4.7-F 执行计划文档：`docs/phase-4-7-f-sect-task-cost-rule-plan.md`
> 阶段 4.7-F 实现结果文档：`docs/phase-4-7-f-implementation-result.md`
> 阶段 4.7-G 执行计划文档：`docs/phase-4-7-g-sect-task-reward-rule-plan.md`
> 阶段 4.7-G 实现结果文档：`docs/phase-4-7-g-implementation-result.md`
> 阶段 4.7-H 执行计划文档：`docs/phase-4-7-h-long-task-cost-rule-plan.md`
> 阶段 4.7-H 实现结果文档：`docs/phase-4-7-h-implementation-result.md`
> 阶段 4.7-I 执行计划文档：`docs/phase-4-7-i-long-task-reward-rule-plan.md`
> 阶段 4.7-I 实现结果文档：`docs/phase-4-7-i-implementation-result.md`
> 阶段 4.7-J 执行计划文档：`docs/phase-4-7-j-achievement-reward-rule-plan.md`
> 阶段 4.7-J 实现结果文档：`docs/phase-4-7-j-implementation-result.md`
> 4.7-J 后收敛盘点文档：`docs/phase-convergence-audit-after-4-7-j.md`
> 收敛审计阶段执行计划文档：`docs/phase-convergence-toggle-and-fallback-audit-plan.md`
> 收敛审计阶段结果文档：`docs/phase-convergence-toggle-and-fallback-audit-result.md`
> 开关预发默认开启与 fallback 观测阶段执行计划文档：`docs/phase-toggle-preprod-observation-plan.md`
> 开关预发默认开启与 fallback 观测阶段结果文档：`docs/phase-toggle-preprod-observation-result.md`
> 默认开启持续观察与删除条件审计阶段执行计划文档：`docs/phase-default-on-observation-deletion-audit-plan.md`
> 默认开启持续观察与删除条件审计阶段结果文档：`docs/phase-default-on-observation-deletion-audit-result.md`

---

## 阶段间决策规则

每个阶段完成后，默认不直接生成下一阶段实现计划。

进入下一阶段计划前，必须先做一次“剩余项盘点与必要性判断”，回答：

```text
当前已完成迁移范围是什么。
仍保留哪些旧 JSON / 旧表 / 旧 DTO / 旧 adapter / 旧前端映射。
每个遗留项当前是否仍被真实执行链路依赖。
每个遗留项是否已有新模型、新表、新接口或新服务替代。
哪些只是删除准备问题。
哪些还必须继续迁移或切换执行链路。
是否确实需要下一阶段。
如果需要，下一阶段候选项是什么，为什么它是当前最必要的下一步。
```

禁止在未完成上述判断前直接输出新的阶段执行计划。

如果判断结果是“不需要立即进入下一阶段”，则应输出当前状态、剩余风险、建议暂停点或删除条件核对清单，而不是继续扩张计划。

4.7-J 后已完成一次收敛盘点：

```text
docs/phase-convergence-audit-after-4-7-j.md
```

该盘点结论：

```text
当前不建议继续直接编写新的迁移阶段计划。
当前瓶颈不是缺少新表或新模型，而是开关默认开启、fallback 观测、覆盖率汇总和删除条件审计。
下一步如继续推进，应优先做收敛审计阶段，而不是继续新增 reward_rule/cost_rule 迁移批次。
```

reward_rule / cost_rule 后续唯一入口：

```text
当前收敛审计已确认：不需要继续新增 reward_rule / cost_rule 按模块迁移阶段。
如果后续再次盘点确认仍有必要继续处理 reward_rule / cost_rule，不再按 daily/sect/long/achievement/secret/world 等模块拆分阶段。
如果确实需要迁移，必须合并到一个收敛型阶段计划中统一处理，且只能有一个后续入口：

reward/cost 规则收敛阶段

该入口是 reward_rule / cost_rule 后续迁移的唯一入口，不允许再生成 4.7-K、4.7-L、4.7-M 或任何按模块递增的小阶段。
无论缺口来自 daily_task、sect_task、long_task、achievement、secret_realm、world_boss 还是后续新增模块，都必须在同一个 reward/cost 规则收敛阶段里一次性盘点、一次性计划、一次性验收。
该阶段内部也不得再拆成 daily、sect、long、achievement、secret、world 等按模块子阶段或子计划；允许列任务清单，但所有任务必须归属于同一个阶段计划、同一个验收口径。
该阶段也不得再把 reward_rule 和 cost_rule 拆成两个阶段、两份阶段计划或两条推进链；如果两者都存在真实缺口，必须放进同一份合并计划。
唯一允许的后续计划文档名称为 docs/phase-reward-cost-convergence-plan.md；只有真实缺口被覆盖率 SQL 或业务观测证明后才创建。
该阶段只能在覆盖率复核发现真实缺口时启动，不能作为继续规划的默认下一步。
该阶段必须一次性处理所有剩余 reward_rule / cost_rule 缺口：
1. 明确剩余未迁移项。
2. 明确哪些只是开关默认开启和 fallback 删除问题。
3. 明确哪些确实缺少规则表回填或执行切换。
4. 一次性给出合并迁移和验证清单。
5. 明确完成后是否还存在 reward/cost 遗留项。
6. 禁止继续追加 4.7-K、4.7-L、4.7-M 或任何后续字母编号、按模块扩张的 reward/cost 迁移阶段。
7. 禁止把单个业务模块作为新的独立 reward/cost 迁移阶段。
8. 禁止为了“计划下一步”而启动该阶段；必须有覆盖率 SQL 或真实业务动作观测证据。
9. 禁止把“开关默认 false”“fallback 未删除”“线上观测不足”包装成新的 reward/cost 迁移阶段。
10. 禁止把一个 reward/cost 收敛阶段再拆成多个按模块执行计划；如果迁移确实需要发生，只能作为同一份合并计划中的任务项。
11. 禁止把 reward_rule 和 cost_rule 拆成两个阶段计划；真实缺口必须合并到同一个 reward/cost 收敛计划中。
12. 禁止创建 `docs/phase-4-7-k-*`、`docs/phase-reward-rule-*.md`、`docs/phase-cost-rule-*.md` 这类继续扩张的迁移计划文档。

如果盘点结论只是“开关默认 false、fallback 仍存在、线上观测不足、删除条件未满足”，则不允许启动 reward/cost 迁移阶段，应继续做开关观测、fallback 清理条件核对或删除准备。
```

收敛审计阶段结论：

```text
reward_rule / cost_rule 覆盖缺口当前为 0。
当前主要瓶颈已经从“真实业务动作观测不足”转为“是否可以预发默认开启、fallback 是否可清理、删除条件是否满足”。
下一步应执行 docs/phase-default-on-observation-deletion-audit-plan.md，而不是继续新增迁移阶段。
effect_json 实际执行迁移、秘境步骤结构化、旧来源 DTO 替换、reward_record.reward_json 最终删除是独立大项，不应混入 reward/cost 收尾。
```

当前下一步执行边界：

```text
开关预发默认开启与 fallback 观测阶段已输出 docs/phase-toggle-preprod-observation-result.md。
已确认需要进入“默认开启持续观察与删除条件审计阶段”。
执行计划见 docs/phase-default-on-observation-deletion-audit-plan.md。
不新增 Flyway。
不新增 reward_rule / cost_rule 迁移。
不删除旧字段、旧表、旧 DTO 或 legacy adapter。
不直接进入 4.8 删除阶段。
执行完成后必须输出 docs/phase-default-on-observation-deletion-audit-result.md，并再次回答“是否还需要下一步”和“下一步还缺什么”。
```

开关观测当前结论：

```text
控制面开关验证完成：12 个开关均可在 V81 受控验证库开启并回滚，最终恢复 false。
覆盖率复核完成：reward/cost/drop 缺口为 0，ITEM effect_rule 缺口仍为 25。
代码级新链路与 fallback 测试通过。
mvn test 通过：Tests run: 707, Failures: 0, Errors: 0, Skipped: 9。
npm run build 通过。
每日任务、成就、宗门任务 cost/reward、长期任务 cost/reward、秘境 entry cost + step reward + first clear reward 已完成真实业务动作观测。
reward_record_target 已通过 DAILY_BATTLE_1、FIRST_PILL_USE、SECT_DONATE_STONES、DEEP_CULTIVATION_2H 真实接口产生。
reward_record_target 已通过 HERB_GARDEN_REALM 秘境 entry/step/first-clear 真实接口继续验证。
世界 Boss 贡献档位、地图节点 GATHER、NPC 战斗掉落已完成真实业务动作观测。
reward_record_target 已通过 WORLD_BOSS、MAP_NODE GATHER、NPC BATTLE 真实接口继续验证；fallback 场景未新增 reward_record_target。
12 个开关真实业务动作观测已完成，最终验证库状态已恢复为 false。
旧字段/旧表/旧 DTO 删除条件未满足。
下一步不是新增迁移阶段，应执行默认开启持续观察、异常日志复核和删除条件审计计划，不应直接进入 4.8 删除阶段。
```

---

## 0. 当前状态

已完成：

```text
3.1-A：物品详情来源/用途新模型
3.2：NPC 掉落来源迁移到 drop_rule/drop_rule_item
3.3：地图节点掉落来源迁移到 drop_rule/drop_rule_item
3.4：DropService 统一掉落计算内核
3.5：DropRollResult -> RewardGrantTargetCommand 适配契约
3.6：RewardGrantExecutor / RewardGrantCommand 发放入口
3.7：NPC 战斗掉落试点接入新链路
3.8：NPC 旧 JSON 降级与删除准备
3.9：drop_channel/drop_type 建模
4.0：地图节点实际掉落执行切换
4.1：地图旧表降级与删除准备
4.2：reward_record 结构化
4.3：meta_code_registry 展示字典
4.4：codex_entry / player_codex_unlock 替代旧图鉴
4.5：daily_task reward_rule 第一轮迁移
4.6：effect_rule 替换 item_template.effect_json 第一轮展示迁移
4.7-A：secret_realm_template.drop_table_json 秘境步骤奖励规则化第一轮实现
4.7-B：secret_realm_template.first_clear_reward_json 秘境首通奖励规则化第一轮实现
4.7-C：world_boss_template.contribution_reward_json 世界 Boss 贡献档位奖励规则化第一轮实现
4.7-D：secret_realm_template.entry_cost_json 秘境入场成本规则化第一轮实现
4.7-E：秘境旧 JSON 降级与删除准备
4.7-F：sect_task_template.cost_json 宗门任务成本规则化第一轮实现
4.7-G：sect_task_template.reward_json 宗门任务奖励规则化第一轮实现
4.7-H：long_task_template.cost_json 长期任务成本规则化第一轮实现
4.7-I：long_task_template.reward_json 长期任务奖励规则化第一轮实现
4.7-J：achievement_template.reward_json 成就奖励规则化第一轮实现
```

当前新链路：

```text
drop_rule/drop_rule_item
-> DropService.roll()
-> DropRollResult
-> DropRewardAdapter.toRewardTargets()
-> RewardGrantTargetCommand
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
-> RewardSummary
-> 玩家背包 / 灵石 / reward_record
```

当前新链路边界：

```text
RewardGrantExecutor 已可通过测试或独立调用真实写入玩家背包、灵石、reward_record。
RewardGrantExecutor 已双写 reward_record.reward_json + reward_record_target。
meta_code_registry 已落地，ItemDetailVO / ItemSourceVO / ItemUsageVO 展示名优先来自后端 meta 字典。
codex_entry / player_codex_unlock 已落地，ItemCodexView.vue 已切换到 /api/codex/items。
reward_rule / reward_rule_item 已落地，daily_task_template.reward_json 已完成第一轮规则化回填。
effect_rule / effect_rule_item 已落地，ItemDetailVO / CodexItemEntryVO / ItemUsageVO 展示优先读取新表。
SECRET_REALM_STEP reward_rule 第一轮已实现，秘境步骤奖励可在开关开启且规则存在时走 RewardGrantExecutor。
SECRET_REALM_FIRST_CLEAR reward_rule 第一轮已实现，秘境首通奖励可在开关开启且规则存在时走 RewardGrantExecutor。
SECRET_REALM_ENTRY cost_rule 第一轮已实现，秘境入场成本可在开关开启且规则存在时走 CostRuleConsumeService。
WORLD_BOSS_TIER reward_rule 第一轮已实现，世界 Boss 贡献档位奖励可在开关开启且规则存在时走 RewardGrantExecutor。
SECT_TASK cost_rule 第一轮已实现，宗门任务成本可在开关开启且规则存在时走 CostRuleConsumeService。
SECT_TASK reward_rule 第一轮已实现，宗门任务奖励可在开关开启且规则存在时走 RewardGrantExecutor。
secret_realm_template 三类旧 JSON 字段已标记为迁移残留；drop_table_json 的步骤结构仍未结构化。
NPC 战斗试点已可在开关开启且有 NPC drop_rule 时接入新链路。
MAP_NODE 已具备 GATHER / SKILL_MANUAL channel 规则。
WorldMapService 的 GATHER 已可在开关开启且有 GATHER drop_rule 时接入新链路。
drop.map_node.enabled 默认 false，线上默认仍走旧地图掉落逻辑。
reward.daily-task.enabled 默认 false，线上默认仍走旧每日任务 rewardJson 逻辑。
reward.secret-realm-step.enabled 默认 false，线上默认仍走旧秘境步骤 rewardJson 逻辑。
reward.secret-realm-first-clear.enabled 默认 false，线上默认仍走旧秘境首通 rewardJson 逻辑。
cost.secret-realm-entry.enabled 默认 false，线上默认仍走旧秘境入场成本 JSON 逻辑。
reward.world-boss-tier.enabled 默认 false，线上默认仍走旧世界 Boss 贡献奖励 JSON 逻辑。
cost.sect-task.enabled 默认 false，线上默认仍走旧宗门任务 cost_json 逻辑。
reward.sect-task.enabled 默认 false，线上默认仍走旧宗门任务 reward_json 逻辑。
cost.long-task.enabled 默认 false，线上默认仍走旧长期任务 cost_json 逻辑。
reward.long-task.enabled 默认 false，线上默认仍走旧长期任务 reward_json 逻辑。
```

仍未完成的执行验证 / 替代项：

```text
BattleEngine
RewardService 旧 grant(rewardJson)
SKILL_MANUAL 玩家动作入口
秘境步骤结构化模型
部分 reward/cost 开关的真实业务动作观测
旧 rewardJson / costJson fallback 删除条件审计
```

当前已试点接入：

```text
BattleRewardResolver 在 drop.npc.enabled=true 且 NPC 有 enabled drop_rule 时，
可走 DropService + DropRewardAdapter + RewardGrantExecutor。
默认开关 drop.npc.enabled=false，仍走旧链路。

WorldMapService 在 drop.map_node.enabled=true 且 MAP_NODE 有 enabled GATHER drop_rule 时，
GATHER 可走 DropService + DropRewardAdapter + RewardGrantExecutor。
默认开关 drop.map_node.enabled=false，仍走旧链路。

SecretRealmService 在 reward.secret-realm-step.enabled=true 且 SECRET_REALM_STEP 有 enabled reward_rule 时，
步骤奖励可走 RewardRuleGrantService + RewardGrantExecutor。
SecretRealmService 在 reward.secret-realm-first-clear.enabled=true 且 SECRET_REALM_FIRST_CLEAR 有 enabled reward_rule 时，
首通奖励可走 RewardRuleGrantService + RewardGrantExecutor。
SecretRealmService 在 cost.secret-realm-entry.enabled=true 且 SECRET_REALM_ENTRY 有 enabled cost_rule 时，
入场成本可走 CostRuleConsumeService。
默认三个秘境开关均为 false，仍走旧链路。

WorldBossService 在 reward.world-boss-tier.enabled=true 且 WORLD_BOSS_TIER 有 enabled reward_rule 时，
贡献档位奖励可走 RewardRuleGrantService + RewardGrantExecutor。
默认开关 reward.world-boss-tier.enabled=false，仍走旧链路。

SectService 在 cost.sect-task.enabled=true 且 SECT_TASK 有 enabled cost_rule 时，
宗门任务成本可走 CostRuleConsumeService。
默认开关 cost.sect-task.enabled=false，仍走旧链路。

SectService 在 reward.sect-task.enabled=true 且 SECT_TASK 有 enabled reward_rule 时，
宗门任务奖励可走 RewardRuleGrantService + RewardGrantExecutor。
默认开关 reward.sect-task.enabled=false，仍走旧链路。
```

仍保留的旧逻辑：

```text
npc_template.drop_table_json
map_node_item_drop
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider
/api/items/catalog
ItemCatalogResponse
api.itemCatalog() 迁移期方法
其他前端旧展示映射
daily_task_template.reward_json
sect_task_template.reward_json（已完成第一轮规则化，但仍保留为迁移期 fallback）
sect_task_template.cost_json（已完成第一轮规则化，但仍保留为迁移期 fallback）
long_task_template.reward_json / cost_json
achievement_template.reward_json
secret_realm_template.*_json
world_boss_template.contribution_reward_json
item_template.effect_json
LegacyItemEffectAdapter
```

---

## 1. 阶段 3.6：RewardGrantExecutor / RewardGrantCommand

状态：

```text
已完成。
实现结果见 docs/phase-3-6-implementation-result.md。
```

### 目标

补齐真实奖励发放入口：

```text
RewardGrantCommand
-> RewardGrantExecutor.grant(command)
-> RewardSummary
-> 玩家背包 / 灵石 / reward_record
```

本阶段可以真实写玩家背包、灵石和 `reward_record`，但只能通过测试或独立调用验证，不能接入战斗、地图、探索等实际业务链路。

已落地边界：

```text
RewardGrantExecutor.grant(command) 已实现。
支持 ITEM 发放。
支持 CURRENCY/SPIRIT_STONE 发放。
写入 reward_record.reward_json，保留旧字段和新追踪字段。
未接入战斗、地图、探索实际业务链路。
```

### 允许做

```text
新增 RewardGrantCommand
新增 RewardGrantExecutor
支持 ITEM 发放
支持 CURRENCY/SPIRIT_STONE 发放
复用 ItemTemplateMapper 查询物品
复用 PlayerItemMapper.upsertQuantity 写背包
复用 PlayerMapper.addRewardStats 写灵石
写 reward_record
返回 RewardSummary
新增 RewardGrantExecutorTest
```

### 禁止做

```text
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不接入战斗实际掉落
不接入地图/探索实际掉落
不修改旧 RewardService.grant(rewardJson) 行为
不删除旧 rewardJson 逻辑
不删除 npc_template.drop_table_json
不删除 map_node_item_drop
不删除 legacy adapter/provider
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不新增 HTTP 接口
默认不新增 Flyway
```

### RewardGrantCommand 建议结构

```java
public record RewardGrantCommand(
        Long playerId,
        String sourceType,
        String sourceId,
        String reason,
        List<RewardGrantTargetCommand> targets
) {}
```

语义：

```text
sourceType/sourceId：业务发放来源，例如 BATTLE、MAP_NODE_ACTION、DAILY_TASK
dropOwnerType/dropOwnerId/dropOwnerCode：掉落规则归属，例如 NPC、MAP_NODE
两者不能混用
```

### RewardGrantExecutor 规则

```text
ITEM：
- targetCode 必须存在
- 使用 ItemTemplateMapper 查询 enabled item
- bindType 为空时默认 BOUND
- 使用 PlayerItemMapper.upsertQuantity 发放
- 写入 RewardSummary.items/messages

CURRENCY：
- 阶段 3.6 只支持 SPIRIT_STONE
- 调 PlayerMapper.addRewardStats(playerId, 0, spiritStone)
- 写入 RewardSummary.spiritStone/messages

未知 targetType / 未知 currency / 非法 quantity：
- warning + 跳过

空 targets 或全部非法：
- 返回空 RewardSummary
- 不写 reward_record
- 不发送实时事件
- 不刷新排行榜
```

### reward_record 兼容 JSON

不改表，继续写 `reward_record.reward_json`。建议格式：

```json
{
  "exp": 0,
  "spiritStone": 30,
  "items": [
    {
      "code": "IRONWOOD_SWORD",
      "quantity": 1,
      "targetType": "ITEM",
      "targetId": 6101,
      "bindType": "BOUND",
      "sourceRuleId": 6300000000000000001,
      "sourceRuleItemId": 6310000000000000003,
      "sourceDropMode": "INDEPENDENT",
      "dropOwnerType": "NPC",
      "dropOwnerId": 1001,
      "dropOwnerCode": "WILD_WOLF_DEMON"
    }
  ],
  "currencies": [
    {
      "code": "SPIRIT_STONE",
      "quantity": 30,
      "sourceRuleId": 6300000000000000001,
      "sourceRuleItemId": 6310000000000000001,
      "sourceDropMode": "INDEPENDENT",
      "dropOwnerType": "NPC",
      "dropOwnerId": 1001,
      "dropOwnerCode": "WILD_WOLF_DEMON"
    }
  ]
}
```

### 验证

```bash
cd backend
mvn -q -Dtest=RewardGrantExecutorTest test

cd backend
mvn test

cd frontend
npm run build
```

必须验证：

```text
ITEM 能写背包
SPIRIT_STONE 能写灵石
ITEM + CURRENCY 能合并 RewardSummary
reward_record 只写一次
reward_record 保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType
空 targets 不写 reward_record
不调用旧 RewardService.grant(rewardJson)
禁止范围无 diff
```

已验证结果：

```text
mvn -q -Dtest=RewardGrantExecutorTest test：通过
mvn test：Tests run: 586, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS
npm run build：成功
禁止范围 diff：无输出
```

---

## 2. 阶段 3.7：NPC 战斗掉落试点接入新链路

状态：

```text
已完成。
计划见 docs/phase-3-7-npc-battle-drop-new-chain-plan.md。
实现结果见 docs/phase-3-7-implementation-result.md。
```

### 目标

只把 NPC 战斗掉落试点切换到新链路：

```text
BattleRewardResolver / BattleEngine
-> DropService.roll(ownerType=NPC, ownerId=npcTemplate.id)
-> DropRewardAdapter.toRewardTargets()
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

本阶段只处理 NPC 掉落，不处理地图、秘境、世界 Boss、任务奖励。

### 接入策略

引入开关：

```text
drop.npc.enabled=true/false
```

逻辑：

```text
if 新开关开启 且 drop_rule 有 enabled NPC rule:
    使用 DropService + RewardGrantExecutor
else:
    使用旧 BattleRewardResolver.buildRewardJson + RewardService.grant()
```

### 必须先分析

```text
BattleRewardResolver.grantWinner()
BattleRewardResolver.buildRewardJson()
BattleEngine 当前如何调用奖励
npc_template.drop_table_json 当前如何生成 rewardJson
rewardMultiplier 当前如何影响 exp/spiritStone/items
战斗基础经验/灵石是否来自 NPC 字段还是 drop_table_json
```

### rewardMultiplier 处理

必须明确旧逻辑中倍率是否作用于：

```text
exp
spiritStone
item quantity
item probability
```

建议最小兼容：

```text
spiritStone quantity 乘倍率
ITEM quantity 是否乘倍率必须对齐旧逻辑
probability 不乘倍率
```

### 禁止做

```text
不删除旧 BattleRewardResolver.buildRewardJson()
不删除 npc_template.drop_table_json
不删除 LegacyNpcDropSourceAdapter
不修改地图/探索逻辑
不修改 /api/items/catalog
不改前端
不做 MAP_NODE 执行切换
```

### 验证

```text
新开关开启 + drop_rule 存在：走 DROP_RULE
新开关关闭：走旧 rewardJson
drop_rule 不存在：走旧 rewardJson
ITEM 可发放
SPIRIT_STONE 可发放
rewardMultiplier 行为与旧逻辑一致
reward_record 写入新扩展 JSON
战斗接口返回 RewardSummary 不破坏前端
mvn test 通过
npm run build 通过
```

已验证结果：

```text
V65__npc_drop_execution_switch.sql 已在真实 MySQL 8.4 新验证库执行成功
drop.npc.enabled=false 已写入 game_config
mvn test：Tests run: 595, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS
npm run build：成功
禁止范围 diff：无输出
```

---

## 3. 阶段 3.8：NPC 掉落旧 JSON 降级与删除准备

状态：

```text
已完成。
计划见 docs/phase-3-8-npc-legacy-drop-deprecation-plan.md。
实现结果见 docs/phase-3-8-implementation-result.md。
```

### 目标

在 NPC 战斗执行新链路稳定后，把旧 NPC 掉落 JSON 降级为迁移残留。

### 允许做

```text
给 npc_template.drop_table_json 标记 deprecated
把 LegacyNpcDropSourceAdapter 标记 deprecated
增加校验 SQL：所有 NPC drop_rule 覆盖旧 drop_table_json
增加删除条件文档
增加测试：NPC 来源展示不再依赖 legacy
```

### 禁止做

```text
不直接删除 npc_template.drop_table_json
不直接删除 LegacyNpcDropSourceAdapter
不删除旧 BattleRewardResolver fallback
不改数据库字段
```

### 删除条件

```text
所有 NPC drop_table_json 已迁移到 drop_rule
NPC 战斗掉落执行已默认走 DropService
线上验证无异常
reward_record 正常
GM/配置侧不再写 drop_table_json
LegacyNpcDropSourceAdapter 无调用
BattleRewardResolver 不再 fallback 旧 JSON
```

### 已落地内容

```text
LegacyNpcDropSourceAdapter 已标记 @Deprecated(since = "3.8", forRemoval = true)。
BattleRewardResolver.buildRewardJson(...) 已标记 @Deprecated(since = "3.8", forRemoval = true)。
DropTableParser 已标明只服务 npc_template.drop_table_json 迁移期 fallback。
新增 docs/sql/phase-3-8-npc-drop-rule-coverage.sql。
补充测试确认新表覆盖时不依赖 legacy，且有 drop_rule 但本次 roll 为空时不 fallback 旧 JSON。
```

### 已验证结果

```text
NPC 覆盖率 SQL 已在真实 MySQL 8.4 验证库 xiuxian_game_phase37 执行成功。
已知非阻塞数据项：ROGUE_CULTIVATOR / FOUNDATION_MANUAL_PAGE，target_id=NULL。
mvn test：Tests run: 598, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS
npm run build：成功
禁止范围 diff：无输出
```

---

## 4. 阶段 3.9：drop_channel/drop_type 建模

状态：

```text
已完成。
计划见 docs/phase-3-9-drop-channel-modeling-plan.md。
实现结果见 docs/phase-3-9-implementation-result.md。
```

### 目标

补齐地图节点掉落通道语义：

```text
map_node_item_drop.drop_type = GATHER / SKILL_MANUAL
```

当前 `drop_rule/drop_rule_item` 没有结构化承载这个字段，不能直接切地图实际执行。

### 推荐方案

给 `drop_rule` 增加：

```text
drop_channel
```

示例：

```text
owner_type = MAP_NODE
owner_id = 1001
drop_channel = GATHER
drop_mode = WEIGHTED
```

### Flyway

```sql
ALTER TABLE drop_rule
ADD COLUMN drop_channel VARCHAR(32) NULL AFTER drop_mode;
```

回填：

```text
NPC：drop_channel = BATTLE
MAP_NODE GATHER：drop_channel = GATHER
MAP_NODE SKILL_MANUAL：drop_channel = SKILL_MANUAL
```

注意：3.3 回填 MAP_NODE 时没有保存 `drop_type`，需要从 `map_node_item_drop` 重新修正 MAP_NODE 规则拆分。

### 验证

```text
MAP_NODE 的 GATHER 和 SKILL_MANUAL 能分开查询
DropService.roll(ownerType, ownerId, channel) 或 context.channel 能限定通道
旧 MAP_NODE 来源展示不受影响
mvn test 通过
真实 MySQL Flyway 通过
```

已验证结果：

```text
V66__drop_rule_channel.sql 已在真实 MySQL 8.4 验证库 xiuxian_game_phase39_v66 执行成功。
NPC：BATTLE enabled 规则 26 条。
MAP_NODE：GATHER enabled 规则 63 条，SKILL_MANUAL enabled 规则 3 条。
V64 混合规则：LEGACY_MIXED disabled 规则 63 条。
MAP_NODE item：GATHER 71，SKILL_MANUAL 126，LEGACY_MIXED 197。
mvn test：Tests run: 601, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS
npm run build：成功
```

---

## 5. 阶段 4.0：地图节点实际掉落执行切换

状态：

```text
已完成。
执行计划见 docs/phase-4-0-map-node-drop-execution-switch-plan.md。
实现结果见 docs/phase-4-0-implementation-result.md。
```

### 目标

将地图/探索实际掉落执行切换到：

```text
DropService.roll(ownerType=MAP_NODE, ownerId=mapNode.id, channel=GATHER/SKILL_MANUAL)
-> DropRewardAdapter
-> RewardGrantExecutor
```

### 必须保留 fallback

```text
新开关关闭：旧 map_node_item_drop 执行
新规则不存在：旧 map_node_item_drop 执行
新规则异常：记录日志并 fallback
```

### 禁止做

```text
不删除 map_node_item_drop
不删除 MapNodeDropRelationProvider
不迁移秘境/世界 Boss
不改前端
```

### 验证

```text
GATHER 能按新规则发放
SKILL_MANUAL 能按新规则发放
fallback 可用
reward_record 有 dropOwner/sourceRule 追踪
前端不变
mvn test 通过
npm run build 通过
```

已验证结果：

```text
V67__map_node_drop_execution_switch.sql 已在真实 MySQL 8.4 验证库 xiuxian_game_phase40_v67 执行成功。
drop.map_node.enabled=false 已插入。
MAP_NODE：GATHER enabled 规则 63 条，SKILL_MANUAL enabled 规则 3 条，LEGACY_MIXED disabled 规则 63 条。
mvn test：Tests run: 607, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS
npm run build：成功
```

---

## 6. 阶段 4.1：地图旧表降级与删除准备

状态：

```text
已完成。
执行计划见 docs/phase-4-1-map-node-legacy-deprecation-plan.md。
实现结果见 docs/phase-4-1-implementation-result.md。
```

### 目标

将 `map_node_item_drop` 降级为迁移残留。

### 允许做

```text
标记 MapNodeDropRelationProvider deprecated
标记 map_node_item_drop deprecated
新增覆盖率校验 SQL
新增删除条件文档
```

### 禁止做

```text
不直接删除 map_node_item_drop
不直接删除 MapNodeDropRelationProvider
```

### 删除条件

```text
地图实际掉落默认走 DropService
GATHER/SKILL_MANUAL 语义已完整建模
线上验证无异常
旧表无写入
所有来源展示和执行链路均不依赖旧表
```

已验证结果：

```text
MapNodeDropRelationProvider 已标记 @Deprecated(since = "4.1", forRemoval = true)。
旧 WorldMapService fallback 边界已注释。
覆盖率 SQL 已落地：docs/sql/phase-4-1-map-node-drop-coverage-check.sql。
真实 MySQL 8.4 验证库 xiuxian_game_phase40_v67 执行覆盖率 SQL：
  map_node_item_drop enabled：197
  GATHER：71
  SKILL_MANUAL：126
  新表缺失覆盖：0
  新表 target_id 缺失/禁用 item：0
  LEGACY_MIXED enabled：0
mvn test：Tests run: 608, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS
npm run build：成功
```

---

## 7. 阶段 4.2：reward_record 结构化

状态：

```text
已完成。
执行计划见 docs/phase-4-2-reward-record-structure-plan.md。
实现结果见 docs/phase-4-2-implementation-result.md。
```

### 目标

把当前 JSON 记录逐步拆成结构化记录。

### 可选设计

```text
reward_record
reward_record_target
```

`reward_record_target` 字段：

```text
id
reward_record_id
target_type
target_id
target_code
quantity
bind_type
source_rule_id
source_rule_item_id
source_drop_mode
drop_owner_type
drop_owner_id
drop_owner_code
created_at
```

### 原则

```text
先新增结构化表
新 executor 双写 reward_json + reward_record_target
旧查询继续读 reward_json
验证稳定后前端/记录页再切结构化查询
```

### 禁止做

```text
不直接删 reward_json
不破坏旧 RecordsService
```

---

## 8. 阶段 4.3：meta_code_registry 展示字典

状态：

```text
已完成。
执行计划见 docs/phase-4-3-meta-code-registry-plan.md。
实现结果见 docs/phase-4-3-implementation-result.md。
```

### 目标

替换后端和前端散落的展示映射：

```text
sourceType
itemType
rarity
realm
dropMode
targetType
bindType
```

新增：

```text
meta_code_registry
```

建议字段：

```text
id
category
code
name
description
sort_order
enabled
created_at
updated_at
```

### 迁移对象

```text
前端 sourceTypeLabels
frontend/src/utils/format.ts 中 itemType/rarity/realm 映射
后端 sourceTypeName/dropModeName 等硬编码
```

### 原则

```text
先后端返回 name
前端只展示后端 name
旧前端映射作为 fallback
稳定后删除前端映射
```

---

## 9. 阶段 4.4：codex_entry / player_codex_unlock

状态：

```text
已完成。
执行计划见 docs/phase-4-4-codex-entry-plan.md。
实现结果见 docs/phase-4-4-implementation-result.md。
```

### 目标

正式替代旧：

```text
/api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
```

新增：

```text
codex_entry
player_codex_unlock
```

### 新接口

```text
GET /api/codex/items
GET /api/items/{code}/detail
```

已落地：

```text
GET /api/codex/items 已实现。
ItemCodexView.vue 已改用 api.codexItems()。
ItemCodexView.vue 不再调用 api.itemCatalog()。
ItemCodexView.vue 不再维护 sourceTypeLabels。
V70__codex_entry_items.sql 已在真实 MySQL 8.4 验证通过。
```

### 迁移原则

```text
列表走 codex_entry
详情继续走 ItemDetailVO
解锁状态走 player_codex_unlock
旧 /api/items/catalog 保留一段迁移期
```

### 删除条件

```text
/api/codex/items 已实现
前端所有页面不再调用 api.itemCatalog()
后端没有调用旧 catalog DTO
线上验证完成
```

之后删除：

```text
/api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService 中旧 DTO 方法
前端 ItemCodexView.vue 旧映射
```

---

## 10. 阶段 4.5：reward_rule / cost_rule 历史完成项与唯一收敛入口

状态：

```text
已完成第一轮 daily_task_template.reward_json 迁移。
4.7-F 已单独完成 sect_task_template.cost_json 第一轮迁移。
4.7-G 已单独完成 sect_task_template.reward_json 第一轮迁移。
4.7-H 已单独完成 long_task_template.cost_json 第一轮迁移。
4.7-I 已单独完成 long_task_template.reward_json 第一轮迁移。
4.7-J 已单独完成 achievement_template.reward_json 第一轮迁移。
执行计划见 docs/phase-4-5-reward-cost-rule-plan.md。
实现结果见 docs/phase-4-5-implementation-result.md。
4.7-F 执行计划见 docs/phase-4-7-f-sect-task-cost-rule-plan.md。
4.7-F 实现结果见 docs/phase-4-7-f-implementation-result.md。
4.7-G 执行计划见 docs/phase-4-7-g-sect-task-reward-rule-plan.md。
4.7-G 实现结果见 docs/phase-4-7-g-implementation-result.md。
4.7-H 执行计划见 docs/phase-4-7-h-long-task-cost-rule-plan.md。
4.7-H 实现结果见 docs/phase-4-7-h-implementation-result.md。
4.7-I 执行计划见 docs/phase-4-7-i-long-task-reward-rule-plan.md。
4.7-I 实现结果见 docs/phase-4-7-i-implementation-result.md。
4.7-J 执行计划见 docs/phase-4-7-j-achievement-reward-rule-plan.md。
4.7-J 实现结果见 docs/phase-4-7-j-implementation-result.md。
收敛审计结果见 docs/phase-convergence-toggle-and-fallback-audit-result.md。
收敛审计确认 reward_rule / cost_rule 当前覆盖缺口为 0，不再继续拆分新的 reward/cost 迁移阶段。
后续如确有 reward/cost 迁移缺口，只能进入本章节定义的“reward/cost 规则收敛阶段”，不得再新增按模块编号的迁移阶段。
```

### 历史目标

替换任务、成就、长任务、宗门任务等旧 JSON：

```text
daily_task_template.reward_json
sect_task_template.reward_json
sect_task_template.cost_json
long_task_template.reward_json
long_task_template.cost_json
achievement_template.reward_json
secret_realm_template.entry_cost_json
secret_realm_template.first_clear_reward_json
```

新增：

```text
reward_rule
reward_rule_item
cost_rule
cost_rule_item
```

### 当前原则

```text
第一轮从 daily_task_template.reward_json 开始
后续已推进到 4.7-J
新表优先，旧 JSON fallback
RewardGrantExecutor 作为统一发放入口
4.7-J 后停止逐模块拆分
如确有剩余 reward/cost 缺口，只允许进入一个合并的 reward/cost 规则收敛阶段
该阶段必须覆盖所有剩余缺口，不能再拆为 daily、sect、long、achievement、secret、world 等阶段
该阶段内部不能再生成按模块子计划；只能在同一阶段内列任务清单并统一验收
该阶段不是默认下一步；只有覆盖率 SQL 或真实业务动作观测证明 reward_json / cost_json 仍有规则表缺口时才允许启动
```

4.7-J 后收敛修正：

```text
逐模块迁移已经停止。
当前不再新增 reward_rule / cost_rule 按模块迁移阶段。
后续如果 reward/cost 仍有真实覆盖缺口，只能合并为一个“reward/cost 规则收敛阶段”统一处理。
该收敛阶段不是默认下一阶段，只有覆盖率 SQL 或真实业务观测证明仍有未迁移 reward_json / cost_json 时才启动。
该收敛阶段必须一次性盘点并处理所有剩余 reward/cost 缺口，不能再拆成 daily、sect、long、achievement、secret、world 等模块阶段。
该收敛阶段内部也不能再拆成按模块子计划；可以列任务项，但不能继续制造新的阶段编号或执行计划链。
如果剩余问题只是开关默认关闭、fallback 仍存在、线上观测不足或删除条件未满足，则不属于 reward/cost 迁移，应进入观测或删除准备，不得新增迁移批次。
当前优先级是开关预发默认开启、fallback 观测和删除条件核对。
```

唯一可选阶段定义：

```text
阶段名称：reward/cost 规则收敛阶段。
唯一计划文档：docs/phase-reward-cost-convergence-plan.md。
启动条件：覆盖率 SQL 或真实业务动作观测证明仍有 reward_json / cost_json 迁移缺口。
不启动条件：仅存在开关默认 false、fallback 仍在、线上观测不足、删除条件未满足。
阶段范围：一次性盘点并处理全部剩余 reward_rule / cost_rule 缺口。
禁止范围：不得再创建 4.7-K、4.7-L、4.7-M 或任何按单个业务模块命名的新 reward/cost 迁移阶段；也不得把该阶段内部拆成按模块子计划；也不得把 reward_rule 和 cost_rule 拆成两个阶段计划。
完成条件：输出剩余缺口为 0 或明确列出不可迁移项及其阻塞原因；同时给出删除旧 JSON/fallback 的前置条件。
当前状态：收敛审计显示 reward_rule / cost_rule 覆盖缺口为 0，因此该阶段暂不启动。
```

4.5 历史第一轮不做：

```text
不迁移 sect_task_template
不迁移 long_task_template
不迁移 achievement_template
不迁移 secret_realm_template
不迁移 world_boss_template
不新增 cost_rule / cost_rule_item，除非计划重新确认
不删除 daily_task_template.reward_json
```

已落地边界：

```text
V71__daily_task_reward_rule.sql 已创建 reward_rule / reward_rule_item。
已回填 DAILY_TASK 规则 48 条、规则项 143 条。
GoalService.claim() 已支持 reward.daily-task.enabled=true 时优先走 reward_rule 新链路。
reward.daily-task.enabled 默认 false，线上默认继续走旧 rewardJson。
旧 RewardService.grant(rewardJson) 行为未修改。
```

已验证结果：

```text
V71 已在真实 MySQL 8.4 验证库 xiuxian_game_phase45_v71 执行成功。
target_type 分布：CURRENCY/SPIRIT_STONE 48，STAT/EXP 48，ITEM 47。
未知 ITEM：无。
mvn test：Tests run: 628, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

---

## 11. 阶段 4.6：effect_rule

状态：

```text
已完成第一轮 item_template.effect_json 展示迁移。
执行计划见 docs/phase-4-6-effect-rule-plan.md。
实现结果见 docs/phase-4-6-implementation-result.md。
```

### 目标

替换：

```text
item_template.effect_json
```

新增：

```text
effect_rule
effect_rule_item
```

### 迁移对象

```text
丹药效果
装备效果
功法书效果
其他物品使用效果
```

### 原则

```text
先展示迁移
再执行迁移
最后删除 LegacyItemEffectAdapter
```

第一轮边界：

```text
只切换 ItemDetailVO.effectText / CodexItemEntryVO.effectText 的权威数据源。
ItemUsageVO 用途展示优先读取 effect_rule。
不切 InventoryService.useItem()。
不切 EquipmentEffectParser / PlayerService.effectiveStats()。
不删除 item_template.effect_json。
不删除 LegacyItemEffectAdapter。
```

已落地边界：

```text
V72__item_effect_rule.sql 已创建 effect_rule / effect_rule_item。
已从 item_template.effect_json 回填 effect_rule 177 条。
effect_scope 分布：EQUIPMENT 30，SKILL_MANUAL 126，USABLE_ITEM 21。
ItemDetailService / CodexItemService / ItemUsageAggregationService 已优先读取 effect_rule。
新表无数据或无法生成文本时，临时 fallback LegacyItemEffectAdapter。
实际物品使用、装备属性、生效统计仍保持旧执行链路。
```

已验证结果：

```text
V72 已在真实 MySQL 8.4 验证库 xiuxian_game_phase46_v72 执行成功。
未知旧 effects[].type：无。
mvn test：Tests run: 635, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

---

## 12. 阶段 4.7：秘境 / 世界 Boss 掉落规则化

状态：

```text
4.7 总计划已输出。
4.7-A 已完成。
4.7-B 已完成。
4.7-C 已完成。
4.7-D 已完成。
4.7-E 已完成。
4.7-F 已完成。
4.7-G 已完成。
4.7-H 已完成。
4.7-I 已完成。
4.7-J 已完成。
执行计划见 docs/phase-4-7-secret-realm-world-boss-rule-plan.md。
4.7-A 实现结果见 docs/phase-4-7-a-implementation-result.md。
4.7-B 执行计划见 docs/phase-4-7-b-secret-realm-first-clear-reward-rule-plan.md。
4.7-B 实现结果见 docs/phase-4-7-b-implementation-result.md。
4.7-C 执行计划见 docs/phase-4-7-c-world-boss-reward-rule-plan.md。
4.7-C 实现结果见 docs/phase-4-7-c-implementation-result.md。
4.7-D 执行计划见 docs/phase-4-7-d-secret-realm-entry-cost-rule-plan.md。
4.7-D 实现结果见 docs/phase-4-7-d-implementation-result.md。
4.7-E 执行计划见 docs/phase-4-7-e-secret-realm-legacy-json-deprecation-plan.md。
4.7-E 实现结果见 docs/phase-4-7-e-implementation-result.md。
4.7-F 执行计划见 docs/phase-4-7-f-sect-task-cost-rule-plan.md。
4.7-F 实现结果见 docs/phase-4-7-f-implementation-result.md。
4.7-G 执行计划见 docs/phase-4-7-g-sect-task-reward-rule-plan.md。
4.7-G 实现结果见 docs/phase-4-7-g-implementation-result.md。
4.7-H 执行计划见 docs/phase-4-7-h-long-task-cost-rule-plan.md。
4.7-H 实现结果见 docs/phase-4-7-h-implementation-result.md。
4.7-I 执行计划见 docs/phase-4-7-i-long-task-reward-rule-plan.md。
4.7-I 实现结果见 docs/phase-4-7-i-implementation-result.md。
4.7-J 执行计划见 docs/phase-4-7-j-achievement-reward-rule-plan.md。
4.7-J 实现结果见 docs/phase-4-7-j-implementation-result.md。
```

### 目标

迁移：

```text
secret_realm_template.drop_table_json
secret_realm_template.first_clear_reward_json
world_boss_template.contribution_reward_json
```

根据语义拆到：

```text
drop_rule/drop_rule_item
reward_rule/reward_rule_item
```

注意：世界 Boss 贡献奖励不一定是普通掉落，可能更适合：

```text
reward_rule owner_type = WORLD_BOSS_TIER
```

不要强行塞进 `drop_rule`。

历史执行边界：

```text
4.7-A：secret_realm_template.drop_table_json 秘境步骤奖励规则化。
4.7-B：secret_realm_template.first_clear_reward_json 首通奖励规则化。
4.7-C：world_boss_template.contribution_reward_json 世界 Boss 贡献档位奖励规则化。
4.7-D：secret_realm_template.entry_cost_json 秘境入场成本规则化。
4.7-E：秘境旧 JSON 降级与删除准备。
4.7-F：sect_task_template.cost_json 宗门任务成本规则化。
4.7-G：sect_task_template.reward_json 宗门任务奖励规则化。
4.7-H：long_task_template.cost_json 长期任务成本规则化。
4.7-I：long_task_template.reward_json 长期任务奖励规则化。
4.7-J：achievement_template.reward_json 成就奖励规则化。
```

上述列表只是已经发生的历史拆分，不是后续阶段生成模板。4.7-J 之后禁止继续追加 4.7-K、4.7-L、4.7-M 或任何后续字母编号、按模块扩张的 reward/cost 迁移阶段；如确有剩余 reward/cost 迁移缺口，统一回到“reward/cost 规则收敛阶段”一次性处理。

4.7-A 不做：

```text
不迁移 first_clear_reward_json。
不迁移 entry_cost_json。
不迁移 world_boss_template.contribution_reward_json。
不修改前端页面。
不删除 secret_realm_template.drop_table_json。
不删除旧 RewardService.grant(rewardJson) fallback。
```

4.7-A 已落地边界：

```text
V73__secret_realm_step_reward_rule.sql 已新增。
SecretRealmStepRewardRuleProvider 已新增。
RewardRuleGrantService 已支持 grantSecretRealmStep。
SecretRealmService.advance() 非战斗步骤奖励优先走 SECRET_REALM_STEP reward_rule。
SecretRealmService.completeStep() 战斗步骤奖励优先走 SECRET_REALM_STEP reward_rule。
SecretRealmService.claim() first_clear_reward_json 仍走旧 RewardService.grant。
reward.secret-realm-step.enabled 默认 false，线上默认仍走旧链路。
```

4.7-A 已验证结果：

```text
V73 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47a_v73 执行成功。
SECRET_REALM_STEP reward_rule：28 条。
SECRET_REALM_STEP reward_rule_item：60 条。
未匹配 ITEM target_id：无。
reward.secret-realm-step.enabled=false 已写入。
mvn test：Tests run: 642, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-B 执行边界：

```text
只迁移 secret_realm_template.first_clear_reward_json。
新增 owner_type=SECRET_REALM_FIRST_CLEAR 的 reward_rule/reward_rule_item。
新增 reward.secret-realm-first-clear.enabled=false，线上默认仍走旧链路。
不迁移 entry_cost_json。
不迁移 world_boss_template.contribution_reward_json。
不修改 WorldBossService。
不删除 first_clear_reward_json。
```

4.7-B 已落地边界：

```text
V74__secret_realm_first_clear_reward_rule.sql 已新增。
SecretRealmFirstClearRewardRuleProvider 已新增。
RewardRuleGrantService 已支持 grantSecretRealmFirstClear。
SecretRealmService.claim() 首通奖励优先走 SECRET_REALM_FIRST_CLEAR reward_rule。
SecretRealmService.claim() 非首通不触发首通新旧发放链路。
reward.secret-realm-first-clear.enabled 默认 false，线上默认仍走旧链路。
```

4.7-B 已验证结果：

```text
V74 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47b_v74 执行成功。
SECRET_REALM_FIRST_CLEAR reward_rule：8 条。
SECRET_REALM_FIRST_CLEAR reward_rule_item：24 条。
未匹配 ITEM target_id：无。
reward.secret-realm-first-clear.enabled=false 已写入。
mvn test：Tests run: 647, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-C 执行边界：

```text
迁移 world_boss_template.contribution_reward_json。
新增 world_boss_reward_tier 承载 code / label / minDamage / minPercent。
新增 owner_type=WORLD_BOSS_TIER 的 reward_rule/reward_rule_item 承载档位奖励。
新增 reward.world-boss-tier.enabled=false，线上默认仍走旧链路。
不迁移 secret_realm_template.entry_cost_json。
不删除 world_boss_template.contribution_reward_json。
不修改世界 Boss 战斗伤害登记逻辑。
不修改前端页面。
```

4.7-C 已落地边界：

```text
V75__world_boss_tier_reward_rule.sql 已新增。
world_boss_reward_tier 已新增，承载世界 Boss 贡献档位。
WorldBossTierRewardRuleProvider 已新增。
RewardRuleGrantService 已支持 grantWorldBossTier。
WorldBossService.claim() 档位奖励优先走 WORLD_BOSS_TIER reward_rule。
reward.world-boss-tier.enabled 默认 false，线上默认仍走旧链路。
```

4.7-C 已验证结果：

```text
V75 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47c_v75 执行成功。
world_boss_reward_tier：15 条。
WORLD_BOSS_TIER reward_rule：15 条。
WORLD_BOSS_TIER reward_rule_item：56 条。
未匹配 ITEM target_id：无。
reward.world-boss-tier.enabled=false 已写入。
mvn test：Tests run: 652, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-D 执行边界：

```text
只迁移 secret_realm_template.entry_cost_json。
新增 cost_rule / cost_rule_item(owner_type=SECRET_REALM_ENTRY)。
新增 cost.secret-realm-entry.enabled=false，线上默认仍走旧链路。
不迁移 sect_task_template.cost_json。
不迁移 long_task_template.cost_json。
不删除 secret_realm_template.entry_cost_json。
不新增 cost_record。
```

4.7-D 已落地边界：

```text
V76__secret_realm_entry_cost_rule.sql 已新增。
CostRule / CostRuleItem 已新增。
SecretRealmEntryCostRuleProvider 已新增。
CostRuleConsumeService 已新增。
SecretRealmService.start() 入场成本优先走 SECRET_REALM_ENTRY cost_rule。
cost.secret-realm-entry.enabled 默认 false，线上默认仍走旧 entry_cost_json 链路。
```

4.7-D 已验证结果：

```text
V76 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47d_v76 执行成功。
SECRET_REALM_ENTRY cost_rule：8 条。
SECRET_REALM_ENTRY cost_rule_item：8 条。
全部为 CURRENCY/SPIRIT_STONE。
cost.secret-realm-entry.enabled=false 已写入。
mvn test：Tests run: 662, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-E 执行边界：

```text
只做秘境旧 JSON 降级与删除准备。
不删除 secret_realm_template.drop_table_json / first_clear_reward_json / entry_cost_json。
不修改三类秘境新链路开关默认值。
不新增 Flyway。
不修改前端页面。
```

4.7-E 已落地边界：

```text
SecretRealmTemplate.entryCostJson 已标记 @Deprecated(since="4.7-E", forRemoval=true)。
SecretRealmTemplate.dropTableJson 已标记 @Deprecated(since="4.7-E", forRemoval=true)。
SecretRealmTemplate.firstClearRewardJson 已标记 @Deprecated(since="4.7-E", forRemoval=true)。
SecretRealmService fallback 边界已加迁移说明注释。
docs/sql/phase-4-7-e-secret-realm-legacy-json-coverage-check.sql 已新增。
```

4.7-E 已验证结果：

```text
覆盖率 SQL 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47d_v76 执行成功。
SECRET_REALM_STEP reward_rule：28，reward_rule_item：60，缺失覆盖 0。
SECRET_REALM_FIRST_CLEAR reward_rule：8，reward_rule_item：24，缺失覆盖 0。
SECRET_REALM_ENTRY cost_rule：8，cost_rule_item：8，缺失覆盖 0。
秘境 reward_rule ITEM target_id 为空或关联不到 enabled item_template：0。
drop_table_json 仍承载步骤结构：BATTLE 5，BOSS 8，EVENT 7，GATHER 7，TRAP 1。
mvn test：Tests run: 663, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-E 后续删除前置条件：

```text
三类秘境新链路默认开启并完成线上验证。
SecretRealmService 不再 fallback 旧 rewardJson / entry_cost_json。
drop_table_json 的 step/title/type/npcTemplateId 已迁移到 secret_realm_step 或等价结构化模型。
GM/配置侧不再写 secret_realm_template 三类旧 JSON。
```

4.7-F 执行边界：

```text
只迁移 sect_task_template.cost_json。
新增 cost_rule / cost_rule_item(owner_type=SECT_TASK) 回填。
新增 cost.sect-task.enabled=false，线上默认仍走旧链路。
不迁移 sect_task_template.reward_json。
不删除 sect_task_template.cost_json。
不修改 RewardService.grant(rewardJson) 行为。
不修改前端页面。
```

4.7-F 已落地边界：

```text
V77__sect_task_cost_rule.sql 已新增。
SectTaskCostRuleProvider 已新增。
CostRuleConsumeService 已支持 consumeSectTask。
SectService.completeTask() 成本扣除优先走 SECT_TASK cost_rule。
新链路 Optional.empty() 时 fallback 旧 cost_json。
新链路余额不足异常不 fallback 旧 cost_json。
宗门任务奖励仍走 RewardService.grant(task.getRewardJson(), "SECT_TASK", task.getCode())。
cost.sect-task.enabled 默认 false，线上默认仍走旧宗门任务成本链路。
```

4.7-F 已验证结果：

```text
V77 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47f_v77 执行成功。
enabled sect_task_template：21。
cost_json key 分布：spiritStone 13。
SECT_TASK cost_rule：13，enabled 13。
SECT_TASK cost_rule_item：13，enabled 13。
legacy spiritStone 缺失覆盖：0。
unsupported enabled SECT_TASK cost target：0。
cost.sect-task.enabled=false 已写入。
mvn test：Tests run: 672, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-F 后续删除前置条件：

```text
SECT_TASK cost_rule / cost_rule_item 完整覆盖 sect_task_template.cost_json。
cost.sect-task.enabled 默认开启并完成线上验证。
SectService.completeTask 不再 fallback 旧 spendTaskCost。
GM/配置侧不再写 sect_task_template.cost_json。
sect_task_template.reward_json 已完成独立规则化迁移并稳定。
```

4.7-G 执行边界：

```text
只迁移 sect_task_template.reward_json。
新增 reward_rule / reward_rule_item(owner_type=SECT_TASK) 回填。
新增 reward.sect-task.enabled=false，线上默认仍走旧链路。
不迁移 long_task_template.reward_json / cost_json。
不删除 sect_task_template.reward_json。
不修改 RewardService.grant(rewardJson) 行为。
不修改前端页面。
```

4.7-G 已落地边界：

```text
V78__sect_task_reward_rule.sql 已新增。
SectTaskRewardRuleProvider 已新增。
RewardRuleGrantService 已支持 grantSectTask。
SectService.completeTask() 奖励发放优先走 SECT_TASK reward_rule。
新链路 Optional.empty() 时 fallback 旧 reward_json。
宗门任务成本仍保持 4.7-F 状态。
reward.sect-task.enabled 默认 false，线上默认仍走旧宗门任务奖励链路。
```

4.7-G 已验证结果：

```text
V78 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47g_v78 执行成功。
enabled sect_task_template：21。
reward_json key 分布：exp 21，items 19，spiritStone 16。
SECT_TASK reward_rule：21，enabled 21。
SECT_TASK reward_rule_item：59，enabled 59。
legacy exp/spiritStone/items 缺失覆盖：0。
SECT_TASK ITEM target_id 未解析：0。
unsupported enabled SECT_TASK reward target：0。
reward.sect-task.enabled=false 已写入。
mvn test：Tests run: 681, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-G 后续删除前置条件：

```text
SECT_TASK reward_rule / reward_rule_item 完整覆盖 sect_task_template.reward_json。
reward.sect-task.enabled 默认开启并完成线上验证。
SectService.completeTask 不再 fallback 旧 RewardService.grant(rewardJson)。
GM/配置侧不再写 sect_task_template.reward_json。
sect_task_template.cost_json 已完成默认切换并不再 fallback。
```

4.7-H 执行边界：

```text
只迁移 long_task_template.cost_json。
新增 cost_rule / cost_rule_item(owner_type=LONG_TASK) 回填。
新增 cost.long-task.enabled=false，线上默认仍走旧链路。
长期任务成本按 durationTier 缩放，新表保存基础成本。
不迁移 long_task_template.reward_json。
不删除 long_task_template.cost_json。
不删除 LongTaskCostParser / scaleCostJson。
不修改 RewardService.grant(rewardJson) 行为。
不修改前端页面。
```

4.7-H 已落地边界：

```text
V79__long_task_cost_rule.sql 已新增。
LongTaskCostRuleProvider 已新增。
CostRuleConsumeService 已支持 consumeLongTask。
LongTaskService.start() 成本扣除优先走 LONG_TASK cost_rule。
新链路 Optional.empty() 时 fallback 旧 plan.costJson。
新链路余额不足时抛出旧文案且不 fallback。
player_long_task.cost_json 仍保存缩放后的 plan.costJson。
cost.long-task.enabled 默认 false，线上默认仍走旧长期任务成本链路。
```

4.7-H 已验证结果：

```text
V79 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47h_v79 执行成功。
enabled long_task_template：26。
cost_json key 分布：spiritStone 24。
LONG_TASK cost_rule：24，enabled 24。
LONG_TASK cost_rule_item：24，enabled 24。
legacy spiritStone 缺失覆盖：0。
unsupported enabled LONG_TASK cost target：0。
cost.long-task.enabled=false 已写入。
mvn test：Tests run: 691, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-H 后续删除前置条件：

```text
LONG_TASK cost_rule / cost_rule_item 完整覆盖 long_task_template.cost_json。
cost.long-task.enabled 默认开启并完成线上验证。
LongTaskService.start 不再 fallback 旧 plan.costJson 扣费。
GM/配置侧不再写 long_task_template.cost_json。
long_task_template.reward_json 已完成独立规则化迁移并稳定。
```

4.7-I 执行边界：

```text
只迁移 long_task_template.reward_json。
新增 reward_rule / reward_rule_item(owner_type=LONG_TASK) 回填。
新增 reward.long-task.enabled=false，线上默认仍走旧链路。
长期任务奖励按 durationTier 缩放，新表保存基础奖励。
不迁移 achievement_template.reward_json。
不删除 long_task_template.reward_json。
不删除 player_long_task.reward_json。
不删除 LongTaskService.scaleRewardJson。
不修改前端页面。
```

4.7-I 已落地边界：

```text
V80__long_task_reward_rule.sql 已新增。
LongTaskRewardRuleProvider 已新增。
RewardRuleGrantService 已支持 grantLongTask。
LongTaskService.claim() 奖励发放优先走 LONG_TASK reward_rule。
新链路 Optional.empty() 时 fallback 旧 player_long_task.reward_json。
player_long_task.reward_json 仍保存缩放后的实例奖励快照。
reward.long-task.enabled 默认 false，线上默认仍走旧长期任务奖励链路。
```

4.7-I 已验证结果：

```text
V80 已在真实 MySQL 8.4 验证库 xiuxian_game_phase47i_v80 执行成功。
enabled long_task_template：26。
reward_json key 分布：exp 26，items 25，spiritStone 17。
LONG_TASK reward_rule：26，enabled 26。
LONG_TASK reward_rule_item：79，enabled 79。
target_type 分布：STAT 26，CURRENCY 17，ITEM 36。
legacy exp/spiritStone/items 缺失覆盖：0。
LONG_TASK ITEM target_id 未解析：0。
unsupported enabled LONG_TASK reward target：0。
reward.long-task.enabled=false 已写入。
mvn test：Tests run: 699, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
npm run build：成功。
```

4.7-I 后续删除前置条件：

```text
LONG_TASK reward_rule / reward_rule_item 完整覆盖 long_task_template.reward_json。
reward.long-task.enabled 默认开启并完成线上验证。
LongTaskService.claim 不再 fallback 旧 RewardService.grant(rewardJson)。
GM/配置侧不再写 long_task_template.reward_json。
长期任务实例奖励快照已结构化，或确认不再需要 player_long_task.reward_json。
```

---

## 13. 阶段 4.8：旧字段 / 旧类删除阶段

只有在所有执行链路切换并线上验证后，才进入删除阶段。

可删除对象：

```text
npc_template.drop_table_json
map_node_item_drop
item_template.effect_json
各类 reward_json
各类 cost_json
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider
LegacyItemEffectAdapter
/api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
前端 sourceTypeLabels
frontend/src/utils/format.ts 中业务映射
```

删除前必须满足：

```text
新表完整覆盖
新执行链路默认开启
旧 fallback 无调用
线上验证无异常
有备份和回滚方案
mvn test 通过
npm run build 通过
```

---

## 14. 推荐执行顺序总览

```text
3.6  RewardGrantExecutor / RewardGrantCommand（已完成）
3.7  NPC 战斗掉落试点接入新链路（已完成）
3.8  NPC 旧 JSON 降级与删除准备（已完成）
3.9  drop_channel/drop_type 建模（已完成）
4.0  地图节点实际掉落执行切换（已完成）
4.1  地图旧表降级与删除准备（已完成）
4.2  reward_record 结构化（已完成）
4.3  meta_code_registry 展示字典（已完成）
4.4  codex_entry / player_codex_unlock 替代 /api/items/catalog（已完成）
4.5  reward_rule / cost_rule 历史迁移（已完成到 4.7-J；如确有剩余迁移缺口，只能进入一个可选 reward/cost 规则收敛阶段）
4.6  effect_rule 替换 item_template.effect_json（第一轮已完成）
4.7  秘境 / 世界 Boss 掉落和奖励规则化（4.7-J 已完成）
收敛审计阶段：开关、fallback、覆盖率和删除条件核对（已完成，结果见 docs/phase-convergence-toggle-and-fallback-audit-result.md）
开关预发默认开启与 fallback 观测阶段（控制面/代码级/12 个开关真实业务动作观测完成，结果见 docs/phase-toggle-preprod-observation-result.md）
默认开启持续观察与删除条件审计阶段（已完成，结果见 docs/phase-default-on-observation-deletion-audit-result.md；观察类阶段到此终止）
可选 reward/cost 规则收敛阶段（仅当覆盖率复核或真实业务观测发现 reward/cost 真实缺口时启动；如果启动，只允许作为一个合并阶段一次性处理全部剩余缺口，不得再拆分模块阶段或模块子计划）
4.8  删除旧字段、旧接口、旧 DTO、旧前端映射（已完成，V83，结果见 docs/phase-4-8-implementation-result.md）
effect_json 实际执行迁移（已完成，V84，结果见 docs/phase-effect-json-execution-migration-result.md）
facility_template.effect_json 实际执行迁移（独立小项）
秘境步骤结构化 / SKILL_MANUAL 入口确认（其后）
```

---

## 15. 每阶段通用验收标准

每个阶段完成时都必须输出：

```text
本次修改文件
新增 Flyway 版本号，如有
是否修改禁止范围
核心逻辑说明
兼容策略
fallback 策略
测试覆盖
真实 MySQL Flyway 验证，如有 Flyway
mvn test 结果
npm run build 结果
未完成事项
下一阶段建议
```

每个阶段都必须检查禁止范围：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

除非当前阶段明确允许修改，否则输出必须为空。

---

## 16. 总原则

```text
先建新模型
再做只读展示
再做计算内核
再做发放适配
再做业务试点
再做默认切换
最后删除旧逻辑
```

不要在一个阶段同时做：

```text
建表 + 执行切换 + 删除旧字段
```

不要让 legacy adapter 无限扩张。

不要把新模型再转换回旧 JSON 作为主流程。

旧 JSON 只允许作为迁移期 fallback，不允许成为新架构核心。
