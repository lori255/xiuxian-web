# 阶段 4.4 执行计划：codex_entry / player_codex_unlock 替代旧图鉴

## 一、阶段 4.4 目标

阶段 4.4 目标：

```text
新增 codex_entry / player_codex_unlock，并用新 /api/codex/items 替代前端图鉴页对旧 /api/items/catalog 的依赖。
```

本阶段只做图鉴列表新模型和前端图鉴页切换，不删除旧 catalog。

目标链路：

```text
codex_entry
-> CodexItemService
-> GET /api/codex/items
-> ItemCodexView.vue
```

详情仍沿用阶段 3.1-A 已建立的新接口：

```text
GET /api/items/{code}/detail
```

旧接口：

```text
GET /api/items/catalog
```

只作为迁移期接口保留并标记待废弃，不继续增强。

## 二、当前旧 catalog 分析

旧后端入口：

```text
InventoryController.itemCatalog(...)
GET /api/items/catalog
InventoryService.itemCatalog(playerId)
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService
```

旧前端调用：

```text
frontend/src/services/api.ts
  api.itemCatalog() -> /api/items/catalog

frontend/src/views/ItemCodexView.vue
  loadCatalog() 调用 api.itemCatalog()
```

其他前端调用：

```text
MarketView.vue 使用 api.marketCatalog()，不是旧 /api/items/catalog。
```

旧后端内部依赖：

```text
ItemCatalogSourceService 仍被多个模块用于来源摘要和旧来源结构：
  InventoryService
  SpiritRootChangeService
  ProfessionService
  SectService
  BreakthroughRequirementService
  GameObjectiveService
  PlayerService
  MerchantService
  MarketService
```

阶段 4.4 结论：

```text
不能删除 ItemCatalogSourceService。
不能删除 ItemCatalogResponse / ItemCatalogSourceResponse。
不能删除 /api/items/catalog。
只让图鉴页面改用新 codex 接口。
```

## 三、表结构设计

新增：

```text
codex_entry
player_codex_unlock
```

`codex_entry` 建议字段：

