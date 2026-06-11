# 默认开启持续观察与删除条件审计阶段执行结果

执行计划：`docs/phase-default-on-observation-deletion-audit-plan.md`

执行日期：2026-06-11（同一观察阶段内两个子窗口）

## 一、是否执行默认开启观察

已执行。

```text
在受控验证库 xiuxian_game_phase47j_v81 完成 12 个开关默认开启观察。
同一观察阶段内共两个子窗口：
  子窗口 1：开关开启于 16:39:25（DB 时间），完成 11 条链路烟测，LONG_TASK claim 未成功。
  子窗口 2：开关开启于 17:00:08（DB 时间），关闭于 17:26:36，时长 26 分 28 秒，
            补跑 LONG_TASK claim 成功，并补充 MAP_NODE GATHER 真实动作。
两个子窗口之间开关曾恢复 false（交接保护），证据均保存于 /tmp/default_on_*。
```

性质声明：

```text
本观察为压缩受控观察，运行于受控验证库，没有自然流量。
不能等同真实预发环境的持续观察窗口。
本环境不存在真实预发环境，该差距属于环境能力缺失，不是迁移缺口（见十三）。
```

## 二、观察环境和窗口

```text
项目目录：/home/code/workspace/xiuxian-web
MySQL：容器 xiuxian-mysql-test，端口 3307，库 xiuxian_game_phase47j_v81
Redis：容器 xiuxian-redis-it-run，端口 6380，database 12
后端：mvn spring-boot:run，端口 18080
schema version = 81，Flyway Successfully validated 81 migrations
子窗口 2 起止（DB 时间，UTC+8）：17:00:08 → 17:26:36
```

环境时区事实（重要）：

```text
JVM/宿主机为 UTC，MySQL 容器 session 时区为 UTC+8。
LongTaskService 用 LocalDateTime.now()（UTC）写入和比较 finish_at，
DB 端 NOW() 比 JVM 快 8 小时。
上一子窗口 LONG_TASK claim 失败被记录为"时序问题"，实际根因是该时区差：
用 DB NOW() 回拨 finish_at 后，在 JVM 视角 finish_at 仍在 8 小时后。
本轮改用 UTC_TIMESTAMP() 回拨后 claim 一次成功。
该时区差只影响"用 SQL 修改时间字段做验证"的方式，不影响业务自身一致性
（同一 JVM 写入和读取自洽），但建议后续统一 connection 时区，避免审计误判。
```

## 三、12 个开关开启前后状态

开启前（窗口 2 基线，17:00 前查询）：12 个开关 config_value 全部为 `false`。

窗口内（17:00:08 起）：12 个开关全部为 `true`，后端在开关开启后启动，无 60 秒缓存误判风险。

观察结束（17:26:36）：12 个开关全部恢复为 `false`，`SELECT config_value, COUNT(*)` 结果 `false = 12`。

涉及开关：

```text
reward.daily-task.enabled
reward.achievement.enabled
cost.sect-task.enabled
reward.sect-task.enabled
cost.long-task.enabled
reward.long-task.enabled
reward.secret-realm-first-clear.enabled
cost.secret-realm-entry.enabled
reward.secret-realm-step.enabled
reward.world-boss-tier.enabled
drop.npc.enabled
drop.map_node.enabled
```

## 四、覆盖率 SQL 结果

`docs/sql/phase-convergence-toggle-and-fallback-audit.sql` 于窗口开始前复核，结果与上一阶段一致：

```text
NPC drop_rule 缺口 = 0
MAP_NODE drop_rule 缺口 = 0
DAILY_TASK reward_rule 缺口 = 0
ACHIEVEMENT reward_rule 缺口 = 0
SECT_TASK cost_rule / reward_rule 缺口 = 0
LONG_TASK cost_rule / reward_rule 缺口 = 0
SECRET_REALM_ENTRY cost_rule 缺口 = 0
SECRET_REALM_FIRST_CLEAR reward_rule 缺口 = 0
WORLD_BOSS_TIER reward_rule 缺口 = 0
ITEM effect_rule missing for non-empty effect_json = 25
```

