# 阶段 1：全项目只读分析

日期：2026-06-10

范围：Spring Boot 后端、Vue 前端、Flyway 迁移脚本、数据库结构、核心业务关系、硬编码与重复配置。

约束：本阶段只读分析，不修改业务代码、不执行迁移、不启动服务。

## 1. 项目模块全景图

```text
模块：账号 / 玩家 / 角色基础
当前作用：注册登录、JWT、玩家创建、属性、境界、灵根、装备、技能、功法路线。
相关表：player、player_skill、player_equipment、player_path、player_status_effect、player_position。
相关接口：/api/auth、/api/player、/api/skills、/api/equipment、/api/cultivation-path。
相关前端页面：AuthView、DashboardView、CharacterView、SkillsView。
依赖模块：realm_template、skill、item_template、game_config、spirit root profile。
被依赖模块：战斗、地图、任务、排行榜、宗门、市场、社交。
硬编码点：SpiritRootProfile 静态定义灵根权重/属性/亲和；PlayerService 技能槽配置 key 分散；前端 GuideDetailView 重复写灵根数据。
重复配置点：灵根数据在后端 Java 和前端指南各维护一份；稀有度、境界展示在 DB/enum/frontend 同时存在。
动态化问题：灵根、技能限制、职业适配、装备限制未形成统一配置关系。
重构建议：拆出 spirit_root_template、spirit_root_affinity、player_growth_rule、skill_requirement。
风险：玩家创建、战斗属性计算和前端指南容易因配置不一致产生隐性 bug。
```

```text
模块：境界 / 修为 / 突破 / 稀有度 / 元数据
当前作用：realm_template、rarity_config 已开始配置化；game_config 提供部分运行参数。
相关表：realm_template、rarity_config、breakthrough_requirement、game_config。
相关接口：/api/cultivation、/api/meta/code-labels、/api/meta/client-config。
相关前端页面：CharacterView、InventoryView、SkillsView、ItemCodexView、GuideView。
依赖模块：玩家、物品、技能、地图、丹药。
被依赖模块：几乎所有成长、装备、掉落、价格、地图限制。
硬编码点：RealmType/Rarity enum 仍存在；InventoryService、MarketService、MerchantService、前端 format.ts 仍写境界/稀有度顺序和名称。
重复配置点：rarity_config 与 Rarity enum、frontend format.ts 文案不完全一致。
动态化问题：前端没有完全使用 meta/config 下发的权威枚举。
重构建议：建立 meta registry，所有 code/name/order/color 从后端统一下发。
风险：显示名、排序、价格倍率、掉落权重可能走不同数据源。
```

```text
模块：物品 / 背包 / 装备 / 丹药 / 材料 / 图鉴
当前作用：item_template 定义物品；player_item、player_equipment 保存玩家状态；ItemCatalogSourceService 已初步聚合来源。
相关表：item_template、player_item、player_equipment、item_alias、reward_record、player_item_use_log。
相关接口：/api/inventory、/api/items/catalog、/api/equipment。
相关前端页面：InventoryView、ItemCodexView、ItemDetailModal、CharacterView。
依赖模块：掉落、任务、商店、合成、秘境、世界节点、宗门。
被依赖模块：任务奖励、市场、商人、战斗掉落、图鉴、职业配方。
硬编码点：InventoryService 写装备评分、稀有度倍率、类型排序；前端 itemEffects.ts/format.ts 解析效果和类型标签。
重复配置点：物品来源由 NPC drop JSON、任务 reward JSON、商店、秘境、采集、合成多处维护。
动态化问题：来源聚合有雏形，但 source type、route、摘要文本仍硬编码。
重构建议：优先做统一 Source Aggregation + Item Usage，作为最小闭环。
风险：物品详情、图鉴、市场、背包展示容易不一致。
```

