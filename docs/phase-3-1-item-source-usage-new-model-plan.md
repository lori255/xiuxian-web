# 阶段 3.1-A：物品详情来源/用途新模型最小闭环执行清单

日期：2026-06-10

状态：待确认，不执行代码修改。

本阶段只执行 3.1-A。3.1-B 的任务、成就、长任务、秘境、世界 Boss 等来源不混入第一轮。

## 一、最终目标理解

阶段 3.1-A 不是旧 `/api/items/catalog` 的增强，也不是旧 `ItemCatalogResponse` 的 V2 字段扩展。

本阶段目标是建立新的物品详情契约：

```text
现有最小数据源
-> 新 ItemSourceVO / ItemUsageVO
-> 新 ItemDetailVO
-> 新 GET /api/items/{code}/detail
-> 前端 ItemDetailModal 消费新详情接口
```

兼容只作为迁移期脚手架：

- 旧 `/api/items/catalog` 不修改、不增强。
- `ItemCatalogResponse` 不修改。
- `ItemCatalogSourceResponse` 不修改。
- 旧 JSON 只在 legacy adapter 内临时读取。
- 前端不新增 sourceType 中文映射。

## 二、本阶段新模型边界

### 3.1-A 必须完成

1. 新增 `ItemDetailVO`
2. 新增 `ItemSourceVO`
3. 新增 `ItemUsageVO`
4. 新增 `ItemSourceAggregationService`
5. 新增 `ItemUsageAggregationService`
6. 新增 `SourcePresentationAssembler`
7. 新增 `GET /api/items/{code}/detail`
8. 前端 `ItemDetailModal.vue` 切换到新详情接口
9. 前端不新增 sourceType 中文映射
10. 旧 `/api/items/catalog` 不修改、不增强

### 3.1-A 来源范围

只支持：

| 类型 | 数据源 | 实现方式 |
|---|---|---|
| NPC/怪物掉落 | `npc_template.drop_table_json` | `LegacyNpcDropSourceAdapter` 临时解析 |
| 地图节点掉落 | `map_node_item_drop` | `MapNodeDropRelationProvider` 读取关系表 |
| 合成产出 | `recipe_output` | `RecipeRelationProvider` 读取关系表 |
| 合成材料用途 | `recipe_input` | `RecipeRelationProvider` 读取关系表 |
| 商人商品 | `merchant_offer_template` | `MerchantOfferRelationProvider` 读取关系表 |
| 宗门商店 | `sect_shop_item` | `SectShopRelationProvider` 读取关系表 |
| 物品效果展示 | `item_template.effect_json` | `LegacyItemEffectAdapter` 临时解析，只做展示 |

### 3.1-A 明确不做

以下放到 3.1-B 或后续阶段：

- `daily_task_template.reward_json`
- `sect_task_template.reward_json`
- `sect_task_template.cost_json`
- `long_task_template.reward_json`
- `long_task_template.cost_json`
- `achievement_template.reward_json`
- `secret_realm_template.drop_table_json`
- `secret_realm_template.first_clear_reward_json`
- `secret_realm_template.entry_cost_json`
- `world_boss_template.contribution_reward_json`

本阶段也不做：

- 不新增 `codex_entry`
- 不新增 `player_codex_unlock`
- 不新增 `drop_rule`
- 不新增 `drop_rule_item`
- 不新增 `reward_rule`
- 不新增 `condition_rule`
- 不新增 `cost_rule`
- 不新增 `effect_rule`
- 不修改 `BattleEngine`
- 不修改 `RewardService`
- 不修改 Flyway

## 三、新接口设计

### 本阶段实现

```text
GET /api/items/{code}/detail
```

返回 `ItemDetailVO`。

Controller 放置规则：

1. 先检查是否已有 `ItemController`、`ItemsController` 或 `ItemCatalogController`。
2. 如果已有，优先放入对应 Controller。
3. 如果没有，新增 `ItemController`。
4. 不继续扩大 `InventoryController` 职责。

