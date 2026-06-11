# 开关预发默认开启与 fallback 观测阶段结果

> 执行日期：2026-06-11
> 执行范围：`docs/phase-toggle-preprod-observation-plan.md`
> 执行结论：控制面和代码级验证已完成；12 个开关的真实业务动作观测均已补充完成，包含每日任务、成就奖励、宗门任务 cost/reward、长期任务 cost/reward、秘境 entry/step/first-clear、世界 Boss 贡献档位、NPC 战斗掉落、地图节点 GATHER 掉落。
> 本阶段观测已完成，但仍不能直接进入删除阶段；下一步必须先做默认开启持续观察、异常日志复核和删除条件审计，不新增 reward_rule/cost_rule 拆分阶段。

## 一、执行环境

```text
MySQL 容器：xiuxian-mysql-test
MySQL 版本：8.4 镜像
验证库：xiuxian_game_phase47j_v81
后端构建工具：mvn（项目当前没有 backend/./mvnw）
前端构建工具：npm run build
```

说明：

```text
本轮没有新增 Flyway。
本轮没有修改业务代码。
本轮没有修改生产默认开关。
所有 UPDATE 仅在受控验证库 xiuxian_game_phase47j_v81 执行，并已回滚为 false。
真实业务动作观测使用本地后端服务连接受控验证库执行。
测试玩家：playerId=2064944915807121409，username=obs_053647。
成就 no-rule fallback 追加测试玩家：playerId=2064949026849996802，username=obs_ach_055300。
宗门任务观测宗门：sectId=2064950674636873730，name=观测宗门。
长期任务观测玩家：playerId=2064959581623087105，username=obslt063503。
秘境新链路观测玩家：playerId=2064969275481698305，username=obssrnew071335。
秘境 CONFIG_DISABLED fallback 观测玩家：playerId=2064969904358912002，username=obssrdis071604。
秘境 EXPECTED_NO_RULE fallback 观测玩家：playerId=2064970520313368578，username=obssrnor071831。
世界 Boss 新链路观测玩家：playerId=2064977332857143298，username=obswbnew074536。
世界 Boss CONFIG_DISABLED fallback 观测玩家：playerId=2064977740354719746，username=obswbdis074713。
世界 Boss EXPECTED_NO_RULE fallback 观测玩家：playerId=2064978162364620802，username=obswbnor074853。
地图节点新链路观测玩家：playerId=2064978691421593602，username=obsmapnew075059。
地图节点 CONFIG_DISABLED fallback 观测玩家：playerId=2064979105202204674，username=obsmapdis075238。
地图节点 EXPECTED_NO_RULE fallback 观测玩家：playerId=2064981210843455489，username=obsmapnor080100。
NPC 新链路基础奖励观测玩家：playerId=2064982173608263681，username=obsnpcnew080449。
NPC 新链路 drop_rule 物品命中观测玩家：playerId=2064982554329432066，username=obsnpcitem0806202。
NPC CONFIG_DISABLED fallback 观测玩家：playerId=2064983104961839106，username=obsnpcdis080832。
NPC EXPECTED_NO_RULE fallback 观测玩家：playerId=2064983551458074626，username=obsnpcnor081018。
```

## 二、开关初始状态

真实 MySQL 8.4 验证库初始状态：

```text
cost.long-task.enabled=false, enabled=1
cost.secret-realm-entry.enabled=false, enabled=1
cost.sect-task.enabled=false, enabled=1
drop.map_node.enabled=false, enabled=1
drop.npc.enabled=false, enabled=1
reward.achievement.enabled=false, enabled=1
reward.daily-task.enabled=false, enabled=1
reward.long-task.enabled=false, enabled=1
reward.secret-realm-first-clear.enabled=false, enabled=1
reward.secret-realm-step.enabled=false, enabled=1
reward.sect-task.enabled=false, enabled=1
reward.world-boss-tier.enabled=false, enabled=1
```

## 三、覆盖率复核结果

执行：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 < docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

结果摘要：

```text
NPC drop_rule 缺口：0
MAP_NODE drop_rule 缺口：0
DAILY_TASK reward_rule 缺口：0
ACHIEVEMENT reward_rule 缺口：0
SECT_TASK cost_rule 缺口：0
SECT_TASK reward_rule 缺口：0
LONG_TASK cost_rule 缺口：0
LONG_TASK reward_rule 缺口：0
SECRET_REALM_ENTRY cost_rule 缺口：0
SECRET_REALM_FIRST_CLEAR reward_rule 缺口：0
WORLD_BOSS_TIER reward_rule 缺口：0
ITEM effect_rule 缺口：25
```

解释：

```text
reward_rule / cost_rule / drop_rule 覆盖仍满足本阶段开关观测前置条件。
effect_rule 仍有 25 个缺口，属于 effect_json 独立大项，不进入 reward/cost 收尾。
```

## 四、逐项开启验证结果

在受控验证库逐项执行：

```sql
UPDATE game_config
SET config_value = 'true',
    updated_at = NOW()
WHERE config_key = '<switch-key>';
```

随后立即执行：

```sql
UPDATE game_config
SET config_value = 'false',
    updated_at = NOW()
WHERE config_key = '<switch-key>';
```

控制面验证结果：

```text
reward.daily-task.enabled：可开启，可回滚
reward.achievement.enabled：可开启，可回滚
cost.sect-task.enabled：可开启，可回滚
reward.sect-task.enabled：可开启，可回滚
cost.long-task.enabled：可开启，可回滚
reward.long-task.enabled：可开启，可回滚
reward.secret-realm-first-clear.enabled：可开启，可回滚
cost.secret-realm-entry.enabled：可开启，可回滚
reward.secret-realm-step.enabled：可开启，可回滚
reward.world-boss-tier.enabled：可开启，可回滚
drop.npc.enabled：可开启，可回滚
drop.map_node.enabled：可开启，可回滚
```

最终状态复核：

```text
所有上述开关最终均恢复为 false，enabled=1。
```

## 五、组合验证结果

第二轮已补充每日任务真实业务动作观测。
第三轮已补充成就奖励真实业务动作观测。
第四轮已补充宗门任务 cost/reward 真实业务动作组合观测。
第五轮已补充长期任务 cost/reward 真实业务动作组合观测。
第六轮已补充秘境 entry cost + step reward + first clear reward 真实业务动作组合观测。
第七轮已补充世界 Boss 贡献档位奖励真实业务动作观测。
第八轮已补充地图节点 GATHER 掉落真实业务动作观测。
第九轮已补充 NPC 战斗掉落真实业务动作观测。

