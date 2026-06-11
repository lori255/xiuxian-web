# 阶段 4.3 执行计划：meta_code_registry 展示字典

## 一、阶段 4.3 目标

阶段 4.3 目标：

```text
新增 meta_code_registry 展示字典，把 sourceType / itemType / rarity / realm / dropMode / targetType / bindType 等展示名从前后端硬编码中迁出。
```

本阶段先建立后端权威展示字典和返回契约，不直接删除全部前端 fallback。

目标方向：

```text
后端 meta_code_registry
-> MetaCodeRegistryService
-> 后端 VO 返回 name
-> 前端优先展示后端 name
-> 前端旧映射仅作为迁移期 fallback
```

4.3 不是删除阶段，不做：

```text
不删除 frontend/src/utils/format.ts 全部映射。
不删除 ItemCodexView.vue 旧 sourceTypeLabels。
不删除旧 /api/items/catalog。
不修改奖励、掉落、战斗、地图执行链路。
```

## 二、当前展示映射分析

当前后端硬编码位置：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/SourcePresentationAssembler.java
  - itemTypeName(itemType)
  - sourceTypeName(sourceType)
  - usageTypeName(usageType)

backend/src/main/java/com/xiuxian/game/meta/service/DisplayNameService.java
  - sourceTypeLabel(sourceType)
  - statusLabel(status)
  - actionTypeLabel(actionType)
```

当前前端硬编码位置：

```text
frontend/src/utils/format.ts
  - realmLabels
  - rarityLabels
  - itemTypeLabels
  - sourceTypeLabels
  - statusLabels
  - taskTypeLabels
  - effectTypeLabels
  - achievementTypeLabels
  - battleTypeLabels
  - regionTypeLabels
  - facilityTypeLabels

frontend/src/views/ItemCodexView.vue
  - typeOptions
  - rarityOptions
  - realmOptions
  - sourceTypeLabels
```

已有运行时字典能力：

```text
frontend/src/utils/format.ts 已存在 setRuntimeCodeLabels(labels)。
DisplayNameService 已能聚合 item_template、npc_template、skill、任务、成就等实体 code -> name。
```

阶段 4.3 结论：

```text
DisplayNameService 当前解决实体 code label，不解决枚举/状态/类型展示字典。
meta_code_registry 应专门承载枚举类/展示类 meta code。
```

## 三、表结构设计

新增：

```text
meta_code_registry
```

建议字段：

```text
id BIGINT PRIMARY KEY
category VARCHAR(64) NOT NULL
code VARCHAR(128) NOT NULL
name VARCHAR(128) NOT NULL
description VARCHAR(512) NULL
sort_order INT NOT NULL DEFAULT 0
enabled TINYINT NOT NULL DEFAULT 1
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

唯一约束：

```text
UNIQUE KEY uk_meta_code_registry_category_code (category, code)
```

索引：

```text
KEY idx_meta_code_registry_category_enabled (category, enabled, sort_order)
KEY idx_meta_code_registry_code (code)
```

逻辑删除：

```text
本阶段不增加 deleted 字段。
enabled=0 表示停用。
```

初始 category：

```text
SOURCE_TYPE
USAGE_TYPE
ITEM_TYPE
RARITY
REALM
DROP_MODE
TARGET_TYPE
BIND_TYPE
REWARD_SOURCE_TYPE
RECORD_STATUS
ACTION_TYPE
DROP_CHANNEL
```

本阶段不把业务规则塞入 meta：

```text
不承载掉落概率。
不承载奖励逻辑。
不承载境界排序计算。
不承载 rarity 权重计算。
```

排序、权重、境界等级等业务计算仍应由专门规则表或服务处理，`meta_code_registry` 只负责展示元信息。

## 四、后端模型与服务设计

新增实体/Mapper：

```text
backend/src/main/java/com/xiuxian/game/meta/entity/MetaCodeRegistry.java
backend/src/main/java/com/xiuxian/game/meta/mapper/MetaCodeRegistryMapper.java
```

新增服务：

```text
backend/src/main/java/com/xiuxian/game/meta/service/MetaCodeRegistryService.java
```