接口行为：

- `code` 对应 `item_template.code`。
- 物品不存在或禁用时返回业务错误。
- 输出新模型，不输出 `ItemCatalogSourceResponse`。
- `sources`、`usages` 由后端聚合。
- `sourceTypeName`、`label`、`detail`、`route`、`actionText`、`tags` 由后端返回。

### 待废弃接口

```text
GET /api/items/catalog
```

3.1-A 处理策略：

- 不修改。
- 不增强。
- 不新增字段。
- 只在文档中标记为待废弃。

删除条件：

1. `/api/codex/items` 已实现并替代 `/api/items/catalog`
2. 前端所有页面不再调用 `api.itemCatalog()`
3. 后端没有调用旧 catalog DTO
4. 已通过前端 build 和后端测试
5. 已完成线上数据/接口验证

## 四、新 VO 设计

### ItemSourceVO

```text
字段：
- sourceType
- sourceTypeName
- sourceId
- sourceCode
- label
- detail
- route
- actionText
- tags
- priority
- derivedFrom
```

`derivedFrom` 策略：

- 只用于迁移期调试。
- 普通玩家接口默认不暴露具体表名和字段名。
- 3.1-A 如暂保留字段，值使用粗粒度来源，例如 `LEGACY_NPC_DROP`、`MAP_NODE_DROP_RELATION`。
- 不向普通前端返回 `npc_template.drop_table_json` 这种内部字段名。
- 后续正式模型稳定后删除该字段，或仅保留在 admin/debug 接口。

### ItemUsageVO

```text
字段：
- usageType
- usageTypeName
- targetId
- targetCode
- label
- detail
- route
- actionText
- quantityText
- tags
- priority
- derivedFrom
```

### ItemDetailVO

```text
字段：
- id
- code
- name
- type
- typeName
- rarity
- rarityName
- realmRequired
- realmName
- description
- effectText
- sources
- usages
```

说明：

- `sources` 类型为 `List<ItemSourceVO>`。
- `usages` 类型为 `List<ItemUsageVO>`。
- 不包含旧 `ItemCatalogSourceResponse`。
- 不包含旧 `routeTarget`。

## 五、临时旧数据适配器清单

3.1-A 只创建以下 legacy adapter。

```text
LegacyNpcDropSourceAdapter
当前读取的旧字段：npc_template.drop_table_json
临时存在原因：drop_rule/drop_rule_item 尚未建立，NPC 掉落仍在旧 JSON。
未来替代的新表：drop_rule、drop_rule_item，owner_type=NPC。
删除条件：阶段 3.2 完成 NPC 掉落迁移；来源聚合和战斗掉落均不再读取 npc_template.drop_table_json。
```

```text
LegacyItemEffectAdapter
当前读取的旧字段：item_template.effect_json
临时存在原因：effect_rule 尚未建立，物品效果仍在旧 JSON。
未来替代的新表：effect_rule，owner_type=ITEM。
删除条件：阶段 3.6 完成 item_template.effect_json 迁移；物品详情展示和使用逻辑均不再读取 effect_json。
```

```text
LegacyItemRelationJsonParser
当前读取的旧字段：只作为 LegacyNpcDropSourceAdapter 和 LegacyItemEffectAdapter 的底层 JSON 工具。
临时存在原因：集中 JSON 解析，避免散落在多个 Service。
未来替代的新表：drop_rule/drop_rule_item、effect_rule。
删除条件：所有 3.1-A legacy adapter 删除后同步删除。
```

非 JSON provider：

```text
RecipeRelationProvider
当前读取：recipe_input、recipe_output
用途：合成产出来源、合成材料用途。
未来替代：可长期保留 recipe_input/recipe_output，除非配方系统整体重建。
```

```text
MapNodeDropRelationProvider
当前读取：map_node_item_drop
用途：地图节点掉落来源。
未来替代：阶段 3.3 迁移到 drop_rule/drop_rule_item，owner_type=MAP_NODE。
删除条件：地图节点掉落全部迁移到 drop_rule。
```