```text
id BIGINT PRIMARY KEY
entry_type VARCHAR(32) NOT NULL
target_type VARCHAR(32) NOT NULL
target_id BIGINT NULL
target_code VARCHAR(128) NOT NULL
name VARCHAR(128) NOT NULL
description VARCHAR(1024) NULL
sort_order INT NOT NULL DEFAULT 0
visible TINYINT NOT NULL DEFAULT 1
unlock_rule_group_id BIGINT NULL
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

索引：

```text
UNIQUE KEY uk_codex_entry_type_target (entry_type, target_type, target_code)
KEY idx_codex_entry_type_visible_sort (entry_type, visible, sort_order)
KEY idx_codex_entry_target (target_type, target_code)
```

初始范围：

```text
entry_type = ITEM
target_type = ITEM
target_id = item_template.id
target_code = item_template.code
```

`player_codex_unlock` 建议字段：

```text
id BIGINT PRIMARY KEY
player_id BIGINT NOT NULL
codex_entry_id BIGINT NOT NULL
unlocked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
unlock_source_type VARCHAR(64) NULL
unlock_source_id VARCHAR(128) NULL
```

索引：

```text
UNIQUE KEY uk_player_codex_unlock_player_entry (player_id, codex_entry_id)
KEY idx_player_codex_unlock_player_time (player_id, unlocked_at)
KEY idx_player_codex_unlock_entry (codex_entry_id)
```

外键策略：

```text
player_codex_unlock.codex_entry_id 可外键引用 codex_entry(id)。
player_id 不强制外键，沿用项目中玩家关联常见轻约束风格。
target_id 不强制外键，因为后续 codex_entry 会扩展到 NPC、地图、秘境等多 target_type。
```

## 四、数据初始化策略

新增 Flyway：

```text
V70__codex_entry_items.sql
```

开始编码前必须先检查当前最大版本号，若已有 V70 则顺延。

初始化规则：

```text
从 enabled item_template 初始化 ITEM 图鉴条目。
codex_entry.id 使用高位段 ID，保持项目迁移风格。
sort_order 按 item type / realm / rarity / name 的稳定顺序生成。
visible = 1。
unlock_rule_group_id 暂为空。
```

回填原则：

```text
只初始化缺失条目。
不覆盖人工调整过的 codex_entry。
不使用 CREATE TABLE IF NOT EXISTS。
不使用大范围 ON DUPLICATE KEY UPDATE。
```

由于 `codex_entry` 是新表，Flyway 可以直接建表并插入初始 ITEM 数据。

## 五、新后端接口设计

新增 Controller：

```text
backend/src/main/java/com/xiuxian/game/codex/controller/CodexController.java
```

新增接口：

```text
GET /api/codex/items
GET /api/codex/items/{code}
```

4.4 必须实现：

```text
GET /api/codex/items
```

4.4 可选实现：

```text
GET /api/codex/items/{code}
```

如果实现单条接口，也必须返回新 VO，不复用旧 `ItemCatalogResponse`。

列表接口返回新 VO：

```text
CodexItemEntryVO
```

建议字段：

```text
codexEntryId
itemId
code
name
type
typeName
rarity
rarityName
realmRequired
realmName
description
effectText
pillToxinPerUse
unlocked
sourcesPreview
sortOrder
```

注意：

```text
sourcesPreview 使用新 ItemSourceVO 或轻量 CodexSourcePreviewVO。
不返回 ItemCatalogSourceResponse。
不返回旧 routeTarget/sourceTypeLabels 结构。
不返回 effectJson 原文作为主展示字段。
```

## 六、后端服务设计

新增：

```text
CodexItemService
CodexEntry
PlayerCodexUnlock
CodexEntryMapper
PlayerCodexUnlockMapper
CodexItemEntryVO
```

服务职责：

```text
读取 codex_entry ITEM 条目。
join item_template 获取物品基础信息。
使用 MetaCodeRegistryService / RarityService / RealmService 返回展示名。
使用 ItemSourceAggregationService 返回新来源结构或预览。
读取 player_codex_unlock 判断 unlocked。
```

4.4 解锁策略：

```text
第一轮可以把所有 visible ITEM 条目视为 unlocked=true，用于替代旧公开图鉴列表。
如果实现 player_codex_unlock 查询，则无记录时 unlocked=false，但前端仍可展示基础条目。
```

建议 4.4 采用：

```text
列表展示不隐藏未解锁条目。
unlocked 字段先返回 true，或按 player_codex_unlock 返回真实状态但不影响列表可见性。
后续阶段再接入真实解锁事件。
```

原因：

```text
旧 /api/items/catalog 是全量图鉴，直接改成隐藏未解锁会改变玩家可见行为。
4.4 目标是替代旧接口契约，不引入新的解锁玩法行为。
```

## 七、前端切换策略

修改：

```text
frontend/src/services/api.ts
frontend/src/views/ItemCodexView.vue
```

新增前端类型：

```text
CodexItemEntry
```

新增 API：

```text
api.codexItems() -> GET /api/codex/items
```

切换：

```text
ItemCodexView.vue loadCatalog() 从 api.itemCatalog() 改为 api.codexItems()。
筛选和搜索优先使用后端返回的 typeName/rarityName/realmName。
来源展示优先使用后端返回的 sourceTypeName/label/detail/actionText/tags。
```

本阶段不删除：

```text
api.itemCatalog()
sourceTypeLabels
format.ts 中 itemType/rarity/realm 映射
```

但必须保证：

```text
ItemCodexView.vue 不再调用 api.itemCatalog()。
```

如果仍保留 sourceTypeLabels，只能作为迁移期 fallback，并在结果文档写删除条件。

## 八、不修改范围

禁止：

```text
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 RewardService.grant(rewardJson)
不修改 WorldMapService 掉落执行
不修改 DropService 掉落算法
不修改 RewardGrantExecutor 发放逻辑
不删除 reward_record.reward_json
不删除 npc_template.drop_table_json
不删除 map_node_item_drop
不删除 LegacyNpcDropSourceAdapter
不删除 MapNodeDropRelationProvider
不删除 /api/items/catalog
不删除 ItemCatalogResponse
不删除 ItemCatalogSourceResponse
不删除 ItemCatalogSourceService
不迁移任务、成就、长任务、秘境、世界 Boss 奖励 JSON
```

允许标记：

```text
InventoryController.itemCatalog 可标记 @Deprecated 或加注释说明待废弃。
api.itemCatalog 可保留但不再被 ItemCodexView.vue 调用。
```

## 九、测试设计

新增后端测试：

```text
CodexItemServiceTest
CodexControllerTest 或轻量 service/controller 单测
```

覆盖：

```text
GET /api/codex/items 返回新 VO，不使用 ItemCatalogResponse。
codex_entry ITEM 条目能映射 item_template。
typeName/rarityName/realmName 正确返回。
sourcesPreview 使用 ItemSourceVO 新结构。
player_codex_unlock 存在时 unlocked=true。
player_codex_unlock 缺失时行为符合 4.4 明确策略。
disabled codex_entry 不返回。
disabled item_template 不返回。
```

前端验证：

```text
ItemCodexView.vue 不再调用 api.itemCatalog()。
npm run build 通过。
```

真实 MySQL 验证：

```text
V70 在真实 MySQL 8.4 执行成功。
codex_entry 表存在。
player_codex_unlock 表存在。
codex_entry WHERE entry_type='ITEM' 有数据。
codex_entry ITEM 条目能关联 enabled item_template。
```

校验 SQL：

```sql
SHOW TABLES LIKE 'codex_entry';
SHOW TABLES LIKE 'player_codex_unlock';

