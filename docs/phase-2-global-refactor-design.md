# 阶段 2：全域重构设计

日期：2026-06-10

范围：基于阶段 1 全项目只读分析，设计全域配置模型、关系模型、来源聚合、动态图鉴、规则系统、后端分层、前端改造、迁移策略和阶段 3 最小闭环。

约束：本阶段只做设计。允许创建 docs 文档；不修改业务代码、不创建迁移脚本、不执行迁移、不进入阶段 3 实施。

## 阶段 2 设计总览

当前项目已经有 `game_config`、`realm_template`、`rarity_config`、`recipe_input/output`、`npc_skill`、`skill_effect`、`map_node_*_tag` 等配置化基础，但仍大量存在 Java 硬编码、前端字典、JSON 稳定关系、重复来源文本和展示逻辑分散。

阶段 2 的设计目标是建立一条可小步实施的演进路线：

1. 先统一 meta/config 和来源展示契约。
2. 再做物品来源/用途和图鉴试点。
3. 再逐步把掉落、任务、成就、技能、灵根、地图、商店、宗门关系迁移到规则和关系表。
4. 最后引入 GM 后台配置发布、校验、预览和缓存失效机制。

## 一、重构边界判断

| 类型 | 结论 | 说明 |
|---|---|---|
| 可保留表 | `player`、`player_item`、`player_equipment`、`player_skill`、`player_profession`、`player_position`、`battle_record`、`reward_record`、`market_*`、`chat_message`、`world_chronicle` | 这些主要是玩家状态、运行状态、交易记录、日志记录，不应推翻。 |
| 可保留配置表 | `item_template`、`realm_template`、`rarity_config`、`skill`、`skill_effect`、`profession_template`、`recipe_template`、`recipe_input`、`recipe_output`、`npc_template`、`npc_skill`、`map_node`、`map_route`、`merchant_template` | 现有方向正确，后续扩展字段和关系表即可。 |
| 应扩展表 | `game_config`、`item_template`、`npc_template`、`skill`、`map_node`、`merchant_offer_template`、`achievement_template`、`daily_task_template` | 增加配置状态、版本、排序、标签、schema 绑定、展示元数据或兼容标记。 |
| 短期保留但需 schema 校验的 JSON | `battle_room_state.room_json`、`battle_record.battle_log_json`、`reward_record.reward_json`、`player_action_log.detail_json`、`world_chronicle.payload_json`、`craft_session.result_json` | 偏运行快照和历史记录，拆表收益低，但必须加 `schema_version` 和校验。 |
| 后续应迁移为关系表的 JSON | `npc_template.drop_table_json`、`item_template.effect_json`、`daily_task_template.condition_json`、`daily_task_template.reward_json`、`achievement_template.condition_json`、`achievement_template.reward_json`、`sect_task_template.cost_json`、`sect_task_template.reward_json`、`long_task_template.cost_json`、`long_task_template.reward_json`、`secret_realm_template.drop_table_json`、`secret_realm_template.entry_cost_json`、`secret_realm_template.first_clear_reward_json`、`facility_template.effect_json` | 这些承载稳定业务关系，应进入 rule/drop/effect/reward 体系。 |
| 可保留为技术枚举 | `BattleStatus`、`MarketStatus`、`LongTaskStatus`、`BindStatus`、WebSocket event type、审计类型、运行时锁类型 | 技术流程状态，不需要 GM 配置。 |
| 应迁移为数据库配置的 enum/constant | `RealmType`、`Rarity`、`ItemType`、灵根类型、技能元素/流派、装备槽位、sourceType label、action label、facility type、achievement type | 影响业务展示、排序、规则和新增内容，应由 meta/config 下发。 |
| 前端应改为 meta/config 下发 | `frontend/src/utils/format.ts` 中 realm/rarity/item/skill/source/action/status 字典；`GuideDetailView` 灵根配置；`SkillsView` realmOrder/elementOrder/typeOrder；`InventoryView` 装备槽位和效果展示；`ItemCodexView` 来源类型标签 | 前端只保留 UI 状态，不维护业务关系。 |
| 第一阶段不能大动模块 | `BattleEngine`、`RewardService`、`PlayerService` 核心属性计算、Flyway 历史清理、市场交易结算、世界 Boss 结算 | 这些直接影响玩家数据、奖励发放、战斗结果，应等规则兼容层稳定后再切换。 |

## 二、全域配置中心设计

### 2.1 设计目标

Game Config Center 不是简单替代 `game_config`，而是为未来 GM 后台建立完整配置生命周期：

- schema 定义
- 表单渲染
- 类型校验
- 关系校验
- 影响范围预览
- 发布
- 缓存失效
- 审计和回滚

### 2.2 表结构设计

#### config_schema

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `config_type` | VARCHAR(64) | 配置类型，例如 `game_config`、`item_template`、`drop_rule` |
| `config_key` | VARCHAR(128) | 配置项 key 或字段 key |
| `name` | VARCHAR(128) | 后台展示名 |
| `value_type` | VARCHAR(32) | `STRING`、`INT`、`LONG`、`DOUBLE`、`BOOLEAN`、`JSON`、`REF`、`LIST` |
| `default_value` | TEXT | 默认值 |
| `json_schema` | JSON | 字段级 schema 或表单 schema |
| `group_code` | VARCHAR(64) | 配置分组 |
| `sort_order` | INT | 展示排序 |
| `required` | BOOLEAN | 是否必填 |
| `enabled` | BOOLEAN | 是否启用 |
| `version` | INT | schema 版本 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