```text
MerchantOfferRelationProvider
当前读取：merchant_offer_template
用途：商人商品来源。
未来替代：merchant_offer_template 可长期保留，价格规则另行重构。
```

```text
SectShopRelationProvider
当前读取：sect_shop_item
用途：宗门商店来源。
未来替代：sect_shop_item 可长期保留，除非宗门商店系统重建。
```

## 六、最终要删除的旧字段 / 旧接口 / 旧类

### 旧接口和旧 DTO

最终删除：

- `GET /api/items/catalog`
- `ItemCatalogResponse`
- `ItemCatalogSourceResponse`
- `ItemCatalogSourceService` 中返回旧 catalog source DTO 的方法

删除条件：

1. `/api/codex/items` 已实现并替代 `/api/items/catalog`
2. 前端所有页面不再调用 `api.itemCatalog()`
3. 后端没有调用旧 catalog DTO
4. 已通过前端 build 和后端测试
5. 已完成线上数据/接口验证

### 旧 JSON 字段

最终删除：

- `npc_template.drop_table_json`
- `item_template.effect_json`
- 各类 `reward_json`
- 各类 `cost_json`
- 稳定业务关系类 `condition_json`

3.1-A 只涉及删除路径：

- `npc_template.drop_table_json` -> 阶段 3.2 `drop_rule/drop_rule_item`
- `item_template.effect_json` -> 阶段 3.6 `effect_rule`

### 旧前端映射

最终删除：

- `ItemCodexView.vue` 中的 `sourceTypeLabels`
- 前端对 `routeTarget` 的业务映射依赖
- `frontend/src/utils/format.ts` 中 sourceType、itemType、rarity、realm 等业务映射

3.1-A 只要求：

- 不新增 sourceType 中文映射。
- `ItemDetailModal.vue` 使用新接口返回的 `sourceTypeName`、`route`、`actionText`。

## 七、本阶段新增文件

计划新增：

```text
backend/src/main/java/com/xiuxian/game/inventory/dto/ItemSourceVO.java
backend/src/main/java/com/xiuxian/game/inventory/dto/ItemUsageVO.java
backend/src/main/java/com/xiuxian/game/inventory/dto/ItemDetailVO.java
```

目的：建立新物品详情契约。

```text
backend/src/main/java/com/xiuxian/game/inventory/controller/ItemController.java
```

目的：承载物品配置详情接口，避免扩大 `InventoryController`。如果实施前发现已有更合适 Controller，则使用已有 Controller，不新增。

```text
backend/src/main/java/com/xiuxian/game/inventory/source/SourcePresentationAssembler.java
backend/src/main/java/com/xiuxian/game/inventory/source/ItemSourceAggregationService.java
backend/src/main/java/com/xiuxian/game/inventory/source/ItemUsageAggregationService.java
```

目的：聚合来源/用途并生成前端展示字段。

```text
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyItemRelationJsonParser.java
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyItemEffectAdapter.java
```

目的：集中临时读取旧 JSON。

```text
backend/src/main/java/com/xiuxian/game/inventory/source/RecipeRelationProvider.java
backend/src/main/java/com/xiuxian/game/inventory/source/MapNodeDropRelationProvider.java
backend/src/main/java/com/xiuxian/game/inventory/source/MerchantOfferRelationProvider.java
backend/src/main/java/com/xiuxian/game/inventory/source/SectShopRelationProvider.java
```

目的：读取现有非 JSON 关系表。

```text
backend/src/main/java/com/xiuxian/game/inventory/service/ItemDetailService.java
```

目的：聚合物品基础信息、来源、用途和效果展示。

## 八、本阶段修改文件

计划修改：

```text
frontend/src/services/api.ts
```

修改目的：

- 新增 `ItemSource`、`ItemUsage`、`ItemDetailResponse` 类型。
- 新增 `api.itemDetail(code)`。
- 不删除旧 `api.itemCatalog()`。

