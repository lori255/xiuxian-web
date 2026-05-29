# 修仙 Web 游戏 V3 开发计划

> 目标：从“Web 版修仙 MVP”升级为“有目标、有选择、有掉落、有资产、有世界事件”的可持续文字修仙游戏。

本计划参考 `/home/code/workspace/dao/xiuxian-qqbot-plugin` 的玩法结构，只吸收通用玩法和系统设计，不照搬具体文案、命令、资源 ID 或专有设定。

---

## 一、V3 核心判断

当前 Web 版已经具备技术闭环：

- 注册 / 登录
- 角色查询
- 离线修炼
- 突破
- NPC 战斗
- WebSocket 战斗推送
- 基础控制台和战斗页

但还不是一个“能留住人的游戏”。主要问题：

- 玩家不知道每天该做什么。
- 探索只是地图列表，没有选择、风险、后果。
- 战斗没有真正产出资产。
- 背包、丹药、装备、功法没有闭环。
- 世界不会变化，缺少“今天发生了什么”。
- 没有稀有掉落、称号、首通、公告等炫耀内容。

V3 的第一原则：

> 先做可玩闭环，再做更多页面；先做玩家能感知的选择和成长，再做后台复杂运营。

---

## 二、V3 目标闭环

V3 必须形成这个循环：

```text
登录
  -> 查看今日目标和推荐行动
  -> 选择地图/秘境探索
  -> 出现 2-3 个事件选择
  -> 触发采集 / 战斗 / 奇遇 / 商人 / Buff
  -> 获得掉落、修为、灵石、称号进度
  -> 背包使用丹药、穿戴装备、学习功法
  -> 战力和修炼效率提升
  -> 突破境界
  -> 解锁更高区域、秘境和目标
```

V3 完成后，玩家应至少有三类持续目标：

- 今日目标：完成探索、战斗、服丹、突破准备。
- 成长目标：提升战力、升级功法、穿戴装备。
- 收集目标：稀有装备、丹药、称号、秘境首通。

---

## 三、开发阶段

## 阶段 V3-1：目标系统与状态中心

### 目标

让玩家打开首页就知道下一步该做什么。

### 后端任务

- 新增 `daily_task_template` 表：
  - `id`
  - `code`
  - `name`
  - `task_type`
  - `target_count`
  - `reward_json`
  - `enabled`
- 新增 `player_daily_task` 表：
  - `player_id`
  - `task_code`
  - `progress`
  - `claimed`
  - `task_date`
- 新增 `player_action_log` 表，用于统计今日行为：
  - `EXPLORE`
  - `BATTLE`
  - `USE_PILL`
  - `BREAKTHROUGH`
  - `LEARN_SKILL`
  - `EQUIP_ITEM`
- 新增接口：
  - `GET /api/goals/today`
  - `POST /api/goals/{taskCode}/claim`
  - `GET /api/goals/recommendations`
- 首页推荐规则：
  - 可突破 -> 推荐突破
  - 背包有可用丹药 -> 推荐服丹
  - 有未领取任务 -> 推荐领取
  - 当前战力适合某区域 -> 推荐探索
  - 当前装备槽为空 -> 推荐装备

### 前端任务

- 主控台新增：
  - 今日目标
  - 下一步推荐
  - 境界目标缺口
  - 今日世界状态摘要
- 每个目标有明确按钮：
  - 去探索
  - 去战斗
  - 领取奖励
  - 打开背包
  - 准备突破

### 验收

- 新账号登录后首页至少显示 3 个今日目标。
- 完成一次战斗后，战斗类任务进度增加。
- 任务完成后能领取奖励，奖励进入角色或背包。
- 刷新页面后进度仍然正确。

---

## 阶段 V3-2：背包、物品与奖励引擎

### 目标

所有玩法产出都进入统一奖励系统，玩家能看见和使用资产。

### 后端任务

当前进度：