判定：reward/cost/drop 覆盖缺口为 0，本阶段继续。ITEM effect_rule 缺口属于 effect_json
实际执行迁移独立大项，不阻塞本阶段观察。

## 五、业务动作或自然流量证据

无自然流量，全部为烟测真实接口动作。子窗口 1 证据（同一观察阶段已采集，
保存于 /tmp/default_on_smoke_summary.txt）：

```text
DAILY_TASK DAILY_BATTLE_1：reward_record_target 写入 STAT EXP、ITEM LOW_QI_PILL、ITEM IRONWOOD_SWORD、CURRENCY SPIRIT_STONE
ACHIEVEMENT FIRST_PILL_USE：STAT EXP、ITEM CLEAR_TOXIN_PILL
SECT_TASK SECT_DONATE_STONES：STAT EXP
SECRET_REALM HERB_GARDEN_REALM：STEP×2（EXP+SPIRIT_HERB / EXP+SPIRIT_STONE）、FIRST_CLEAR（EXP+CLEAR_TOXIN_PILL）
WORLD_BOSS PARTICIPATE：STAT EXP、ITEM SPIRIT_HERB、CURRENCY SPIRIT_STONE
MAP_NODE GATHER：WORLD_NODE_ACTION（EXP+SPIRIT_HERB）+ 联动 ACHIEVEMENT FIRST_EXPLORE
NPC BATTLE WILD_WOLF_DEMON：BATTLE（EXP+SPIRIT_STONE）+ 联动 ACHIEVEMENT FIRST_BATTLE_WIN
```

子窗口 2 补跑证据（/tmp/default_on_round2_smoke_summary.txt）：

```text
LONG_TASK DEEP_CULTIVATION_2H（玩家 2064999408217325570，任务 2065002049047592962）：
  start 成功（cost_rule 扣灵石 20）
  finish_at 用 UTC_TIMESTAMP() 回拨后 claim 成功
  reward_record_target 写入 STAT EXP 260、CURRENCY SPIRIT_STONE 20
  资产闭环：注册 100 灵石 − cost_rule 扣 20 + reward_rule 发 20 = 余额 100，验证通过

MAP_NODE GATHER（玩家 2065002263934369794 所属记录）：
  WORLD_NODE_ACTION 15001:GATHER 写入 STAT EXP、ITEM BRINE_SPIRIT_INK
  联动 ACHIEVEMENT FIRST_EXPLORE 写入 STAT EXP、CURRENCY SPIRIT_STONE
```

至此 12 个开关全部具备默认开启状态下的真实业务动作 + reward_record_target 写入证据。

## 六、reward_record / reward_record_target 统计

窗口 2 结束前统计（17:24:58）：

```text
reward_record 总数：53 → 56（窗口 2 内 +3）
reward_record_target 总数：51 → 57（窗口 2 内 +6）
```

按 source_type 的 reward_record 数：

```text
ACHIEVEMENT 16 / BATTLE 6 / DAILY_TASK 5 / LONG_TASK 4 / SECRET_REALM_FIRST_CLEAR 4
SECRET_REALM_STEP 8 / SECT_TASK 4 / WORLD_BOSS 4 / WORLD_NODE_ACTION 5
```

reward_record_target 按 source_type/target 聚合（节选，完整见 /tmp/default_on_round2_stats.txt）：

```text
LONG_TASK：STAT EXP ×2（sum 520）、CURRENCY SPIRIT_STONE ×2（sum 40）
WORLD_NODE_ACTION：STAT EXP ×3、ITEM SPIRIT_HERB ×2、ITEM BRINE_SPIRIT_INK ×1
其余 source_type 均有结构化 target 行，无异常组合。
```

legacy-like records（有 reward_record 无 reward_record_target）：

```text
共 30 条，全部 created_at ≤ 08:10:20（UTC），
早于子窗口 1 开始时间 08:39（UTC）。
即：全部产生于更早的"开关预发观测阶段"fallback 场景测试，
两个默认开启窗口内 legacy-like 记录新增数 = 0。
不存在"新链路应写 target 但实际未写 target"的记录。
```

## 七、fallback 分类统计