约束和索引：

- 唯一约束：`uk_config_schema_type_key(config_type, config_key)`
- 索引：`idx_config_schema_group(group_code, enabled, sort_order)`
- 逻辑删除：不建议硬删，可增加 `enabled`
- 排序字段：需要
- 状态字段：需要 `enabled`

管理 Service：`ConfigSchemaService`

使用页面：`AdminResourcesView`、未来 GM 配置编辑器。

#### config_change_log

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `config_type` | VARCHAR(64) | 配置类型 |
| `target_id` | VARCHAR(64) | 目标 ID |
| `target_key` | VARCHAR(128) | 目标 key/code |
| `before_json` | JSON | 修改前快照 |
| `after_json` | JSON | 修改后快照 |
| `change_reason` | VARCHAR(512) | 修改原因 |
| `operator_id` | BIGINT | 操作人 |
| `status` | VARCHAR(32) | `DRAFT`、`VALIDATED`、`PUBLISHED`、`REJECTED`、`ROLLED_BACK` |
| `created_at` | DATETIME | 创建时间 |
| `published_at` | DATETIME | 发布时间 |

约束和索引：

- 索引：`idx_config_change_target(config_type, target_key)`
- 索引：`idx_config_change_status(status, created_at)`
- 逻辑删除：不需要
- 排序字段：不需要
- 状态字段：需要 `status`

管理 Service：`ConfigChangeLogService`、`ConfigPublishService`

使用页面：GM 后台配置历史、发布记录、回滚入口。

#### game_config 扩展

现有 `game_config` 保留，建议扩展：

| 新字段 | 类型建议 | 说明 |
|---|---|---|
| `value_type` | VARCHAR(32) | 当前值类型 |
| `group_code` | VARCHAR(64) | 配置分组 |
| `description` | VARCHAR(512) | 配置说明 |
| `enabled` | BOOLEAN | 是否启用 |
| `version` | INT | 配置版本 |
| `updated_by` | BIGINT | 最后修改人 |
| `updated_at` | DATETIME | 更新时间 |

约束和索引：

- 保留 `config_key` 唯一
- 增加索引：`idx_game_config_group(group_code, enabled)`
- 逻辑删除：用 `enabled`

管理 Service：现有 `GameConfigService` 演进为读服务，新增 `GameConfigAdminService` 做写、校验、发布。

使用页面：全局 GM 配置页、前端 `/api/meta/client-config`。

#### meta_code_registry

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `domain` | VARCHAR(64) | 例如 `REALM`、`RARITY`、`ITEM_TYPE`、`SOURCE_TYPE` |
| `code` | VARCHAR(64) | 业务 code |
| `name` | VARCHAR(128) | 展示名 |
| `description` | VARCHAR(512) | 描述 |
| `display_order` | INT | 展示排序 |
| `color_hex` | VARCHAR(16) | 颜色 |
| `icon` | VARCHAR(128) | 图标 |
| `enabled` | BOOLEAN | 是否启用 |
| `is_system` | BOOLEAN | 是否系统内置，GM 是否允许删除 |
| `extra_json` | JSON | 额外展示属性 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

约束和索引：

- 唯一约束：`uk_meta_code(domain, code)`
- 索引：`idx_meta_domain_enabled(domain, enabled, display_order)`
- 逻辑删除：用 `enabled`
- 排序字段：需要
- 状态字段：需要 `enabled`

管理 Service：`MetaCodeService`

使用页面：所有依赖标签、排序、颜色、筛选项的前端页面。

### 2.3 接口设计

| 接口 | 作用 | 兼容策略 |
|---|---|---|
| `GET /api/meta/client-config` | 前端启动配置、版本、限制参数 | 保留现有字段，新增 `version`、`domains` |
| `GET /api/meta/code-labels` | code label、排序、颜色、icon | 保留现有结构，逐步接入 `meta_code_registry` |
| `GET /api/admin/config/schema?type=item_template` | 获取配置 schema | 新增后台接口，不影响现有 |
| `POST /api/admin/config/validate` | 校验草稿配置 | 只校验不落库 |
| `POST /api/admin/config/preview` | 预览影响范围 | 返回影响物品、来源、图鉴、缓存 |
| `POST /api/admin/config/publish` | 发布配置 | 写 change log，触发缓存失效 |
| `POST /api/admin/config/rollback` | 回滚到指定日志 | 后续阶段实现 |

### 2.4 缓存失效机制

发布配置后发送：

```text
ConfigChangedEvent
- domain
- configType
- targetIds
- targetCodes
- changedKeys
- version
```

监听方：

- `GameConfigService.invalidate()`
- `RealmService.refresh()`
- `RarityService.refresh()`
- `DisplayNameService.refresh()`
- `ItemCatalogSourceService` / 后续 `SourceAggregationService` cache eviction
- `RankingService` 按需清缓存
- WebSocket 可向 GM 或在线客户端推送 meta version changed

核心原则：TTL 只能兜底，一致性应由配置发布事件驱动。

## 三、统一来源聚合系统设计

### 3.1 目标

统一回答以下问题：

