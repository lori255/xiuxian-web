# 阶段 3.9 实现结果：drop_channel / drop_type 建模

## 本次修改文件

新增：

```text
backend/src/main/resources/db/migration/V66__drop_rule_channel.sql
docs/phase-3-9-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/drop/entity/DropRule.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRollContext.java
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
backend/src/main/java/com/xiuxian/game/drop/service/DropService.java
backend/src/main/java/com/xiuxian/game/battle/service/BattleNpcDropRewardService.java
backend/src/test/java/com/xiuxian/game/drop/service/DropServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

说明：

```text
BattleNpcDropRewardService 只同步 DropRollContext 新构造签名，仍不显式传 channel。
NPC 战斗试点行为不变。
```

## 新增 Flyway 版本号

```text
V66__drop_rule_channel.sql
```

DDL：

```sql
ALTER TABLE drop_rule
ADD COLUMN drop_channel VARCHAR(32) NULL COMMENT '掉落通道：BATTLE/GATHER/SKILL_MANUAL/LEGACY_MIXED 等' AFTER drop_mode;

ALTER TABLE drop_rule
ADD KEY idx_drop_rule_owner_channel (owner_type, owner_id, drop_channel, enabled);
```

数据迁移：

```text
NPC drop_rule -> drop_channel = BATTLE。
V64 MAP_NODE 混合规则 -> drop_channel = LEGACY_MIXED, enabled = 0。
按 map_node_item_drop.drop_type 创建新的 MAP_NODE channel rule：
  GATHER
  SKILL_MANUAL
按旧 map_node_item_drop 回填新的 channel rule item。
```

## 核心逻辑说明

新增结构：

```text
drop_rule.drop_channel
DropRule.dropChannel
DropRollContext.dropChannel
```

新增 Mapper：

```text
DropRuleMapper.selectEnabledRulesByOwnerAndChannel(ownerType, ownerId, dropChannel)
DropRuleMapper.countEnabledRulesByOwnerAndChannel(ownerType, ownerId, dropChannel)
```

DropService 读取策略：

```text
context.dropChannel 为空：
  查询 owner 下所有 enabled drop_rule，保持 3.4/3.7 既有行为。

context.dropChannel 非空：
  trim + UPPER 后查询指定 drop_channel 的 enabled drop_rule。
  指定 channel 没有规则时返回空 DropRollResult。
```

## 兼容策略

保留：

```text
map_node_item_drop
MapNodeDropRelationProvider
WorldMapService 当前地图/探索实际掉落执行
```

原因：

```text
3.9 只补结构化通道建模，不切换地图/探索实际执行。
4.0 才允许接入 MAP_NODE 实际掉落新链路，并且仍需保留旧表 fallback。
```

临时迁移残留：

```text
drop_rule(owner_type = MAP_NODE, drop_channel = LEGACY_MIXED, enabled = 0)
```

删除条件：

```text
MAP_NODE 实际执行已通过 GATHER / SKILL_MANUAL channel 走 DropService。
来源展示和执行链路均不依赖 LEGACY_MIXED。
线上验证无异常。
旧 map_node_item_drop 降级完成并具备删除条件。
```

## fallback 策略

DropService 本身不做 legacy fallback：

```text
指定 channel 无 enabled drop_rule -> 返回空 DropRollResult。
```

地图实际执行 fallback 尚未接入：

```text
WorldMapService 仍按旧逻辑使用 map_node_item_drop。
4.0 接入时必须设计：
  新开关关闭 -> 旧逻辑
  新 channel rule 不存在 -> 旧逻辑
  新链路异常 -> 旧逻辑
```

来源展示：

```text
DropRuleSourceProvider 仍查询 enabled MAP_NODE drop_rule。
由于 LEGACY_MIXED 已 disabled，来源展示会使用新的 GATHER / SKILL_MANUAL channel rule。
ItemSourceVO 结构不变。
前端无需修改。
```

## TDD 过程

RED：

```bash
cd backend
mvn -q -Dtest=DropServiceTest test
```

预期失败：

```text
DropRollContext 缺少 dropChannel 构造参数。
DropRule 缺少 getDropChannel/setDropChannel。
```

GREEN：

```text
新增 DropRule.dropChannel。
扩展 DropRollContext。
新增 channel Mapper 查询。
DropService 根据 context.dropChannel 切换查询。
```

定向测试结果：

```bash
cd backend
mvn -q -Dtest=DropServiceTest,BattleNpcDropRewardServiceTest test
```

结果：

```text
通过。
```

## 测试覆盖

新增 DropServiceTest 覆盖：

```text
dropChannel=GATHER 时只计算 GATHER rule。
dropChannel=SKILL_MANUAL 时只计算 SKILL_MANUAL rule。
未知 channel 返回空 DropRollResult。
不传 dropChannel 时保持既有 owner 查询行为。
```

保留原有覆盖：

```text
INDEPENDENT / WEIGHTED 掉落模式。
probability / weight / quantity。
disabled rule / disabled item。
非法 drop_mode 跳过。
CURRENCY target。
```

## 真实 MySQL Flyway 验证

验证环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase39_v66
```