按计划要求分类（两个子窗口后端日志全文扫描）：

```text
CONFIG_DISABLED：0（窗口内无人关闭开关）
EXPECTED_NO_RULE：0（覆盖缺口为 0，未触发）
NEW_CHAIN_ERROR：0
LEGACY_ONLY_PATH：窗口内 0 次触发
```

日志中匹配 "fallback/falling back" 的唯一记录是 Spring 启动提示
`No active profile set, falling back to 1 default profile: "default"`，与业务无关。

代码层面仍存在的 legacy 主路径（窗口内未触发，但属于删除前置缺口，见九）：

```text
EventChainService:196   EVENT_CHAIN 奖励直接走 RewardService.grant(rewardJson)
WorldMapService:587     WORLD_NODE_DELVE 探幽收获直接走 RewardService.grant(rewardJson)
```

## 八、异常日志和 NEW_CHAIN_ERROR 结果

```text
NEW_CHAIN_ERROR：两个子窗口均为 0。

子窗口 1（/tmp/default_on_backend.log）：
  ERROR 0 条。
  HTTP 400 共 2 次：注册参数试探 1 次；LONG_TASK claim "长期任务尚未完成" 1 次
  （根因为时区差，见二，已在子窗口 2 解决）。

子窗口 2（/tmp/default_on_round2_backend.log）：
  ERROR 60 条，全部为观测工具自身噪音：探活脚本用 GET 轮询 POST /api/auth/login，
  触发 HttpRequestMethodNotSupportedException → status=500，path 全部为 /api/auth/login，
  非业务请求 ERROR = 0。
  HTTP 400 共 1 次：long-tasks/start "请先解锁对应设施"，属烟测数据准备问题，
  插入 player_facility(CAVE_DWELLING) 后重跑成功。

WARN：仅已知 Flyway "MySQL 8.4 is newer than this version" 警告，非业务问题。
```

判定：无阻塞删除阶段的异常。

## 九、删除条件审计表

逐项结论（"是否仍被依赖"指当前代码默认配置下的真实执行/展示链路）：