已完成的是代码级组合分支测试：

```text
SectServiceCostRuleTest
SectServiceRewardRuleTest
LongTaskServiceTest
SecretRealmServiceCostRuleTest
SecretRealmServiceRewardRuleTest
WorldBossServiceTest
BattleNpcDropRewardServiceTest
MapNodeDropRewardServiceTest
GoalServiceRewardRuleTest
```

真实业务动作完成项：

```text
已通过真实登录玩家执行 DAILY_TASK 单项新链路、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实登录玩家执行 ACHIEVEMENT 单项新链路、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实登录玩家执行宗门任务 cost + reward 组合、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实登录玩家执行长期任务 cost + reward 组合、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实登录玩家执行秘境 entry cost + step reward + first clear reward 组合、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实世界 Boss 接口执行 WORLD_BOSS_TIER 贡献档位奖励新链路、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实地图接口执行 MAP_NODE GATHER 掉落新链路、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
已通过真实战斗接口执行 NPC 掉落新链路、CONFIG_DISABLED fallback、EXPECTED_NO_RULE fallback。
MAP_NODE SKILL_MANUAL 仍只有代码级和规则覆盖证据；实际入口需要单独确认玩家动作入口是否存在，不阻塞 GATHER 本轮观测结论。
```

结论：

```text
每日任务 reward_rule 新链路已有真实接口证据。
成就 reward_rule 新链路已有真实接口证据。
宗门任务 cost_rule / reward_rule 新链路已有真实接口证据。
长期任务 cost_rule / reward_rule 新链路已有真实接口证据。
秘境 entry cost / step reward / first clear reward 新链路已有真实接口证据。
世界 Boss 贡献档位、NPC 战斗掉落、地图节点 GATHER 掉落已有真实接口证据。
本阶段真实业务动作观测完成。
下一步不是新增迁移阶段，而是默认开启持续观察、异常日志复核和删除条件审计；在这些条件完成前仍不进入旧字段删除阶段。
```

每日任务真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
测试玩家：2064944915807121409

reward.daily-task.enabled=true，等待 GameConfigService 60 秒缓存窗口后：
POST /api/goals/DAILY_BATTLE_1/claim
结果：HTTP success=true，RewardSummary 返回 exp=120、spiritStone=30、items=[凝气丹 x1, 铁木剑 x1]。
reward_record.source_type=DAILY_TASK，source_id=DAILY_BATTLE_1。
reward_record.reward_json 包含 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
reward_record_target 新增 4 行：STAT EXP、CURRENCY SPIRIT_STONE、ITEM LOW_QI_PILL、ITEM IRONWOOD_SWORD。

CONFIG_DISABLED fallback：
reward.daily-task.enabled=false，等待 GameConfigService 60 秒缓存窗口后：
POST /api/goals/DAILY_USE_PILL_1/claim
结果：HTTP success=true，RewardSummary 返回 exp=60、spiritStone=15。
reward_record.source_id=DAILY_USE_PILL_1，reward_json 为旧结构。
reward_record_target 未新增，仍为 4 行。

EXPECTED_NO_RULE fallback：
reward.daily-task.enabled=true，临时禁用 DAILY_SKILL_1 的 DAILY_TASK reward_rule，等待 GameConfigService 60 秒缓存窗口后：
POST /api/goals/DAILY_SKILL_1/claim
结果：HTTP success=true，RewardSummary 返回 exp=90、spiritStone=25。
reward_record.source_id=DAILY_SKILL_1，reward_json 为旧结构。
reward_record_target 未新增，仍为 4 行。
验证后已恢复 DAILY_SKILL_1 reward_rule.enabled=1，并将 reward.daily-task.enabled 恢复 false。
```

配置缓存观测：

```text
GameConfigService 对 game_config 使用 60 秒 TTL 缓存。
直接 SQL UPDATE game_config 后，正在运行的后端不会立即看到开关变化。
第一次 DAILY_EXPLORE_1 领取在 UPDATE reward.daily-task.enabled=true 后立即执行，实际仍走旧 RewardService.grant(rewardJson)，没有写 reward_record_target。
等待缓存窗口后再次领取 DAILY_BATTLE_1，命中新链路并写入 reward_record_target。
后续预发观测如果继续通过 SQL 改开关，必须等待缓存过期、重启后端，或使用正式 GM 配置刷新能力触发 GameConfigService.invalidate()。
```

成就奖励真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
主测试玩家：2064944915807121409
no-rule fallback 测试玩家：2064949026849996802

reward.achievement.enabled=true，重启后端确保 GameConfigService 读取到 true：
POST /api/inventory/use
请求：{"itemId":6001,"quantity":1}
触发动作：USE_PILL
达成成就：FIRST_PILL_USE
结果：HTTP success=true，player_achievement(FIRST_PILL_USE).completed=1。
reward_record.source_type=ACHIEVEMENT，source_id=FIRST_PILL_USE。
reward_record.reward_json 包含 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
reward_record_target 新增 2 行：STAT EXP、ITEM CLEAR_TOXIN_PILL。

CONFIG_DISABLED fallback：
reward.achievement.enabled=false，重启后端确保 GameConfigService 读取到 false：
POST /api/inventory/equip
请求：{"itemId":6101}
触发动作：EQUIP_ITEM
达成成就：FIRST_EQUIP_ITEM
结果：HTTP success=true，player_achievement(FIRST_EQUIP_ITEM).completed=1。
reward_record.source_type=ACHIEVEMENT，source_id=FIRST_EQUIP_ITEM。
reward_record.reward_json 为旧结构：{"exp":80,"items":[],"spiritStone":18}。
reward_record_target 未新增，测试玩家 target 总数仍为 6。

EXPECTED_NO_RULE fallback：
注册测试玩家 obs_ach_055300，给受控验证库准备 LOW_HEAL_PILL x1。
reward.achievement.enabled=true，临时禁用 FIRST_PILL_USE 的 ACHIEVEMENT reward_rule，重启后端：
POST /api/inventory/use
请求：{"itemId":6001,"quantity":1}
达成成就：FIRST_PILL_USE
结果：HTTP success=true。
reward_record.source_type=ACHIEVEMENT，source_id=FIRST_PILL_USE。
reward_record.reward_json 为旧结构：{"exp":50,"items":[{"code":"CLEAR_TOXIN_PILL","quantity":1}],"spiritStone":0}。
reward_record_target 未新增，新测试玩家 target 总数为 0。
验证后已恢复 FIRST_PILL_USE reward_rule.enabled=1，并将 reward.achievement.enabled 恢复 false。
```