```text
模块：地图 / 地点 / 探索 / 秘境 / 事件链
当前作用：map_region/map_node/map_route 表示世界；delve/event_chain/secret_realm 处理探索与秘境。
相关表：map_region、map_node、map_route、map_node_item_drop、map_node_npc_encounter、map_node_resource_tag、map_node_encounter_tag、delve_event_template、event_chain_template、event_step_template、secret_realm_template、player_node_discovery、player_node_delve、player_event_chain、player_secret_run。
相关接口：/api/world、/api/explore、/api/secret-realm。
相关前端页面：WorldView、SecretRealmView、GuideDetailView。
依赖模块：玩家位置、NPC、怪物、掉落、任务、事件。
被依赖模块：战斗、物品来源、图鉴、长任务、目标系统。
硬编码点：WorldMapService 写死 action、intent、route、风险、提示文案；WorldView 写死 intent/node 行为。
重复配置点：节点能力、事件入口、秘境入口、前端行为提示重复存在。
动态化问题：地点详情未完全由节点关系动态派生。
重构建议：建立 map_node_relation/action_config/entrance_rule 统一模型。
风险：地图是高耦合模块，直接大改会影响探索、战斗、秘境、记录。
```

```text
模块：怪物 / NPC / 战斗 / 世界 Boss / 掉落
当前作用：npc_template 兼任 NPC/怪物模板；npc_spawn、npc_skill、world_boss_template 管理出现与战斗；battle_room_state 管运行时。
相关表：npc_template、npc_spawn、npc_skill、battle_room_state、battle_record、world_boss_template、world_boss_spawn、world_boss_contribution、world_boss_attack_log。
相关接口：/api/npc、/api/battle、/api/world-boss。
相关前端页面：BattleView、WorldBossView、WorldView、RecordsView。
依赖模块：玩家属性、技能、物品掉落、地图节点、实时通信。
被依赖模块：任务目标、成就、图鉴、来源系统。
硬编码点：BattleEngine/BattleService 中战斗公式和效果解释较集中；BattleView 写 stance 和默认后续路由。
重复配置点：npc_template.drop_table_json、世界 Boss 奖励 JSON、地图掉落关系并存。
动态化问题：怪物图鉴、怪物出现地点、技能展示未统一派生。
重构建议：拆 monster_config/npc_config 语义，掉落走统一 drop_rule/source。
风险：战斗运行时和奖励发放不可一次性重构。
```

```text
模块：任务 / 长任务 / 成就 / 目标 / 编年史 / 记录
当前作用：daily_task、sect_task、long_task、achievement、goal、records、chronicle 构成目标与历史。
相关表：daily_task_template、player_daily_task、sect_task_template、player_sect_task、long_task_template、player_long_task、achievement_template、player_achievement、reward_record、player_action_log、world_chronicle。
相关接口：/api/goals、/api/records、/api/achievements、/api/long-tasks、/api/chronicle。
相关前端页面：AchievementsView、LongTasksView、RecordsView、ChronicleView、DashboardView。
依赖模块：玩家、物品、地图、怪物、宗门、奖励。
被依赖模块：图鉴、来源、排行榜、社交卡片。
硬编码点：GoalService/GameObjectiveService/GameObjectivePresentation 写目标路线、文案、sourceType；RecordsService 写 nextRoutes。
重复配置点：condition_json/reward_json 在多个任务系统各自解析。
动态化问题：条件、奖励、消耗、效果没有统一 DSL/关系表。
重构建议：建立 condition/reward/cost/effect 统一引擎，任务和成就共用。
风险：旧 JSON 迁移需要兼容读，不应直接删除。
```