建议方法：

```java
public String name(String category, String code);
public Map<String, String> names(String category);
public Map<String, Map<String, String>> namesByCategory(Collection<String> categories);
public List<MetaCodeOptionVO> options(String category);
```

fallback 策略：

```text
code 为 null/blank：返回默认文案或空字符串，由调用方决定。
meta_code_registry 有 enabled 记录：返回 name。
无记录：返回 code 本身或调用方传入的旧 fallback。
```

缓存策略：

```text
短 TTL 内存缓存，参考 DisplayNameService 的 60 秒缓存风格。
4.3 不新增 Redis 缓存。
```

## 五、后端返回契约设计

优先修改新模型接口，不继续增强旧 catalog：

```text
GET /api/items/{code}/detail
```

可接入字段：

```text
ItemDetailVO.typeName
ItemDetailVO.rarityName
ItemDetailVO.realmName
ItemSourceVO.sourceTypeName
ItemUsageVO.usageTypeName
```

当前这些字段已经存在，4.3 只把 name 来源从硬编码切到 `meta_code_registry`。

其他后端查询：

```text
RecordsService sourceTypeName/statusName/actionName 可后续切换。
4.3 可先只补 MetaCodeRegistryService 测试，不强行改所有 RecordsService 展示。
```

不新增玩家业务接口。

如果需要前端拉取字典，建议新增只读 meta 接口：

```text
GET /api/meta/code-options?categories=ITEM_TYPE,RARITY,REALM,SOURCE_TYPE
```

但 4.3 第一轮可以不开放 HTTP，先让后端已有 VO 返回 name，避免扩大前端改动面。

## 六、Flyway 初始数据设计

新增 Flyway：

```text
V69__meta_code_registry.sql
```

开始编码前必须先检查当前最大版本号，若已有 V69 则顺延。

初始插入范围只覆盖当前已在 3.x/4.x 新链路中使用的展示类型：

```text
SOURCE_TYPE:
  NPC_DROP, MAP_NODE_DROP, RECIPE_OUTPUT, MERCHANT_OFFER, SECT_SHOP

USAGE_TYPE:
  RECIPE_INPUT, ITEM_EFFECT

ITEM_TYPE:
  PILL, MATERIAL, SKILL_MANUAL, EQUIPMENT, TALISMAN, CURRENCY, RESOURCE, TREASURE, UNKNOWN

RARITY:
  COMMON, UNCOMMON, RARE, EPIC, LEGENDARY

REALM:
  QI_REFINING, FOUNDATION, GOLDEN_CORE, NASCHANT_SOUL

DROP_MODE:
  INDEPENDENT, WEIGHTED

TARGET_TYPE:
  ITEM, CURRENCY, STAT, RESOURCE

BIND_TYPE:
  BOUND, UNBOUND

DROP_CHANNEL:
  BATTLE, GATHER, SKILL_MANUAL
```

回填原则：

```text
只插入初始展示字典。
不覆盖已有字典。
不使用 CREATE TABLE IF NOT EXISTS。
不使用大范围 ON DUPLICATE KEY UPDATE 覆盖人工配置。
```

由于本表是新表，Flyway 可直接 `CREATE TABLE meta_code_registry (...)`。

## 七、后端新增/修改文件清单

预计新增：

```text
backend/src/main/java/com/xiuxian/game/meta/entity/MetaCodeRegistry.java
backend/src/main/java/com/xiuxian/game/meta/mapper/MetaCodeRegistryMapper.java
backend/src/main/java/com/xiuxian/game/meta/dto/MetaCodeOptionVO.java
backend/src/main/java/com/xiuxian/game/meta/service/MetaCodeRegistryService.java
backend/src/main/resources/db/migration/V69__meta_code_registry.sql
backend/src/test/java/com/xiuxian/game/meta/service/MetaCodeRegistryServiceTest.java
docs/phase-4-3-implementation-result.md
```

预计修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/SourcePresentationAssembler.java
backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

可选修改：

```text
backend/src/main/java/com/xiuxian/game/meta/service/DisplayNameService.java
```