宗门任务 cost/reward 真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
测试玩家：2064944915807121409
观测宗门：2064950674636873730

准备：
POST /api/sects
请求：{"name":"观测宗门","notice":"toggle observation"}
结果：HTTP success=true，创建宗门并成为 OWNER。

cost.sect-task.enabled=true，reward.sect-task.enabled=true，重启后端确保 GameConfigService 读取到 true：
POST /api/sects/tasks/SECT_DONATE_STONES/complete
任务成本：cost_json={"spiritStone":30}
任务奖励：reward_json={"exp":50}
结果：HTTP success=true。
玩家 spirit_stone 从 208 扣到 178，exp 从 480 增到 530。
sect_member.contribution 从 0 增到 45，sect.fund 从 0 增到 45。
reward_record.source_type=SECT_TASK，source_id=SECT_DONATE_STONES。
reward_record.reward_json 为新结构：{"exp":50,"items":[],"currencies":[],"spiritStone":0}。
reward_record_target 新增 1 行：STAT EXP，dropOwnerType=SECT_TASK，dropOwnerCode=SECT_DONATE_STONES。

CONFIG_DISABLED fallback：
cost.sect-task.enabled=false，reward.sect-task.enabled=false，重启后端确保 GameConfigService 读取到 false：
POST /api/sects/tasks/SECT_MINE_SAMPLE/complete
任务成本：cost_json={"spiritStone":20}
任务奖励：reward_json={"exp":110,"items":[{"code":"BLACK_IRON_ORE","quantity":1}]}
结果：HTTP success=true。
玩家 spirit_stone 从 178 变为 183：旧成本扣 20，旧奖励触发的 SECT_CONTRIBUTION_50 成就奖励额外给 25 灵石。
玩家 exp 从 530 增到 760：旧宗门任务奖励 110，额外成就旧链路奖励 120。
reward_record.source_type=SECT_TASK，source_id=SECT_MINE_SAMPLE，reward_json 为旧结构。
reward_record_target 未新增，测试玩家 target 总数仍为 7。
说明：该动作同时触发 SECT_CONTRIBUTION_50 成就；由于 reward.achievement.enabled=false，该成就按旧 rewardJson fallback 写入，属于本次宗门观测的伴随事件。

EXPECTED_NO_RULE fallback：
cost.sect-task.enabled=true，reward.sect-task.enabled=true，临时禁用 SECT_VEIN_CORE 的 SECT_TASK cost_rule 和 reward_rule，重启后端：
POST /api/sects/tasks/SECT_VEIN_CORE/complete
任务成本：cost_json={"spiritStone":18}
任务奖励：reward_json={"exp":130,"items":[{"code":"IRON_VEIN_CORE","quantity":1}]}
结果：HTTP success=true。
reward_record.source_type=SECT_TASK，source_id=SECT_VEIN_CORE，reward_json 为旧结构。
reward_record_target 未新增，测试玩家 target 总数仍为 7。
验证后已恢复 SECT_VEIN_CORE cost_rule.enabled=1、reward_rule.enabled=1，并将 cost.sect-task.enabled / reward.sect-task.enabled 恢复 false。
```

长期任务 cost/reward 真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
测试玩家：2064959581623087105，username=obslt063503
观测模板：DEEP_CULTIVATION_2H

准备：
POST /api/auth/register
结果：创建长期任务观测玩家 obslt063503。
受控验证库准备：将该玩家 spirit_stone 调整为 500，用于覆盖设施解锁和多轮任务成本。
POST /api/facilities/unlock
请求：{"facilityCode":"CAVE_DWELLING"}
结果：HTTP success=true，解锁洞府，spirit_stone 从 500 变为 460，unlockedTaskCodes 包含 DEEP_CULTIVATION_2H。

cost.long-task.enabled=true，reward.long-task.enabled=true，重启后端确保 GameConfigService 读取到 true：
POST /api/long-tasks/start
请求：{"templateCode":"DEEP_CULTIVATION_2H","durationTier":"BASIC"}
任务 ID：2064960869677109250
任务成本：cost_json={"spiritStone":20}
任务奖励：reward_json={"exp":260,"spiritStone":20}
结果：HTTP success=true，玩家 spirit_stone 从 460 扣到 440。
验证库将 player_long_task.finish_at 固定为 2000-01-01 00:00:00 后：
POST /api/long-tasks/2064960869677109250/claim
结果：HTTP success=true，RewardSummary 返回 exp=260、spiritStone=20。
玩家 exp 从 0 增到 260，spirit_stone 从 440 回到 460。
reward_record.source_type=LONG_TASK，source_id=2064960869677109250。
reward_record.reward_json 包含 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
reward_record_target 新增 2 行：STAT EXP、CURRENCY SPIRIT_STONE，dropOwnerType=LONG_TASK，dropOwnerCode=DEEP_CULTIVATION_2H。

CONFIG_DISABLED fallback：
cost.long-task.enabled=false，reward.long-task.enabled=false，重启后端确保 GameConfigService 读取到 false：
POST /api/long-tasks/start
请求：{"templateCode":"DEEP_CULTIVATION_2H","durationTier":"BASIC"}
任务 ID：2064962231152365569
结果：HTTP success=true，玩家 spirit_stone 从 460 扣到 440。
验证库将 player_long_task.finish_at 固定为 2000-01-01 00:00:00 后：
POST /api/long-tasks/2064962231152365569/claim
结果：HTTP success=true，RewardSummary 返回 exp=260、spiritStone=20。
玩家 exp 从 260 增到 520，spirit_stone 从 440 回到 460。
reward_record.source_type=LONG_TASK，source_id=2064962231152365569。
reward_record.reward_json 为旧结构：{"exp":260,"items":[],"spiritStone":20}。
reward_record_target 未新增，长期任务观测玩家 target 总数仍为 2。

EXPECTED_NO_RULE fallback：
cost.long-task.enabled=true，reward.long-task.enabled=true，临时禁用 DEEP_CULTIVATION_2H 的 LONG_TASK cost_rule 和 reward_rule，重启后端：
POST /api/long-tasks/start
请求：{"templateCode":"DEEP_CULTIVATION_2H","durationTier":"BASIC"}
任务 ID：2064962965029724161
结果：HTTP success=true，玩家 spirit_stone 从 460 扣到 440。
验证库将 player_long_task.finish_at 固定为 2000-01-01 00:00:00 后：
POST /api/long-tasks/2064962965029724161/claim
结果：HTTP success=true，RewardSummary 返回 exp=260、spiritStone=20。
玩家 exp 从 520 增到 780，spirit_stone 从 440 回到 460。
reward_record.source_type=LONG_TASK，source_id=2064962965029724161。
reward_record.reward_json 为旧结构：{"exp":260,"items":[],"spiritStone":20}。
reward_record_target 未新增，长期任务观测玩家 target 总数仍为 2。
验证后已恢复 DEEP_CULTIVATION_2H cost_rule.enabled=1、reward_rule.enabled=1，并将 cost.long-task.enabled / reward.long-task.enabled 恢复 false。

观测说明：
直接使用 MySQL NOW() 推进 finish_at 时，因验证库与 JVM 服务时区存在差异，第一次 claim 返回“长期任务尚未完成”。
后续统一将 finish_at 写为固定过去时间 2000-01-01 00:00:00，避免时区差异干扰本阶段开关观测。
```