- `完成第一版`：装备复用 `item_template` / `player_item`，新增 `player_equipment` 记录穿戴槽位。
- `完成第一版`：新增 `POST /api/inventory/equip`、`POST /api/inventory/unequip`。
- `完成第一版`：装备属性从 `effect_json` 强解析，支持气血、灵力、攻击、防御加成。
- `完成第一版`：`/api/player/me` 返回有效属性、战力评分和已穿戴装备。
- `完成第一版`：NPC 挑战推荐、木人阁推演、开战初始属性使用装备后的有效属性。
- `完成第一版`：新增铁木剑、青藤法袍、雾玉护符，并接入 NPC 掉落和每日战斗奖励。
- `完成第一版`：新增 `database/migrations/20260529_add_equipment_system.sql` 用于现有库升级。
- `完成第一版`：新增 `POST /api/inventory/auto-equip`，按装备属性评分自动替换更强槽位装备。
- `完成第一版`：新增 `POST /api/inventory/sell`，只出售背包内装备副本并返还灵石，不删除已穿戴槽位。
- `完成第一版`：新增独立 `/api/equipment`、`/equip`、`/unequip`、`/auto-equip`、`/sell` 兼容接口，复用现有装备服务逻辑。
- `完成第一版`：装备实例支持等级、词缀、强化消耗与属性重算，新增 `/api/inventory/upgrade` 和 `/api/equipment/upgrade`，角色页展示等级、词缀与强化入口。

新增表：

```sql
item_template(
  id,
  code,
  name,
  item_type,
  rarity,
  realm_required,
  effect_json,
  source_text,
  description,
  enabled
)

player_item(
  id,
  player_id,
  item_template_id,
  quantity,
  bind_status,
  created_at,
  updated_at
)

reward_record(
  id,
  player_id,
  source_type,
  source_id,
  reward_json,
  created_at
)
```

新增服务：

- `RewardService`
  - `grant(playerId, rewardTable, source)`
  - 支持修为、灵石、物品、称号进度。
- `InventoryService`
  - 背包查询
  - 使用物品
  - 消耗物品
  - 堆叠物品
- `EffectEngine`
  - `ADD_EXP`
  - `ADD_SPIRIT_STONE`
  - `HEAL_HP`
  - `RESTORE_MP`
  - `ADD_TEMP_BUFF`
  - `ADD_BREAKTHROUGH_RATE`

新增接口：

- `GET /api/inventory`
- `GET /api/items/{itemId}`
- `POST /api/inventory/use`
- `GET /api/rewards/recent`

### 前端任务

- 新增 `/inventory` 背包页。
- 背包支持分类：
  - 全部
  - 丹药
  - 材料
  - 装备
  - 功法残页
- 物品详情显示：
  - 名称
  - 品质
  - 来源
  - 效果摘要
  - 使用按钮

### 验收

- 战斗胜利能通过 `RewardService` 发放掉落。
- 背包刷新后仍能看到掉落。
- 服用恢复丹能改变 HP/MP。
- 使用突破丹后突破成功率有变化。
- 所有奖励写入 `reward_record`。

---

## 阶段 V3-3：装备系统与战力评分

### 目标

让玩家获得“可炫耀、可替换、可比较”的资产。

### 后端任务

当前进度：

- `完成第一版`：新增 `world_chronicle` 表、实体、Mapper、`GET /api/world/chronicle`。
- `完成第一版`：突破成功/失败写入世界纪事，包含境界变化 payload。
- `完成第一版`：探索结算成功/失败写入世界纪事，包含事件、选择、风险和奖励摘要 payload。
- `完成第一版`：NPC 战斗胜负写入世界纪事，包含对手、回合、伤害和奖励摘要 payload。
- `完成第一版`：新增 `world_state_template` / `world_state_daily` 表、实体、Mapper 和种子数据。
- `完成第一版`：新增 `GET /api/world/today`，当天无状态时按模板权重生成并写入纪事。
- `完成第一版`：世界状态 modifier 已影响闭关修炼收益倍率。
- `完成第一版`：世界状态 modifier 已影响探索和 NPC 战斗的修为、灵石奖励倍率，奖励记录写入放大后的结果。
- `完成第一版`：管理员刷新接口、世界状态影响探索概率和稀有掉落概率已在 V3-6 闭环。

新增表：

```sql
equipment_template(
  id,
  code,
  name,
  slot,
  rarity,
  realm_required,
  base_attr_json,
  affix_json,
  sell_price,
  source_text,
  enabled
)

player_equipment(
  id,
  player_id,
  equipment_template_id,
  level,
  attr_json,
  equipped,
  locked,
  created_at
)
```

装备槽：

- 武器
- 防具
- 饰品
- 法宝

新增服务：

- `EquipmentService`
  - 穿戴
  - 卸下
  - 自动穿戴
  - 出售未穿戴装备
  - 计算装备属性
