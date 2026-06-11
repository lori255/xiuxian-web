# 阶段 3.3 实现结果：地图节点掉落来源迁移到 drop_rule

## 本次修改文件

- `backend/src/main/resources/db/migration/V64__map_node_drop_rule_backfill.sql`
  - 新增 MAP_NODE 掉落规则回填脚本。
- `backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleItemMapper.java`
  - 扩展 `selectEnabledMapNodeItemSourcesByItemCode`，按 `target_code` 查询 MAP_NODE 物品来源。
- `backend/src/main/java/com/xiuxian/game/drop/source/DropRuleSourceProvider.java`
  - 新增 `mapNodeDropSourcesFor`，把 MAP_NODE `drop_rule/drop_rule_item` 转换为 `ItemSourceVO`。
- `backend/src/main/java/com/xiuxian/game/inventory/source/ItemSourceAggregationService.java`
  - 地图节点来源读取顺序改为先读 `DropRuleSourceProvider`，无数据时回退 `MapNodeDropRelationProvider`。
- `backend/src/test/java/com/xiuxian/game/drop/source/DropRuleSourceProviderTest.java`
  - 补充 MAP_NODE 来源 VO 转换测试。
- `backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java`
  - 补充 MAP_NODE 新表优先和旧 provider fallback 测试。
- `docs/phase-3-3-implementation-result.md`
  - 记录本阶段实现、验证和后续约束。

## 新增 Flyway 脚本版本号

`V64__map_node_drop_rule_backfill.sql`

版本检查结果：

```text
V63__npc_drop_rule_tables.sql
V64__map_node_drop_rule_backfill.sql
```

真实 MySQL 8.4 Flyway 验证结果：

```text
Successfully applied 64 migrations to schema `xiuxian_flyway_v64_verify`, now at version v64

flyway_schema_history:
63 npc drop rule tables success=1
64 map node drop rule backfill success=1
```

## map_node_item_drop 数据分布

真实 MySQL 8.4 验证库查询结果：

```text
drop_type     cnt  min_weight  max_weight  min_quantity_min  max_quantity_max
GATHER        71   60          100         1                 2
SKILL_MANUAL  126  1           4           1                 1
```

## drop_rule MAP_NODE 回填数量

```text
drop_rule WHERE owner_type = 'MAP_NODE'
63
```

## drop_rule_item MAP_NODE 回填数量

```text
drop_rule_item JOIN drop_rule(owner_type = 'MAP_NODE')
197

target_type 分布：
ITEM 197
```

回填后 MAP_NODE 的 `target_id IS NULL` 未匹配物品项：无。

## DDL/回填逻辑说明

本阶段不建表，复用阶段 3.2 已创建的 `drop_rule/drop_rule_item`。

V64 只做初始化回填：

- 为存在 `map_node_item_drop` 的地图节点创建 `owner_type = 'MAP_NODE'` 的默认 `drop_rule`。
- `drop_rule.owner_id = map_node.id`
- `drop_rule.owner_code = map_node.code`
- `drop_rule.name = map_node.name + ' 掉落'`
- `drop_rule.drop_mode = 'WEIGHTED'`
- `drop_rule.roll_count_min = 1`
- `drop_rule.roll_count_max = 1`
- `drop_rule.priority = map_node.sort_order`
- `drop_rule.enabled = map_node.enabled`
- `drop_rule_item.target_type = 'ITEM'`
- `drop_rule_item.target_id = item_template.id`
- `drop_rule_item.target_code = item_template.code`
- `drop_rule_item.weight = map_node_item_drop.weight`
- `drop_rule_item.probability = NULL`
- `drop_rule_item.quantity_min/quantity_max` 继承旧表数量范围。

回填策略：

- 不修改 V63。
- 不使用 `CREATE TABLE`。
- 不使用 `ON DUPLICATE KEY UPDATE`。
- 只插入缺失的 MAP_NODE 规则和缺失的同目标/同数量/同权重条目。
- 不覆盖人工调整的新表数据。
- 使用高位段 ID：
  - `6400000000000000000 + ROW_NUMBER()` 用于 MAP_NODE `drop_rule`
  - `6410000000000000000 + ROW_NUMBER()` 用于 MAP_NODE `drop_rule_item`

## drop_type 处理说明

`map_node_item_drop.drop_type` 当前存在：

- `GATHER`
- `SKILL_MANUAL`

阶段 3.3 没有新增字段承载 `drop_type`，也没有切换地图/探索实际掉落执行，因此该语义暂不结构化迁移。

后续在切换地图实际掉落执行前，必须补充以下方案之一：

- 给 `drop_rule` 或 `drop_rule_item` 增加 `drop_channel/drop_type` 字段。
- 或设计 `drop_rule_group/channel` 结构，显式表达采集、探索、功法玉简等掉落通道。

不要把 `drop_type` 塞进 `bind_type`、`priority`、`condition_rule_group_id` 等不匹配字段。

## 来源读取顺序

当前物品详情来源聚合顺序：

```text
NPC_DROP:
DropRuleSourceProvider.npcDropSourcesFor(item)
-> 无新表来源时 fallback LegacyNpcDropSourceAdapter

MAP_NODE_DROP:
DropRuleSourceProvider.mapNodeDropSourcesFor(item)
-> 无新表来源时 fallback MapNodeDropRelationProvider

其他来源：
RecipeRelationProvider
MerchantOfferRelationProvider
SectShopRelationProvider
```