秘境 entry/step/first-clear 真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
观测秘境：HERB_GARDEN_REALM
入口节点：SPIRIT_FIELD_NODE，map_node.id=15003，node_type=HERB_FIELD

新链路测试玩家：2064969275481698305，username=obssrnew071335
准备：玩家 spirit_stone=500，player_position.current_node_id=15003。
cost.secret-realm-entry.enabled=true，reward.secret-realm-step.enabled=true，reward.secret-realm-first-clear.enabled=true，重启后端确保 GameConfigService 读取到 true。
POST /api/explore/secret-realm/start，请求：{"realmCode":"HERB_GARDEN_REALM"}
结果：HTTP success=true，入场成本扣 12，玩家 spirit_stone 从 500 变为 488。
POST /api/explore/secret-realm/advance 第 1 步：
结果：HTTP success=true，奖励 35 exp + SPIRIT_HERB x1。
POST /api/explore/secret-realm/advance 第 2 步：
结果：HTTP success=true，奖励 45 exp + 8 spiritStone。
受控验证库将 player_secret_run 设置为 READY_TO_CLAIM 后执行 POST /api/explore/secret-realm/claim：
结果：HTTP success=true，首通奖励 120 exp + CLEAR_TOXIN_PILL x1。
最终玩家 exp=200，spirit_stone=496。
reward_record.source_type 包含 SECRET_REALM_STEP / SECRET_REALM_FIRST_CLEAR。
reward_record_target 新增 6 行：STAT EXP 3 行、ITEM SPIRIT_HERB 1 行、CURRENCY SPIRIT_STONE 1 行、ITEM CLEAR_TOXIN_PILL 1 行。

说明：
当前没有全程非战斗秘境。为避免把本轮观测扩大到 BOSS 战斗链路，前两步非战斗 advance 后，受控验证库手动将 run 设置为 READY_TO_CLAIM。
该操作只用于验证 entry cost、step reward、first clear reward 的开关和 fallback，不修改业务代码。

CONFIG_DISABLED fallback：
cost.secret-realm-entry.enabled=false，reward.secret-realm-step.enabled=false，reward.secret-realm-first-clear.enabled=false，重启后端。
测试玩家：2064969904358912002，username=obssrdis071604。
执行 start + advance + advance + claim，HTTP 均 success=true。
最终玩家 exp=200，spirit_stone=496。
reward_record.reward_json 为旧结构，reward_record_target 未新增，测试玩家 target 总数为 0。

EXPECTED_NO_RULE fallback：
cost.secret-realm-entry.enabled=true，reward.secret-realm-step.enabled=true，reward.secret-realm-first-clear.enabled=true。
临时禁用 HERB_GARDEN_REALM 的 SECRET_REALM_ENTRY cost_rule、SECRET_REALM_STEP reward_rule、SECRET_REALM_FIRST_CLEAR reward_rule，重启后端。
测试玩家：2064970520313368578，username=obssrnor071831。
执行 start + advance + advance + claim，HTTP 均 success=true。
最终玩家 exp=200，spirit_stone=496。
reward_record.reward_json 为旧结构，reward_record_target 未新增，测试玩家 target 总数为 0。

验证后已恢复：
cost.secret-realm-entry.enabled=false
reward.secret-realm-step.enabled=false
reward.secret-realm-first-clear.enabled=false
HERB_GARDEN_REALM 相关 cost_rule.enabled=1
HERB_GARDEN_REALM:1 / HERB_GARDEN_REALM:2 / HERB_GARDEN_REALM 相关 reward_rule.enabled=1
```

世界 Boss 贡献档位奖励真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
测试 Boss：spawnId=2064977333486288897，bossCode=MINE_ABYSS_TITAN
观测档位：PARTICIPATE

reward.world-boss-tier.enabled=true，WORLD_BOSS_TIER 规则启用：
POST /api/world-boss/2064977333486288897/claim
结果：HTTP success=true，tier=PARTICIPATE。
RewardSummary 返回 exp=80、spiritStone=20、items=[凝露草 x1]。
reward_record.source_type=WORLD_BOSS，source_id=2064977333486288897:PARTICIPATE。
reward_record.reward_json 为新扩展结构，包含 sourceRuleId=7540000000000000001、dropOwnerType=WORLD_BOSS_TIER、dropOwnerCode=MINE_ABYSS_TITAN:PARTICIPATE、sourceDropMode=GRANT_ALL。
reward_record_target 新增 3 行：STAT EXP 80、ITEM SPIRIT_HERB 1、CURRENCY SPIRIT_STONE 20。

CONFIG_DISABLED fallback：
reward.world-boss-tier.enabled=false，WORLD_BOSS_TIER 规则保持启用。
POST /api/world-boss/2064977333486288897/claim
结果：HTTP success=true，tier=PARTICIPATE。
reward_record.reward_json 为旧结构：{"exp":80,"items":[{"code":"SPIRIT_HERB","quantity":1}],"spiritStone":20}。
reward_record_target 未新增。

EXPECTED_NO_RULE fallback：
reward.world-boss-tier.enabled=true，临时禁用 MINE_ABYSS_TITAN:PARTICIPATE 的 WORLD_BOSS_TIER reward_rule。
POST /api/world-boss/2064977333486288897/claim
结果：HTTP success=true，tier=PARTICIPATE。
reward_record.reward_json 为旧结构。
reward_record_target 未新增。

验证后已恢复：
reward.world-boss-tier.enabled=false
MINE_ABYSS_TITAN:PARTICIPATE reward_rule.enabled=1
```

