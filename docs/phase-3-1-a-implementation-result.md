# 阶段 3.1-A：物品详情来源/用途新模型实现结果

日期：2026-06-10

## 1. 本次修改文件

后端新增：

- `backend/src/main/java/com/xiuxian/game/inventory/dto/ItemDetailVO.java`
- `backend/src/main/java/com/xiuxian/game/inventory/dto/ItemSourceVO.java`
- `backend/src/main/java/com/xiuxian/game/inventory/dto/ItemUsageVO.java`
- `backend/src/main/java/com/xiuxian/game/inventory/controller/ItemController.java`
- `backend/src/main/java/com/xiuxian/game/inventory/service/ItemDetailService.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/SourcePresentationAssembler.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/ItemSourceAggregationService.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/ItemUsageAggregationService.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/LegacyItemRelationJsonParser.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/LegacyItemEffectAdapter.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/RecipeRelationProvider.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/MapNodeDropRelationProvider.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/MerchantOfferRelationProvider.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/SectShopRelationProvider.java`

后端测试新增：

- `backend/src/test/java/com/xiuxian/game/inventory/service/ItemDetailServiceTest.java`

前端修改：

- `frontend/src/services/api.ts`
- `frontend/src/types/item.ts`
- `frontend/src/components/ItemDetailModal.vue`

明确未修改：

- `backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java`
- `backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogSourceResponse.java`
- `backend/src/main/java/com/xiuxian/game/inventory/service/InventoryService.java`
- `backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java`
- `/api/items/catalog`
- `BattleEngine`
- `RewardService`
- Flyway 迁移脚本

## 2. 修改目的

建立 3.1-A 的最小新模型闭环：

```text
现有 3.1-A 数据源
-> ItemSourceVO / ItemUsageVO
-> ItemDetailVO
-> GET /api/items/{code}/detail
-> ItemDetailModal 展示新来源/用途
```

## 3. 修改内容

### 3.1 后端新接口

新增：

```text
GET /api/items/{code}/detail
```

由新增 `ItemController` 承载，避免继续扩大 `InventoryController` 职责。

### 3.2 新 VO

新增正式语义 VO：

- `ItemDetailVO.sources: List<ItemSourceVO>`
- `ItemDetailVO.usages: List<ItemUsageVO>`
- `ItemSourceVO.route`
- `ItemSourceVO.actionText`
- `ItemSourceVO.sourceTypeName`
- `ItemUsageVO.usageTypeName`

未引入：

- `sourcesV2`
- `sourceSummaries`
- `usageSummaries`
- 旧 `routeTarget`

### 3.3 来源支持范围

3.1-A 已接入：

- NPC/怪物掉落：`LegacyNpcDropSourceAdapter` 临时读取 `npc_template.drop_table_json`
- 地图节点掉落：`MapNodeDropRelationProvider` 读取 `map_node_item_drop`
- 合成产出：`RecipeRelationProvider` 读取 `recipe_output`
- 商人商品：`MerchantOfferRelationProvider` 读取 `merchant_offer_template`
- 宗门商店：`SectShopRelationProvider` 读取 `sect_shop_item`

### 3.4 用途支持范围

3.1-A 已接入：

- 合成材料用途：`RecipeRelationProvider` 读取 `recipe_input`
- 物品效果展示：`LegacyItemEffectAdapter` 临时读取 `item_template.effect_json`

### 3.5 derivedFrom 策略

普通接口不返回具体表字段名。

当前使用粗粒度标识：

- `LEGACY_NPC_DROP`
- `LEGACY_ITEM_EFFECT`
- `MAP_NODE_DROP_RELATION`
- `RECIPE_OUTPUT_RELATION`
- `RECIPE_INPUT_RELATION`
- `MERCHANT_OFFER_RELATION`
- `SECT_SHOP_RELATION`

后续正式模型稳定后，`derivedFrom` 应删除或移动到 admin/debug 接口。

## 4. 影响范围

后端影响：

- 新增独立物品详情接口。
- 新增 source 聚合包。
- 不影响旧 catalog 接口。
- 不影响背包行为。
- 不影响战斗和奖励发放。

前端影响：

- `ItemDetailModal` 打开后根据 `item.code` 请求 `/api/items/{code}/detail`。
- 来源和用途展示优先使用新接口返回数据。
- 旧 prop 中的 `sources` 仅作为迁移期 fallback。
- 未新增 sourceType 中文映射。

## 5. 兼容性

迁移期兼容只作为脚手架：

- `/api/items/catalog` 保持原样。
- `ItemCatalogResponse` 保持原样。
- `ItemCatalogSourceResponse` 保持原样。
- 旧 `routeTarget` 只在弹窗 fallback 中继续识别。

删除旧接口/旧 DTO 的前置条件仍是：

1. `/api/codex/items` 已实现并替代 `/api/items/catalog`
2. 前端所有页面不再调用 `api.itemCatalog()`
3. 后端没有调用旧 catalog DTO
4. 已通过前端 build 和后端测试
5. 已完成线上数据/接口验证

## 6. 验证方式和结果

已执行：

```bash
cd backend
mvn -q -Dtest=ItemDetailServiceTest test
```

结果：退出码 0。

已执行：

```bash
cd backend
mvn -q test
```

结果：退出码 0。输出中存在既有 `GlobalExceptionHandlerTest` 故意打印的异常日志，但 Maven 测试结果通过。

已执行：

```bash
cd frontend
npm run build
```

结果：退出码 0，`vue-tsc --noEmit && vite build` 通过。

额外检查：

```bash
git diff -- backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogSourceResponse.java backend/src/main/java/com/xiuxian/game/inventory/service/InventoryService.java backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java
```

结果：无 diff，确认未修改禁止范围。

## 7. 未完成事项

3.1-A 未做，按计划后置：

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

后续阶段拆分：

```text
3.1-B：追加任务/宗门任务/长任务/成就/秘境/世界 Boss 的 legacy adapter
3.2：drop_rule/drop_rule_item，只迁移 NPC 掉落
3.3：地图节点掉落迁移到 drop_rule
3.4：meta_code_registry 替换 sourceType/itemType/rarity/realm 展示映射
3.5：reward_rule/cost_rule 替换任务、成就、长任务 JSON
3.6：effect_rule 替换 item_template.effect_json
3.7：codex_entry/player_codex_unlock 落地，替代 /api/items/catalog
```