```text
模块：职业 / 技能 / 合成 / 设施
当前作用：职业选择、配方制作、技能学习、设施升级与任务。
相关表：profession_template、player_profession、recipe_template、recipe_input、recipe_output、craft_session、skill、skill_effect、skill_manual、facility_template、player_facility、facility_slot、facility_task。
相关接口：/api/professions、/api/skills、/api/facilities。
相关前端页面：ProfessionsView、SkillsView、FacilitiesView。
依赖模块：物品、境界、灵根、市场来源、奖励。
被依赖模块：物品用途、玩家成长、图鉴。
硬编码点：ProfessionService 写筑基解锁提示；SkillsView 写 realmOrder/elementOrder/typeOrder 和灵根匹配提示。
重复配置点：技能限制、技能效果、职业适配、灵根亲和未统一建模。
动态化问题：材料用途虽可从 recipe_input/output 聚合，但前端仍靠本地标签解释。
重构建议：扩展 skill_requirement、profession_growth、recipe_usage、facility_effect。
风险：技能效果已部分关系化，但仍需兼容老字段和前端展示。
```

```text
模块：宗门 / 商人 / 商店 / 市场 / 经济
当前作用：宗门成员、任务、商店、贡献；商人每日商品；玩家市场挂单/求购。
相关表：sect、sect_member、sect_task_template、sect_shop_item、player_sect_shop_purchase、merchant_template、merchant_offer_template、merchant_daily_offer、market_listing、market_buy_order、market_trade_record、merchant_trade_record。
相关接口：/api/sects、/api/merchant、/api/market。
相关前端页面：SectView、MerchantView、MarketView。
依赖模块：玩家、物品、价格、稀有度、任务奖励。
被依赖模块：物品来源、记录、社交、排行榜。
硬编码点：MerchantService/MarketService 写基础价格和稀有度倍率；SectView 写职位/路由提示。
重复配置点：商品池、价格规则、来源展示分散。
动态化问题：经济参数没有统一 price_rule/economy_config。
重构建议：商店商品池、价格公式、刷新规则、购买限制配置化。
风险：价格规则改动会影响玩家经济和历史交易解释。
```

```text
模块：聊天 / 社交 / 排行榜 / 实时通信 / 管理配置
当前作用：聊天、玩家查看、社交卡片、排行榜 Redis 缓存、WebSocket 实时事件、admin generic CRUD。
相关表：chat_message、player_action_log、market_trade_record、world_chronicle、game_config。
相关接口：/api/chat、/api/social、/api/rankings、/api/admin/resources、WebSocket。
相关前端页面：ChatView、SocialView、RankingsView、AdminResourcesView。
依赖模块：玩家、物品、战斗、市场、宗门、meta。
被依赖模块：前端实时更新、GM 配置后台。
硬编码点：ChatView/AuthView 写长度限制；SocialCardService 写稀有度和按钮文案；AdminResourceService 缺少 schema 校验。
重复配置点：meta labels、format.ts、DisplayNameService 多源兜底。
动态化问题：GM 后台目前是浅层 CRUD，不理解关系、校验、联动和缓存失效。
重构建议：建立 Config Center schema、validation、preview、publish、cache invalidation。
风险：未来 GM 后台若基于当前 CRUD，会放大脏配置风险。
```

## 2. 数据库与迁移分析

后端 Flyway 迁移位于 `backend/src/main/resources/db/migration`，当前扫描到 62 个迁移脚本。`schema.sql.deprecated`、`data.sql.deprecated` 属于旧脚本，应避免作为新环境初始化依据。

### 2.1 表分层

配置 / 模板表：

- `game_config`
- `realm_template`
- `rarity_config`
- `item_template`
- `skill`
- `skill_effect`
- `skill_manual`
- `path_template`
- `profession_template`
- `recipe_template`
- `recipe_input`
- `recipe_output`
- `npc_template`
- `npc_skill`
- `npc_spawn`
- `map_region`
- `map_node`
- `map_route`
- `map_node_item_drop`
- `map_node_npc_encounter`
- `map_node_resource_tag`
- `map_node_encounter_tag`
- `delve_event_template`
- `event_chain_template`
- `event_step_template`
- `secret_realm_template`
- `daily_task_template`
- `achievement_template`
- `title_template`
- `sect_task_template`
- `sect_shop_item`
- `long_task_template`
- `facility_template`
- `facility_task`
- `merchant_template`
- `merchant_offer_template`
- `world_state_template`
- `world_boss_template`
- `breakthrough_requirement`
- `exploration_supply_template`
- `spirit_root_change_config`
- `spirit_root_change_material`
- `item_alias`