- `PowerService`
  - 基础属性
  - 装备属性
  - 功法属性
  - Buff 属性
  - 统一计算战力

新增接口：

- `GET /api/equipment`
- `POST /api/equipment/equip`
- `POST /api/equipment/unequip`
- `POST /api/equipment/auto-equip`
- `POST /api/equipment/sell`

### 前端任务

当前进度：

- `完成第一版`：角色页展示真实装备槽、装备加成、战力，并支持卸下。
- `完成第一版`：背包页支持装备分类、装备效果解析和穿戴按钮。
- `完成第一版`：背包页新增自动穿戴入口和装备出售按钮，闭关中禁用。
- `完成第一版`：背包页装备卡展示当前同槽装备对比、评分变化和属性差值。
- `完成第一版`：装备出售增加确认弹窗，堆叠装备明确单次只出售 1 件，避免误批量出售。

- 角色页展示装备槽。
- 背包装备支持对比：
  - 当前装备
  - 新装备
  - 战力变化
- 稀有装备增加明显标签。

### 验收

- 穿戴装备后角色属性和战力变化。`通过第一版：角色响应和前端展示已接入`
- 自动穿戴能选择战力更高装备。
- 已穿戴装备不能误卖。
- 战斗使用的是最新战力属性。`通过第一版：战斗开局、木人阁、NPC 推荐使用有效属性`

---

## 阶段 V3-4：功法系统

### 目标

功法不再只是技能按钮，而是角色路线和收益差异的来源。

### 后端任务

当前进度：

- `完成第一版`：沿用 `skill` / `player_skill` 表，支持功法类型、路线、五行、境界要求、被动效果和升级消耗配置。
- `完成第一版`：新增标准 `/api/skills`、`/learn`、`/equip`、`/unequip`、`/upgrade` 接口，同时保留 `/api/player/skills/*` 兼容路径。
- `完成第一版`：功法目录返回已学、已装配、等级、学习/升级消耗、当前效果和下级效果。
- `完成第一版`：被动功法已进入有效属性、战力评分和闭关修炼收益计算。
- `完成第一版`：主动功法进入战斗技能栏，战斗页显示灵力消耗、冷却、元素和效果。
- `完成第一版`：学习和升级功法会记录 `LEARN_SKILL` 行为，新增每日功法目标 `DAILY_SKILL_1` 并提供 Flyway 迁移 `V4__skill_daily_task.sql`。

调整 / 新增：

```sql
skill_template(
  id,
  code,
  name,
  skill_type,
  path_type,
  element,
  realm_required,
  active_effect_json,
  passive_effect_json,
  upgrade_cost_json,
  enabled
)

player_skill(
  player_id,
  skill_template_id,
  level,
  exp,
  equipped,
  slot
)
```

功法类型：

- 攻击
- 防御
- 恢复
- 身法
- 吐纳
- 炼体

新增接口：

- `GET /api/skills`
- `POST /api/skills/learn`
- `POST /api/skills/equip`
- `POST /api/skills/upgrade`

规则：

- 被动功法影响修炼效率、战力或突破成功率。
- 主动功法进入战斗技能栏。
- 升级功法消耗修为、灵石、残页或材料。

### 前端任务

当前进度：

- `完成第一版`：角色页展示功法区域，支持学习、装配、卸下和升级。
- `完成第一版`：新增独立 `/skills` 功法页和侧边栏入口。
- `完成第一版`：功法页展示总览、已装配功法、分类筛选、境界要求、学习/升级消耗、禁用原因和升级收益。
- `完成第一版`：战斗页技能按钮显示消耗、冷却、元素、效果和禁用原因。

- 角色页增加功法区域：
  - 已学
  - 可学习
  - 已装配
  - 升级收益
- 战斗页技能按钮显示：
  - 消耗
  - 冷却
  - 元素
  - 功法等级

### 验收

- 学习功法后出现在功法列表。`通过第一版：/skills 和角色页均使用功法目录接口`
- 装配主动功法后战斗页技能变化。`通过第一版：战斗页只展示已装配主动功法`
- 装配被动功法后修炼速率变化。`通过第一版：被动功法进入 effectiveStats / cultivationSkillRatePercent`
- 升级功法后效果增强。`通过第一版：响应返回 current / next effect summary，升级后等级与效果重算`
- 学习或升级功法能推进今日目标。`通过第一版：LEARN_SKILL 行为和 DAILY_SKILL_1 种子已接入`
- `已验证`：`npm run build` 通过。
- `已验证`：`JAVA_HOME=../.tools/jdk ../.tools/maven/bin/mvn test` 通过，108 个后端测试成功。