- 物品从哪里获得
- 物品用在哪里
- 怪物在哪里出现
- NPC 在哪里出现
- 技能从哪里学习
- 任务在哪里触发
- 商店购买来源在哪里
- 合成材料用途是什么

当前已有 `ItemCatalogSourceService`，但它同时承担来源查询、兼容 JSON 解析、文案、route 生成，后续应拆分。

### 3.2 SourceType 配置方式

短期：

- Java 保留技术常量，避免魔法字符串扩散。
- 展示名、排序、颜色、route 默认策略迁入 `meta_code_registry(domain='SOURCE_TYPE')`。

长期：

- SourceType 作为配置域，新增来源类型时不改前端。
- 后端 source assembler 根据配置和 source ref 返回 action。

建议初始 SourceType：

- `NPC_DROP`
- `MAP_NODE_DROP`
- `TASK_REWARD`
- `SECT_TASK_REWARD`
- `LONG_TASK_REWARD`
- `MERCHANT_OFFER`
- `SECT_SHOP`
- `MARKET`
- `RECIPE_OUTPUT`
- `RECIPE_INPUT_USAGE`
- `SECRET_REALM_DROP`
- `WORLD_BOSS_REWARD`
- `ACHIEVEMENT_REWARD`
- `SKILL_MANUAL`
- `MAP_NODE_SPAWN`
- `EVENT_REWARD`

### 3.3 数据结构

```text
SourceRef
- targetType
- targetId
- targetCode
- sourceType
- sourceId
- sourceCode
- sourceName
- ownerType
- ownerId
- relationType
- priority
- enabled
- derivedFrom
```