```text
frontend/src/types/item.ts
```

修改目的：

- 让 `ItemDetail` 支持新详情结构。
- 旧字段只作为迁移期 fallback。

```text
frontend/src/components/ItemDetailModal.vue
```

修改目的：

- 在弹窗打开且有 item code 时调用 `api.itemDetail(code)`。
- 优先展示新接口返回的 `sources/usages/effectText`。
- 使用后端返回的 `sourceTypeName`、`label`、`detail`、`route`、`actionText`、`tags`。
- 不新增任何 sourceType 中文映射。

```text
frontend/src/views/ItemCodexView.vue
```

修改目的：

- 本阶段不把列表迁移到新 codex 接口。
- 如有详情入口，详情使用 `ItemDetailModal` 的新接口。
- 不新增 sourceType 映射。

明确不修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java
backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogSourceResponse.java
```

## 九、本阶段不做但后续必须做的数据库迁移

后续阶段拆分：

```text
3.2：drop_rule/drop_rule_item，只迁移 NPC 掉落
3.3：地图节点掉落迁移到 drop_rule
3.4：meta_code_registry 替换 sourceType/itemType/rarity/realm 展示映射
3.5：reward_rule/cost_rule 替换任务、成就、长任务 JSON
3.6：effect_rule 替换 item_template.effect_json
3.7：codex_entry/player_codex_unlock 落地，替代 /api/items/catalog
```

3.1-A 不新增任何数据库表，也不写 Flyway。

## 十、验证方式

### 后端接口验证

验证：

```bash
curl -H "Authorization: Bearer <token>" http://localhost:<port>/api/items/<code>/detail
```

覆盖：

- NPC 掉落物品
- 地图节点掉落物品
- 合成产出物品
- 合成材料物品
- 商人商品
- 宗门商店物品
- 有物品效果的丹药 / 装备 / 功法书
- 无固定来源物品

预期：

- 返回 `ItemDetailVO`。
- `sources` 是 `ItemSourceVO[]`。
- `usages` 是 `ItemUsageVO[]`。
- 普通接口不暴露 `npc_template.drop_table_json` 这类内部字段。
- JSON 解析失败不导致接口失败。

### 前端验证

1. 打开包含物品详情弹窗的页面。
2. 打开物品详情。
3. 确认请求 `/api/items/{code}/detail`。
4. 来源展示使用后端 `sourceTypeName`。
5. 跳转使用后端 `route`。
6. 按钮文案使用后端 `actionText`。
7. 用途列表可展示。
8. 无来源/无用途不报错。
9. 未新增 `sourceTypeLabels`。

### 兼容验证

- `/api/items/catalog` 仍可访问。
- `ItemCatalogResponse` 结构未变。
- 背包页面不报错。
- 战斗流程未修改。
- 奖励发放未修改。
- `BattleEngine` 未修改。
- `RewardService` 未修改。
- 无 Flyway 改动。

### 建议命令

```bash
cd backend
./mvnw test
```

```bash
cd frontend
npm run build
```

## 十一、完成后如何进入下一阶段

3.1-A 完成条件：

- 新接口 `/api/items/{code}/detail` 可用。
- `ItemDetailModal.vue` 消费新详情接口。
- 前端详情展示不依赖新增 sourceType 中文映射。
- 旧 JSON 读取仅限 `LegacyNpcDropSourceAdapter`、`LegacyItemEffectAdapter`。
- 非 JSON 关系读取通过 provider。
- 未修改 `ItemCatalogResponse`。
- 未增强 `/api/items/catalog`。
- 后端测试和前端 build 通过，或明确记录无法运行原因。

下一阶段：

```text
3.1-B：在新模型不变的前提下，追加任务/宗门任务/长任务/成就/秘境/世界 Boss 的 legacy adapter。
```

或如果你确认跳过 3.1-B：

```text
3.2：新增 drop_rule/drop_rule_item，只迁移 NPC 掉落。
```

