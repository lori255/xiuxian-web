# 阶段 3.7 执行计划：NPC 战斗掉落试点接入新链路

## 一、阶段 3.7 目标

阶段 3.7 只做 NPC 战斗奖励试点接入：

```text
BattleRewardResolver
-> DropService.roll(ownerType = NPC, ownerId = npcTemplate.id)
-> DropRewardAdapter.toRewardTargets()
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

本阶段目标不是删除旧逻辑，而是在可回滚开关下验证新链路可用于 NPC 战斗胜利奖励。

阶段 3.7 完成后应达到：

```text
开关关闭：继续完全使用旧 BattleRewardResolver.buildRewardJson + RewardService.grant()
开关开启且存在 enabled NPC drop_rule：使用新 DropService + RewardGrantExecutor 链路
开关开启但没有 enabled NPC drop_rule：回退旧 rewardJson 链路
新链路异常：记录 warning，回退旧 rewardJson 链路
```

阶段 3.7 只处理：

```text
owner_type = NPC
sourceType = BATTLE
```

不处理：

```text
MAP_NODE
SECRET_REALM
WORLD_BOSS
DAILY_TASK
ACHIEVEMENT
LONG_TASK
SECT_TASK
```

## 二、现有战斗奖励调用链分析

当前战斗结束后，奖励入口在：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleService.java
```

调用点：

```java
reward = battleRewardResolver.grantWinner(playerId, npcTemplate);
logs.add("战利品：" + String.join("，", reward.messages()));
```

当前实际发奖逻辑在：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
```

当前流程：

```text
BattleRewardResolver.grantWinner(playerId, npcTemplate)
-> worldService.today()
-> buildRewardJson(npcTemplate, worldState)
-> RewardService.grant(playerId, rewardJson, "BATTLE", npcTemplate.code, worldState.battleRewardMultiplier())
-> RewardSummary
```

`BattleEngine` 当前只负责回合计算和胜负结果，不负责奖励发放。阶段 3.7 不需要修改 `BattleEngine`。

## 三、旧 rewardJson 和倍率行为

### 旧基础奖励

`BattleRewardResolver.buildRewardJson()` 中固定计算基础奖励：

```text
realmIndex = realmService.getRealmOrder(npcTemplate.realm)
realmLevel = max(1, npcTemplate.realmLevel)
baseExp = 80 * (realmIndex + 1) * realmLevel
baseSpiritStone = 20 * (realmIndex + 1) * realmLevel
```

结论：

```text
战斗基础修为来自后端公式。
战斗基础灵石来自后端公式。
二者不来自 npc_template.drop_table_json。
```

### 旧 NPC 掉落 JSON

`npc_template.drop_table_json` 由 `DropTableParser` 解析。

支持字段：

```text
item
chance
min
max
quantity
```

特殊语义：

```text
item = SPIRIT_STONE：
  必掉
  使用 min/max 随机出灵石数量
  加到 rewardJson.spiritStone

其他 item：
  按 chance 判定
  命中后写入 rewardJson.items[]
  quantity 缺省为 1
```

### 旧倍率行为

当前有两个世界状态倍率：

```text
worldState.rareDropChanceMultiplier()
worldState.battleRewardMultiplier()
```

旧行为：

```text
rareDropChanceMultiplier：
  在 buildRewardJson 阶段作用于普通物品 chance。
  不作用于 SPIRIT_STONE。

battleRewardMultiplier：
  在 RewardService.grant() 阶段作用于 rewardJson.exp 和 rewardJson.spiritStone。
  不作用于 item quantity。
  不作用于 item probability。
```

旧测试依据：

```text
BattleRewardResolverTest.grantWinnerBuildsRewardDslAndDelegatesToRewardService()
RewardServiceTest.grantAppliesRewardMultiplierToStatsAndRecord()
```

## 四、新链路接入设计

### 4.1 开关

新增配置项：

```text
drop.npc.enabled
```

默认值：

```text
false
```

原因：

```text
3.7 是试点阶段。
默认关闭可以保证上线后仍走旧链路。
需要验证时通过 game_config 开启。
```

建议新增 Flyway：

```text
backend/src/main/resources/db/migration/V65__npc_drop_execution_switch.sql
```

脚本只插入缺失配置，不覆盖人工配置：

```sql
INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'drop.npc.enabled', 'false', 'NPC 战斗掉落是否启用 drop_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1 FROM game_config WHERE config_key = 'drop.npc.enabled'
);
```

如果实现前发现已有 `V65__*.sql`，版本号改为当前最大版本之后。

### 4.2 判断是否可走新链路

新链路条件：

```text
game_config.drop.npc.enabled = true
npcTemplate.id != null
drop_rule 中存在 owner_type = NPC、owner_id = npcTemplate.id、enabled = 1 的规则
```

建议在 `DropRuleMapper` 增加轻量查询：

```java
@Select("""
        SELECT COUNT(1)
        FROM drop_rule
        WHERE owner_type = #{ownerType}
          AND owner_id = #{ownerId}
          AND enabled = 1
        """)