可选条件：

```text
只有在 4.3 明确要把 RecordsService 的 sourceType/status/action 展示切到 meta 时才修改。
```

不预计修改：

```text
frontend/src/utils/format.ts
frontend/src/views/ItemCodexView.vue
RewardService
BattleEngine
BattleRewardResolver
WorldMapService
/api/items/catalog
ItemCatalogResponse
```

## 八、前端策略

4.3 第一轮不删除前端映射。

前端消费策略：

```text
ItemDetailModal.vue 已优先使用后端返回的 typeName/rarityName/realmName/sourceTypeName/usageTypeName。
format.ts 保留为 fallback。
ItemCodexView.vue 仍走旧 /api/items/catalog，因此旧 sourceTypeLabels 暂不删除。
```

前端旧映射删除条件：

```text
后端所有相关 VO 稳定返回 name。
新 /api/codex/items 已替代旧 /api/items/catalog。
ItemCodexView.vue 不再依赖 sourceTypeLabels。
frontend/src/utils/format.ts 中对应映射无调用。
npm run build 通过。
线上展示验证完成。
```

## 九、不修改范围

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
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不迁移任务、成就、长任务、秘境、世界 Boss 奖励 JSON
```

## 十、测试设计

新增 `MetaCodeRegistryServiceTest`：

```text
enabled 字典记录可按 category/code 返回 name。
disabled 字典记录不参与展示。
未知 code 返回 code 或调用方 fallback。
names(category) 只返回 enabled 记录。
namesByCategory(...) 按 category 分组返回。
options(category) 按 sort_order 排序。
缓存命中时不重复查询 Mapper。
缓存过期后重新加载。
```

补充 `SourcePresentationAssembler` 相关测试：

```text
SOURCE_TYPE=NPC_DROP 时 sourceTypeName 来自 meta_code_registry。
USAGE_TYPE=ITEM_EFFECT 时 usageTypeName 来自 meta_code_registry。
ITEM_TYPE=PILL 时 typeName 来自 meta_code_registry。
meta 缺失时仍返回旧 fallback 或 code，避免前端空展示。
```

真实 MySQL 验证：

```text
V69 在真实 MySQL 8.4 执行成功。
meta_code_registry 表存在。
唯一约束存在。
初始 category/code 数据存在。
```

校验 SQL：

```sql
SHOW TABLES LIKE 'meta_code_registry';
SHOW INDEX FROM meta_code_registry;

SELECT category, COUNT(*)
FROM meta_code_registry
GROUP BY category
ORDER BY category;

SELECT category, code, name
FROM meta_code_registry
WHERE category IN ('SOURCE_TYPE', 'ITEM_TYPE', 'RARITY', 'REALM')
ORDER BY category, sort_order, code;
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

## 十一、风险点

```text
meta_code_registry 只适合展示字典，不能承载业务计算规则。
前端旧 format.ts 映射调用面较大，4.3 不能一次性删除。
ItemCodexView.vue 仍使用旧 /api/items/catalog，删除旧 sourceTypeLabels 必须等 /api/codex/items 替代。
DisplayNameService 当前聚合实体 code/name，和 meta_code_registry 的枚举 code/name 需要边界清晰，避免混成一个大服务。
缓存会让配置修改有最多 60 秒延迟，需要在文档中说明。
```

## 十二、完成后进入下一阶段的条件

4.3 完成条件：

```text
V69 Flyway 在真实 MySQL 8.4 验证通过。
meta_code_registry 表和初始数据落地。
MetaCodeRegistryService 可查询展示名、选项和分组字典。
ItemDetailVO / ItemSourceVO / ItemUsageVO 展示名优先来自 meta_code_registry。
meta 缺失时有明确 fallback，且 fallback 删除条件已记录。
mvn test 通过。
npm run build 通过。
禁止范围无非预期修改。
```

进入 4.4 的前置条件：

```text
后端展示字典稳定。
确认是否先让前端拉取 meta options 替代筛选项硬编码，或按路线进入 codex_entry / player_codex_unlock 替代旧 /api/items/catalog。
```
