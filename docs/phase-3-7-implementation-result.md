# 阶段 3.7 实现结果：NPC 战斗掉落试点接入新链路

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleNpcDropRewardService.java
backend/src/main/resources/db/migration/V65__npc_drop_execution_switch.sql
backend/src/test/java/com/xiuxian/game/battle/service/BattleNpcDropRewardServiceTest.java
docs/phase-3-7-npc-battle-drop-new-chain-plan.md
docs/phase-3-7-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
backend/src/main/java/com/xiuxian/game/reward/service/RewardGrantExecutor.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleRewardResolverTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V65__npc_drop_execution_switch.sql
```

作用：

```text
新增 game_config 开关 drop.npc.enabled。
默认 false。
只插入缺失配置，不覆盖已有人工配置。
```

SQL 策略：

```sql
INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'drop.npc.enabled', 'false', 'NPC 战斗掉落是否启用 drop_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'drop.npc.enabled'
);
```

## 核心逻辑说明

新增：

```text
BattleNpcDropRewardService.grantWithDropRules(playerId, npcTemplate, worldState)
```

新链路：

```text
BattleRewardResolver.grantWinner()
-> BattleNpcDropRewardService.grantWithDropRules()
-> DropService.roll("NPC", npcTemplate.id, DropRollContext)
-> DropRewardAdapter.toRewardTargets()
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

启用条件：

```text
drop.npc.enabled = true
npcTemplate.id != null
存在 enabled drop_rule(owner_type = NPC, owner_id = npcTemplate.id)
```

不使用 `DropRollResult.empty()` 判断 fallback。原因：

```text
存在 drop_rule 但本次概率未命中时，empty 是合法“本次无掉落”结果。
这种情况不能回退旧 JSON 重抽。
```

## 兼容策略

阶段 3.7 是试点接入，不删除旧链路。

保留：

```text
BattleRewardResolver.buildRewardJson()
DropTableParser
npc_template.drop_table_json
RewardService.grant(rewardJson)
LegacyNpcDropSourceAdapter
```

开关默认关闭：

```text
drop.npc.enabled=false
```

默认行为：

```text
仍走旧 BattleRewardResolver.buildRewardJson + RewardService.grant()
```

## fallback 策略

以下情况回退旧链路：

```text
drop.npc.enabled 缺失或不是 true
npcTemplate.id 为空
NPC 没有 enabled drop_rule
DropService / DropRewardAdapter / RewardGrantExecutor 过程中抛出异常
```

fallback 链路：

```text
RewardService.grant(
  playerId,
  buildRewardJson(npcTemplate, worldState),
  "BATTLE",
  npcTemplate.getCode(),
  worldState.battleRewardMultiplier()
)
```

## RewardGrantExecutor 扩展

为让新链路完整承载战斗胜利奖励，本阶段给 `RewardGrantExecutor` 增加最小 `STAT/EXP` 支持。

新增支持：

```text
targetType = STAT
targetCode = EXP
```

行为：

```text
quantity > 0 时累加为 exp
与 SPIRIT_STONE 一起通过 PlayerMapper.addRewardStats(playerId, exp, spiritStone) 发放
写入 RewardSummary.exp
写入 RewardSummary.messages
写入 reward_record.rewardJson.exp
```

未知 stat code：

```text
warning + 跳过
不影响其他合法 target
```

## 战斗倍率处理

旧行为分析结果：

```text
battleRewardMultiplier 作用于 rewardJson.exp 和 rewardJson.spiritStone。
battleRewardMultiplier 不作用于 item quantity。
battleRewardMultiplier 不作用于 item probability。
rareDropChanceMultiplier 只作用于旧 JSON 普通物品 chance。
```

新链路实现：

```text
baseExp = 80 * (realmIndex + 1) * max(1, realmLevel)
baseSpiritStone = 20 * (realmIndex + 1) * max(1, realmLevel)

exp = roundHalfUp(baseExp * battleRewardMultiplier)
spiritStone = roundHalfUp((baseSpiritStone + dropRuleSpiritStone) * battleRewardMultiplier)
item quantity 不乘 battleRewardMultiplier
item probability 不乘 battleRewardMultiplier
```

阶段 3.7 暂不把 `rareDropChanceMultiplier` 作用到新 `drop_rule`。

原因：

```text
DropService 当前没有 probabilityMultiplier context。
直接改 DropService 会影响 MAP_NODE 等其他 owner。
后续如需要，可单独阶段给 DropRollContext 增加 probabilityMultiplier，并限定 NPC/BATTLE 调用。
```

## reward_record 说明

新链路仍由 `RewardGrantExecutor` 写：

```text
reward_record.reward_json
```

保留字段：

```text
exp
spiritStone
items
currencies
```

普通 ITEM 掉落保留：