---

## 阶段 V3-5：秘境 / 游历事件选择

### 目标

把“探索地图”升级成真正的选择玩法。

### 后端任务

当前进度：

- `完成第一版`：新增 `achievement_template` / `player_achievement` / `title_template` / `player_title` 表到主 schema，并提供 `database/migrations/20260529_add_achievement_title_system.sql` 用于现有库升级。
- `完成第一版`：新增初探、战斗、服丹、突破 4 个成就和对应称号种子。
- `完成第一版`：`GET /api/achievements`、`GET /api/titles`、`POST /api/titles/equip` 已接入，成就由现有 `GoalService.recordAction` 行为流推进。
- `完成第一版`：成就完成后发放奖励、授予称号并写入世界纪事。
- `完成第一版`：已装配称号的 `attr_json` 进入角色有效属性和战力计算。
- `完成第一版`：新增功法研习、装备穿戴、装备强化、宗门贡献 4 类可真实推进成就和称号，并提供 Flyway 迁移 `V6__achievement_expansion.sql`。
- `完成第一版`：成就条件支持按行为 `detailJson` 精确匹配，新增隐藏奇遇、上古遗迹探索完成、稀有探索奖励 3 类数据驱动成就。

新增表：

```sql
secret_realm(
  id,
  code,
  name,
  realm_required,
  recommended_power,
  entry_cost_json,
  step_count,
  event_pool_json,
  drop_table_json,
  enabled
)

exploration_run(
  id,
  player_id,
  secret_realm_id,
  current_step,
  status,
  rewards_json,
  created_at,
  updated_at
)

exploration_event(
  id,
  code,
  name,
  event_type,
  scene_text,
  choices_json,
  reward_json,
  risk_json,
  next_event_json,
  rarity,
  enabled
)
```

事件类型：

- 采集
- 战斗
- 商人
- 陷阱
- 奇遇
- 隐藏事件
- 休整

选择结构：

```json
{
  "text": "稳妥探索",
  "risk": 0.2,
  "rewardMultiplier": 0.8,
  "nextEventChance": 0.1,
  "battleChance": 0.2
}
```

新增接口：

- `GET /api/exploration/realms`
- `POST /api/exploration/start`
- `POST /api/exploration/{runId}/choose`
- `POST /api/exploration/{runId}/leave`
- `GET /api/exploration/history`

### 前端任务

- 新增 `/explore` 页面。
- 区域/秘境列表展示：
  - 推荐境界
  - 推荐战力
  - 门票
  - 可能掉落
  - 风险
- 事件结果页展示：
  - 场景
  - 选项
  - 风险
  - 奖励
  - 后续按钮

### 验收

- 玩家能进入秘境。
- 每一步至少出现 2 个选择。
- 选择会影响收益或风险。
- 有概率触发战斗。
- 完成或离开后奖励结算。
- 事件记录可查询。

---

## 阶段 V3-6：世界事件与公告纪事

### 目标

让游戏世界每天有变化，让玩家感到“今天不一样”。

### 后端任务

当前进度：

- `完成第一版`：新增 `world_chronicle` 表、实体、Mapper、`GET /api/world/chronicle`。
- `完成第一版`：突破成功/失败写入世界纪事，包含境界变化 payload。
- `完成第一版`：探索结算成功/失败写入世界纪事，包含事件、选择、风险和奖励摘要 payload。
- `完成第一版`：NPC 战斗胜负写入世界纪事，包含对手、回合、伤害和奖励摘要 payload。
- `完成第一版`：新增 `world_state_template` / `world_state_daily` 表、实体、Mapper 和种子数据。
- `完成第一版`：新增 `GET /api/world/today`，当天无状态时按模板权重生成并写入纪事。
- `完成第一版`：新增 `POST /api/world/refresh-today`，管理员可触发刷新当天 GLOBAL 天象，刷新后写入世界纪事。
- `完成第一版`：世界状态 modifier 已影响闭关修炼收益倍率。
- `完成第一版`：世界状态 modifier 已影响探索和 NPC 战斗的修为、灵石奖励倍率，奖励记录写入放大后的结果。
- `完成第一版`：世界状态 modifier 已影响探索选项实际风险和 NPC 非灵石物品掉落概率。
- `完成第一版`：新增 `database/migrations/20260529_update_world_state_probability_modifiers.sql`，用于给既有天象补齐探索风险与稀有掉落倍率。
- `完成第一版`：新增 `player.role`、`ADMIN` 校验和 403 响应，纪事页仅管理员显示刷新入口。