玩家状态表：

- `player`
- `player_skill`
- `player_equipment`
- `player_item`
- `player_path`
- `player_profession`
- `player_status_effect`
- `player_daily_task`
- `player_achievement`
- `player_title`
- `player_facility`
- `facility_slot`
- `player_long_task`
- `player_position`
- `player_node_discovery`
- `player_node_delve`
- `player_event_chain`
- `player_exploration_state`
- `player_intel`
- `player_secret_run`
- `player_sect_task`
- `player_sect_shop_purchase`
- `sect_member`

运行时状态表：

- `battle_room_state`
- `world_boss_spawn`
- `world_boss_contribution`
- `merchant_daily_offer`
- `market_listing`
- `market_buy_order`

日志 / 记录表：

- `battle_record`
- `reward_record`
- `player_action_log`
- `player_item_use_log`
- `world_chronicle`
- `chat_message`
- `market_trade_record`
- `market_buy_order_trade_record`
- `merchant_trade_record`
- `world_boss_attack_log`
- `spirit_root_change_record`
- `craft_session`
- `player_teleport_log`

废弃 / 历史兼容表：

- `world_tile`
- `player_world_tile`
- `exploration_event_template`

### 2.2 已经关系化的进展

- `V50__npc_skill_relation.sql`：从 `npc_template.skills_json` 走向 `npc_skill`。
- `V51__recipe_input_output_relation.sql`：从配方 JSON 走向 `recipe_input` / `recipe_output`。
- `V52__map_node_tags_relation.sql`：从 map node tag JSON 走向关系表。
- `V53__skill_upgrade_cost_flatten.sql`：技能升级消耗字段扁平化。
- `V56__skill_effect_engine_and_expansion.sql`：技能被动效果走向 `skill_effect`。
- `V38` 已移除部分 `source_text`，说明项目已有“来源动态聚合”的方向。

### 2.3 仍不适合长期承载稳定关系的 JSON

- `item_template.effect_json`
- `npc_template.decision_tree_json`
- `npc_template.drop_table_json`
- `daily_task_template.condition_json`
- `daily_task_template.reward_json`
- `achievement_template.condition_json`
- `achievement_template.reward_json`
- `sect_task_template.cost_json`
- `sect_task_template.reward_json`
- `long_task_template.cost_json`
- `long_task_template.reward_json`
- `facility_template.upgrade_cost_json`
- `facility_template.effect_json`
- `path_template.*_json`
- `secret_realm_template.entrance_rule_json`
- `secret_realm_template.entry_cost_json`
- `secret_realm_template.drop_table_json`
- `secret_realm_template.first_clear_reward_json`
- `delve_event_template.choices_json`
- `event_chain_template.trigger_json`
- `event_chain_template.linked_systems_json`
- `event_chain_template.route_tags_json`
- `event_step_template.choices_json`
- `event_step_template.outcome_json`
- `world_state_template.modifier_json`
- `world_boss_template.contribution_reward_json`
- `map_node.unlock_rule_json`
- `map_route.unlock_rule_json`
- `recipe_template.usage_tags_json`
- `recipe_template.success_rate_json`

### 2.4 可保留但需要 schema 的 JSON

以下更偏运行快照、日志或审计，可暂时保留 JSON，但应有版本号和结构校验：

- `battle_room_state.room_json`
- `battle_record.battle_log_json`
- `reward_record.reward_json`
- `player_action_log.detail_json`
- `world_chronicle.payload_json`
- `player_node_delve.pending_haul_json`
- `player_node_delve.state_json`
- `player_node_delve.pending_event_choices_json`
- `player_event_chain.state_json`
- `player_event_chain.discovered_clues_json`
- `player_secret_run.rewards_json`
- `craft_session.input_snapshot_json`
- `craft_session.result_json`
- `player_item_use_log.effect_result_json`

