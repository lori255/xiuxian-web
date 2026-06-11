# 阶段 4.4 实现结果：codex_entry / player_codex_unlock 替代旧图鉴

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/codex/controller/CodexController.java
backend/src/main/java/com/xiuxian/game/codex/entity/CodexEntry.java
backend/src/main/java/com/xiuxian/game/codex/entity/PlayerCodexUnlock.java
backend/src/main/java/com/xiuxian/game/codex/mapper/CodexEntryMapper.java
backend/src/main/java/com/xiuxian/game/codex/mapper/PlayerCodexUnlockMapper.java
backend/src/main/java/com/xiuxian/game/codex/service/CodexItemEntryVO.java
backend/src/main/java/com/xiuxian/game/codex/service/CodexItemService.java
backend/src/main/resources/db/migration/V70__codex_entry_items.sql
backend/src/test/java/com/xiuxian/game/codex/service/CodexItemServiceTest.java
frontend/src/views/ItemCodexView.contract.test.cjs
docs/phase-4-4-implementation-result.md
```

修改：

```text
frontend/src/services/api.ts
frontend/src/views/ItemCodexView.vue
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V70__codex_entry_items.sql
```

## DDL 说明

新增：

```text
codex_entry
player_codex_unlock
```

`codex_entry` 承载图鉴条目：

```text
entry_type = ITEM
target_type = ITEM
target_id = item_template.id
target_code = item_template.code
visible = 1
sort_order = 按 item_type / realm_required / rarity / name / id 生成
```

索引：

```text
UNIQUE KEY uk_codex_entry_type_target (entry_type, target_type, target_code)
KEY idx_codex_entry_type_visible_sort (entry_type, visible, sort_order)
KEY idx_codex_entry_target (target_type, target_code)
```

`player_codex_unlock` 承载玩家解锁关系：

```text
player_id
codex_entry_id
unlocked_at
unlock_source_type
unlock_source_id
```

索引：

```text
UNIQUE KEY uk_player_codex_unlock_player_entry (player_id, codex_entry_id)
KEY idx_player_codex_unlock_player_time (player_id, unlocked_at)
KEY idx_player_codex_unlock_entry (codex_entry_id)
```

本阶段初始化 ITEM 图鉴条目，但不实现解锁写入逻辑。

## 核心逻辑说明

新增接口：

```text
GET /api/codex/items
```

后端链路：

```text
codex_entry
-> CodexItemService.items(playerId)
-> CodexItemEntryVO
-> CodexController
```

`CodexItemEntryVO` 使用新模型字段：

```text
codexEntryId
itemId
code
name
type / typeName
rarity / rarityName
realmRequired / realmName
description
effectText
pillToxinPerUse
unlocked
sourcesPreview
sortOrder
```

其中：

```text
typeName：来自 SourcePresentationAssembler + meta_code_registry fallback
rarityName：来自 RarityService
realmName：来自 RealmService
effectText：来自 LegacyItemEffectAdapter 临时展示适配
sourcesPreview：来自 ItemSourceAggregationService，类型为 ItemSourceVO
unlocked：来自 player_codex_unlock
```

前端变化：

```text
api.codexItems() -> GET /api/codex/items
ItemCodexView.vue 不再调用 api.itemCatalog()
ItemCodexView.vue 不再维护 sourceTypeLabels
来源展示消费 source.sourceTypeName / label / detail / route / actionText / tags
类型、品阶、境界展示优先消费后端返回的 typeName / rarityName / realmName
```

## 兼容策略

继续保留：

```text
GET /api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService
InventoryService.itemCatalog()
api.itemCatalog()
```

原因：

```text
4.4 只让前端图鉴页切换到新 /api/codex/items。
旧 catalog DTO / Service 仍被其他后端业务用于迁移期来源摘要。
不能在本阶段删除旧接口，否则会扩大重构范围。
```

删除条件：

```text
/api/codex/items 已稳定替代前端图鉴列表。
前端所有页面不再调用 api.itemCatalog()。
后端没有业务调用旧 catalog DTO。
线上接口和数据验证完成。
mvn test 和 npm run build 通过。
```

## fallback 策略

```text
codex_entry 只返回 visible=1 的 ITEM 条目。
如果 codex_entry 指向的 item_template 不存在或 disabled，则该条目不返回。
player_codex_unlock 缺失时 unlocked=false。
4.4 不从旧 /api/items/catalog fallback。
旧 /api/items/catalog 只作为迁移期保留接口，不作为新图鉴主链路。
```

## 测试覆盖

新增 `CodexItemServiceTest`：

```text
返回 CodexItemEntryVO。
返回新 ItemSourceVO 来源契约。
使用 typeName / rarityName / realmName / effectText / pillToxinPerUse。
player_codex_unlock 命中时 unlocked=true。
隐藏 codex_entry 和 disabled item_template 不返回。
```

新增 `ItemCodexView.contract.test.cjs`：

```text
ItemCodexView.vue 不允许调用 api.itemCatalog()。
ItemCodexView.vue 必须调用 api.codexItems()。
```

## 真实 MySQL 8.4 Flyway 验证

验证库：

```text
xiuxian_game_phase44_v70
```

启动后端执行 Flyway：

```text
Successfully applied 70 migrations to schema `xiuxian_game_phase44_v70`, now at version v70
```

校验 SQL 结果：

```text
flyway_schema_history:
69 meta code registry success=1
70 codex entry items success=1

SHOW TABLES LIKE 'codex_entry'：codex_entry
SHOW TABLES LIKE 'player_codex_unlock'：player_codex_unlock

visible ITEM codex_entry：202
player_codex_unlock：0
未匹配 enabled item_template 的 visible ITEM codex_entry：无
```

## 验证命令和结果

```bash
cd backend
mvn -q -Dtest=CodexItemServiceTest test
```

结果：

```text
通过。
```

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 623, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

```bash
cd frontend
node src/views/ItemCodexView.contract.test.cjs
```

结果：

```text
通过。
```

```bash
cd frontend
npm run build
```

结果：

```text
成功。
```

## 禁止范围 diff

检查命令：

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

结果：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

说明：

```text
ItemCodexView.vue 是 4.4 允许修改范围。
BattleRewardResolver.java / WorldMapService.java 是前序阶段历史 diff，本阶段未新增修改。
BattleEngine、RewardService、ItemCatalogResponse、InventoryController、RecordsService 无 diff。
```

## 未完成事项

```text
player_codex_unlock 的真实解锁写入逻辑未实现。
旧 /api/items/catalog 未删除。
ItemCatalogResponse / ItemCatalogSourceResponse / ItemCatalogSourceService 未删除。
api.itemCatalog() 仍保留迁移期使用。
后端其他业务仍可能使用旧 catalog 来源摘要。
```

## 下一阶段建议

进入阶段 4.5：

```text
reward_rule / cost_rule 迁移任务、成就、长任务等旧 JSON。
第一轮只建议迁移 daily_task_template.reward_json，建立 reward_rule/reward_rule_item 和只读解析/预备执行能力。
不要在同一阶段同时迁移 daily_task、sect_task、long_task、achievement、secret_realm。
```