新增表：

```sql
world_state_template(
  id,
  code,
  name,
  summary,
  modifier_json,
  weight,
  enabled
)

world_state_daily(
  id,
  state_date,
  group_scope,
  state_code,
  generated_at
)

world_chronicle(
  id,
  event_type,
  player_id,
  title,
  content,
  payload_json,
  created_at
)
```

世界状态例子：

- 灵气潮汐：修炼收益提升。
- 妖兽异动：战斗奖励提升。
- 坊市开市：商人事件概率提升。
- 古碑生辉：隐藏奇遇概率提升。
- 宗门悬赏：宗门任务奖励提升。

新增接口：

- `GET /api/world/today`
- `GET /api/world/chronicle`
- `POST /api/world/refresh-today`，管理员用。

### 前端任务

当前进度：

- `完成第一版`：新增 `/chronicle` 世界纪事页和侧边栏入口。
- `完成第一版`：纪事页支持事件类型筛选、时间线展示、正文和 payload 摘要。
- `完成第一版`：纪事页展示今日天象和三类倍率，并提供“刷新今日天象”入口。
- `完成第一版`：主控台和纪事页展示探索风险、稀有掉落两类概率 modifier。
- `完成第一版`：主控台展示今日世界状态、摘要和闭关/战斗/探索倍率。
- `完成第一版`：主控台“最近事件”展示最近世界纪事摘要，并提供完整纪事入口。

- 主控台显示今日世界状态。
- 新增世界纪事列表。
- 重要事件写入公告流：
  - 突破成功
  - 稀有掉落
  - 隐藏奇遇
  - Boss 首通
  - 宗门成就

### 验收

- 每天能生成一个世界状态。
- 世界状态能影响收益或事件概率。
- 稀有事件能写入纪事。
- 主控台能看到今日变化和最近纪事。

---

## 阶段 V3-7：称号、成就与炫耀资产

### 目标

给玩家长期收集和展示目标。

### 后端任务

当前进度：

- `完成第一版`：新增 `sect` / `sect_member` / `sect_task_template` / `sect_shop_item` 表到主 schema，并提供 `database/migrations/20260529_add_sect_system.sql` 用于现有库升级。
- `完成第一版`：新增宗门任务和宗门商店种子数据，SeedDataValidationTest 校验任务与商店物品引用。
- `完成第一版`：新增 `GET /api/sects`、`POST /api/sects`、`POST /api/sects/{sectId}/join`、`POST /api/sects/leave`、`GET /api/sects/me`。
- `完成第一版`：新增 `GET /api/sects/tasks`、`POST /api/sects/tasks/{taskCode}/complete`，任务会发放奖励、增加个人贡献并增加宗门资金。
- `完成第一版`：新增 `GET /api/sects/shop`、`POST /api/sects/shop/buy`，可用个人贡献兑换宗门商店物品；同时保留 `/shop/{shopItemId}/buy` 兼容路径。

新增表：

```sql
achievement_template(
  id,
  code,
  name,
  achievement_type,
  condition_json,
  reward_json,
  title_code,
  enabled
)

player_achievement(
  player_id,
  achievement_code,
  progress,
  completed,
  completed_at
)

title_template(
  id,
  code,
  name,
  rarity,
  attr_json,
  source_text,
  enabled
)

player_title(
  player_id,
  title_code,
  equipped,
  acquired_at
)
```

成就类型：

- 战斗胜场
- 秘境完成
- 稀有掉落
- 隐藏奇遇
- 境界突破
- 宗门贡献

接口：

- `GET /api/achievements`
- `POST /api/titles/equip`

### 前端任务

当前进度：

- `完成第一版`：角色页展示当前装配称号、称号属性、成就进度和奖励摘要。
- `完成第一版`：角色页展示所有称号的获得/装配状态、品质标签，并支持装配已获得称号。
- `完成第一版`：新增 `/achievements` 独立成就称号页和侧边栏入口，支持成就分类、进度详情、奖励摘要、称号库和称号装配。
- `完成第一版`：世界纪事中的 `ACHIEVEMENT` 事件解析 payload，并提供跳转到对应成就详情的入口。