地图节点 GATHER 掉落真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
测试节点：nodeId=15003，nodeCode=SPIRIT_FIELD_NODE
测试动作：GATHER

drop.map_node.enabled=true，MAP_NODE GATHER 规则启用：
POST /api/world/action {"actionCode":"GATHER"}
结果：HTTP success=true，currentNode=SPIRIT_FIELD_NODE。
messages 包含：获得修为 15、获得物品 凝露草 x2。
resultCard.effects.rewardJson=""，说明新链路跳过旧 rewardJson grant。
reward_record.source_type=WORLD_NODE_ACTION，source_id=15003:GATHER。
reward_record.reward_json 为新扩展结构，包含 dropOwnerType=MAP_NODE、dropOwnerCode=SPIRIT_FIELD_NODE、sourceRuleId=6600000000000150031、sourceRuleItemId=6610000000000000041、sourceDropMode=WEIGHTED。
reward_record_target 新增 2 行：STAT EXP 15、ITEM SPIRIT_HERB 2。
该动作同时触发 FIRST_EXPLORE 成就旧 fallback 行，原因是 reward.achievement.enabled=false；该附带记录不影响 MAP_NODE 掉落结论。

CONFIG_DISABLED fallback：
drop.map_node.enabled=false，MAP_NODE GATHER 规则保持启用。
POST /api/world/action {"actionCode":"GATHER"}
结果：HTTP success=true。
resultCard.effects.rewardJson={"exp":15,"items":[{"code":"SPIRIT_HERB","quantity":2}]}。
reward_record.reward_json 为旧结构：{"exp":15,"items":[{"code":"SPIRIT_HERB","quantity":2}],"spiritStone":0}。
reward_record_target 未新增。

EXPECTED_NO_RULE fallback：
drop.map_node.enabled=true，临时禁用 nodeId=15003/drop_channel=GATHER 的 MAP_NODE drop_rule。
POST /api/world/action {"actionCode":"GATHER"}
结果：HTTP success=true，currentNode=SPIRIT_FIELD_NODE。
messages 包含旧文案：你在百草灵田采得凝露草 x2。
resultCard.effects.rewardJson={"exp":15,"items":[{"code":"SPIRIT_HERB","quantity":2}]}。
reward_record.source_type=WORLD_NODE_ACTION，source_id=15003:GATHER。
reward_record.reward_json 为旧结构：{"exp":15,"items":[{"code":"SPIRIT_HERB","quantity":2}],"spiritStone":0}。
reward_record_target 未新增。

验证后已恢复：
drop.map_node.enabled=false
MAP_NODE 15003/GATHER drop_rule.enabled=1
```

NPC 战斗掉落真实业务动作观测：

```text
后端服务：http://127.0.0.1:18080
验证库：xiuxian_game_phase47j_v81
测试 NPC：npcTemplateId=3001，npcCode=WILD_WOLF_DEMON
测试方式：注册新玩家后临时提高测试玩家战斗属性，POST /api/battle/npc/start + POST /api/battle/{roomId}/action。

drop.npc.enabled=true，NPC drop_rule 启用：
第一场新链路战斗 success=true，winnerId=2064982173608263681。
reward_record.source_type=BATTLE，source_id=WILD_WOLF_DEMON。
reward_record_target 写入 STAT EXP 179、CURRENCY SPIRIT_STONE 50，dropOwnerType=NPC，dropOwnerCode=WILD_WOLF_DEMON。

为补强 drop_rule 物品命中证据，继续使用新玩家触发战斗直到命中概率物品：
命中玩家 playerId=2064982554329432066，username=obsnpcitem0806202。
reward_record.reward_json 包含 ITEM WOLF_FANG x1，sourceRuleId=6300000000000000001，sourceRuleItemId=6310000000000000002，sourceDropMode=INDEPENDENT。
reward_record_target 3 行：STAT EXP 179、ITEM WOLF_FANG 1、CURRENCY SPIRIT_STONE 55。
ITEM WOLF_FANG 行保留 dropOwnerType=NPC、dropOwnerCode=WILD_WOLF_DEMON、sourceRuleId/sourceRuleItemId/sourceDropMode。

CONFIG_DISABLED fallback：
drop.npc.enabled=false，NPC drop_rule 保持启用。
POST /api/battle/npc/start + /action
结果：HTTP success=true，战斗胜利。
reward_record.reward_json 为旧结构：{"exp":179,"items":[{"code":"WOLF_FANG","quantity":1}],"spiritStone":57}。
reward_record_target 未新增。

EXPECTED_NO_RULE fallback：
drop.npc.enabled=true，临时禁用 npcTemplateId=3001 的 NPC drop_rule。
POST /api/battle/npc/start + /action
结果：HTTP success=true，战斗胜利。
reward_record.reward_json 为旧结构：{"exp":179,"items":[],"spiritStone":50}。
reward_record_target 未新增。