int countEnabledRulesByOwner(@Param("ownerType") String ownerType, @Param("ownerId") Long ownerId);
```

不要用 `DropService.roll().empty()` 判断是否 fallback，原因：

```text
存在 drop_rule 但本次概率未命中时，empty 是合法结果。
这种情况应表示本次没有掉落，而不是回退旧 JSON 重抽一次。
```

### 4.3 推荐新增 BattleNpcDropRewardService

为避免 `BattleRewardResolver` 继续膨胀，建议新增：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleNpcDropRewardService.java
```

职责：

```text
判断开关
判断 NPC drop_rule 是否存在
计算新链路战斗奖励
失败时返回 empty optional，由 BattleRewardResolver fallback 旧链路
```

建议方法：

```java
Optional<RewardSummary> grantWithDropRules(Long playerId, NpcTemplate npcTemplate, WorldStateResponse worldState)
```

边界：

```text
只处理 owner_type = NPC。
只由 BattleRewardResolver 调用。
不修改 BattleService。
不修改 BattleEngine。
```

### 4.4 BattleRewardResolver 接入点

修改：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
```

保留旧方法：

```java
String buildRewardJson(NpcTemplate npcTemplate, WorldStateResponse worldState)
```

新增逻辑：

```java
public RewardSummary grantWinner(Long playerId, NpcTemplate npcTemplate) {
    WorldStateResponse worldState = worldService.today();
    if (battleNpcDropRewardService != null) {
        Optional<RewardSummary> summary = battleNpcDropRewardService.grantWithDropRules(playerId, npcTemplate, worldState);
        if (summary.isPresent()) {
            return summary.get();
        }
    }
    return rewardService.grant(
            playerId,
            buildRewardJson(npcTemplate, worldState),
            "BATTLE",
            npcTemplate.getCode(),
            worldState.battleRewardMultiplier()
    );
}
```

实现时不需要 `battleNpcDropRewardService != null` 判空；测试中应更新构造器依赖。
上面仅表达接入顺序。

## 五、基础修为/灵石处理设计

阶段 3.6 的 `RewardGrantExecutor` 目前只支持：

```text
ITEM
CURRENCY / SPIRIT_STONE
```

但旧战斗胜利奖励还包含：

```text
exp
baseSpiritStone
```

因此阶段 3.7 必须补齐“新 executor 发放修为”的最小能力，否则只能继续调用旧 `RewardService.grant()` 发基础奖励，会导致新旧发放链路混用、reward_record 分裂。

推荐方案：

```text
新增 targetType = STAT
新增 targetCode = EXP
```

`RewardGrantExecutor` 增加最小支持：

```text
STAT / EXP：
  quantity 必须大于 0
  聚合为 exp
  与 SPIRIT_STONE 一起调用 PlayerMapper.addRewardStats(playerId, exp, spiritStone)
  写入 RewardSummary.exp
  写入 RewardSummary.messages
  写入 reward_record.rewardJson.exp