- 角色页展示当前称号。
- 新增成就/称号页或角色页 Tab。
- 世界纪事中重要成就可点击查看。

### 验收

- 完成指定行为后成就进度增加。
- 成就完成后发放称号或奖励。
- 装配称号后角色页展示。
- 稀有称号有明显标识。
- 独立成就页可查看成就和称号详情。`通过第一版：/achievements 已接入`
- 世界纪事中重要成就可点击查看。`通过第一版：ACHIEVEMENT 纪事跳转 /achievements?achievement=code`
- `已验证`：`npm run build` 通过。

---

## 阶段 V3-8：宗门基础闭环

### 目标

先做轻量宗门，不做复杂宗门战。

### 后端任务

新增表：

```sql
sect(
  id,
  name,
  level,
  fund,
  notice,
  owner_player_id,
  created_at
)

sect_member(
  sect_id,
  player_id,
  role,
  contribution,
  joined_at
)

sect_task_template(
  id,
  code,
  name,
  task_type,
  cost_json,
  reward_json,
  contribution,
  enabled
)

sect_shop_item(
  id,
  sect_level_required,
  item_template_id,
  cost_contribution,
  weekly_limit,
  enabled
)
```

接口：

- `GET /api/sects`
- `POST /api/sects`
- `POST /api/sects/{sectId}/join`
- `POST /api/sects/leave`
- `GET /api/sects/me`
- `GET /api/sects/tasks`
- `POST /api/sects/tasks/{taskCode}/complete`
- `GET /api/sects/shop`
- `POST /api/sects/shop/buy`

### 前端任务

- `完成第一版`：新增 `/sect` 页面和侧边栏入口。
- `完成第一版`：宗门页支持创建、加入、退出、任务完成、商店兑换，并展示宗门资金、成员和个人贡献。

- 新增 `/sect` 页面。
- 宗门页展示：
  - 当前宗门
  - 成员
  - 贡献
  - 宗门任务
  - 宗门商店

### 验收

- 玩家能创建和加入宗门。`通过第一版：接口和 /sect 页面已接入`
- 宗门任务能获得贡献。`通过第一版：SectService.completeTask 增加 sect_member.contribution`
- 贡献可在宗门商店兑换物品。`通过第一版：SectService.buyShopItem 扣贡献并发放物品`
- 宗门资金随贡献增长。`通过第一版：完成宗门任务时 sect.fund 同步增加`

---

## 阶段 V3-9：排行榜与战报记录

### 目标

让玩家能比较、复盘、炫耀。

### 后端任务

当前进度：

- `完成第一版`：新增 `GET /api/rankings/{type}`。
- `完成第一版`：支持 `power` 战力榜、`realm` 境界榜、`wealth` 财富榜、`exp` 修为榜、`battle` 战斗榜、`explore` 秘境榜、`sect` 宗门贡献榜。
- `完成第一版`：排行榜返回昵称、境界、战力、修为、灵石和更新时间，并使用 Redis 缓存 60 秒。
- `完成第一版`：新增 `GET /api/battle/history`、`GET /api/exploration/history`、`GET /api/rewards/history`。
- `完成第一版`：排行榜前端支持 7 类榜单切换，并展示榜单指标值。
- `完成第一版`：奖励发放、服丹、装备穿卸/出售、功法学习/装配/升级、闭关结算、突破、战斗记录、探索结算、宗门贡献变化会主动失效相关排行榜缓存；Redis 失败时仍由 60 秒 TTL 兜底。
- `完成第一版`：`/records` 新增战报详情、探索详情和奖励记录视图，复用历史接口展示最近 50 条记录。

排行榜类型：

- 战力榜
- 境界榜
- 财富榜
- 战斗榜
- 秘境榜
- 宗门贡献榜

接口：

- `GET /api/rankings/{type}`
- `GET /api/battle/history`
- `GET /api/exploration/history`
- `GET /api/rewards/history`

缓存：

- Redis 缓存排行榜 60 秒。
- 重大资源变动可主动失效。

### 前端任务

当前进度：

- `完成`：已有 `/records` 时间线页。
- `完成第一版`：新增 `/rankings` 页面和侧边栏入口。
- `完成第一版`：战报和探索记录已通过时间线、历史接口和 `/records` 详情视图返回。