验证后已恢复：
drop.npc.enabled=false
NPC 3001/WILD_WOLF_DEMON drop_rule.enabled=1
```

## 六、fallback 命中分类

代码级测试已覆盖：

```text
CONFIG_DISABLED：开关关闭时返回 empty，外层继续旧链路。
EXPECTED_NO_RULE：开关开启但无 enabled rule 时返回 empty，外层可 fallback。
NEW_CHAIN_ERROR：provider / drop service 抛异常时记录 warn 并返回 empty，外层可 fallback。
```

本轮真实 fallback 观测：

```text
每日任务已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
成就奖励已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
宗门任务 cost/reward 已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
长期任务 cost/reward 已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
秘境 entry/step/first-clear 已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
世界 Boss 贡献档位已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
地图节点 GATHER 掉落已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
NPC 战斗掉落已完成真实接口下 CONFIG_DISABLED 与 EXPECTED_NO_RULE fallback 观测。
真实业务动作下 NEW_CHAIN_ERROR 是否为 0 的观测。
全量真实业务动作下 fallback 次数统计未完成。
```

风险判断：

```text
已有代码级 fallback 机制。
12 个开关均已有受控验证库真实接口动作证据。
CONFIG_DISABLED 和 EXPECTED_NO_RULE fallback 均已通过真实业务动作验证。
但 NEW_CHAIN_ERROR 真实发生率、持续预发默认开启期间的异常日志和 fallback 次数统计尚未完成。
因此仍不能立即删除旧 JSON / 旧表 / legacy fallback。
```

## 七、reward_record / reward_record_target 验证

受控验证库第一轮控制面验证时状态：

```text
reward_record.reward_json 非空记录：0
reward_record_target 记录：0
```

解释：

```text
第一轮只做控制面开关验证和测试验证，没有执行真实业务发奖/扣费接口。
因此第一轮没有产生新的 reward_record / reward_record_target。
```

代码级验证：

```text
RewardGrantExecutorTest 覆盖 reward_record / reward_record_target 写入。
RewardRuleGrantService / Drop reward 相关测试覆盖新链路调用 RewardGrantExecutor。
```

第二轮每日任务真实接口验证：

```text
DAILY_BATTLE_1 命中新 reward_rule 链路后，reward_record_target 新增 4 行。
新增 target_type 分布：STAT EXP 1 行、CURRENCY SPIRIT_STONE 1 行、ITEM 2 行。
结构化行均保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
DAILY_USE_PILL_1 在 CONFIG_DISABLED fallback 下未新增 reward_record_target。
DAILY_SKILL_1 在 EXPECTED_NO_RULE fallback 下未新增 reward_record_target。
当前测试玩家 reward_record_target 总数：4。
```

第三轮成就奖励真实接口验证：

```text
FIRST_PILL_USE 命中新 reward_rule 链路后，reward_record_target 新增 2 行。
新增 target_type 分布：STAT EXP 1 行、ITEM CLEAR_TOXIN_PILL 1 行。
结构化行均保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
FIRST_EQUIP_ITEM 在 CONFIG_DISABLED fallback 下未新增 reward_record_target。
FIRST_PILL_USE 在 EXPECTED_NO_RULE fallback 下未新增 reward_record_target。
主测试玩家 reward_record_target 总数：6。
no-rule fallback 测试玩家 reward_record_target 总数：0。
```

第四轮宗门任务真实接口验证：

```text
SECT_DONATE_STONES 命中新 cost_rule / reward_rule 组合链路后，玩家灵石扣 30，宗门任务奖励写入 reward_record_target 1 行。
新增 target_type 分布：STAT EXP 1 行。
结构化行保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
SECT_MINE_SAMPLE 在 CONFIG_DISABLED fallback 下未新增 reward_record_target。
SECT_VEIN_CORE 在 EXPECTED_NO_RULE fallback 下未新增 reward_record_target。
测试玩家 reward_record_target 总数：7。
```

第五轮长期任务真实接口验证：

```text
DEEP_CULTIVATION_2H 命中新 cost_rule / reward_rule 组合链路后，玩家灵石扣 20 并在领取时返还 20，奖励写入 reward_record_target 2 行。
新增 target_type 分布：STAT EXP 1 行、CURRENCY SPIRIT_STONE 1 行。
结构化行保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerCode。
DEEP_CULTIVATION_2H 在 CONFIG_DISABLED fallback 下未新增 reward_record_target。
DEEP_CULTIVATION_2H 在 EXPECTED_NO_RULE fallback 下未新增 reward_record_target。
长期任务观测玩家 reward_record_target 总数：2。
```

补充轮真实接口验证：

```text
秘境新链路观测已通过 HERB_GARDEN_REALM 产生 reward_record_target 6 行；CONFIG_DISABLED 和 EXPECTED_NO_RULE fallback 均未新增 reward_record_target。
世界 Boss PARTICIPATE 命中 WORLD_BOSS_TIER 新链路后，reward_record_target 新增 3 行：STAT EXP、ITEM SPIRIT_HERB、CURRENCY SPIRIT_STONE。
地图节点 SPIRIT_FIELD_NODE/GATHER 命中 MAP_NODE 新链路后，reward_record_target 新增 2 行：STAT EXP、ITEM SPIRIT_HERB。
NPC WILD_WOLF_DEMON 命中新链路后，reward_record_target 新增 STAT EXP、CURRENCY SPIRIT_STONE；补充战斗命中 ITEM WOLF_FANG 后，ITEM 行保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
上述三类 CONFIG_DISABLED 和 EXPECTED_NO_RULE fallback 均未新增 reward_record_target。
```

## 八、回滚验证结果

控制面回滚已完成：

```text
12 个开关均可从 false -> true -> false。
最终 SQL 复核确认所有开关 config_value=false, enabled=1。
```

业务回滚补充验证：

```text
reward.daily-task.enabled=false 后，POST /api/goals/DAILY_USE_PILL_1/claim 走旧 RewardService.grant(rewardJson)。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
reward.achievement.enabled=false 后，POST /api/inventory/equip 触发 FIRST_EQUIP_ITEM，走旧 RewardService.grant(rewardJson)。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
cost.sect-task.enabled=false / reward.sect-task.enabled=false 后，POST /api/sects/tasks/SECT_MINE_SAMPLE/complete 走旧 cost_json / reward_json。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
cost.long-task.enabled=false / reward.long-task.enabled=false 后，POST /api/long-tasks/start + /claim 走旧 cost_json / reward_json。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
cost.secret-realm-entry.enabled=false / reward.secret-realm-step.enabled=false / reward.secret-realm-first-clear.enabled=false 后，POST /api/explore/secret-realm/start + /advance + /claim 走旧 entry_cost_json / reward_json。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
reward.world-boss-tier.enabled=false 后，POST /api/world-boss/{spawnId}/claim 走旧 world_boss_template.contribution_reward_json。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
drop.map_node.enabled=false 后，POST /api/world/action {"actionCode":"GATHER"} 走旧 map_node_item_drop/rewardJson。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
drop.npc.enabled=false 后，POST /api/battle/npc/start + /action 走旧 npc_template.drop_table_json rewardJson。
该 fallback 写入 reward_record.reward_json，但未写 reward_record_target。
```

## 九、可以进入默认开启候选的开关

从规则覆盖和代码级测试看，以下开关具备继续做真实预发业务观测的条件：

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

但当前不建议直接进入生产默认开启。

原因：

```text
12 个开关均已完成受控验证库真实业务动作接口验证。
每日任务、成就奖励、宗门任务、长期任务、秘境、世界 Boss、NPC 战斗、地图节点 GATHER 均已产生或验证过对应 reward_record / reward_record_target 行为。
但本轮仍是受控验证，不是持续预发默认开启观察。
尚未完成 NEW_CHAIN_ERROR 真实发生率统计、异常日志复核、长时间默认开启观测和删除条件审计。
```

单项判断：

```text
reward.daily-task.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
reward.achievement.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
cost.sect-task.enabled / reward.sect-task.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
cost.long-task.enabled / reward.long-task.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
cost.secret-realm-entry.enabled / reward.secret-realm-step.enabled / reward.secret-realm-first-clear.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
reward.world-boss-tier.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
drop.npc.enabled：具备进入更长时间预发默认开启候选的证据，但仍建议先补一轮持续观测和异常日志检查。
drop.map_node.enabled：GATHER 具备进入更长时间预发默认开启候选的证据；SKILL_MANUAL 仍需确认真实玩家动作入口或保留为代码级覆盖项。
```

## 十、仍不应默认开启的开关

在完成持续预发观察、异常日志复核和默认开启审批前，以下开关仍不应在生产默认开启：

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

## 十一、仍不应删除的旧字段/旧表/旧 DTO

当前仍不应删除：

```text
npc_template.drop_table_json
map_node_item_drop
daily_task_template.reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
secret_realm_template.drop_table_json
secret_realm_template.entry_cost_json
secret_realm_template.first_clear_reward_json
world_boss_template.contribution_reward_json
item_template.effect_json
RewardService.grant(rewardJson)
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider
LegacyItemEffectAdapter
/api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService
reward_record.reward_json
```

原因：

```text
生产默认开关尚未切换。
12 个开关的受控验证库真实业务动作观测已完成。
fallback 仍是迁移期回滚手段。
尚未完成持续预发默认开启期间的异常日志复核和 fallback 次数统计。
尚未完成删除条件审计和回滚预案确认。
effect_json 实际执行仍未迁移。
旧来源 DTO 仍被多个业务接口复用。
reward_record_target 已通过 DAILY_BATTLE_1、FIRST_PILL_USE、SECT_DONATE_STONES、DEEP_CULTIVATION_2H、HERB_GARDEN_REALM、WORLD_BOSS、MAP_NODE GATHER、NPC BATTLE 真实接口产生或验证。
```

## 十二、下一阶段必要性判断

还需要下一步，但不是新增迁移阶段。

下一步应进入默认开启持续观察和删除条件审计：

```text
不新增 reward_rule / cost_rule 迁移。
不继续拆分 reward/cost 小阶段。
不直接进入 4.8 删除阶段。
先判断是否可以在预发环境把 12 个开关默认开启一段观察窗口。
观察窗口内记录 NEW_CHAIN_ERROR、fallback 次数、reward_record_target 写入、成本扣除和玩家资产变化。
观察完成后再做旧字段/旧表/旧 DTO 删除条件审计。
```

后续必须完成：

```text
1. 明确 12 个开关是否进入预发默认开启观察窗口。
2. 明确观察窗口时长、回滚方式和异常阈值。
3. 复核真实日志中 NEW_CHAIN_ERROR 是否为 0。
4. 汇总 fallback 发生次数并区分 CONFIG_DISABLED、EXPECTED_NO_RULE、NEW_CHAIN_ERROR。
5. 复核 reward_record_target、成本扣除和玩家资产变化。
6. 对旧 JSON / 旧表 / 旧 DTO / legacy adapter 逐项核对删除条件。
7. 如果只是删除条件未满足，输出删除准备清单，不新增迁移阶段。
8. 如果覆盖率 SQL 或真实业务动作证明 reward/cost 仍有迁移缺口，只能进入单一“reward/cost 规则收敛阶段”，不得再拆分。
```

禁止：

```text
不得进入 4.8 删除阶段。
不得新增 reward_rule / cost_rule 小阶段。
不得删除旧 JSON / 旧表 / 旧 DTO。
不得把本轮受控验证等同于线上删除条件满足。
```

## 十三、验证命令和结果

覆盖率 SQL：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 < docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

结果：

```text
执行成功。
reward/cost/drop 缺口为 0。
ITEM effect_rule 缺口为 25。
```

开关控制面验证：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81
```