```text
SourceSummaryVO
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

```text
UsageSummaryVO
- usageType
- usageTypeName
- targetType
- targetId
- targetCode
- label
- detail
- route
- actionText
- quantityText
- tags
- priority
```

### 3.4 聚合服务

| Service | 职责 | 当前落点 |
|---|---|---|
| `ItemSourceAggregationService` | 聚合物品获得来源 | 从 `ItemCatalogSourceService` 拆出 |
| `ItemUsageAggregationService` | 聚合物品用途 | 新增，读取 recipe/cost/effect/skill/manual |
| `MonsterSourceAggregationService` | 怪物出现地点、任务目标、世界 Boss 关系 | 新增，读取 `npc_spawn`、`map_node_npc_encounter` |
| `NpcSourceAggregationService` | NPC 出现地点和交互来源 | 新增 |
| `SkillSourceAggregationService` | 技能学习来源 | 新增，读取 `skill_manual`、商人、宗门、任务 |
| `SourcePresentationAssembler` | 统一 label/detail/route/action | 新增，替代分散拼接 |
| `SourceDedupService` | 去重、排序、合并 tags | 可内聚在 aggregation service |

### 3.5 当前可直接从现有表推导的来源

| 来源 | 现有表 | 说明 |
|---|---|---|
| 地图节点掉落 | `map_node_item_drop` | 直接反查 `item_template_id` |
| 地图节点 NPC/怪物 | `map_node_npc_encounter`、`npc_spawn` | 用于怪物/NPC 出现地 |
| 合成产出 | `recipe_output` | 用于物品来源 |
| 合成材料用途 | `recipe_input` | 用于物品用途 |
| 商人商品 | `merchant_template`、`merchant_offer_template`、`merchant_daily_offer` | 配置来源和每日运行来源要区分 |
| 宗门商店 | `sect_shop_item` | 物品购买来源 |
| 市场交易 | `market_listing`、`market_buy_order` | 玩家交易来源，非配置来源 |
| NPC 技能 | `npc_skill` | 怪物/NPC 技能展示 |
| 技能效果 | `skill_effect` | 技能详情展示 |

### 3.6 短期只能从 JSON 兼容解析的来源

| 来源 | JSON |
|---|---|
| NPC/怪物掉落 | `npc_template.drop_table_json` |
| 世界 Boss 奖励 | `world_boss_template.contribution_reward_json` |
| 秘境奖励 | `secret_realm_template.drop_table_json`、`first_clear_reward_json` |
| 日常任务奖励 | `daily_task_template.reward_json` |
| 宗门任务奖励 | `sect_task_template.reward_json` |
| 长任务奖励 | `long_task_template.reward_json` |
| 成就奖励 | `achievement_template.reward_json` |
| 游历事件奖励 | `delve_event_template.choices_json` |
| 事件链奖励 | `event_step_template.outcome_json` |

### 3.7 后续新增关系表

- `drop_rule`
- `drop_rule_item`
- `reward_rule`
- `cost_rule`
- `condition_rule`
- `effect_rule`
- `item_effect_relation`
- `skill_acquisition_relation`
- `task_trigger_relation`

### 3.8 去重和展示

去重 key：

```text
sourceType + sourceId + relationType + targetType + targetId
```

合并策略：

- 同一 NPC 的多个掉落条目合并为一个来源。
- 同一商人多个商品池合并为一个来源，detail 中展示商品池或刷新规则。
- 同一任务多段奖励合并为一个任务来源。
- 同一秘境首通和普通掉落可保留两个 tags，但同一 route。

展示文本：

- 业务来源名称从基础配置表读取。
- sourceTypeName 从 `meta_code_registry` 读取。
- detail 由 `SourcePresentationAssembler` 生成。
- 前端不维护 sourceType 映射，只渲染 `label/detail/tags/actionText/route`。

route/action：

- 后端返回 `route` 和 `actionText`。
- 前端只做路由存在性校验和按钮渲染。
- 无 route 时展示纯文本。

### 3.9 覆盖来源矩阵

| 来源类型 | 阶段 3 支持方式 | 后续权威来源 |
|---|---|---|
| NPC/怪物掉落 | 兼容解析 `drop_table_json` | `drop_rule/drop_rule_item` |
| 地图节点掉落 | 读 `map_node_item_drop` | 保留或迁入 `drop_rule(owner_type=MAP_NODE)` |
| 任务奖励 | 解析 `daily_task_template.reward_json` | `reward_rule(owner_type=DAILY_TASK)` |
| 宗门任务奖励 | 解析 `sect_task_template.reward_json` | `reward_rule(owner_type=SECT_TASK)` |
| 长任务奖励 | 解析 `long_task_template.reward_json` | `reward_rule(owner_type=LONG_TASK)` |
| 商人商品 | 读 merchant offer 表 | `merchant_offer_template` + price rule |
| 宗门商店 | 读 `sect_shop_item` | 保留 |
| 市场交易 | 读 market runtime 表 | 保留玩家交易来源 |
| 合成配方 | 读 recipe input/output | 保留 |
| 秘境奖励 | 解析 secret realm JSON | `drop_rule/reward_rule` |
| 世界 Boss 奖励 | 解析 world boss JSON | `drop_rule/reward_rule` |
| 成就奖励 | 解析 achievement JSON | `reward_rule(owner_type=ACHIEVEMENT)` |

## 四、动态图鉴系统设计

### 4.1 目标

图鉴不维护来源文本，而是动态聚合：

- 基础信息来自配置表。
- 来源/用途来自 Source Aggregation。
- 解锁状态来自玩家状态表。
- 展示动作来自后端 VO。

支持类型：

- 物品图鉴
- 怪物图鉴
- NPC 图鉴
- 地图图鉴
- 技能图鉴
- 装备图鉴
- 丹药图鉴
- 成就图鉴
- 宗门图鉴

### 4.2 表结构

#### codex_entry

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `entry_type` | VARCHAR(32) | `ITEM`、`MONSTER`、`NPC`、`MAP`、`SKILL`、`ACHIEVEMENT` |
| `target_type` | VARCHAR(32) | 目标类型 |
| `target_id` | BIGINT | 目标配置 ID |
| `target_code` | VARCHAR(128) | 目标 code |
| `title` | VARCHAR(128) | 可覆盖展示标题 |
| `subtitle` | VARCHAR(128) | 副标题 |
| `summary` | VARCHAR(512) | 图鉴摘要 |
| `icon` | VARCHAR(128) | 图标 |
| `rarity` | VARCHAR(32) | 稀有度 |
| `realm_required` | VARCHAR(32) | 境界 |
| `display_order` | INT | 排序 |
| `unlock_rule_group_id` | BIGINT | 解锁规则 |
| `enabled` | BOOLEAN | 是否启用 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

约束和索引：

- 唯一：`uk_codex_target(entry_type, target_type, target_id)`
- 索引：`idx_codex_type(entry_type, enabled, display_order)`
- 逻辑删除：用 `enabled`
- 排序字段：需要

#### player_codex_unlock

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `player_id` | BIGINT | 玩家 |
| `codex_entry_id` | BIGINT | 图鉴条目 |
| `unlock_source_type` | VARCHAR(64) | 解锁来源 |
| `unlock_source_id` | VARCHAR(64) | 来源 ID |
| `progress_value` | BIGINT | 进度 |
| `unlocked_at` | DATETIME | 解锁时间 |

约束和索引：

- 唯一：`uk_player_codex(player_id, codex_entry_id)`
- 索引：`idx_player_codex_player(player_id, unlocked_at)`

#### codex_entry_relation

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `codex_entry_id` | BIGINT | 图鉴条目 |
| `relation_type` | VARCHAR(64) | `SOURCE`、`USAGE`、`SKILL`、`MAP`、`TASK` 等 |
| `target_type` | VARCHAR(32) | 关联目标类型 |
| `target_id` | BIGINT | 关联目标 ID |
| `target_code` | VARCHAR(128) | 关联目标 code |
| `display_order` | INT | 排序 |
| `enabled` | BOOLEAN | 是否启用 |

是否需要：需要，但不用于存来源文本。它用于补充“强关联关系”，来源文本仍动态派生。

### 4.3 服务设计

| Service | 职责 |
|---|---|
| `CodexService` | 条目基础查询、分页、分类 |
| `CodexAggregationService` | 聚合配置、来源、用途、玩家解锁状态 |
| `CodexUnlockService` | 监听获得物品、击败怪物、进入地图、完成任务等事件 |
| `CodexEntryProvisioningService` | 从 `item_template`、`npc_template`、`map_node`、`skill` 自动补齐图鉴条目 |
| `CodexPresentationAssembler` | 组装前端 VO |

### 4.4 接口设计

| 接口 | 作用 |
|---|---|
| `GET /api/codex?entryType=ITEM` | 图鉴列表 |
| `GET /api/codex/{entryId}` | 图鉴详情 |
| `GET /api/items/{code}/detail` | 物品详情 |
| `POST /api/admin/codex/provision` | 从基础配置补齐图鉴条目 |

物品详情和图鉴详情可以共用底层聚合，但接口语义建议分开：

- 物品详情偏“物品本身”，不一定需要玩家解锁。
- 图鉴详情偏“玩家图鉴”，需要隐藏策略和解锁状态。

### 4.5 前端改造

- `ItemCodexView` 演进为通用 `CodexView`，保留 `/codex` 路由默认物品 tab。
- `ItemDetailModal` 使用 `ItemDetailVO`，展示 sources/usages/actions。
- 图鉴不再维护来源文本，也不维护 sourceType 映射。
- 未解锁条目由后端返回 `masked`、`visibleFields` 或 `hiddenReason`。

## 五、条件 / 奖励 / 消耗 / 效果系统设计

### 5.1 设计原则

先统一模型和展示，再逐步接管执行。

接入顺序：

1. 展示双读：规则表或旧 JSON 都输出统一 VO。
2. 来源/图鉴/GM 预览接入。
3. 非核心奖励接入。
4. 核心奖励发放、突破、技能学习、战斗效果最后接入。

### 5.2 表结构

#### rule_group

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `group_type` | VARCHAR(32) | `CONDITION`、`REWARD`、`COST`、`EFFECT`、`MIXED` |
| `owner_type` | VARCHAR(64) | `DAILY_TASK`、`ACHIEVEMENT`、`ITEM_USE` 等 |
| `owner_id` | BIGINT | 所属配置 ID |
| `owner_code` | VARCHAR(128) | 所属配置 code |
| `code` | VARCHAR(128) | 规则组 code |
| `name` | VARCHAR(128) | 名称 |
| `logic_type` | VARCHAR(16) | `ALL`、`ANY` |
| `priority` | INT | 优先级 |
| `enabled` | BOOLEAN | 是否启用 |

索引：

- `idx_rule_group_owner(owner_type, owner_id, enabled)`
- 唯一：`uk_rule_group_code(owner_type, owner_code, code)`

#### condition_rule

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `rule_group_id` | BIGINT | 规则组 |
| `condition_type` | VARCHAR(64) | `PLAYER_REALM`、`ITEM_OWNED`、`KILL_COUNT`、`MAP_UNLOCKED` |
| `target_type` | VARCHAR(64) | 目标类型 |
| `target_id` | BIGINT | 目标 ID |
| `target_code` | VARCHAR(128) | 目标 code |
| `operator` | VARCHAR(16) | `EQ`、`GTE`、`LTE`、`IN` |
| `value_string` | VARCHAR(255) | 字符串值 |
| `value_number` | DECIMAL | 数值 |
| `value_json` | JSON | 复杂值 |
| `priority` | INT | 优先级 |
| `description` | VARCHAR(512) | 展示描述 |
| `enabled` | BOOLEAN | 是否启用 |

#### reward_rule

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `rule_group_id` | BIGINT | 规则组 |
| `reward_type` | VARCHAR(64) | `ITEM`、`EXP`、`SPIRIT_STONE`、`TITLE`、`SKILL` |
| `target_type` | VARCHAR(64) | 目标类型 |
| `target_id` | BIGINT | 目标 ID |
| `target_code` | VARCHAR(128) | 目标 code |
| `item_code` | VARCHAR(128) | 物品 code |
| `quantity_min` | INT | 最小数量 |
| `quantity_max` | INT | 最大数量 |
| `value_number` | DECIMAL | 数值 |
| `bind_type` | VARCHAR(32) | 绑定策略 |
| `priority` | INT | 优先级 |
| `enabled` | BOOLEAN | 是否启用 |

#### cost_rule

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `rule_group_id` | BIGINT | 规则组 |
| `cost_type` | VARCHAR(64) | `ITEM`、`SPIRIT_STONE`、`CONTRIBUTION` |
| `target_type` | VARCHAR(64) | 目标类型 |
| `target_id` | BIGINT | 目标 ID |
| `target_code` | VARCHAR(128) | 目标 code |
| `item_code` | VARCHAR(128) | 物品 code |
| `quantity` | INT | 数量 |
| `value_number` | DECIMAL | 数值 |
| `consume_policy` | VARCHAR(32) | `CONSUME`、`CHECK_ONLY` |
| `priority` | INT | 优先级 |
| `enabled` | BOOLEAN | 是否启用 |

#### effect_rule

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `rule_group_id` | BIGINT | 规则组 |
| `effect_type` | VARCHAR(64) | `STAT_ADD`、`BUFF`、`HEAL`、`UNLOCK` |
| `target_type` | VARCHAR(64) | `PLAYER`、`ENEMY`、`SKILL` |
| `target_id` | BIGINT | 目标 ID |
| `target_code` | VARCHAR(128) | 目标 code |
| `stat_code` | VARCHAR(64) | 属性 code |
| `operator` | VARCHAR(16) | `ADD`、`MULTIPLY`、`SET` |
| `value_number` | DECIMAL | 数值 |
| `value_json` | JSON | 复杂效果 |
| `duration_seconds` | INT | 持续时间 |
| `stack_policy` | VARCHAR(32) | 叠加策略 |
| `priority` | INT | 优先级 |
| `enabled` | BOOLEAN | 是否启用 |

### 5.3 接入模块

先接入：

- `daily_task_template`
- `achievement_template`
- `sect_task_template`
- `long_task_template`
- `item_template.effect_json` 的展示
- `secret_realm_template` 奖励展示

后接入：

- 突破条件
- 地图进入限制
- 技能学习限制
- 商店购买限制
- 战斗技能效果

### 5.4 前端展示 VO

```text
RuleDisplayVO
- title
- description
- currentValue
- requiredValue
- completed
- tags
```

```text
RewardDisplayVO
- rewardType
- name
- icon
- quantityText
- rarity
- route
```

```text
EffectDisplayVO
- effectType
- name
- description
- valueText
- durationText
- tags
```

## 六、掉落规则系统设计

### 6.1 表结构

#### drop_rule

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `owner_type` | VARCHAR(64) | `NPC`、`MAP_NODE`、`WORLD_BOSS`、`SECRET_REALM` |
| `owner_id` | BIGINT | 所属配置 ID |
| `owner_code` | VARCHAR(128) | 所属配置 code |
| `name` | VARCHAR(128) | 掉落规则名 |
| `drop_mode` | VARCHAR(32) | `ALL`、`WEIGHT`、`RANDOM` |
| `roll_count_min` | INT | 最小 roll 次数 |
| `roll_count_max` | INT | 最大 roll 次数 |
| `condition_rule_group_id` | BIGINT | 条件规则组 |
| `priority` | INT | 优先级 |
| `enabled` | BOOLEAN | 是否启用 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

索引：

- `idx_drop_rule_owner(owner_type, owner_id, enabled)`
- `idx_drop_rule_code(owner_type, owner_code, enabled)`

#### drop_rule_item

| 字段 | 类型建议 | 说明 |
|---|---|---|
| `id` | BIGINT PK | 主键 |
| `drop_rule_id` | BIGINT | 掉落规则 |
| `item_template_id` | BIGINT | 物品模板 |
| `item_code` | VARCHAR(128) | 物品 code |
| `probability` | DECIMAL(8,4) | 概率 |
| `weight` | INT | 权重 |
| `quantity_min` | INT | 最小数量 |
| `quantity_max` | INT | 最大数量 |
| `guarantee_after` | INT | 保底次数 |
| `realm_min` | VARCHAR(32) | 最低境界 |
| `realm_max` | VARCHAR(32) | 最高境界 |
| `bind_type` | VARCHAR(32) | 绑定策略 |
| `condition_rule_group_id` | BIGINT | 条件规则组 |
| `priority` | INT | 优先级 |
| `enabled` | BOOLEAN | 是否启用 |

索引：

- `idx_drop_rule_item_rule(drop_rule_id, enabled)`
- `idx_drop_rule_item_item(item_template_id, enabled)`
- `idx_drop_rule_item_code(item_code, enabled)`

### 6.2 owner_type 设计

| owner_type | 当前来源 | 说明 |
|---|---|---|
| `NPC` / `MONSTER` | `npc_template.drop_table_json` | 普通怪物掉落 |
| `MAP_NODE` | `map_node_item_drop` | 地图节点掉落 |
| `WORLD_BOSS` | `world_boss_template.contribution_reward_json` | 世界 Boss 奖励 |
| `SECRET_REALM` | `secret_realm_template.drop_table_json` | 秘境掉落 |
| `DELVE_EVENT` | `delve_event_template.choices_json` | 游历事件奖励 |
| `EVENT_CHAIN` | `event_step_template.outcome_json` | 事件链奖励 |

任务奖励、成就奖励、商店商品、合成产出不建议强塞进 drop：

- 任务/成就走 `reward_rule`
- 商店走 merchant offer
- 合成走 recipe output
- 来源聚合层统一展示即可

### 6.3 执行和记录

掉落执行：

```text
DropService.roll(ownerType, ownerId, context)
-> DropRollResult
-> RewardService.grant(result)
-> reward_record
```

`reward_record.reward_json` 保留，增加记录：

- `dropRuleId`
- `dropRuleItemIds`
- `ownerType`
- `ownerId`
- `rollContext`

### 6.4 兼容旧 drop_table_json

读取顺序：

1. 查询 `drop_rule`。
2. 如果存在 enabled 规则，使用新规则。
3. 如果不存在，回退旧 `drop_table_json`。
4. 输出统一 `DropCandidateVO`。

迁移顺序：

1. 新增表。
2. 兼容服务双读。
3. 从旧 JSON 生成新 drop_rule。
4. 抽样比对来源和掉落候选。
5. 切换权威源。
6. 旧字段只读保留。
7. 最后清理。

## 七、后端分层设计

### 7.1 推荐包结构

保持 `com.xiuxian.game` 根包，增量新增：

| 包 | 职责 |
|---|---|
| `config` | 配置 schema、发布、校验、缓存失效 |
| `meta` | code registry、前端枚举、显示标签 |
| `source` | 来源/用途聚合 |
| `codex` | 图鉴条目、解锁、聚合详情 |
| `rule` | condition/reward/cost/effect 规则模型和引擎 |
| `drop` | drop_rule 查询、兼容 JSON、掉落 roll |
| `inventory` / `item` | 背包状态、物品展示、物品详情 |
| `world` | 地图节点配置、玩家位置、节点聚合详情 |
| `npc` / `monster` | NPC/怪物模板、技能、出现、AI 配置 |
| `task` | 日常任务、长任务、宗门任务的规则化抽象 |
| `achievement` | 成就条件与奖励接入 rule |
| `merchant` / `market` | 商品池、价格规则、玩家交易 |
| `sect` | 宗门状态、宗门任务、宗门商店 |
| `skill` | 技能配置、学习来源、效果 |
| `player` | 玩家状态与行为入口 |

### 7.2 层职责

| 层 | 职责 |
|---|---|
| Controller | 鉴权、参数解析、调用 Service，不写业务规则 |
| AdminController | 配置 schema、validate、preview、publish |
| DomainService | 玩家行为和领域规则执行 |
| AggregationService | 详情页、图鉴、来源、地图节点等展示聚合 |
| RuleEngine | 条件判断、奖励解析、消耗校验、效果应用 |
| Converter/Assembler | Entity/DTO/VO 转换、展示文案组装 |
| Mapper | 数据访问，不塞业务判断 |
| Entity | 数据库实体 |
| DTO | 请求参数 |
| VO | 响应展示 |

### 7.3 当前 Service 拆分建议

| 当前 Service | 问题 | 拆分方向 |
|---|---|---|
| `ItemCatalogSourceService` | 来源聚合、展示文案、路由混在一起 | `ItemSourceAggregationService` + `ItemUsageAggregationService` + `SourcePresentationAssembler` |
| `InventoryService` | 背包状态、装备评分、展示排序混在一起 | `InventoryDomainService` + `ItemPresentationService` + 配置化排序 |
| `WorldMapService` | 地图行为、事件、文案、路由、风险公式过重 | `WorldNodeAggregationService` + `WorldActionService` + `ExplorationRuleService` |
| `MerchantService` / `MarketService` | 价格公式重复 | `PriceRuleService` |
| `GoalService` / `GameObjectiveService` | 目标、来源、路线、文案混杂 | `ObjectiveAggregationService` + `RuleDisplayAssembler` |
| `RecordsService` | 记录查询和前端 next route 拼接混合 | `RecordAggregationService` + `ActionRouteAssembler` |
| `SpiritRootProfile` | 静态业务配置 | `SpiritRootConfigService` + `spirit_root_template` |
| `DisplayNameService` | 多源兜底，和前端 format 重叠 | 收敛到 `MetaCodeService` |

## 八、前端改造设计

### 8.1 优先页面

| 优先级 | 页面 | 改造目标 |
|---|---|---|
| 1 | `ItemCodexView` | 使用后端 sources/usages/actions，不再维护 sourceType label |
| 2 | `ItemDetailModal`、`InventoryView` | 复用物品详情 VO，减少 effect 本地解析 |
| 3 | `SkillsView` | realm/element/type 排序从 meta 获取 |
| 4 | `WorldView` | 消费节点聚合接口返回的 actions/relations |
| 5 | `GuideDetailView` | 灵根、境界、稀有度从配置接口获取 |
| 6 | `CharacterView` | 装备槽位、属性标签从 meta 获取 |
| 7 | `MarketView`、`MerchantView` | 价格规则说明由后端返回 |

### 8.2 utils 和 constants

| 文件 | 改造 |
|---|---|
| `frontend/src/utils/format.ts` | 只保留数字、时间、百分比等通用格式化；业务 label 改查 meta store |
| `frontend/src/constants/index.ts` | 删除核心业务常量，只保留 UI 常量 |
| `frontend/src/utils/itemEffects.ts` | 逐步替换为后端 `EffectDisplayVO` |
| `frontend/src/utils/resultRoute.ts` | 逐步替换为后端返回 `route/actionText` |
| `frontend/src/utils/materialIntent.ts` | 后续由 item usage/source action 替代 |

### 8.3 api 和 types

当前 `frontend/src/services/api.ts` 很大，建议演进：

- 短期新增 VO 类型，不大拆文件。
- 中期拆为 `metaApi`、`itemApi`、`codexApi`、`worldApi`、`skillApi`。
- 后续用 OpenAPI 或后端导出 schema 做类型生成。

建议新增类型：

```text
MetaCode
SourceSummary
UsageSummary
ItemDetail
CodexEntrySummary
CodexEntryDetail
RuleDisplay
RewardDisplay
EffectDisplay
```

### 8.4 meta 缓存

新增前端 meta store：

- App 启动加载 `/api/meta/client-config` 和 `/api/meta/code-labels`。
- 保存 `version`。
- 提供 `formatCode(domain, code)`。
- 找不到时显示 code，避免页面崩溃。
- 后续支持版本变化刷新。

## 九、数据库迁移策略

原则：

1. 不破坏新环境部署。
2. 不破坏已有玩家数据。
3. 不一次性删除旧字段。
4. 先新增表和兼容代码。
5. 再双读或兼容读。
6. 再迁移数据。
7. 再切换权威数据源。
8. 最后清理旧字段和旧代码。

| 迁移 | 内容 | 是否可回滚 | 验证 |
|---|---|---|---|
| `V_next_1` | 新增 `meta_code_registry`、`config_schema`、`config_change_log`，扩展 `game_config` 非破坏字段 | 可回滚，未切业务源 | 新环境 Flyway 成功；meta 接口仍兼容旧返回 |
| `V_next_2` | 新增 `codex_entry`、`player_codex_unlock`、`codex_entry_relation` | 可回滚，未替换旧图鉴 | 能从 `item_template` 补齐 item codex entry；旧 `/api/items/catalog` 不变 |
| `V_next_3` | 新增 `rule_group`、`condition_rule`、`reward_rule`、`cost_rule`、`effect_rule` | 可回滚，双读未切权威 | JSON 兼容解析和规则表解析输出一致 |
| `V_next_4` | 新增 `drop_rule`、`drop_rule_item`，迁移部分 npc/map/secret/world boss 掉落为规则 | 可回滚，保留旧 JSON | 抽样比对旧 drop JSON 与新 drop_rule 来源聚合一致 |
| `V_next_5` | 切换指定试点为新权威源，旧字段只读兼容 | 逻辑可回滚，字段不删 | 物品来源、图鉴、背包、战斗奖励核心流程通过 |
| `V_cleanup` | 删除废弃字段、废弃 enum、前端 constants | 不建议早做 | 只有所有接口和数据验证稳定后执行 |

## 十、阶段 3 最小闭环试点方案

选择 A：

```text
物品 -> 来源/用途 -> 图鉴/详情 -> 前端展示
```

原因：

- 当前已有 `ItemCatalogSourceService`、`ItemPresentationService`、`/api/items/catalog`，具备试点落点。
- 能覆盖来源聚合、前端动态展示、meta 下发、图鉴雏形。
- 不直接碰 `BattleEngine`、`RewardService`、玩家核心状态和地图主流程。
- 后续可自然扩展到地图、怪物、任务和 GM 配置中心。

### 10.1 具体执行计划

| 步骤 | 文件范围 | 内容 |
|---|---|---|
| 第一步 | `backend/src/main/java/com/xiuxian/game/inventory/service/ItemCatalogSourceService.java`、后续新增 `source` 包相关类 | 先不改行为，抽出 `SourceSummaryVO`、`SourceRef`、`SourcePresentationAssembler` |
| 第二步 | `InventoryController` 或新增 `ItemCatalogController`、DTO/VO | 给物品详情增加 `sources`、`usages`、`actions` 聚合字段，旧字段保留 |
| 第三步 | 可选新增 `codex_entry/player_codex_unlock` 迁移 | 如果阶段 3 要真正动态图鉴，则新增表；如果只做来源试点，可先不新增表 |
| 第四步 | `ItemCodexView.vue`、`ItemDetailModal.vue`、`api.ts` | 前端使用后端返回的 `sourceTypeName/label/detail/route/actionText`，删除页面局部 sourceType 映射 |
| 第五步 | 测试 | 后端 service 测试来源去重；前端验证图鉴、背包详情、来源按钮 |

### 10.2 是否需要新增表

最小试点可以不新增表，先整理聚合 VO。

如果要把“图鉴解锁”纳入阶段 3，则需要：

- `codex_entry`
- `player_codex_unlock`
- `codex_entry_relation`

### 10.3 是否需要新增接口

建议新增或扩展：

- `GET /api/items/catalog`
- `GET /api/items/{code}/detail`
- 后续 `GET /api/codex?entryType=ITEM`

### 10.4 兼容方案

- 旧 `/api/items/catalog` 字段不删除。
- 新增 `sourcesV2`、`usages`、`actions` 字段。
- 前端先兼容新字段，不影响旧字段。
- 后端聚合优先走现有表和 JSON 解析，不改奖励发放。

### 10.5 验证方式

- 新玩家登录后打开背包、图鉴不报错。
- 指定物品能展示 NPC 掉落、地图掉落、任务奖励、商店、合成来源。
- 修改现有商人商品或配方后，物品来源自动变化。
- 无来源物品显示兜底文案。
- 旧 battle/drop/reward 流程不变。

### 10.6 回滚方式

- 前端退回旧字段展示。
- 后端配置开关 `source.aggregation.v2.enabled=false`。
- 新增字段保留但不使用。
- 不删除旧 JSON 和旧 service 方法。

## 十一、风险清单

| 风险 | 等级 | 控制方式 |
|---|---|---|
| 规则系统过早接管奖励发放导致玩家数据异常 | 高 | 先展示双读，再切发放 |
| 图鉴和来源同时重构范围过大 | 中高 | 阶段 3 先物品来源，图鉴解锁可后置 |
| 前端 meta 切换导致显示缺失 | 中 | 保留 code 兜底显示，逐页替换 |
| GM 后台裸改配置造成脏数据 | 高 | 必须先 schema/validate/preview，再 publish |
| Flyway 新环境失败 | 高 | 所有新表先非破坏新增，避免依赖旧废弃 SQL |
| 旧 JSON 与新规则不一致 | 中高 | 做迁移比对和抽样校验，切源前双读 |
| 缓存失效不一致 | 中 | 发布配置事件统一 invalidation |
| source route/action 后端返回后前端路由变化 | 中 | route 作为建议动作，前端仍校验可访问性 |

## 十二、我需要确认的问题

1. 阶段 3 的 A 试点是否只做“物品来源/用途动态展示”，还是把 `codex_entry/player_codex_unlock` 也纳入第一轮？
2. SourceType 是否允许短期保留 Java 技术常量，展示信息全部迁入 `meta_code_registry`？
3. 阶段 3 是否接受先不改战斗掉落执行，只做来源聚合和展示双读？