| 遗留项 | 仍被依赖 | 替代新模型 | 删除条件 | 未满足条件 | 下一步动作 |
|---|---|---|---|---|---|
| npc_template.drop_table_json | 是，BattleRewardResolver 开关关闭/无规则时 fallback（默认 false 即主路径） | drop_rule/drop_rule_item(NPC,BATTLE) 覆盖缺口 0 | 不满足 | 生产默认开启 + fallback 摘除 | A 类删除准备 |
| map_node_item_drop | 是，WorldMapService 旧掉落 + MapNodeDropRelationProvider 展示 fallback | drop_rule(MAP_NODE,GATHER/SKILL_MANUAL) 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| daily_task_template.reward_json | 是，GoalService.claim orElseGet fallback | DAILY_TASK reward_rule 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| sect_task_template.cost_json | 是，SectService fallback | SECT_TASK cost_rule 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| sect_task_template.reward_json | 是，SectService fallback | SECT_TASK reward_rule 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| long_task_template.cost_json | 是，LongTaskService fallback；player_long_task.cost_json 快照仍写 | LONG_TASK cost_rule 覆盖缺口 0 | 不满足 | 同上 + 实例快照决策 | A 类删除准备 |
| long_task_template.reward_json | 是，LongTaskService fallback；player_long_task.reward_json 快照仍写 | LONG_TASK reward_rule 覆盖缺口 0 | 不满足 | 同上 + 实例快照决策 | A 类删除准备 |
| achievement_template.reward_json | 是，AchievementService fallback | ACHIEVEMENT reward_rule 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| secret_realm_template.entry_cost_json | 是，SecretRealmService.start fallback | SECRET_REALM_ENTRY cost_rule 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| secret_realm_template.first_clear_reward_json | 是，SecretRealmService.claim fallback | SECRET_REALM_FIRST_CLEAR reward_rule 覆盖缺口 0 | 不满足 | 同上 | A 类删除准备 |
| secret_realm_template.drop_table_json | 是，且不只是 fallback：步骤结构(step/title/type/npcTemplateId)仍由它驱动 | 奖励部分已被 SECRET_REALM_STEP reward_rule 替代；步骤结构无替代 | 不满足 | 秘境步骤结构化（独立大项） | C 类保留 |
| world_boss_template.contribution_reward_json | 是，WorldBossService.claim fallback | world_boss_reward_tier + WORLD_BOSS_TIER reward_rule 覆盖缺口 0 | 不满足 | 生产默认开启 + fallback 摘除 | A 类删除准备 |
| item_template.effect_json | 是，真实执行依赖：InventoryService.useItem(L206)、装备评分/穿戴(L273/499/506/586)、ItemPresentationService(L760/775)、EquipmentEffectParser | effect_rule 仅覆盖展示；执行未迁移；覆盖缺口 25 | 不满足 | effect_json 实际执行迁移（独立大项） | C 类保留 |
| RewardService.grant(rewardJson) | 是，11 处调用：8 处迁移期 fallback + 3 处主路径（EventChainService EVENT_CHAIN、WorldMapService WORLD_NODE_DELVE、BattleRewardResolver 旧链路） | RewardGrantExecutor；但 EVENT_CHAIN/DELVE 为动态奖励，规则表不适用，需直接 target 接入 | 不满足 | fallback 摘除 + EVENT_CHAIN/DELVE 接入 RewardGrantExecutor | B 类改造 |
| LegacyNpcDropSourceAdapter | 弱依赖：仅当 drop_rule 来源为空时展示 fallback（缺口 0，默认不触发） | DropRuleSourceProvider | 接近满足 | 生产观察 + 摘除时机决策 | A 类删除准备 |
| MapNodeDropRelationProvider | 弱依赖：同上 | DropRuleSourceProvider | 接近满足 | 同上 | A 类删除准备 |
| LegacyItemEffectAdapter | 是，ItemDetailService/ItemUsageAggregationService/CodexItemService 展示 fallback；且执行迁移未启动 | effect_rule（展示已优先） | 不满足 | effect_json 执行迁移完成 | C 类保留 |
| /api/items/catalog | 是，前端 MarketView.vue 仍调用 api.itemCatalog()（api.ts:1519） | /api/codex/items（仅图鉴页已切换） | 不满足 | MarketView 切换到新接口 | B 类改造 |
| ItemCatalogResponse | 是，随 /api/items/catalog | 同上 | 不满足 | 同上 | B 类改造 |
| ItemCatalogSourceResponse / ItemCatalogSourceService | 是，且远超 catalog 范围：ProfessionService、SpiritRootChangeService、SectService、BreakthroughRequirementService、PlayerService、InventoryService 的来源展示均依赖 | 无（它本身已聚合新 drop_rule 来源）；属"旧命名/旧 DTO 形态"而非旧数据源 | 不满足 | 与 catalog 解耦后重命名/重定位，不能随 catalog 一起删 | B 类改造 |
| frontend sourceTypeLabels / format.ts 旧映射 | 是，formatSourceType(format.ts:785) 等仍被引用，作为后端 meta name 缺失时 fallback | meta_code_registry 后端 name | 不满足 | 全部展示确认走后端 name 后摘除 | A 类删除准备 |
| reward_record.reward_json | 是，RecordsService(L91/93) 与 InventoryService(L258) 的记录查询仍读 reward_json | reward_record_target（写入已双写） | 不满足 | 查询切换到结构化表 | B 类改造 |

分级口径：

```text
A 类（只差默认开启落地与摘除动作）：10 个模板 JSON/旧表 fallback + 2 个展示 adapter + 前端映射。
B 类（有明确的、范围有限的前置改造）：catalog 链（MarketView 切换）、reward_json 查询切换、
     EVENT_CHAIN/WORLD_NODE_DELVE 接入 RewardGrantExecutor、ItemCatalogSource* 解耦重定位。
C 类（被独立大项阻塞）：effect_json 执行迁移、秘境步骤结构化。
```

## 十、是否需要 reward/cost 规则收敛阶段

不需要。