结果：

```text
12 个开关均可开启并回滚。
最终全部恢复为 false。
```

目标后端测试：

```bash
cd backend
mvn -q -Dtest=RewardRuleGrantServiceSectTaskTest,RewardRuleGrantServiceLongTaskTest,RewardRuleGrantServiceAchievementTest,CostRuleConsumeServiceTest,BattleNpcDropRewardServiceTest,MapNodeDropRewardServiceTest,GoalServiceRewardRuleTest,SecretRealmServiceRewardRuleTest,SecretRealmServiceCostRuleTest,SectServiceCostRuleTest,SectServiceRewardRuleTest,LongTaskServiceTest,WorldBossServiceTest,RewardGrantExecutorTest test
```

结果：

```text
退出码 0。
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
vue-tsc --noEmit && vite build
构建成功。
```

每日任务真实业务动作观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/goals/DAILY_BATTLE_1/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
reward.exp=120
reward.spiritStone=30
reward.items=[凝气丹 x1, 铁木剑 x1]
reward_record.source_id=DAILY_BATTLE_1
reward_record_target 新增 4 行
```

开关关闭 fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/goals/DAILY_USE_PILL_1/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
reward.exp=60
reward.spiritStone=15
reward_record.source_id=DAILY_USE_PILL_1
reward_record_target 未新增
```

无 enabled rule fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/goals/DAILY_SKILL_1/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
reward.exp=90
reward.spiritStone=25
reward_record.source_id=DAILY_SKILL_1
reward_record_target 未新增
```

验证后恢复：

```text
reward.daily-task.enabled=false
DAILY_SKILL_1 reward_rule.enabled=1
```

成就奖励新链路真实业务动作观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/inventory/use" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"itemId":6001,"quantity":1}'
```

结果：

```text
success=true
触发 FIRST_PILL_USE
reward_record.source_type=ACHIEVEMENT
reward_record.source_id=FIRST_PILL_USE
reward_record_target 新增 2 行：STAT EXP、ITEM CLEAR_TOXIN_PILL
```

成就奖励开关关闭 fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/inventory/equip" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"itemId":6101}'
```

结果：

```text
success=true
触发 FIRST_EQUIP_ITEM
reward_record.source_type=ACHIEVEMENT
reward_record.source_id=FIRST_EQUIP_ITEM
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