## 3. 后端领域关系分析

```text
实体 A -> 实体 B
玩家 -> 账号
关系类型：身份归属
当前实现位置：player / account service
是否硬编码：否
是否重复维护：低
是否应该配置化：否
是否可动态派生：否
建议权威数据源：player/account
```

```text
实体 A -> 实体 B
玩家 -> 境界/修为/突破
关系类型：成长状态 + 配置约束
当前实现位置：player、realm_template、breakthrough_requirement、CultivationService
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：realm_template + breakthrough_requirement + player
```

```text
实体 A -> 实体 B
玩家 -> 灵根 -> 属性/亲和/技能限制
关系类型：成长加成与限制
当前实现位置：SpiritRootProfile.java、GuideDetailView.vue、SpiritRootChangeService
是否硬编码：是
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：spirit_root_template + spirit_root_affinity/effect
```

```text
实体 A -> 实体 B
玩家 -> 背包/装备/技能/成就/宗门/任务
关系类型：玩家状态
当前实现位置：player_item、player_equipment、player_skill、player_achievement、sect_member、player_daily_task
是否硬编码：部分
是否重复维护：中
是否应该配置化：状态本身不配置化，状态依赖的规则配置化
是否可动态派生：展示可派生
建议权威数据源：player_* 状态表 + 各 template/config 表
```

```text
实体 A -> 实体 B
物品 -> 类型/稀有度/境界/效果
关系类型：基础配置
当前实现位置：item_template、effect_json、rarity_config、realm_template
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：部分
建议权威数据源：item_template + item_effect_relation + rarity_config + realm_template
```

```text
实体 A -> 实体 B
物品 -> 来源
关系类型：获得来源聚合
当前实现位置：ItemCatalogSourceService、npc drop JSON、recipe、task、shop、secret realm、map drop
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：统一 source_rule/source_aggregation，从掉落、任务、商店、合成关系派生
```

```text
实体 A -> 实体 B
物品 -> 用途
关系类型：使用、合成、突破、任务、商店、技能学习
当前实现位置：InventoryService、ProfessionService、SpiritRootChangeService、任务 JSON、技能 manual
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：item_usage 聚合服务，由 recipe/cost/condition/effect 派生
```

```text
实体 A -> 实体 B
地图节点 -> 怪物/NPC/资源/事件
关系类型：出现与触发关系
当前实现位置：map_node_npc_encounter、map_node_item_drop、map_node_resource_tag、map_node_encounter_tag、WorldMapService
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：map_node_relation + spawn/encounter/action config
```

```text
实体 A -> 实体 B
怪物/NPC -> 技能/掉落/战斗 AI
关系类型：战斗模板
当前实现位置：npc_template、npc_skill、drop_table_json、decision_tree_json、BattleEngine
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：部分
建议权威数据源：npc_template + npc_skill + drop_rule + ai_rule
```

```text
实体 A -> 实体 B
任务/成就/突破/商店限制 -> 条件/奖励/消耗/效果
关系类型：规则系统
当前实现位置：多个 *_json 字段和各 Service 解析
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：condition_rule、reward_rule、cost_rule、effect_rule
```

```text
实体 A -> 实体 B
图鉴 -> 物品/怪物/地图/NPC/技能/成就
关系类型：展示与解锁
当前实现位置：当前主要是 ItemCodex + /api/items/catalog
是否硬编码：部分
是否重复维护：是
是否应该配置化：是
是否可动态派生：是
建议权威数据源：codex_entry + source aggregation + player unlock state
```

## 4. 前端页面与接口依赖分析

主要页面：

