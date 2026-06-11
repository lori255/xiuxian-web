# 阶段 4.1 执行计划：地图旧表降级与删除准备

## 一、阶段 4.1 目标

阶段 4.1 只做：

```text
将 map_node_item_drop / MapNodeDropRelationProvider 降级为迁移残留，并建立删除前校验体系。
```

本阶段不删除旧表、不删除旧 provider、不关闭 fallback。

目标状态：

```text
新模型：drop_rule/drop_rule_item + drop_channel 是地图节点掉落的目标模型。
旧表：map_node_item_drop 只作为迁移期 fallback 和数据核对来源。
旧 provider：MapNodeDropRelationProvider 只作为物品来源展示 fallback。
```

## 二、当前状态分析

已完成：

```text
3.3：MAP_NODE 来源展示优先走 drop_rule/drop_rule_item，旧 MapNodeDropRelationProvider fallback。
3.9：drop_rule.drop_channel 已建模，GATHER / SKILL_MANUAL 已拆分。
4.0：WorldMapService GATHER 已可在 drop.map_node.enabled=true 且有 GATHER rule 时走新执行链路。
```

仍保留：

```text
map_node_item_drop
MapNodeDropRelationProvider
WorldMapService 旧 GATHER rewardJson fallback
drop.map_node.enabled=false 默认关闭
```

关键边界：

```text
4.1 不负责让新链路默认开启。
4.1 不负责删除旧表。
4.1 只为后续删除准备证据、文档和安全检查。
```

## 三、允许修改范围

允许：

```text
给 MapNodeDropRelationProvider 标记 @Deprecated，并写明删除条件。
给使用 map_node_item_drop 的旧执行方法加注释，说明 fallback 边界和删除条件。
新增地图掉落覆盖率校验 SQL 文档。
新增/补充测试，证明新表覆盖 GATHER / SKILL_MANUAL 后来源展示和执行可不依赖旧表。
更新路线文档。
新增 4.1 实现结果文档。
```

建议新增文档：

```text
docs/sql/phase-4-1-map-node-drop-coverage-check.sql
```

校验目标：

```text
旧 map_node_item_drop 中每个 enabled 记录，都能在 drop_rule/drop_rule_item 中找到：
  owner_type = MAP_NODE
  owner_id = map_node_id
  drop_channel = drop_type
  enabled = 1
  target_type = ITEM
  target_code = item_code
```

## 四、禁止修改范围

禁止：

```text
不删除 map_node_item_drop
不删除 MapNodeDropRelationProvider
不修改 DropService 掉落规则
不修改 RewardGrantExecutor 发放规则
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 RewardService.grant(rewardJson) 行为
不修改 WorldMapService 新旧切换逻辑，除非只是注释 deprecated/fallback 边界
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不新增 Flyway
不新增 HTTP 接口
不迁移秘境、世界 Boss、任务、成就、长任务奖励
```

## 五、覆盖率校验 SQL 设计

建议校验 SQL 包含：

```text
1. map_node_item_drop enabled 总数。
2. 按 drop_type 统计旧表数量。
3. drop_rule/drop_rule_item 按 MAP_NODE + drop_channel 统计数量。
4. 旧表 enabled 但新表缺失 owner/channel/item 的记录。
5. 新表 MAP_NODE item 中 target_id 为空或无法关联 enabled item_template 的记录。
6. LEGACY_MIXED disabled 规则数量，确认不参与执行。
```

示例逻辑：

```sql
SELECT d.*
FROM map_node_item_drop d
WHERE d.enabled = 1
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule r
      JOIN drop_rule_item i ON i.drop_rule_id = r.id
      WHERE r.owner_type = 'MAP_NODE'
        AND r.owner_id = d.node_id
        AND r.drop_channel = d.drop_type
        AND r.enabled = 1
        AND i.enabled = 1
        AND i.target_type = 'ITEM'
        AND i.target_code = d.item_code
  );
```

## 六、deprecated 标记策略

`MapNodeDropRelationProvider`：

```text
标记 @Deprecated(since = "4.1", forRemoval = true)。
注释说明：
  当前用途：ItemDetailVO 来源展示 fallback。
  临时存在原因：drop_rule 覆盖和线上验证完成前保留旧表兜底。
  替代方案：DropRuleSourceProvider(owner_type=MAP_NODE, drop_channel=GATHER/SKILL_MANUAL)。
  删除条件：来源展示和执行链路均不依赖 map_node_item_drop，前端/后端验证通过。
```

WorldMapService 旧 GATHER fallback：

```text
只允许加注释，不改变行为。
注释说明旧 rewardJson fallback 删除条件。
```

## 七、测试设计

优先补充单元测试，不连接真实数据库：

```text
MapNodeDropRelationProvider 仍作为 fallback 可返回旧来源，保证 4.1 不破坏迁移期。
WorldMapService 在新链路返回 empty 时仍调用旧 RewardService.grant(rewardJson)。
WorldMapService 在新链路成功时仍不调用旧 RewardService.grant(rewardJson)。
```

如果已有测试覆盖后两项，则只补缺口，不重复堆测试。

## 八、验证方式

必须执行：

```bash
cd backend
mvn test

cd frontend
npm run build
```

必须执行禁止范围检查：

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

如无 Flyway，不需要真实 MySQL Flyway 验证。

需要执行覆盖率 SQL：

```text
在真实 MySQL 8.4 或当前验证库执行 docs/sql/phase-4-1-map-node-drop-coverage-check.sql。
输出缺失记录数量。
```

## 九、风险点

```text
drop.map_node.enabled 默认仍为 false，因此 deprecated 标记不能被误解为旧逻辑已可删除。
SKILL_MANUAL 尚无玩家入口，不能因为新表覆盖就删除旧表。
旧 GATHER 曾混合读取所有 drop_type；新模型已拆 channel，体验切换需要后续产品/入口确认。
MapNodeDropRelationProvider 仍可能被 ItemDetailVO fallback 使用，删除前必须确认无调用。
```

## 十、完成后进入下一阶段的条件

4.1 完成条件：

```text
MapNodeDropRelationProvider 已标记迁移期 deprecated，并写明删除条件。
旧 WorldMapService fallback 边界已文档化。
覆盖率校验 SQL 已落地并执行。
map_node_item_drop 到 drop_rule/drop_rule_item 的缺失项为 0，或缺失项已记录为数据清理任务。
mvn test 通过。
npm run build 通过。
禁止范围无非预期修改。
```

进入 4.2 的前置条件：

```text
4.1 结果文档完成。
确认是否先做 reward_record 结构化，或先将 drop.map_node.enabled 灰度开启并观察线上数据。
```