SELECT COUNT(*)
FROM codex_entry
WHERE entry_type = 'ITEM'
  AND target_type = 'ITEM'
  AND visible = 1;

SELECT e.target_code
FROM codex_entry e
LEFT JOIN item_template i ON i.code = e.target_code AND i.enabled = 1
WHERE e.entry_type = 'ITEM'
  AND e.target_type = 'ITEM'
  AND e.visible = 1
  AND i.id IS NULL;
```

完整验证：

```bash
cd backend
mvn test

cd frontend
npm run build
```

禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue \
  backend/src/main/java/com/xiuxian/game/records/service/RecordsService.java
```

说明：

```text
4.4 允许修改 ItemCodexView.vue。
4.4 若只给 InventoryController.itemCatalog 加 @Deprecated 或注释，需要在结果文档明确这是待废弃标记，不是旧接口增强。
其他禁止范围不应出现新增修改。
```

## 十、风险点

```text
旧 /api/items/catalog 仍有迁移期调用，不能提前删除。
ItemCatalogSourceService 仍被多个业务模块用于来源摘要，不能在 4.4 删除。
player_codex_unlock 如果直接引入隐藏逻辑，会改变旧图鉴全量可见行为。
codex_entry 初始排序需要稳定，否则前端列表会明显跳动。
前端 ItemCodexView.vue 旧 sourceTypeLabels 可能暂时保留为 fallback，必须写清删除条件。
```

## 十一、完成后进入下一阶段的条件

4.4 完成条件：

```text
V70 Flyway 在真实 MySQL 8.4 验证通过。
codex_entry / player_codex_unlock 表落地。
GET /api/codex/items 返回新 VO。
ItemCodexView.vue 改用 api.codexItems()。
ItemCodexView.vue 不再调用 api.itemCatalog()。
旧 /api/items/catalog 保留但标记待废弃。
mvn test 通过。
npm run build 通过。
禁止范围无非预期修改。
```

进入 4.5 的前置条件：

```text
前端图鉴页已稳定使用 /api/codex/items。
旧 /api/items/catalog 已无前端页面调用。
确认是否继续推进 reward_rule/cost_rule，或先补 codex 解锁事件和旧 catalog 删除准备。
```