```

这不是新业务模型扩张，而是为了让 3.7 可以在新奖励发放入口内完整表达旧战斗奖励。

不建议方案：

```text
基础 exp/spiritStone 继续用 RewardService.grant()
drop_rule 结果用 RewardGrantExecutor.grant()
```

原因：

```text
会产生两条 reward_record。
会让一次战斗奖励分裂成新旧两条发放链路。
后续删除旧 rewardJson 更困难。
```

## 六、新链路奖励组装规则

新增服务内按以下顺序组装 `RewardGrantCommand`：

```text
1. 计算 baseExp/baseSpiritStone
2. DropService.roll("NPC", npcTemplate.id, new DropRollContext(playerId, npcTemplate.realm, null))
3. DropRewardAdapter.toRewardTargets(dropRollResult)
4. 组装 RewardGrantTargetCommand 列表
5. RewardGrantExecutor.grant(command)
```

### 修为

```text
rawExp = 80 * (realmIndex + 1) * max(1, realmLevel)
exp = roundHalfUp(rawExp * battleRewardMultiplier)
```

写为：

```text
targetType = STAT
targetCode = EXP
quantity = exp
dropOwnerType = NPC
dropOwnerId = npcTemplate.id
dropOwnerCode = npcTemplate.code
sourceRuleId = null
sourceRuleItemId = null
sourceDropMode = null
```

### 灵石

旧逻辑对最终 `spiritStone` 总量统一乘 `battleRewardMultiplier`。

为保持行为一致：

```text
rawSpiritStone = baseSpiritStone + sum(drop result 中 targetType=CURRENCY,targetCode=SPIRIT_STONE 的数量)
spiritStone = roundHalfUp(rawSpiritStone * battleRewardMultiplier)
```

阶段 3.7 推荐写为一条总量 currency target：

```text
targetType = CURRENCY
targetCode = SPIRIT_STONE
quantity = spiritStone
dropOwnerType = NPC
dropOwnerId = npcTemplate.id
dropOwnerCode = npcTemplate.code
sourceRuleId = null
sourceRuleItemId = null
sourceDropMode = null
```

说明：

```text
这样可以严格复刻旧 battleRewardMultiplier 对灵石总额的取整行为。
SPIRIT_STONE 的具体 drop_rule trace 暂不逐条保留。
如果后续要求货币掉落也逐条追踪，需要在 RewardGrantExecutor 中支持“统计总额”和“记录明细”分离。
```

### 物品

普通物品直接使用：

```text
DropRewardAdapter.toRewardTargets(dropRollResult)
```

但应过滤掉：

```text
targetType = CURRENCY, targetCode = SPIRIT_STONE
```

因为灵石已按旧倍率语义聚合到总量 currency target。

物品规则：

```text
probability 由 DropService 按 drop_rule_item.probability 判定。
rareDropChanceMultiplier 在 3.7 暂不作用于新 drop_rule。
item quantity 不乘 battleRewardMultiplier。
item probability 不乘 battleRewardMultiplier。
```

### rareDropChanceMultiplier 处理

旧 `rareDropChanceMultiplier` 只作用于旧 JSON item chance。

阶段 3.7 推荐：

```text
新 drop_rule 链路暂不应用 rareDropChanceMultiplier。
旧 fallback 链路保持原行为。
```

原因：

```text
DropService 3.4 没有 multiplier context。
直接修改 DropService 概率会影响 MAP_NODE 等其他 owner。
如果要支持，应后续为 DropRollContext 增加 probabilityMultiplier，并限定 NPC/BATTLE 调用。
```

本阶段文档和测试必须明确该差异。

## 七、fallback 策略

使用旧链路的情况：

```text
drop.npc.enabled 缺失或不为 true
npcTemplate.id 为空
NPC 没有 enabled drop_rule
DropService / DropRewardAdapter / RewardGrantExecutor 抛出异常
```

fallback 行为：

```text
调用旧 RewardService.grant(playerId, buildRewardJson(...), "BATTLE", npcTemplate.code, worldState.battleRewardMultiplier())
```

必须保留：

```text
BattleRewardResolver.buildRewardJson()
DropTableParser
npc_template.drop_table_json
RewardService.grant(rewardJson)
```

## 八、后端新增/修改文件清单

### 新增文件

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleNpcDropRewardService.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleNpcDropRewardServiceTest.java
backend/src/main/resources/db/migration/V65__npc_drop_execution_switch.sql
```

如果实现前已有 `V65__*.sql`，迁移脚本改用当前最大版本之后。

### 修改文件

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
backend/src/main/java/com/xiuxian/game/reward/service/RewardGrantExecutor.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleRewardResolverTest.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
```

可能修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/DropRewardAdapter.java
```

仅当实现决定让 adapter 集中过滤/分类 currency 时才修改；推荐优先在 `BattleNpcDropRewardService` 内完成 NPC 战斗专属聚合，避免影响其他调用方。

## 九、不修改范围