- `AuthView`：依赖登录/注册接口，用户名、昵称、密码限制前端硬编码。
- `DashboardView`：聚合玩家、目标、记录。
- `CharacterView`：依赖玩家、装备、属性，装备槽位和属性标签部分前端维护。
- `WorldView`：依赖世界地图接口，但 intent、节点行为、路由提示仍有前端逻辑。
- `BattleView`：依赖战斗接口和 WebSocket，stance、后续动作部分写死。
- `InventoryView`：依赖背包接口，物品类型、境界顺序、装备槽位、效果展示前端处理较多。
- `ItemCodexView`：依赖 `/api/items/catalog`，但筛选项、来源类型标签仍前端维护。
- `SkillsView`：依赖技能接口，境界/元素/类型顺序、灵根匹配说明前端维护。
- `ProfessionsView`：依赖职业和配方接口，材料意图路由前端组织。
- `AchievementsView`：依赖成就接口，奖励/条件展示依赖后端与前端共同解释。
- `SectView`：依赖宗门接口，职位和路由提示前端维护。
- `MarketView` / `MerchantView`：依赖市场/商人接口，价格展示来自后端，但价格规则在后端重复硬编码。
- `RecordsView` / `ChronicleView`：依赖记录接口，结果卡片和路由仍混有固定展示约定。
- `AdminResourcesView`：依赖 generic admin resources，目前只适合浅 CRUD，不适合正式 GM 配置中心。

前端高风险静态配置：

- `frontend/src/utils/format.ts`：包含 realm、rarity、spirit root、item type、element、skill path、task/status/source/system/event/region/slot/facility/achievement/battle/effect/action 大量业务字典。
- `frontend/src/views/GuideDetailView.vue`：完整重复灵根配置。
- `frontend/src/views/SkillsView.vue`：realmOrder、elementOrder、typeOrder。
- `frontend/src/views/InventoryView.vue`：realmOrder、equipment slot label、effect 展示。
- `frontend/src/views/ItemCodexView.vue`：type/rarity/realm filter、source type label、slot label。
- `frontend/src/views/WorldView.vue`：allowed intents、node type/special location 行为。
- `frontend/src/services/api.ts`：接口类型集中且手写，和后端 DTO/VO 缺少自动契约校验。

## 5. 硬编码 / 重复配置 / 静态关系清单

```text
问题编号：P1
问题描述：核心业务标签和排序在 DB、Java enum、前端 format.ts 多处并存。
影响模块：境界、稀有度、物品、技能、任务、来源展示。
当前实现位置：RealmType/Rarity enum、RarityService、frontend/src/utils/format.ts。
风险等级：高
建议处理方式：以后端 meta/config 为唯一权威，前端只缓存下发结果。
是否阻塞重构：是
```

```text
问题编号：P2
问题描述：灵根体系完全不适合继续写在 Java 静态 profile 和前端指南中。
影响模块：玩家创建、属性成长、技能适配、职业适配、指南。
当前实现位置：SpiritRootProfile.java、GuideDetailView.vue。
风险等级：高
建议处理方式：拆为灵根模板、亲和、成长、获取/重塑条件配置。
是否阻塞重构：是
```

```text
问题编号：P3
问题描述：统一来源系统已有雏形但不是权威模型，sourceType、route、summary 仍写死。
影响模块：物品、图鉴、地图、怪物、任务、商店、合成。
当前实现位置：ItemCatalogSourceService、RecordsService、GameObjectivePresentation、前端 ItemCodexView。
风险等级：高
建议处理方式：建立 Source Aggregation System，来源由关系和规则动态聚合。
是否阻塞重构：是
```

```text
问题编号：P4
问题描述：任务、成就、宗门、长任务、秘境奖励仍大量使用 JSON，且各自解析。
影响模块：任务、成就、宗门、秘境、长任务、奖励。
当前实现位置：*_template.condition_json/reward_json/cost_json/drop_table_json。
风险等级：高
建议处理方式：先兼容读取，再逐步迁移到 condition/reward/cost/effect 关系表。
是否阻塞重构：是
```