```text
sourceRuleId
sourceRuleItemId
sourceDropMode
dropOwnerType
dropOwnerId
dropOwnerCode
```

SPIRIT_STONE 在 3.7 中为了复刻旧倍率对灵石总额的取整行为，汇总为一条总量 currency target。

代价：

```text
SPIRIT_STONE 不逐条保留 sourceRuleItemId。
ITEM 仍保留完整 drop_rule trace。
```

后续 reward_record 结构化阶段可拆分“总额统计”和“来源明细”。

## 测试覆盖

新增：

```text
BattleNpcDropRewardServiceTest
```

覆盖：

```text
开关关闭时不调用 DropService / RewardGrantExecutor
开关开启但无 NPC drop_rule 时返回 fallback signal
开关开启且有 NPC drop_rule 时走 DropService + RewardGrantExecutor
base exp 按 battleRewardMultiplier 半舍入
base + drop SPIRIT_STONE 按 battleRewardMultiplier 半舍入
ITEM quantity 不乘 battleRewardMultiplier
新链路异常时返回 fallback signal
```

补充：

```text
BattleRewardResolverTest
RewardGrantExecutorTest
```

覆盖：

```text
BattleRewardResolver 新链路可用时不调用 RewardService.grant()
BattleRewardResolver 新链路不可用时继续走旧 rewardJson
RewardGrantExecutor 支持 STAT/EXP
RewardGrantExecutor 合并 EXP + SPIRIT_STONE 为一次 addRewardStats()
RewardGrantExecutor reward_record.rewardJson 写入 exp
未知 STAT code 被跳过
```

## 真实 MySQL Flyway 验证

验证环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase37
```

执行方式：

```bash
env MYSQL_HOST=127.0.0.1 \
    MYSQL_PORT=3307 \
    MYSQL_DATABASE=xiuxian_game_phase37 \
    MYSQL_USERNAME=xiuxian_it \
    MYSQL_PASSWORD=xiuxian_it_password \
    REDIS_HOST=127.0.0.1 \
    REDIS_PORT=6380 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18080 \
    timeout 45s mvn -q spring-boot:run
```

结果：

```text
Successfully applied 65 migrations to schema `xiuxian_game_phase37`, now at version v65
```

校验 SQL：

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version IN ('63','64','65')
ORDER BY installed_rank;

SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key = 'drop.npc.enabled';
```

结果：

```text
version  description                    success
63       npc drop rule tables            1
64       map node drop rule backfill     1
65       npc drop execution switch       1

config_key        config_value  enabled
drop.npc.enabled  false         1
```

说明：

```text
曾尝试在旧测试库 xiuxian_game_it 上启动，因该库已有不同 checksum 的 V63/V64/V65 历史记录，Flyway validate 失败。
随后使用新验证库 xiuxian_game_phase37 完成真实 MySQL 8.4 验证。
```

## 验证命令和结果

阶段定向测试：

```bash
cd backend
mvn -q -Dtest=BattleNpcDropRewardServiceTest,BattleRewardResolverTest,RewardGrantExecutorTest test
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
Tests run: 595, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
构建成功。
```

## 是否修改禁止范围

本阶段允许修改：

```text
BattleRewardResolver
RewardGrantExecutor
```

本阶段未修改：

```text
BattleEngine
WorldMapService
ItemCatalogResponse
InventoryController
frontend/src/views/ItemCodexView.vue
```

禁止范围检查命令：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

结果：

```text
无输出。
```

## 未完成事项

阶段 3.7 按计划不做：

```text
不删除 BattleRewardResolver.buildRewardJson()
不删除 DropTableParser
不删除 npc_template.drop_table_json
不删除 LegacyNpcDropSourceAdapter
不修改地图/探索实际掉落执行
不切换 MAP_NODE 执行
不迁移秘境、世界 Boss、任务、成就、长任务奖励
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
```

未做真实战斗接口手工验证：

```text
本阶段完成了单元测试、全量测试、前端 build、真实 MySQL Flyway 验证。
尚未通过登录账号调用真实战斗接口验证 reward_record 内容。
进入 3.8 前建议补一次真实战斗流程验证。
```

## 下一阶段建议

下一阶段进入：

```text
3.8：NPC 掉落旧 JSON 降级与删除准备
```

3.8 只允许做降级和删除准备：

```text
标记 npc_template.drop_table_json deprecated
标记 LegacyNpcDropSourceAdapter deprecated
增加 NPC drop_rule 覆盖旧 drop_table_json 的校验 SQL
增加删除条件文档
增加测试确认 NPC 来源展示在新表覆盖时不依赖 legacy
```

3.8 仍不应直接删除：

```text
npc_template.drop_table_json
LegacyNpcDropSourceAdapter
BattleRewardResolver fallback
旧 RewardService.grant(rewardJson)
```