成就奖励无 enabled rule fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/inventory/use" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"itemId":6001,"quantity":1}'
```

结果：

```text
success=true
临时禁用 FIRST_PILL_USE reward_rule 后触发 FIRST_PILL_USE
reward_record.source_type=ACHIEVEMENT
reward_record.source_id=FIRST_PILL_USE
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

验证后恢复：

```text
reward.achievement.enabled=false
FIRST_PILL_USE reward_rule.enabled=1
```

宗门任务 cost/reward 新链路真实业务动作观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/sects/tasks/SECT_DONATE_STONES/complete" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
cost.sect-task.enabled=true
reward.sect-task.enabled=true
玩家灵石 208 -> 178
玩家修为 480 -> 530
宗门贡献 0 -> 45
reward_record.source_type=SECT_TASK
reward_record.source_id=SECT_DONATE_STONES
reward_record_target 新增 1 行：STAT EXP
```

宗门任务开关关闭 fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/sects/tasks/SECT_MINE_SAMPLE/complete" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
cost.sect-task.enabled=false
reward.sect-task.enabled=false
reward_record.source_type=SECT_TASK
reward_record.source_id=SECT_MINE_SAMPLE
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

宗门任务无 enabled rule fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/sects/tasks/SECT_VEIN_CORE/complete" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
临时禁用 SECT_VEIN_CORE cost_rule / reward_rule 后触发
reward_record.source_type=SECT_TASK
reward_record.source_id=SECT_VEIN_CORE
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

验证后恢复：

```text
cost.sect-task.enabled=false
reward.sect-task.enabled=false
SECT_VEIN_CORE cost_rule.enabled=1
SECT_VEIN_CORE reward_rule.enabled=1
```

长期任务 cost/reward 新链路真实业务动作观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/long-tasks/start" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"templateCode":"DEEP_CULTIVATION_2H","durationTier":"BASIC"}'

curl -sS -X POST "http://127.0.0.1:18080/api/long-tasks/2064960869677109250/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
cost.long-task.enabled=true
reward.long-task.enabled=true
玩家灵石 460 -> 440 -> 460
玩家修为 0 -> 260
reward_record.source_type=LONG_TASK
reward_record.source_id=2064960869677109250
reward_record_target 新增 2 行：STAT EXP、CURRENCY SPIRIT_STONE
```

长期任务开关关闭 fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/long-tasks/start" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"templateCode":"DEEP_CULTIVATION_2H","durationTier":"BASIC"}'

curl -sS -X POST "http://127.0.0.1:18080/api/long-tasks/2064962231152365569/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
cost.long-task.enabled=false
reward.long-task.enabled=false
reward_record.source_type=LONG_TASK
reward_record.source_id=2064962231152365569
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

长期任务无 enabled rule fallback 观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/long-tasks/start" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"templateCode":"DEEP_CULTIVATION_2H","durationTier":"BASIC"}'

curl -sS -X POST "http://127.0.0.1:18080/api/long-tasks/2064962965029724161/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
临时禁用 DEEP_CULTIVATION_2H cost_rule / reward_rule 后触发
reward_record.source_type=LONG_TASK
reward_record.source_id=2064962965029724161
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

验证后恢复：

```text
cost.long-task.enabled=false
reward.long-task.enabled=false
DEEP_CULTIVATION_2H cost_rule.enabled=1
DEEP_CULTIVATION_2H reward_rule.enabled=1
```

秘境 entry/step/first-clear 新链路真实业务动作观测：

```bash
curl -sS -X POST "http://127.0.0.1:18080/api/explore/secret-realm/start" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"realmCode":"HERB_GARDEN_REALM"}'

curl -sS -X POST "http://127.0.0.1:18080/api/explore/secret-realm/advance" \
  -H "Authorization: Bearer <token>"

curl -sS -X POST "http://127.0.0.1:18080/api/explore/secret-realm/claim" \
  -H "Authorization: Bearer <token>"
```

结果：

```text
success=true
cost.secret-realm-entry.enabled=true
reward.secret-realm-step.enabled=true
reward.secret-realm-first-clear.enabled=true
HERB_GARDEN_REALM 入场成本扣 12 spiritStone
第 1 步奖励 35 exp + SPIRIT_HERB x1
第 2 步奖励 45 exp + 8 spiritStone
首通奖励 120 exp + CLEAR_TOXIN_PILL x1
reward_record.source_type=SECRET_REALM_STEP / SECRET_REALM_FIRST_CLEAR
reward_record_target 新增 6 行：STAT EXP 3 行、ITEM 2 行、CURRENCY SPIRIT_STONE 1 行
```

秘境开关关闭 fallback 观测：

```text
cost.secret-realm-entry.enabled=false
reward.secret-realm-step.enabled=false
reward.secret-realm-first-clear.enabled=false
start + advance + advance + claim 均 success=true
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

秘境无 enabled rule fallback 观测：

```text
临时禁用 HERB_GARDEN_REALM 相关 SECRET_REALM_ENTRY / SECRET_REALM_STEP / SECRET_REALM_FIRST_CLEAR 规则后触发
start + advance + advance + claim 均 success=true
reward_record.reward_json 为旧结构
reward_record_target 未新增
```

验证后恢复：

```text
cost.secret-realm-entry.enabled=false
reward.secret-realm-step.enabled=false
reward.secret-realm-first-clear.enabled=false
HERB_GARDEN_REALM 相关 cost_rule.enabled=1
HERB_GARDEN_REALM:1 / HERB_GARDEN_REALM:2 / HERB_GARDEN_REALM 相关 reward_rule.enabled=1
```

## 十四、本阶段结果

```text
控制面开关验证：完成。
覆盖率复核：完成。
代码级新链路/fallback 测试：完成。
每日任务真实预发业务动作观测：完成。
成就奖励真实预发业务动作观测：完成。
宗门任务 cost/reward 真实预发业务动作观测：完成。
长期任务 cost/reward 真实预发业务动作观测：完成。
秘境 entry/step/first-clear 真实预发业务动作观测：完成。
世界 Boss 贡献档位奖励真实预发业务动作观测：完成。
地图节点 GATHER 掉落真实预发业务动作观测：完成。
NPC 战斗掉落真实预发业务动作观测：完成。
后端全量测试：完成。
前端 build：完成。
12 个开关真实业务动作观测：完成。
下一步：默认开启持续观察、异常日志复核和删除条件审计。
旧字段删除条件：未满足。
```