准备：

```bash
docker exec xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e "
CREATE DATABASE xiuxian_game_phase39_v66 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON xiuxian_game_phase39_v66.* TO 'xiuxian_it'@'%';
FLUSH PRIVILEGES;"
```

执行：

```bash
cd backend
mvn clean

env MYSQL_HOST=127.0.0.1 \
    MYSQL_PORT=3307 \
    MYSQL_DATABASE=xiuxian_game_phase39_v66 \
    MYSQL_USERNAME=xiuxian_it \
    MYSQL_PASSWORD=xiuxian_it_password \
    REDIS_HOST=127.0.0.1 \
    REDIS_PORT=6380 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18081 \
    timeout 60s mvn -q spring-boot:run
```

说明：

```text
普通沙箱执行时 Java 进程无法连接 Docker MySQL，报 Operation not permitted / Communications link failure。
随后使用已授权 mvn 前缀重新执行，真实 MySQL 8.4 Flyway 验证成功。
```

Flyway 结果：

```text
Successfully applied 66 migrations to schema `xiuxian_game_phase39_v66`, now at version v66
```

校验 SQL 结果：

```text
version  description                   success
63       npc drop rule tables           1
64       map node drop rule backfill    1
65       npc drop execution switch      1
66       drop rule channel              1

drop_rule.drop_channel 字段存在。
```

规则分布：

```text
owner_type  drop_channel   enabled  rule_count
MAP_NODE    GATHER         1        63
MAP_NODE    LEGACY_MIXED   0        63
MAP_NODE    SKILL_MANUAL   1        3
NPC         BATTLE         1        26
```

旧表分布：

```text
drop_type     legacy_count
GATHER        71
SKILL_MANUAL  126
```

新表 MAP_NODE 条目分布：

```text
drop_channel   item_count
GATHER         71
LEGACY_MIXED   197
SKILL_MANUAL   126
```

说明：

```text
LEGACY_MIXED 为 V64 混合规则的 disabled 迁移残留。
GATHER / SKILL_MANUAL 的 enabled channel item 数量与旧 map_node_item_drop 分布一致。
```

## 验证命令和结果

后端全量测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 601, Failures: 0, Errors: 0, Skipped: 9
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

3.9 禁止范围：

```text
BattleEngine
BattleRewardResolver 的旧 fallback 行为
RewardService
WorldMapService 的地图/探索实际掉落执行
玩家背包写入逻辑
reward_record 写入逻辑
npc_template.drop_table_json 删除逻辑
map_node_item_drop 删除逻辑
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider 删除逻辑
/api/items/catalog
ItemCatalogResponse
前端页面
reward_rule / condition_rule / cost_rule / effect_rule
秘境、世界 Boss、任务、成就、长任务奖励
```

检查命令：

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

结果：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
```

说明：

```text
BattleRewardResolver.java 的 diff 来自 3.7/3.8 既有 NPC 试点与 deprecated 标记。
3.9 未修改 BattleRewardResolver。
3.9 未修改 BattleEngine / RewardService / WorldMapService / ItemCatalogResponse / InventoryController / ItemCodexView。
3.9 未修改前端页面。
```

## 未完成事项

阶段 3.9 按计划不做：

```text
不切换地图/探索实际掉落执行。
不删除 map_node_item_drop。
不删除 MapNodeDropRelationProvider。
不修改 WorldMapService。
不接入玩家背包写入逻辑。
不写 reward_record。
不迁移秘境、世界 Boss、任务、成就、长任务奖励。
不新增 reward_rule / condition_rule / cost_rule / effect_rule。
不修改 /api/items/catalog。
不修改 ItemCatalogResponse。
不修改前端页面。
```

注意：

```text
V66 在应用 Flyway 后，启动期 SkillManualProvisioningService 仍会维护旧 map_node_item_drop。
3.9 不处理该双轨写入问题。
4.0 接入地图执行前，需要确认 skill manual provisioning 是否也要同步写 drop_rule channel rule，或在 4.1 降级旧表前统一迁移。
```

## 下一阶段建议

下一阶段进入：

```text
4.0：地图节点实际掉落执行切换
```

4.0 目标：

```text
WorldMapService 地图节点 GATHER / SKILL_MANUAL 实际掉落试点接入：
DropService.roll(ownerType=MAP_NODE, ownerId=mapNode.id, context.dropChannel=GATHER/SKILL_MANUAL)
-> DropRewardAdapter
-> RewardGrantExecutor
```

4.0 仍必须保留 fallback：

```text
新开关关闭 -> 旧 map_node_item_drop 执行
新 channel rule 不存在 -> 旧 map_node_item_drop 执行
新链路异常 -> 旧 map_node_item_drop 执行
```

4.0 不应删除：

```text
map_node_item_drop
MapNodeDropRelationProvider
旧地图/探索 fallback
```