阶段 3.7 禁止修改：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/*
```

阶段 3.7 禁止删除或改变旧行为：

```text
不删除 BattleRewardResolver.buildRewardJson()
不删除 DropTableParser
不删除 npc_template.drop_table_json
不删除 LegacyNpcDropSourceAdapter
不删除 map_node_item_drop
不删除 MapNodeDropRelationProvider
不修改地图/探索实际掉落执行
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不切换 MAP_NODE 执行
不迁移秘境、世界 Boss、任务、成就、长任务奖励
```

允许修改但必须保持旧路径行为：

```text
BattleRewardResolver
RewardGrantExecutor
```

## 十、测试设计

### BattleNpcDropRewardServiceTest

新增测试：

```text
开关关闭：返回 Optional.empty，不调用 DropService，不调用 RewardGrantExecutor
开关开启但无 NPC drop_rule：返回 Optional.empty
开关开启且有 NPC drop_rule：调用 DropService + DropRewardAdapter + RewardGrantExecutor
DropService 返回普通 ITEM：RewardGrantCommand 包含 ITEM target
DropService 返回 SPIRIT_STONE：RewardGrantCommand 中灵石按 base + drop 汇总
base exp 按 battleRewardMultiplier 半舍入
base + drop spiritStone 按 battleRewardMultiplier 半舍入
ITEM quantity 不乘 battleRewardMultiplier
DropService 抛异常：返回 Optional.empty，允许 BattleRewardResolver fallback
```

### RewardGrantExecutorTest

补充测试：

```text
STAT/EXP 能调用 PlayerMapper.addRewardStats(playerId, exp, 0)
STAT/EXP + CURRENCY/SPIRIT_STONE 能合并一次 addRewardStats(playerId, exp, spiritStone)
STAT/EXP 写入 RewardSummary.exp 和 messages
STAT/EXP 写入 reward_record.rewardJson.exp
未知 STAT code 被跳过
```

### BattleRewardResolverTest

调整并新增：

```text
新链路返回 summary 时，grantWinner 不调用 RewardService.grant()
新链路 Optional.empty 时，grantWinner 继续调用旧 RewardService.grant()
旧 buildRewardJson 测试保持不变
旧 rewardJson fallback 的 sourceType/sourceId/rewardMultiplier 保持不变
```

### 回归测试

保留现有：

```text
RewardServiceTest
DropServiceTest
DropRewardAdapterTest
BattleRewardResolverTest
BattleServiceStartTest
BattleEngineTest
```

## 十一、验证方式

实现后至少执行：

```bash
cd backend
mvn -q -Dtest=BattleNpcDropRewardServiceTest,BattleRewardResolverTest,RewardGrantExecutorTest test
```

```bash
cd backend
mvn test
```

```bash
cd frontend
npm run build
```

真实 MySQL 8.4 Flyway 验证：

```sql
SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key = 'drop.npc.enabled';
```

禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

预期：

```text
无输出。
```

接口级验证：

```text
drop.npc.enabled=false：
  战斗胜利仍走旧 rewardJson。

drop.npc.enabled=true 且 NPC 有 drop_rule：
  战斗胜利 reward_record.rewardJson 包含新追踪 JSON。
  战斗返回 RewardSummary 不破坏前端显示。

drop.npc.enabled=true 但 NPC 无 drop_rule：
  回退旧 rewardJson。
```

## 十二、风险点

### 修为目标是 3.7 的必要补充

3.6 的 executor 不支持 `EXP`。如果 3.7 不补这个能力，就无法用新 executor 完整承载战斗胜利奖励。

控制方式：

```text
只新增 STAT/EXP 最小支持。
不新增 reward_rule。
不迁移任务奖励。
不改变旧 RewardService.grant()。
```

### rareDropChanceMultiplier 行为差异

新 drop_rule 链路暂不应用 `rareDropChanceMultiplier`。

控制方式：

```text
计划和实现结果中明确记录。
如果线上活动必须继续影响新掉落概率，另拆小阶段给 DropRollContext 增加 probabilityMultiplier。
```

### SPIRIT_STONE trace 精度

为复刻旧 `battleRewardMultiplier` 对灵石总额的取整行为，3.7 推荐将 base + drop 灵石汇总成一条 `SPIRIT_STONE` target。

代价：

```text
reward_record 中 SPIRIT_STONE 不逐条保留 sourceRuleItemId。
ITEM 仍保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
```

后续可在 reward_record 结构化阶段解决“总额统计”和“来源明细”分离。

### fallback 不能重抽

如果存在 enabled drop_rule，但本次 `DropService.roll()` 未命中任何物品，这应是合法“无掉落”结果，不能 fallback 旧 JSON 重抽。

控制方式：

```text
fallback 判断基于是否存在 enabled drop_rule。
不基于 DropRollResult.empty()。
```

## 十三、完成后进入下一阶段的条件

进入 3.8 前必须满足：

```text
drop.npc.enabled=false 时旧链路稳定
drop.npc.enabled=true 且有 NPC drop_rule 时新链路稳定
drop_rule 缺失或异常时 fallback 稳定
战斗胜利 RewardSummary 前端展示不破坏
reward_record 写入可追踪
mvn test 通过
npm run build 通过
真实 MySQL Flyway 验证通过
禁止范围 diff 符合计划
线上或本地真实战斗验证完成
```

3.8 只允许做 NPC 旧 JSON 降级与删除准备，不直接删除旧字段和旧 fallback。
