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

- 角色页展示装备槽。
- 背包装备支持对比：
  - 当前装备
  - 新装备
  - 战力变化
- 稀有装备增加明显标签。

### 验收

- 穿戴装备后角色属性和战力变化。
- 自动穿戴能选择战力更高装备。
- 已穿戴装备不能误卖。
- 战斗使用的是最新战力属性。

---

## 阶段 V3-4：功法系统

### 目标

功法不再只是技能按钮，而是角色路线和收益差异的来源。

### 后端任务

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

- 学习功法后出现在功法列表。
- 装配主动功法后战斗页技能变化。
- 装配被动功法后修炼速率变化。
- 升级功法后效果增强。

---

## 阶段 V3-5：秘境 / 游历事件选择

### 目标

把“探索地图”升级成真正的选择玩法。

### 后端任务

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

- 角色页展示当前称号。
- 新增成就/称号页或角色页 Tab。
- 世界纪事中重要成就可点击查看。

### 验收

- 完成指定行为后成就进度增加。
- 成就完成后发放称号或奖励。
- 装配称号后角色页展示。
- 稀有称号有明显标识。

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

- 新增 `/sect` 页面。
- 宗门页展示：
  - 当前宗门
  - 成员
  - 贡献
  - 宗门任务
  - 宗门商店

### 验收

- 玩家能创建和加入宗门。
- 宗门任务能获得贡献。
- 贡献可在宗门商店兑换物品。
- 宗门资金随贡献增长。

---

## 阶段 V3-9：排行榜与战报记录

### 目标

让玩家能比较、复盘、炫耀。

### 后端任务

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

- 新增 `/records`。
- 新增 `/rankings`。
- 战报详情展示回合、技能、奖励。
- 探索记录展示选择链和结果。

### 验收

- 至少 4 个排行榜可查询。
- 战斗结束后能在战报看到。
- 探索完成后能在记录看到。
- 排行榜显示昵称、境界、战力和更新时间。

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

先不做完整后台，但必须做到：

- 资源从数据库读取。
- 初始资源可通过 SQL seed 导入。
- 服务层不依赖写死 ID。
- 资源有启用/停用字段。

### 前端任务

- 暂不做完整 GM 后台。
- 预留 `/admin/resources` 页面入口。
- 普通游戏页面读取资源展示，不写死资源名。

### 验收

- 新增一条丹药资源后，不改 Java 代码即可在背包中展示和使用。
- 新增一条秘境资源后，不改前端代码即可出现在探索列表。
- 禁用资源后不会进入掉落或列表。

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