- 新增 `/records`。
- 新增 `/rankings`。
- 战报详情展示回合、技能、奖励。
- 探索记录展示选择链和结果。

### 验收

- 至少 4 个排行榜可查询。`通过第一版：当前 7 类排行榜已接入`
- 战斗结束后能在战报看到。`通过第一版：时间线 + /api/battle/history`
- 探索完成后能在记录看到。`通过第一版：时间线 + /api/exploration/history`
- 战报详情展示回合、技能、奖励。`通过第一版：/records 战报详情展示 battleLogJson；奖励通过奖励记录视图展示`
- 探索记录展示选择链和结果。`通过第一版：/records 探索详情展示 selectedChoice 和 resultJson`
- 排行榜显示昵称、境界、战力和更新时间。`通过第一版：指标榜额外展示胜场/探索/贡献`
- 重大资源变动可主动失效。`通过第一版：关键服务路径调用 RankingService.evict / evictAll`
- `已验证`：`npm run build` 通过。
- `已验证`：`JAVA_HOME=../.tools/jdk ../.tools/maven/bin/mvn test` 通过，108 个后端测试成功。

---

## 阶段 V3-10：数据驱动资源与后台预留

### 目标

为后续持续加内容打基础，避免每加一个丹药/装备/秘境都改代码。

### 后端任务

新增统一资源表：

```sql
game_resource(
  id,
  resource_type,
  resource_code,
  content_json,
  version,
  enabled,
  updated_by,
  created_at,
  updated_at
)
```

资源类型：

- realms
- items
- equipment
- skills
- secretRealms
- explorationEvents
- npcTemplates
- dailyTasks
- worldStates
- achievements
- titles
- sectTasks
- shopItems

新增接口：

- `GET /api/admin/resources/types`
- `GET /api/admin/resources/{type}`
- `POST /api/admin/resources/{type}`
- `PUT /api/admin/resources/{type}/{code}`
- `POST /api/admin/resources/reload`
- `完成第一版：已实现管理员资源接口 GET /types、GET /{type}、POST /{type}、PUT /{type}/{code} 和 POST /reload；从现有数据库模板表汇总物品、功法、区域、探索事件、NPC、每日目标、天象、成就、称号、宗门任务、宗门商店、长期派遣、设施和设施派遣；通用写入仅开放有自然 code 的模板资源，无 code 的商店/关联表保持只读`

先不做完整后台，但必须做到：

- 资源从数据库读取。
- 初始资源可通过 SQL seed 导入。
- 服务层不依赖写死 ID。
- 资源有启用/停用字段。

### 前端任务

- 暂不做完整 GM 后台。
- 预留 `/admin/resources` 页面入口。
- 普通游戏页面读取资源展示，不写死资源名。
- `完成第一版：新增 /admin/resources 只读资源目录页，管理员导航显示入口，可查看类型数量、启用数量和资源摘要`

### 验收

- 新增一条丹药资源后，不改 Java 代码即可在背包中展示和使用。
- 新增一条秘境资源后，不改前端代码即可出现在探索列表。
- 禁用资源后不会进入掉落或列表。
- `通过第一版：资源目录接口和页面已接入现有数据库模板表；reload 已接入，动态编辑接口已提供基础 POST/PUT，统一 game_resource 表和完整 GM 表单留待后台阶段`

---

## 四、V3 推荐实施顺序

不要按系统体量从大到小做，按“玩家能感知”排序：

1. 奖励引擎 + 背包
2. 探索事件选择
3. 今日目标
4. 装备与战力
5. 功法学习/装配/升级
6. 世界事件与纪事
7. 称号成就
8. 宗门基础
9. 排行榜与记录
10. 动态资源后台预留

原因：

- 没有奖励和背包，探索/战斗没有意义。
- 没有探索选择，游戏仍然像点按钮报表。
- 没有目标，玩家不知道为什么要回来。
- 装备、功法、称号是后续所有玩法的资产承载。

---

## 五、前端页面规划

V3 页面应至少包含：

```text
/login              登录/创建角色
/                   状态中心
/explore            秘境/游历
/battle/:roomId     战斗房间
/character          角色详情
/inventory          背包/装备
/skills             功法
/sect               宗门
/rankings           排行榜
/records            战报/探索记录
```

### 状态中心

必须展示：

- 今日目标
- 下一步推荐
- 当前世界事件
- 离线收益
- 境界目标
- 最近纪事