```text
问题编号：P5
问题描述：前端页面直接维护核心业务关系和展示规则。
影响模块：InventoryView、ItemCodexView、SkillsView、WorldView、GuideDetailView、CharacterView。
当前实现位置：frontend/src/views、frontend/src/utils/format.ts。
风险等级：高
建议处理方式：页面改为消费聚合 VO 和 meta labels。
是否阻塞重构：是
```

```text
问题编号：P6
问题描述：价格规则在商人和市场中重复硬编码。
影响模块：商人、市场、经济、物品价值。
当前实现位置：MerchantService、MarketService。
风险等级：中高
建议处理方式：建立 price_rule/economy_config，支持按物品类型、稀有度、境界配置。
是否阻塞重构：否，但应尽早处理。
```

```text
问题编号：P7
问题描述：GameConfig 只有 key/value，缺少类型、分组、schema、默认值、校验和变更影响声明。
影响模块：全局配置、GM 后台、缓存。
当前实现位置：game_config、GameConfigService、AdminResourceService。
风险等级：高
建议处理方式：建立 config schema registry 和发布/校验/缓存失效机制。
是否阻塞重构：是
```

```text
问题编号：P8
问题描述：管理后台资源 CRUD 不理解关系和业务校验。
影响模块：未来 GM 后台、配置安全。
当前实现位置：AdminResourceService、/api/admin/resources。
风险等级：高
建议处理方式：先做只读 schema/preview，再做关系校验和发布。
是否阻塞重构：否，但阻塞 GM 化。
```

```text
问题编号：P9
问题描述：接口返回 raw JSON 或弱类型 code，导致前端必须写死解析逻辑。
影响模块：物品效果、奖励、任务、事件、记录。
当前实现位置：api.ts 类型、itemEffects.ts、Records/Reward VO。
风险等级：中高
建议处理方式：后端输出聚合展示 VO，同时保留 raw 字段兼容。
是否阻塞重构：是
```

```text
问题编号：P10
问题描述：旧地图/探索逻辑与新节点/游历逻辑在迁移历史和兼容接口中混杂。
影响模块：地图、探索、秘境、Flyway 新环境部署。
当前实现位置：world_tile、player_world_tile、exploration_event_template、/api/explore。
风险等级：中
建议处理方式：标记废弃边界，新增兼容验证，不直接删除。
是否阻塞重构：否
```

```text
问题编号：P11
问题描述：配置缓存失效分散。
影响模块：game_config、realm、rarity、item source、ranking。
当前实现位置：GameConfigService TTL、RealmService/RarityService 定时刷新、@Cacheable itemSources。
风险等级：中高
建议处理方式：配置变更事件统一广播，服务按 domain invalidation。
是否阻塞重构：否，但影响 GM 后台。
```

```text
问题编号：P12
问题描述：存在明显命名/数据一致性风险。
影响模块：境界、显示、配置 key。
当前实现位置：NASCHANT_SOUL/NASCENT_SOUL 拼写、player.max_equipped_skills 与 active/passive slots。
风险等级：中
建议处理方式：做 code registry 审计和迁移兼容别名。
是否阻塞重构：否
```

## 6. 应配置化的关系

优先配置化：

- 灵根属性、权重、亲和、重塑条件。
- 境界修为需求、突破条件、属性成长、地图/装备/丹药限制。
- 职业成长、技能适配、副业配方。
- 技能学习限制、技能效果、怪物技能。
- 地图节点与怪物、NPC、资源、事件、秘境入口、传送阵。
- NPC/怪物属性、AI、出现规则、掉落规则。
- 掉落概率、数量范围、条件限制、稀有度限制、境界限制。
- 物品效果、装备槽位、丹药效果、材料用途、合成关系。
- 任务条件、任务奖励、任务触发位置、任务目标。
- 成就条件、成就奖励、图鉴联动。
- 商人商品池、价格、库存、刷新、购买限制。
- 宗门任务、职位、技能、贡献、奖励。
- 图鉴条目、解锁规则、展示字段。