对外 `ItemSourceVO` 结构不变：

- 新表来源：`derivedFrom = DROP_RULE`
- 地图旧表 fallback：`derivedFrom = MAP_NODE_DROP_RELATION`
- NPC 旧 JSON fallback：`derivedFrom = LEGACY_NPC_DROP`

前端无需修改。

## 接口验证结果

验证环境：

```text
MySQL 8.4: xiuxian_flyway_v64_verify
后端端口: 1696
```

### GATHER 类型物品

请求：

```bash
curl -s http://localhost:1696/api/items/SPIRIT_HERB/detail
```

结果：

```text
sources 包含：
sourceType = MAP_NODE_DROP
derivedFrom = DROP_RULE

同时该物品也包含：
sourceType = NPC_DROP
derivedFrom = DROP_RULE
```

### SKILL_MANUAL 类型物品

请求：

```bash
curl -s http://localhost:1696/api/items/SKILL_MANUAL_BASIC_SWORD_QI/detail
```

结果：

```text
sources 包含：
sourceType = MAP_NODE_DROP
derivedFrom = DROP_RULE
```

### NPC 来源回归

请求：

```bash
curl -s http://localhost:1696/api/items/IRONWOOD_SWORD/detail
```

结果：

```text
sources 包含：
sourceType = NPC_DROP
derivedFrom = DROP_RULE
```

## fallback 验证结果

在独立验证库中临时禁用 `SPIRIT_HERB` 的 MAP_NODE 新表掉落项：

```text
disabled_rows = 31
```

再次请求：

```bash
curl -s http://localhost:1696/api/items/SPIRIT_HERB/detail
```

结果：

```text
MAP_NODE_DROP 来源回退为：
derivedFrom = MAP_NODE_DROP_RELATION
```

随后恢复临时禁用数据：

```text
restored_rows = 31
disabled_spirit_herb_after_restore = 0
```

## 禁止范围是否被修改

未修改以下禁止范围：

- `BattleEngine`
- `RewardService`
- 战斗实际掉落执行
- 探索/地图实际掉落执行
- `map_node_item_drop` 删除逻辑
- `MapNodeDropRelationProvider` 删除逻辑
- `/api/items/catalog`
- `ItemCatalogResponse`
- `InventoryService.itemCatalog()`
- 前端页面
- 秘境掉落
- 世界 Boss 掉落
- 任务/成就/长任务奖励
- `reward_rule / condition_rule / cost_rule / effect_rule`

检查命令：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/InventoryService.java \
  frontend/src/views/ItemCodexView.vue
```

输出为空。

说明：`frontend/src/components/ItemDetailModal.vue`、`frontend/src/services/api.ts`、`frontend/src/types/item.ts` 的 diff 属于阶段 3.1-A 已实现的新物品详情接口接入，不是阶段 3.3 的新增改动。

## 验证命令和结果

### Flyway 真实 MySQL 8.4 验证

```bash
cd backend
MYSQL_HOST=127.0.0.1 MYSQL_PORT=3307 MYSQL_DATABASE=xiuxian_flyway_v64_verify MYSQL_USERNAME=xiuxian_it MYSQL_PASSWORD=xiuxian_it_password REDIS_HOST=127.0.0.1 REDIS_PORT=6380 REDIS_DATABASE=0 REDIS_PASSWORD= JWT_SECRET=P5jC0xWxp3igoEPnwL9XcetkuqckhqoV0H/65FdVGKU= mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=1696
```

结果：

```text
Successfully applied 64 migrations ... now at version v64
Tomcat started on port 1696
```

### 后端测试

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 555, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

### 前端构建

```bash
cd frontend
npm run build
```

结果：

```text
vue-tsc --noEmit && vite build
✓ built in 1.72s
```

## 未完成事项

- 地图实际掉落执行仍使用旧 `map_node_item_drop`，阶段 3.3 只切换物品来源展示。
- `map_node_item_drop.drop_type` 尚未进入新模型。切换实际掉落前必须设计 `drop_channel/drop_type` 或规则组/channel。
- `MapNodeDropRelationProvider` 仍保留为迁移期 fallback。删除条件：
  - 地图实际掉落已切换到 `drop_rule/drop_rule_item`。
  - 新模型已承载 `drop_type` 语义。
  - 线上数据已完成校验。
  - `/api/items/{code}/detail` 不再需要旧表 fallback。
- `map_node_item_drop` 暂不删除。删除条件同上，并需完成 Flyway 数据迁移和回滚方案。

## 下一阶段建议

进入阶段 3.4 前建议先补一次轻量数据校验：

- 检查 `drop_rule_item` 中 MAP_NODE 的重复展示聚合是否需要 GM 校验规则。
- 检查 `drop_rule.owner_code` 与 `map_node.code` 是否全部一致。
- 明确 `drop_type` 的目标模型，避免后续切换地图实际掉落时丢失 `GATHER/SKILL_MANUAL` 语义。

按用户前置拆分建议，下一阶段可进入：

```text
3.4：meta_code_registry 替换 sourceType/itemType/rarity/realm 展示映射
```

如果优先继续掉落执行链路，也可以先设计一个小阶段：

```text
3.3-B：drop_channel/drop_type 建模方案，只设计不切换执行
```