### 探索页

必须展示：

- 可进入秘境
- 推荐战力
- 可能掉落
- 当前事件
- 选择按钮
- 风险提示
- 已获得奖励

### 背包页

必须展示：

- 物品分类
- 品质
- 数量
- 来源
- 效果摘要
- 使用/穿戴/出售按钮

### 战斗页

必须展示：

- 双方 HP/MP
- Buff
- 冷却
- 技能效果
- 回合日志
- 战斗奖励

---

## 六、内容首批种子

V3 至少准备这些内容：

### 每日目标

- 游历 3 次
- 完成 1 次秘境
- 战斗 2 次
- 服用 1 枚丹药
- 学习或升级 1 次功法
- 穿戴 1 件装备
- 尝试 1 次突破

### 丹药

- 小还丹：恢复 HP
- 聚气丹：恢复 MP
- 凝神丹：增加修炼收益 Buff
- 护脉丹：增加突破成功率
- 清心丹：移除内伤/心魔类负面状态

### 装备

- 青锋剑：武器，攻击
- 布甲：防具，防御
- 聚灵佩：饰品，修炼收益
- 护心镜：法宝，突破失败减损

品质：

- 凡品
- 良品
- 上品
- 极品

### 功法

- 青木吐纳诀：修炼收益
- 烈火剑诀：攻击技能
- 水幕护身法：防御 Buff
- 轻身诀：速度 / 闪避
- 锻体诀：HP / 防御

### 秘境

- 外门药坡：低风险采集
- 迷雾林：普通战斗和草药
- 废弃矿洞：装备材料
- 古修洞府：隐藏奇遇
- 宗门试炼地：宗门贡献

### 事件

- 发现灵草
- 妖兽伏击
- 破损阵盘
- 临时商人
- 洞府残图
- 受伤修士
- 岔路选择
- 隐藏石碑

---

## 七、测试计划

### 后端测试

- `RewardServiceTest`
- `InventoryServiceTest`
- `EquipmentServiceTest`
- `SkillServiceTest`
- `ExplorationServiceTest`
- `DailyGoalServiceTest`
- `WorldStateServiceTest`
- `AchievementServiceTest`

### 集成测试

必须覆盖：

```text
注册
  -> 查看目标
  -> 进入探索
  -> 做选择
  -> 获得奖励
  -> 背包查看
  -> 使用丹药
  -> 穿戴装备
  -> 学习功法
  -> 战斗
  -> 领取每日目标
```

### 前端测试

- 首页能显示目标和推荐操作。
- 探索页能完成一次事件选择。
- 背包页能使用物品。
- 战斗页日志不会撑破布局。
- 移动端不溢出。

---

## 八、完成定义

V3 完成不是“接口都有”，而是必须证明以下玩家路径可运行：

1. 新玩家注册后，首页显示今日目标和下一步推荐。
2. 玩家进入探索，看到至少 2 个选择。
3. 玩家选择后获得结果，可能触发战斗或奖励。
4. 战斗或探索奖励进入背包。
5. 玩家能使用丹药或穿戴装备。
6. 属性、战力或修炼效率随资产变化。
7. 玩家能学习/装配/升级功法。
8. 今日目标进度随行为推进，并能领取奖励。
9. 稀有事件、突破或稀有掉落能写入世界纪事。
10. 刷新页面后所有进度和资产仍然存在。

只有以上 10 条都通过自动化或手工验收，V3 才算完成。

---

## 九、外部攻略吸收原则

已根据用户提供的外部修仙攻略整理融合建议：

- 详见 `artifacts/current/external_guide_integration.md`

核心结论：

- 立即吸收：丹毒、丹药境界限制、世界事件、长时间任务、木人阁。
- 中期吸收：洞府/灵田、装备绑定耐久、宗门贡献、宗门商店、交易税。
- 后期吸收：拍卖、宗门外交、组队副本、高阶法宝链。
- 暂不吸收：股市、强死亡惩罚、夺舍奴役类玩家控制玩法。

V3.1 推荐调整为：

```text
丹毒 / 状态效果
  -> 世界事件
  -> 探索记录
  -> 奖励记录前端
  -> 更多探索事件和掉落
```

原则：

- 不照搬 QQ 群命令体系。
- 不一次性做大而全宗门。
- 先增强当前已上线闭环，再扩展经济和社交。