## 7. 应动态派生的展示

应由后端聚合派生：

- 物品从哪里获得。
- 物品用在哪里。
- 怪物在哪里出现。
- NPC 在哪里出现。
- 技能从哪里学习。
- 材料用于哪些配方。
- 丹药适用于哪些境界。
- 装备适用于哪些槽位和境界。
- 地图节点详情中的怪物、NPC、资源、事件、掉落。
- 任务在哪里触发。
- 任务奖励带来的物品来源。
- 商店商品带来的购买来源。
- 成就完成方式。
- 图鉴详情。
- 记录卡片 next actions。

## 8. 需要重构的表或接口

建议后续设计阶段重点考虑：

- `spirit_root_template`
- `spirit_root_affinity`
- `source_rule` / source aggregation view
- `item_usage`
- `drop_rule`
- `condition_rule`
- `reward_rule`
- `cost_rule`
- `effect_rule`
- `codex_entry`
- `player_codex_unlock`
- `price_rule`
- `config_schema`
- `config_change_log`

建议优先重构接口：

- `/api/meta/*`：统一枚举、标签、排序、颜色、客户端配置。
- `/api/items/catalog`：扩展来源、用途、图鉴展示字段。
- 物品详情聚合接口：由后端返回 display VO，减少前端解析。
- 地图节点详情接口：由后端动态派生节点关联实体。
- Admin 配置接口：新增 schema、validate、preview、publish、reload，不直接依赖裸 CRUD。

## 9. 高风险区域

- 战斗奖励链路：涉及 BattleEngine、RewardService、背包发放、记录。
- 玩家属性计算：涉及灵根、境界、装备、技能、称号、状态效果。
- 物品来源和用途：目前聚合雏形存在，但权威关系未统一。
- Flyway 新环境部署：历史兼容表和废弃 SQL 文件容易误用。
- GM 后台：当前 generic CRUD 不足以支撑可配置化上线。
- 前端契约：api.ts 手写类型与后端 DTO/VO 无自动一致性校验。
- 缓存失效：配置变更后 GameConfig、Realm、Rarity、ItemSources、Ranking 失效机制分散。

## 10. 初步重构优先级

1. 物品 -> 来源/用途 -> 图鉴/详情 -> 前端展示。
2. 地图节点 -> 怪物/NPC/资源/事件 -> 来源反查。
3. 掉落规则 -> NPC/世界 Boss/秘境/地图统一。
4. 条件/奖励/消耗/效果统一规则。
5. 灵根/境界/职业/技能限制配置化。
6. 商店/市场/经济规则配置化。
7. 宗门/社交/排行榜/记录展示派生。
8. GM 配置中心 schema、校验、发布、缓存失效。

## 11. 推荐第一条最小闭环重构链路

推荐从：

```text
物品 -> 来源/用途 -> 图鉴/详情 -> 前端展示
```

原因：

- 当前已有 `ItemCatalogSourceService` 和 `/api/items/catalog`，具备试点基础。
- 可以覆盖物品、掉落、任务、商店、合成、图鉴、前端 meta。
- 不需要第一步就改战斗核心、玩家核心状态或地图主流程。
- 能验证“统一来源系统”和“前端数据驱动展示”的关键目标。
- 后续可自然扩展到地图、怪物、任务和 GM 配置中心。

## 12. 阶段 1 结论

当前项目已经有部分配置化基础，例如 `game_config`、`realm_template`、`rarity_config`、`recipe_input/output`、`npc_skill`、`skill_effect`、`map_node_*_tag`，但整体仍处于“配置表、JSON、Java 硬编码、前端字典并存”的混合状态。

下一阶段不应直接动代码，应先输出完整的新领域模型、配置模型、关系模型、来源聚合、图鉴动态系统、规则系统、接口设计、迁移方案和兼容策略。