```text
覆盖率 SQL 显示 reward/cost/drop 模板迁移缺口为 0。
新发现的 EVENT_CHAIN / WORLD_NODE_DELVE 不是模板 reward_json/cost_json 缺口：
  EVENT_CHAIN 奖励内嵌于事件链选项配置 JSON（choice.reward），
  WORLD_NODE_DELVE 奖励是运行时累积收获（toRewardJson(haul)），
  两者均为动态目标发放，规则表回填模型不适用，
  正确改造是让两处调用方构造 RewardGrantTargetCommand 直接走 RewardGrantExecutor。
按计划判定标准（"覆盖率 SQL 或业务观测证明仍有 reward_json/cost_json 迁移缺口"），
不满足启动条件，不创建 docs/phase-reward-cost-convergence-plan.md。
```

## 十一、是否可以进入 4.8 删除阶段

不能整体进入，但删除阶段的实质前置只剩一个：默认开启在"真实运行态"落地。

```text
阻塞整体删除的原因：
1. 12 个开关生产默认值仍为 false，所有 fallback 仍是生产主路径。
2. 本环境不存在真实预发，"真实预发持续观察"在当前条件下永远无法满足，
   继续重复受控观察不再产生新信息（本轮已证明：NEW_CHAIN_ERROR=0、
   fallback=0、覆盖缺口=0、12/12 链路真实动作通过）。
3. C 类两项（effect_json 执行、秘境步骤结构化）与删除自身字段强绑定，
   但不阻塞 A 类删除。

结论：观察类阶段到此应当终止，不再追加观察轮次。
下一步进入"默认开启落地 + 删除准备"，见十三。
```

## 十二、未完成事项

```text
1. 真实预发/生产环境的默认开启落地与观察（本环境无法替代，需 V82 方案，见十三）。
2. SKILL_MANUAL 玩家动作入口确认：drop_rule 已有 3 条 SKILL_MANUAL 规则/126 个规则项，
   但无确认的玩家动作入口，本阶段仅记录"入口待确认"。
3. EVENT_CHAIN / WORLD_NODE_DELVE 接入 RewardGrantExecutor（B 类改造，未开始）。
4. MarketView.vue 仍调用 /api/items/catalog（B 类改造，未开始）。
5. RecordsService / InventoryService 记录查询仍读 reward_record.reward_json（B 类改造，未开始）。
6. JVM(UTC) 与 MySQL(UTC+8) 时区不一致，建议统一 connection 时区或容器时区，
   避免后续审计/排障误判（本轮 LONG_TASK"时序问题"即由此产生）。
```

## 十三、下一步建议

本阶段三类允许结论中，符合事实的是第 1 类（删除条件仍不满足，输出删除准备清单），
但必须同时修正推进方式，避免无限观察循环：

```text
建议 1（核心）：以 Flyway V82 将 12 个开关默认值翻为 true，替代继续观察。
  理由：game_config 开关本身就是运行时回滚机制（改回 false 即回滚，无需发版），
  这正是"一切可配置化"重构的目的。受控库已给出能给出的全部证据，
  剩余风险由"可随时回滚的默认开启"承接，比再跑 N 轮模拟观察更有效。
  该步骤是后续一切删除动作的唯一真实前置。

建议 2：默认开启稳定一个真实使用周期后，启动 4.8 删除阶段，按 A/B/C 分级推进：
  A 类一次性摘除 fallback 与旧字段（含 10 个模板 JSON、map_node_item_drop、
  npc_template.drop_table_json、两个展示 adapter、前端旧映射）。
  B 类作为 4.8 内的小改造任务：MarketView 切新接口、记录查询切 reward_record_target、
  EVENT_CHAIN/DELVE 接入 RewardGrantExecutor、ItemCatalogSource* 重定位。
  C 类不进 4.8，保持独立大项。

建议 3：删除阶段之后（或并行）启动 effect_json 实际执行迁移（剩余最大的一块旧 JSON 执行依赖），
  完成后才能删除 item_template.effect_json / LegacyItemEffectAdapter。
  秘境步骤结构化、SKILL_MANUAL 入口在该大项之后单独评估。

禁止事项保持不变：不再新增观察阶段；不创建 reward/cost 收敛阶段（无启动条件）；
不再按模块拆分任何迁移批次。
```
