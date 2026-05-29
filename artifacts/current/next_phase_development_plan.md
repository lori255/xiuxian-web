# 下一阶段开发计划：玩法深度与系统稳固

> 视角：以修仙游戏深度玩家和系统架构师双重身份审视当前项目。  
> 结论：当前版本已经有“能玩”的雏形，但还不能继续无约束叠功能。下一阶段必须先修核心规则漏洞、统一玩法建模，再扩展装备、宗门、市场等长期系统。

---

## 一、总体判断

当前项目已经完成了第一批 V3 闭环：

- 登录、角色、离线修炼、突破
- NPC 战斗、WebSocket 战斗推送
- 今日目标
- 探索事件
- 背包、丹药、材料
- 统一奖励记录

这让项目从“技术 Demo”进入了“可交互原型”。但从深度玩家视角看，它还缺少长期目标、策略深度、资源稀缺和风险约束；从架构视角看，核心规则散落在服务代码里，缺少会话、幂等、状态效果、数据校验和领域事件。

下一阶段目标不是继续堆更多宗门和装备，而是先解决以下核心问题：

```text
防刷
  -> 规则统一
  -> 状态持久
  -> 玩法有代价
  -> 成长有目标
  -> 内容可扩展
```

---

## 二、最高优先级问题

## 1. 探索事件可以被绕过和重复结算

### 现状

`ExplorationService.start` 只随机返回事件，不创建玩家探索会话。  
`ExplorationService.resolve` 只校验 `eventId` 和 `choiceCode` 是否存在，不校验：

- 这个事件是否由该玩家触发。
- 事件是否已经结算过。
- 事件是否过期。
- 玩家是否真的位于该区域。
- 玩家境界是否满足区域要求。
- 玩家是否有探索次数、体力或冷却限制。

### 玩家视角问题

深度玩家会很快发现：只要知道 `eventId` 和 `choiceCode`，就可以绕过“开始探索”，反复请求结算同一个事件来刷奖励。

这会直接摧毁：

- 探索收益平衡
- 今日目标意义
- 背包材料价值
- 后续市场经济

### 架构问题

探索缺少 `exploration_session` 或等价的“玩家行为实例”。当前只有模板，没有运行时状态。

### 下一阶段要求

新增：

- `player_exploration_session`
  - `id`
  - `player_id`
  - `region_id`
  - `event_template_id`
  - `status`
  - `selected_choice`
  - `result_json`
  - `expires_at`
  - `created_at`
  - `resolved_at`

规则：

- `start` 创建 session。
- `resolve` 必须带 `sessionId`，不能直接结算模板。
- session 只能结算一次。
- session 过期后不可结算。
- 探索消耗行动力或冷却。
- 区域必须校验境界门槛。

验收：

- 同一个探索 session 重复 resolve 第二次必须失败。
- 未 start 直接 resolve 必须失败。
- 低境界探索高阶区域必须失败。

---

## 2. 战斗缺少回合规则、并发保护和资源持久化

### 现状

`BattleService` 当前能完成战斗流程，但规则很薄：

- 技能 MP 不足仍可使用，只是 MP 被扣到 0。
- 技能 cooldown 字段存在，但没有生效。
- 回合倒计时只展示，不影响操作。
- 玩家受到的战斗伤害没有回写到 `player.hp/mp`。
- 可以同时开启多个 NPC 战斗房间。
- Redis 房间没有版本号或锁，并发请求可能重复结算奖励。
- Shield Buff 不会随回合衰减。
- NPC 掉落由代码拼字符串 JSON，规则不够稳。

### 当前进展

以上高风险规则已有一轮修复：MP 不足与 cooldown 已由服务端拦截，回合超时会服务端结算，Shield/姿态 Buff 会按回合衰减，战斗结束会回写玩家 HP/MP；房间推进使用 Redis 短锁 + Lua CAS 版本写入，最后一击并发只会结算一次奖励。  
本轮进一步把开启 NPC 战斗改成先创建候选房间、再用 `SETNX battle:active:{playerId}` 原子抢占活跃战斗名额；抢占失败会删除候选房间并返回“已有进行中的战斗”，避免并发开始战斗绕过单房间限制。

### 玩家视角问题

战斗现在更像“连点技能直到结束”，不是策略玩法。  
高级玩家会关心：

- 我为什么选这个技能？
- 我何时防御、何时爆发？
- 我打不过时是否能撤退？
- 战斗损耗是否需要准备丹药？
- 掉落是否值得重复刷？

当前答案都不够明确。

### 架构问题

战斗引擎和奖励、目标、记录耦合在一个服务里。回合状态没有版本控制，未来加入装备、法宝、Buff、宠物后会变得难维护。

### 下一阶段要求

新增或重构：

- `BattleEngine`
  - 只负责计算一回合结果。
- `BattleStateStore`
  - Redis 读写、版本号、锁。
- `BattleRewardResolver`
  - 根据 NPC 掉落表生成奖励。
- `BattleActionValidator`
  - 校验 MP、cooldown、回合时限、房间归属。

规则：

- MP 不足不能释放技能。
- cooldown 生效。
- 防御/护盾有持续回合。
- 玩家战斗结束后回写 HP/MP。
- 同一玩家同一时间只允许一个 ACTIVE NPC 战斗。
- 结算必须幂等，不能重复发奖励。

验收：

- 并发提交两次最后一击，只发一次奖励。
- MP 不足时接口返回业务错误。
- 技能 cooldown 未结束时不可使用。
- 战斗后角色 HP/MP 与战斗结果一致。

---

## 3. 今日目标依赖玩家先打开目标页

### 现状

`GoalService.recordAction` 只更新当天已存在的 `player_daily_task`。  
如果玩家没有先调用 `/api/goals/today` 初始化任务，而是直接去探索或战斗，行为日志会写入，但今日任务不会自动生成，也不会推进进度。

### 玩家视角问题

玩家可能完成了探索或战斗，回到首页却发现目标没有进度。这会让人觉得系统“不认账”。

### 架构问题

目标系统把“查询今日目标”和“初始化今日目标”绑在一起。行为事件没有通过统一领域事件驱动。

### 下一阶段要求

改造：

- `recordAction` 内部必须确保当日任务存在。
- 行为事件要独立成 `PlayerActionService` 或领域事件。
- 目标更新应监听行为事件，而不是由各业务服务手动调用目标服务。

建议：

```text
业务行为完成
  -> publish PlayerActionOccurred
  -> DailyGoalListener 更新目标
  -> AchievementListener 更新成就
  -> ChronicleListener 写世界纪事
```

验收：

- 新玩家直接进战斗页打赢 NPC，再打开首页，今日战斗目标必须已完成。

---

## 4. 奖励和效果系统没有正式 DSL

### 现状

当前大量 JSON 以字符串形式存在：

- `reward_json`
- `effect_json`
- `drop_table_json`
- `choices_json`

但 Java 侧仍有不少配置主要用 `JsonNode` 临时解析，没有完整 schema 校验。  
`RewardService` 已改成发奖前严格解析奖励 DSL：未知字段、非整数数值、负数、非法 `items`、未知物品 code 都会直接报错并回滚。  
战斗胜利奖励已抽到 `BattleRewardResolver`，由 `BattleRewardSpec` / `BattleRewardItem` 统一建模后交给 Jackson 序列化，再进入 `RewardService` 的奖励 DSL 校验和发放流程。

### 玩家视角问题

奖励配置一旦错，玩家可能无感知地少拿东西。  
长期运营时，掉落表、丹药、装备、探索事件会越来越多，这类静默失败会很难排查。

### 架构问题

“配置驱动玩法”的方向是对的，但缺少强类型配置模型和启动时校验。

### 下一阶段要求

新增：

- `RewardTable`
- `RewardItem`
- `EffectDefinition`
- `DropEntry`
- `ExploreChoiceDefinition`

改造：

- 禁止手工拼 JSON。
- 使用 DTO -> ObjectMapper 序列化。
- 启动时或测试时校验所有 seed data。
- 不存在的 item code 必须报错或写入配置错误告警。

验收：

- 数据库中配置一个不存在的 item code，配置校验测试必须失败。
- 奖励记录里的 JSON 必须来自统一模型序列化。

---

## 5. 玩家状态效果缺失，导致丹药、Buff、负面状态都无法深入

### 现状

当前丹药只即时修改 HP/MP/EXP。没有：

- 丹毒
- 临时 Buff
- 探索 Buff
- 战斗 Debuff
- 世界事件加成
- 突破成功率加成

### 玩家视角问题

丹药没有副作用，选择成本太低。  
探索风险只是一点扣血，无法形成“准备、冒险、恢复、再出发”的节奏。

### 下一阶段要求

新增：

- `player_status_effect`
  - `id`
  - `player_id`
  - `effect_type`
  - `effect_value`
  - `stack_count`
  - `source_type`
  - `source_id`
  - `expires_at`
  - `created_at`

第一批状态：

- `PILL_TOXIN` 丹毒
- `CULTIVATION_RATE_UP` 修炼收益提升
- `BREAKTHROUGH_RATE_UP` 突破成功率提升
- `BATTLE_ATTACK_UP` 战斗攻击提升
- `EXPLORE_RISK_DOWN` 探索风险降低
- `INJURED` 受伤，降低修炼收益

验收：

- 连续服用凝气丹会增加丹毒。
- 丹毒会降低离线修炼收益。
- 清心类丹药能降低丹毒。

---

## 三、玩家体验层面的主要问题

## 1. 早期目标太短

当前今日目标只有 3 个：

- 探索 1 次
- 战斗 1 次
- 服丹 1 次

深度玩家 5 分钟内就能完成，没有继续留下的理由。

### 改进

今日目标扩展为三层：

- 必做：探索、战斗、结算、服丹。
- 进阶：完成高风险探索、击败指定 NPC、累计获得材料。
- 长线：突破准备、收集指定材料、完成事件链。

新增目标示例：

- 今日探索 3 次。
- 击败灰鬃狼妖 2 次。
- 获得凝露草 3 株。
- 完成一次风险高于 20% 的选择。
- 使用任意恢复类丹药 1 次。
- 今日累计获得 500 修为。

---

## 2. 探索选择还不够“有选择”

当前选项大多是：

- 低风险低收益
- 高风险高收益

但缺少信息差、状态影响、资源准备和后续事件。

### 改进

探索选择应加入：

- 消耗：灵石、HP、MP、道具。
- 条件：境界、灵根、物品、状态。
- 后续：进入事件链、触发战斗、获得线索。
- 显示：成功率、可能收益、潜在损失。

事件类型：

- 采集
- 妖兽伏击
- 行商交易
- 洞府残图
- 受伤修士
- 阵法破解
- 隐藏石碑
- 区域 Boss 线索

---

## 3. 战斗表达还像内部工单

前端导航已经逐步改成游戏，但 `BattleView` 仍有“工单处理”“事项”“协作方”等早期摸鱼伪装文案。

### 改进

保留“摸鱼主题”可以作为可切换主题，但默认游戏模式应使用修仙语义：

- 工单处理 -> 战斗
- 事项 -> 战局
- 处理人 -> 修士
- 协作方 -> 对手
- 响应时间 -> 回合剩余
- 处理记录 -> 战斗日志

---

## 4. 缺少记录页

现在后端已有：

- `battle_record`
- `reward_record`
- `player_action_log`

但前端没有统一记录页。玩家看不到自己的成长轨迹。

### 改进

新增 `/records`：

- 奖励记录
- 探索记录
- 战斗记录
- 今日行为记录
- 目标领取记录

这也是后续世界纪事、成就、排行榜的基础。

---

## 5. 角色页仍是占位

`CharacterView` 的装备槽仍是按钮占位，没有成长解释。

### 改进

角色页应展示：

- 基础属性
- 战力评分
- 境界突破缺口
- 当前状态效果
- 已装备技能
- 装备槽
- 最近成长记录

---

## 四、系统架构层面的主要问题

## 1. 领域服务之间耦合开始变重

现状：

- `InventoryService` 依赖 `GoalService`
- `GoalService` 又通过 `@Lazy` 依赖 `InventoryService`
- `BattleService` 同时负责战斗、掉落、目标推进、战报
- `ExplorationService` 同时负责事件、消耗、奖励、目标推进

### 风险

继续加入成就、称号、世界纪事、宗门贡献后，每个服务都会互相调用，最终变成难以维护的网状依赖。

### 改进

建立领域事件机制：

- `PlayerActionOccurred`
- `RewardGranted`
- `BattleFinished`
- `ExplorationResolved`
- `ItemUsed`
- `BreakthroughAttempted`

监听器：

- `DailyGoalListener`
- `AchievementListener`
- `ChronicleListener`
- `SectContributionListener`
- `NotificationListener`

---

## 2. 缺少统一枚举和常量模型

当前大量字符串散落：

- `EXPLORE`
- `BATTLE`
- `PILL`
- `QI_REFINING`
- `ACTIVE`
- `FINISHED`
- `SPIRIT_STONE`

### 风险

拼写错误不会编译失败，只会运行时出问题。

### 改进

新增枚举：

- `Realm`
- `ItemType`
- `Rarity`
- `ActionType`
- `BattleStatus`
- `RewardSourceType`
- `StatusEffectType`
- `RegionType`

数据库仍可存字符串，但 Java 层必须用枚举建模。

---

## 3. 缺少数据库迁移工具

当前使用 `schema.sql` 和 `data.sql`，手动执行。  
随着表越来越多，测试环境、开发环境和生产环境会出现结构漂移。

### 改进

引入 Flyway 或 Liquibase。

目录建议：

```text
backend/src/main/resources/db/migration/
  V1__init_schema.sql
  V2__v3_goals_inventory_exploration.sql
  V3__status_effects_and_records.sql
```

验收：

- 新环境启动后能自动迁移到最新结构。
- 不再依赖手工粘贴 SQL。

### 当前进度

- `完成第一版`：后端新增 Flyway 依赖 `flyway-core` / `flyway-mysql`。
- `完成第一版`：新增 `backend/src/main/resources/db/migration/V1__init_schema.sql`，以当前主 schema 作为新环境初始结构。
- `完成第一版`：新增 `backend/src/main/resources/db/migration/V2__seed_data.sql`，以当前 seed data 初始化技能、地图、天象、NPC、日常、物品、探索事件、称号、成就、宗门任务和商店。
- `完成第一版`：`application.yml` 启用 `spring.flyway`，迁移目录为 `classpath:db/migration`，并开启 `baseline-on-migrate` 兼容既有手工建库环境。
- `已验证`：`JAVA_HOME=../.tools/jdk ../.tools/maven/bin/mvn test` 通过，108 个后端测试成功。

---

## 4. 并发与幂等保护不足

高风险点：

- 背包叠加已改为 `INSERT ... ON DUPLICATE KEY UPDATE quantity = quantity + ?`，利用 `uk_player_item` 唯一键原子累加绑定物品。
- 使用物品扣减已改为 `UPDATE player_item SET quantity = quantity - ? WHERE quantity >= ?`，避免并发服丹重复消耗同一件物品。
- 丹毒叠层已改为 `player_status_effect` 唯一键 upsert，避免并发服丹丢失 `PILL_TOXIN` 层数。
- 服丹产生的 HP/MP/EXP 已改为 `player` 表单条 SQL 原子更新，HP/MP 在数据库内按上限封顶，避免和奖励、修炼等并发写回互相覆盖。
- 奖励修为/灵石已改为 `UPDATE player SET exp = exp + ?, spirit_stone = spirit_stone + ?`，避免并发奖励丢失数值增量。
- 离线修炼结算已改为按旧 `last_online_at` 条件更新：`exp = exp + ?` 且推进 `last_online_at`，避免并发结算同一段离线收益或覆盖其他玩家数值变化。
- 探索结算的灵石消耗已改为 `UPDATE player SET spirit_stone = spirit_stone - ? WHERE spirit_stone >= ?`，失败扣血改为 `hp = GREATEST(1, hp - ?)`，避免探索结算整行写回覆盖并发数值变化。
- 战斗结束回写玩家 HP/MP 已改为 `UPDATE player SET hp = GREATEST(1, ?), mp = GREATEST(0, ?)`，只写战斗需要的生命/灵力字段。
- 目标领取已改为 SQL 条件更新 `claimed = 0` 成功后才发奖，避免并发重复进入奖励逻辑。
- 今日目标进度推进已改为 `progress = min(target, progress + value)` 的单条 SQL 原子封顶累加，避免未来多步目标并发行动丢进度。
- 战斗开始已改为 Redis `SETNX` 抢占活跃战斗名额，最后一击已通过房间锁 + Lua CAS 限制重复发奖励。
- 探索结算已有 session，并通过 `ACTIVE -> RESOLVING -> RESOLVED` 状态流避免重复结算。

### 改进

按场景引入：

- 乐观锁字段 `version`
- 唯一幂等键
- Redis 分布式锁
- SQL 条件更新

示例：

```sql
UPDATE player_daily_task
SET claimed = 1
WHERE id = ?
  AND claimed = 0
```

只有更新行数为 1 时才发奖励。

---

## 5. 安全基线不足

### 当前风险

- 密码使用 `sha256("xiuxian:" + password)`，不适合长期使用。
- JWT 无刷新、无黑名单、无登出失效。
- WebSocket endpoint 允许任意 origin。
- WebSocket 订阅未绑定玩家权限。
- `GlobalExceptionHandler` 对 500 返回原始异常 message。
- 前端 token 存 localStorage，存在 XSS 后被盗风险。

### 改进

下一阶段至少完成：

- BCrypt/Argon2 密码哈希。
- 统一认证拦截器，减少每个 Controller 手动解析 Authorization。
- WebSocket 握手鉴权。
- 生产环境限制 allowed origins。
- 500 错误返回通用信息，详细错误只写日志。
- 登录失败限流。

---

## 6. Redis 序列化配置不必要地开启默认类型

`RedisConfig` 使用 `activateDefaultTyping`。当前战斗房间实际保存的是 JSON 字符串，不需要 Redis serializer 做多态反序列化。

### 风险

默认类型信息会扩大序列化攻击面，也让 Redis 数据格式更复杂。

### 改进

使用纯字符串存储战斗状态：

- `RedisTemplate<String, String>`
- 由 `ObjectMapper` 在业务层显式序列化/反序列化。

### 当前进度

- `完成第一版`：移除 `RedisConfig` 中的 `activateDefaultTyping` 和 `GenericJackson2JsonRedisSerializer`。
- `完成第一版`：RedisTemplate 改为 `RedisTemplate<String, String>` 并统一使用 `StringRedisSerializer`。
- `完成第一版`：NPC 刷新缓存从对象 RedisTemplate 改为 `StringRedisTemplate`，存活数以字符串存储并显式解析。
- `已验证`：`rg` 确认代码中不再存在 `activateDefaultTyping` / `GenericJackson2JsonRedisSerializer` / `RedisTemplate<String, Object>`。
- `已验证`：`JAVA_HOME=../.tools/jdk ../.tools/maven/bin/mvn test` 通过，102 个后端测试成功。

---

## 五、前端架构层面的主要问题

## 1. 缺少路由守卫和统一认证处理

当前每个页面自己判断 token。  
接口返回登录失效时，前端不会统一清 token 和跳登录。

### 改进

- Router beforeEach 处理登录态。
- `api.ts` 遇到登录失效统一 `authStore.clear()` 并跳转。
- 增加全局错误提示。

---

## 2. 缺少全局玩家状态

Dashboard、Explore、Inventory、Battle 各自请求 `api.me()`。  
使用丹药、战斗、探索后，其他页面状态不会自然同步。

### 改进

引入轻量 Store：

- 当前角色
- 今日目标
- 最近消息
- 未读记录数

不一定要立刻引入 Pinia，也可以先做 composable。

---

## 3. 硬编码区域和类型

`ExploreView` 只显示 `2002` 和 `2003`。  
背包分类只有固定几类，且展示英文枚举。

### 改进

- 后端返回可探索区域列表。
- 前端使用后端 `regionType`、`itemType` 配置映射。
- 境界不足区域可以展示但置灰，并说明解锁条件。

---

## 4. 缺少加载态、空状态、禁用态解释

例如：

- 背包为空时没有明确引导。
- 使用按钮禁用时没有说明“材料暂不能使用”。
- 探索没有显示剩余次数或冷却。
- 战斗没有显示技能消耗、冷却、伤害类型。

### 改进

每个核心页必须有：

- loading
- empty
- error
- disabled reason
- last updated / recent log

---

## 六、下一阶段路线图

## 阶段 N1：核心防刷与规则正确性

### 目标

先让当前玩法不可被刷，行为可追溯，奖励不重复。

### 当前进度

已完成：

- 探索 session 表 `player_exploration_session`。
- `/api/explore/start` 创建玩家探索会话并返回 `sessionId`。
- `/api/explore/resolve` 改为按 `sessionId` 结算。
- 探索会话支持 `ACTIVE -> RESOLVING -> RESOLVED`，避免重复发奖。
- 同一个探索 session 重复结算会失败。
- 探索区域境界门槛校验已接入。
- `GoalService.recordAction` 会自动初始化今日目标，行为不再依赖先打开首页。
- 前端探索页已改用 `sessionId`。
- 战斗房间新增 Redis 短锁，避免同一房间并发处理同一回合。
- 同一玩家只允许存在一个 ACTIVE NPC 战斗；战斗结束后释放活跃房间。
- 技能 MP 不足会被拦截，cooldown 开始生效。
- 战斗结束后回写玩家 HP/MP。
- 前端 `BattleRoom` 类型已同步冷却字段。
- 探索新增 `player_exploration_state`，维护每日次数、已用次数和下次可探索时间。
- `/api/explore/status` 返回探索剩余次数、冷却和是否有未结算事件。
- 前端探索页展示今日探索次数与冷却，并给开始按钮展示禁用原因。
- 战斗房间新增 `version`，房间推进使用 Redis Lua CAS 按版本写入。
- 战斗结束副作用调整为 CAS 成功后执行，避免最后一击并发重复发奖。
- 开启 NPC 战斗改为 Redis `SETNX battle:active:{playerId}` 原子抢占；并发抢占失败会删除候选房间且不会推送给前端。
- 今日目标领取改为 `player_daily_task` 条件更新，只有 `claimed = 0` 且进度达标时才会调用奖励发放。
- 今日目标进度推进改为 `player_daily_task` 单条 SQL 原子累加并按目标值封顶，不再读出进度后 `updateById` 写回。
- 奖励发放的修为和灵石改为 `player` 表 SQL 原子增量，不再读改写整行玩家对象。
- 奖励发放的物品入包改为 `player_item` 原子 upsert，避免并发奖励丢失叠加数量。
- 服丹的气血、灵力、修为效果改为 `player` 表单条 SQL 原子更新：`hp = LEAST(max_hp, hp + ?)`、`mp = LEAST(max_mp, mp + ?)`、`exp = exp + ?`，不再把整行 `Player` 写回。
- 离线修炼结算改为 `player` 表条件更新：只有 `last_online_at` 仍等于本次读取值时才执行 `exp = exp + ?` 并刷新在线时间；抢占失败返回“修炼状态已变化，请重试”。
- 探索结算改为条件扣灵石和封底扣血：付费选择只在灵石足够时扣减，失败伤害在数据库内保证气血不低于 1；探索 session 的状态推进也改为普通 `UpdateWrapper`，避免纯单测环境 lambda column cache 问题。
- 战斗结束回写玩家状态改为只更新 `hp/mp` 两列，不再读取整行 `Player` 后写回，避免战斗状态持久化覆盖并发奖励、修炼或服丹数值。

已验证：

- 注册新账号后不打开今日目标，直接探索，探索目标仍会完成。
- 同一 session 第二次 resolve 返回“探索事件已结算”。
- 炼气期探索筑基区域会被拦截。
- 重复开启 NPC 战斗会返回“已有进行中的战斗”。
- MP 为 0 时释放技能会返回“灵力不足，无法施展该技能”。
- 击败灰鬃狼妖后，角色 HP/MP 与战斗房间结果一致，并且可以重新开战。
- 回合倒计时结束后再出招，会先结算“错失出手”，玩家不扣技能 MP，NPC 正常行动。
- 水幕护身只在当回合减伤，下一回合护盾状态会衰减清空。
- 新号探索状态初始为 5/5；开始探索后变为 4/5 并进入冷却。
- 有未结算探索事件时不能再次开始探索。
- 探索结算后，在冷却结束前不能再次开始探索。
- 并发提交最后一击时，最终房间只有一条战利品日志，奖励记录只有一条。
- 单测覆盖并发开始战斗的抢占失败路径：失败请求会清理候选房间，不会产生战斗推送。
- 单测覆盖今日目标领取抢占失败路径：条件更新返回 0 时不会调用 `RewardService.grant`。
- 单测覆盖今日目标行为进度推进使用 SQL 原子封顶累加，且已完成目标不会再写回进度。
- 真实 HTTP 验证今日探索目标并发领取：一个请求成功发奖，另一个返回“奖励已领取”。
- 单测覆盖奖励修为/灵石的原子增量路径，并确认不再调用 `updateById(player)`。
- 真实 HTTP 验证探索奖励后修为为 90，领取每日探索目标后修为为 170、灵石为 120。
- 单测覆盖奖励物品入包的原子 upsert 路径。
- 真实 HTTP 验证每日探索目标奖励的小还丹可通过新 upsert SQL 写入背包。
- 单测覆盖使用物品扣减抢占失败路径：条件扣减返回 0 时不会应用效果、不会推进服丹目标。
- 单测覆盖服丹 HP/MP/EXP 效果走 SQL 原子更新路径，并确认不再调用 `updateById(player)`。
- 真实 HTTP 验证领取战斗日常奖励后服用凝气丹：角色从 `exp=360, mp=64/80` 变为 `exp=400, mp=80/80`，并正常叠加 `PILL_TOXIN:1`。
- 单测覆盖离线修炼结算的条件原子更新路径，以及 `last_online_at` 抢占失败时不会 `updateById(player)`。
- 真实 HTTP 验证新账号离线 65 秒后结算：`gainedExp=5`、`settled=true`，角色修为更新为 `exp=5`。
- 单测覆盖探索付费选择走条件扣灵石，失败探索走封底扣血，且不再调用 `updateById(player)`。
- 真实 HTTP 验证迷雾林“雾中行商”购买凝气丹：灵石 `100 -> 75`，背包获得 `LOW_QI_PILL x1`。
- 单测覆盖战斗结束玩家 HP/MP 只走定向 mapper 更新，且不再调用 `updateById(player)`。
- 真实 HTTP 验证击败灰鬃狼妖后，战斗房间玩家 `hp/mp=83/64`，`/api/player/me` 同步为 `83/64`。
- 真实 HTTP 验证并发使用同一颗小还丹：一个请求成功，另一个返回“物品数量不足”。
- 单测覆盖丹毒叠层的原子 upsert 路径。
- 真实 HTTP 验证服用小还丹后角色状态返回 `PILL_TOXIN:1`。

已完成：

- 后续新增 Buff 统一按 `BUFF:剩余回合` 格式由 `BattleFighter.tickBuffs()` 衰减，单测覆盖过期移除和剩余回合递减。

### 后端任务

- 新增探索 session。`完成`
- 探索 resolve 幂等。`完成`
- 探索区域境界门槛校验。`完成`
- 玩家行动力 / 探索冷却。`完成`
- 战斗房间 Redis 锁。`完成`
- 战斗房间版本号 / Redis Lua CAS。`完成`
- 同一玩家只允许一个 ACTIVE NPC 战斗。`完成`
- 开启 NPC 战斗使用 Redis SETNX 原子抢占活跃房间。`完成`
- 战斗结算幂等。`完成`
- 技能 MP 与 cooldown 校验。`完成`
- 回合时限服务端判定。`完成`
- Shield Buff 回合衰减。`完成`
- 战斗后回写玩家 HP/MP。`完成`
- 战斗后 HP/MP SQL 定向更新，防止战斗回写覆盖玩家其他数值。`完成`
- `recordAction` 自动初始化今日目标。`完成`
- 今日目标领取 SQL 条件更新，防止重复发奖。`完成`
- 今日目标进度 SQL 原子封顶累加，防止多步目标并发丢进度。`完成`
- 奖励修为/灵石 SQL 原子增量，防止并发奖励丢数。`完成`
- 奖励物品入包 SQL upsert，防止并发叠加丢数。`完成`
- 使用物品 SQL 条件扣减，防止并发重复服用。`完成`
- 服丹 HP/MP/EXP SQL 原子更新并封顶，防止并发覆盖玩家数值。`完成`
- 离线修炼 SQL 条件结算，防止并发重复结算同一段收益。`完成`
- 探索灵石消耗和失败扣血 SQL 原子更新，防止探索结算覆盖玩家数值。`完成`
- 丹毒叠层 SQL upsert，防止并发服丹丢层。`完成`

### 前端任务

- 探索页使用 `sessionId`。`完成`
- 显示探索剩余次数 / 冷却。`完成`
- 战斗页显示技能 MP、cooldown、禁用原因。`完成`
- 首页目标进度从行为真实更新。

### 验收

- 不能重复结算同一探索。`通过`
- 不能重复领取同一战斗奖励。`通过`
- 不打开首页也能推进今日目标。`通过`
- MP 不足不能释放技能。`通过`
- 战斗页技能按钮能看到灵力消耗、冷却和禁用原因。`通过`
- 战斗后 HP/MP 使用单条 SQL 定向更新。`通过：单测覆盖 mapper 调用路径，并确认不再调用 updateById(player)；真实 HTTP 验证房间和角色 HP/MP 一致`
- 回合超时后玩家本回合跳过，NPC 行动并进入下一回合。`通过`
- 探索页能看到剩余次数和冷却，接口会拦截未结算事件和冷却期重复开始。`通过`
- 防御技能减伤不再永久存在。`通过`
- 今日目标重复领取抢占失败时不会发放奖励。`通过：单测 + 真实 HTTP 并发领取验证`
- 今日目标进度推进使用单条 SQL 原子封顶累加。`通过：单测覆盖 mapper 调用路径，并确认不再调用 updateById(task)`
- 奖励修为/灵石使用单条 SQL 原子增量。`通过：单测覆盖 mapper 调用路径；真实 HTTP 验证探索 + 目标奖励数值正确累加`
- 奖励物品入包使用单条 SQL 原子累加。`通过：单测覆盖 mapper 调用路径；真实 HTTP 领奖后背包出现 LOW_HEAL_PILL`
- 使用物品扣减使用 SQL 条件更新。`通过：单测覆盖扣减失败不生效；真实 HTTP 并发服丹只有一次成功`
- 服丹 HP/MP/EXP 使用单条 SQL 原子更新并按上限封顶。`通过：单测覆盖 mapper 调用路径，并确认不再调用 updateById(player)；真实 HTTP 服用凝气丹后 MP 封顶、EXP 增加、丹毒叠加`
- 离线修炼结算使用 `last_online_at` 条件原子更新。`通过：单测覆盖成功和抢占失败路径；真实 HTTP 65 秒离线结算获得 5 点修为`
- 探索付费和失败扣血使用单条 SQL 原子更新。`通过：单测覆盖扣灵石和扣血 mapper 调用路径；真实 HTTP 购买凝气丹后灵石扣 25 且物品入包`
- 丹毒叠层使用 SQL upsert 原子累加。`通过：单测覆盖 mapper 调用路径；真实 HTTP 服丹后返回 PILL_TOXIN:1`

---

## 阶段 N2：状态效果、丹毒与记录页

### 目标

让丹药、探索、世界事件产生持续影响，让玩家能看到自己的成长历史。

### 后端任务

- 新增 `player_status_effect`。`完成`
- 新增 `player_item_use_log`。`完成`
- 丹药境界限制。`完成`
- 丹毒规则。`完成：服丹叠加丹毒，丹毒按层数压制修炼收益并 24 小时后过期`
- 清除丹毒类丹药。`完成：新增 CLEAR_PILL_TOXIN / REDUCE_PILL_TOXIN 效果类型，清丹毒丹药不再额外叠毒`
- 奖励记录分页。`完成第一版：/api/rewards/history 返回最近 50 条，/records 奖励记录视图已接入；页码式分页后续按数据量再扩展`
- 探索记录。`完成：探索 session 进入时间线`
- 行为记录查询。`完成：player_action_log 进入时间线`

### 前端任务

- 新增 `/records`。`完成`
- 背包显示丹药限制、副作用、效果。`完成第一版：背包物品卡解析丹药效果、丹毒副作用、境界限制和禁用原因，角色状态区显示当前状态效果`
- 角色页显示状态效果。`完成`
- 首页显示最近奖励和最近事件。`完成：从记录时间线取最近事件`

### 验收

- 连续服丹会产生丹毒。`通过`
- 丹毒影响修炼收益。`通过`
- `/records` 能看到探索、战斗、奖励、目标领取。`通过：探索、奖励、行为、服丹已验证；战斗记录沿同一聚合入口返回`

### 当前进度

已完成：

- 建立 `player_item_use_log`，每次服丹记录物品、数量和效果结果。
- 建立 `player_status_effect`，当前用于承载 `PILL_TOXIN` 丹毒状态。
- 服用丹药会通过 SQL upsert 原子叠加丹毒层数，并刷新 24 小时过期时间。
- 丹毒每层压制 3% 修炼收益，上限 45%。
- `/api/cultivation/status` 返回基础收益、实际收益和丹毒压制百分比。
- `/api/player/me` 返回 `statusEffects`。
- 背包页角色状态区展示状态效果及剩余时间。
- 首页修炼收益展示丹毒压制原因。
- `/api/records/timeline` 汇总奖励、战斗、探索、服丹、行为记录。
- 前端新增 `/records` 时间线页，支持按记录类型筛选。
- 首页展示最近事件，角色页展示持续状态效果。
- 服丹时校验丹药境界要求。
- 丹药效果新增 `CLEAR_PILL_TOXIN` 和 `REDUCE_PILL_TOXIN`，清丹毒类丹药不会额外叠加丹毒。

已验证：

- 临时账号连续服用 2 颗凝气丹后，`PILL_TOXIN` 叠到 2 层。
- 两层丹毒使修炼收益从 267.12 降到 251.09，压制 6%。
- `player_item_use_log` 写入 2 条用药记录。
- 前后端构建通过。
- 使用临时账号完成一次探索后，`/api/records/timeline` 返回 `ACTION, EXPLORE, REWARD`。
- 领取探索日常奖励并服用丹药后，角色获得 `PILL_TOXIN:1`，时间线返回 `ACTION, EXPLORE, ITEM_USE, REWARD`。
- 当前本地测试库已 upsert `CLEAR_TOXIN_PILL`；临时账号服丹产生 `PILL_TOXIN:1` 后服用清灵丹，状态效果清空，返回“清除丹毒 1 层”。
- 新 upsert 实现后，临时账号服用小还丹仍正常返回 `PILL_TOXIN:1`。
- 前端 `/records` 路由返回 200。

---

## 阶段 N2.5：修仙沉浸感与叙事层

### 目标

补上深度玩家 review 指出的核心短板：当前游戏有系统骨架，但“修仙人生”的感觉不足。  
这一阶段不追求复杂新系统，而是把已有的突破、探索、战斗、挂机收益包装成有记忆点的修仙体验。

### 来源

参考：

- `artifacts/review/deep_player_review.md`

该 review 的关键判断：

> 修仙游戏卖的不是“系统”，是“故事”。玩家愿意每天登录，不是因为修为数字又涨了 100，而是因为今天会不会遇到奇遇、离突破还差多少、上次打不过的散修这次能不能赢。

### 后端任务

- 新增 `narrative_template`
  - `id`
  - `scene_type`
  - `realm`
  - `condition_json`
  - `text`
  - `weight`
  - `enabled`
- 新增 `NarrativeService`
  - 根据场景、境界、灵根、成功/失败、状态效果选择叙事文本。
- 突破接口返回分段叙事：
  - 准备
  - 冲关
  - 天劫/心魔
  - 结果
  - `完成第一版：BreakthroughResponse 新增 narrative，按境界和成功/失败返回 4 段文本`
- 探索结算返回分支叙事，不只返回“成功/失败”。
  - `完成第一版：ExploreResolveResponse 新增 narrative，探索 session result_json 持久化 narrative`
- 战斗结算返回总结：
  - 总伤害
  - 总治疗
  - 消耗灵力
  - 获胜关键回合
  - `完成第一版：BattleRoom 新增 summary，战斗结束后返回伤害、承伤、治疗、耗蓝、关键回合和复盘叙事`
- 离线修炼结算增加“顿悟 / 心魔 / 灵气潮汐”小概率事件。
  - `完成第一版：CultivationStatusResponse 新增 eventType / narrative，支持顿悟、灵气潮汐、丹毒滞脉、短暂调息、平稳闭关`

### 前端任务

- 登录或首页首次加载时展示“闭关收获”弹层：
  - 离线时长
  - 获得修为
  - 修炼速率
  - 是否触发顿悟
  - `完成第一版：首页首次加载存在可结算收益时展示闭关收获弹层`
- 突破结果页或弹层展示 3-5 段叙事文本。`完成第一版：首页突破后弹层展示 4 段叙事`
- 探索页增加“揭晓”节奏：
  - 选择后短暂 loading
  - 分段展示事件结果
  - 最后展示奖励
  - `完成第一版`
- 战斗页文案彻底去掉“工单/事项/协作方”等伪装标签，默认使用修仙语义。
- 战斗日志结构化：
  - 伤害
  - 治疗
  - 护盾
  - 闪避
  - 失败原因
  - `完成第一版：前端将逐回合文本日志解析为伤害、治疗、护身、失机、胜负等结构化条目`

### 内容任务

第一批补充：

- 20 条突破叙事模板。
- 30 条探索结果叙事模板。
- 10 条战斗胜利/失败总结模板。
- 10 条离线闭关事件模板。

### 验收

- 玩家突破成功和失败看到的文本不同。
- 不同境界突破文本不同。
- 探索选择不再只显示一行“探索成功”。
- 登录后能看到离线收益弹层。
- 战斗页不存在“工单处理”等非游戏语义。

### 当前进度

已完成：

- 探索结算响应新增 `narrative` 分段文本，保留原有 `messages`、`reward`、`player` 字段。
- 探索结果持久化到 `player_exploration_session.result_json` 时同步保存 `narrative`。
- 探索页选择事件后增加短暂“灵识探查中”揭晓状态。
- 探索页将结果拆为分段叙事与奖励清单，不再只显示一行“探索成功”。
- 突破响应新增 `narrative`，保留原有 `event` 和 `player` 字段。
- 突破叙事根据原境界、灵根、成功/失败生成准备、冲关、心魔/天劫、结果 4 段。
- 首页突破后展示结果弹层，成功和失败标题不同，并可跳转角色页查看状态。
- 离线修炼状态新增 `eventType` 与 `narrative`，用于闭关预览和结算结果。
- 首页加载后若存在可结算收益，会展示“闭关收获”弹层，包含离线时长、可得修为、修炼速率和 4 段叙事。
- 离线事件第一版支持 `INSIGHT`、`AURA_TIDE`、`TOXIN`、`IDLE`、`NORMAL`。
- 战斗房间新增 `summary`，战斗结束后统计造成伤害、承受伤害、治疗、灵力消耗、关键回合和复盘文本。
- 战斗页在结束后展示战斗总结面板。

已验证：

- 后端构建通过。
- 前端构建通过。
- 临时账号完成一次灵田探索后，`/api/explore/resolve` 返回 4 段 `narrative`。
- `/api/records/timeline` 中探索记录的 `detailJson` 已包含 `narrative`。
- 前端 `/explore` 路由返回 200。
- 临时练气账号突破返回 4 段叙事，首段包含“练气 1 层”。
- 临时筑基账号突破返回 4 段叙事，首段包含“筑基 1 层”。
- 临时账号真实触发突破失败，返回 4 段失败叙事，结果段包含气血受损信息。
- 临时账号写入 2 小时前 `last_online_at` 后，`/api/cultivation/status` 返回 `offlineSeconds=7203`、`gainedExp=534`、`eventType=NORMAL`、4 段闭关叙事。
- 临时账号击败灰鬃狼妖后，最终房间 `summary` 返回：`totalDamageDealt=135`、`totalDamageTaken=64`、`totalMpCost=24`、`keyRound=1`、4 段复盘叙事。
- 前端战斗页 `/battle` 路由返回 200。
- 前端首页 `/` 路由返回 200。

---

## 阶段 N3：战斗策略化与木人阁

### 目标

把战斗从“点按钮”升级为可判断、可准备、可复盘。

### 后端任务

- 抽出 `BattleEngine`。`完成第一版：BattleEngine 承接纯回合结算、技能效果、姿态、冷却、Buff 衰减和胜负判断；BattleService 保留锁、Redis、奖励、记录和事件编排`
- 元素克制。
- 技能 cooldown。
- Buff 持续回合。
- 战斗姿态：
  - 攻：提高伤害，降低防御。
  - 守：提高防御，降低伤害。
  - 蓄：本回合防御降低，下回合技能强化。
  - `完成第一版：BattleActionRequest 支持 stance，后端实现 ATTACK / DEFENSE / CHARGE`
- 战力评分。`完成第一版：玩家/NPC 战力评分用于挑战建议`
- 木人阁模拟战。`完成第一版：/api/battle/training/simulate 返回胜率、预计回合、建议和叙事`
- NPC 区域/境界推荐。`完成第一版：/api/npc/challenges 返回推荐等级、出没区域、区域最低境界和区域风险，战斗页列表展示区域门槛`
- 技能成长：
  - 技能等级影响伤害、治疗或持续时间。
  - 被动技能可影响修炼、战斗或探索。
  - `完成第一版：主动技能等级影响伤害/治疗数值，防御技能等级影响护盾持续回合；被动技能已影响气血、灵力、攻防、修炼、突破和探索风险`
- 五行克制：
  - 金克木、木克土、土克水、水克火、火克金。
  - 雷对基础五行有轻微压制。
  - 克制关系先只影响 PVE，PVP 后续再开。
  - `完成第一版：战斗伤害按技能元素与目标境界五行倾向进行修正，日志标注五行克制 / 五行受制 / 雷法压制`

### 前端任务

- 战斗页展示技能详情。`完成第一版：展示效果类型/数值、灵力、冷却、元素和描述`
- 战斗页展示姿态选择。`完成第一版`
- 战斗日志结构化。`完成第一版：前端将逐回合文本日志解析为伤害、治疗、护身、失机、胜负等结构化条目`
- 增加基础 CSS 反馈：
  - 受击震动
  - 治疗高亮
  - 护盾闪光
  - `完成第一版：战斗日志按伤害、治疗、护身、失机、胜负使用不同颜色和固定结构展示，并补充受击震动、治疗高亮、护盾闪光动效`
- 木人阁入口。`完成第一版：战斗目标列表支持推演`
- 战斗结果页展示奖励、伤害、消耗。`完成第一版：战斗结束后展示结算面板，包含胜负、回合、输出、承伤、治疗、耗灵、关键回合和战利品标签`
- 战斗目标列表展示战力与推荐。`完成第一版`

### 验收

- 玩家能通过木人阁判断自己是否适合挑战某 NPC。
- 不同技能在不同场景有明确价值。
- 玩家至少能在“攻/守/蓄”之间做有意义选择。

### 当前进度

已完成：

- `BattleActionRequest` 新增 `stance`，缺省为 `BALANCED`。
- 战斗后端支持：
  - `ATTACK`：玩家本回合伤害提高，承受伤害提高。
  - `DEFENSE`：玩家本回合承受伤害降低，造成伤害降低。
  - `CHARGE`：玩家本回合承受伤害提高，并获得下一次出招强化。
- `BattleFighter` 新增 `withoutBuff`，用于消费 `CHARGED` 强化状态。
- 新增 `BattleEngine`，将纯回合结算从 `BattleService` 抽出，服务层只负责状态读取、并发锁、NPC 技能选择、奖励、记录和推送编排。
- 战斗页新增姿态选择控件，释放技能后自动回到平衡姿态。
- 新增 `/api/npc/challenges`，返回 NPC 战力、玩家战力、推荐等级和推荐文案。
- 战斗页目标列表改用挑战推荐接口，并按 NPC 战力从低到高展示。
- 新增 `/api/battle/training/simulate`，木人阁推演不会创建战斗房间，不发奖励。
- 战斗页目标列表提供“推演”和“开战”两个动作；推演结果展示胜率、战力对比、预计回合和叙事。
- 战斗页技能按钮展示可见详情：伤害/治疗/护盾、灵力消耗、冷却、元素和描述。

已验证：

- 后端构建通过。
- 前端构建通过。
- `ATTACK` 首回合基础剑气对灰鬃狼妖造成 54 伤害，承受撕咬 37 伤害。
- `DEFENSE` 首回合基础剑气造成 38 伤害，承受撕咬 24 伤害。
- `CHARGE` 首回合基础剑气造成 45 伤害，承受撕咬 40 伤害，并获得 `CHARGED:1`。
- `CHARGE` 后下一回合平衡出招触发“蓄势强化”，基础剑气造成 68 伤害。
- 临时新号调用 `/api/npc/challenges` 返回玩家战力 236，NPC 按战力升序返回：
  - 灰鬃狼妖 `220 / EVEN / 势均力敌`
  - 守药灵傀 `412 / AVOID / 暂避锋芒`
  - 散修劫客 `619 / AVOID / 暂避锋芒`
- 临时新号木人推演灰鬃狼妖返回胜率 `53%`、预计 `3` 回合、`可以一战`、4 段叙事。
- 木人推演后立即开战成功，说明推演未占用活跃战斗房间。
- 战斗页技能详情前端构建通过。
- 前端战斗页 `/battle` 路由返回 200。
- 单测覆盖 BattleEngine 主动出招、超时失机、NPC 出手、冷却推进和胜负结算。
- 单测覆盖五行克制、受制、雷法压制和兽类攻击不参与五行修正。
- 单测覆盖主动技能等级成长公式和防御技能护盾持续回合成长。
- 前端构建覆盖 NPC 挑战列表区域、境界门槛和战力推荐展示。
- 前端构建覆盖结构化战斗日志、战斗日志基础动效、战斗结算面板和通知抽屉修行文案。

---

## 阶段 N4：配置校验与内容扩展

### 目标

让新增丹药、事件、掉落、NPC 不再靠人工猜，配置错误能被测试发现。

### 后端任务

- 奖励 DSL 强类型化。`完成第一版：发奖前严格解析 exp/spiritStone/items，未知字段、非法数值、未知物品直接失败并回滚`
- 效果 DSL 强类型化。`完成第一版：服用物品前严格解析 effects，未知字段、未知类型、非法 value 直接失败并回滚`
- 掉落表强类型化。`完成第一版：战斗发奖前严格解析 drop_table_json，非法结构、宽松数值和未知物品 code 不再静默吞掉`
- 探索事件选项 DSL 强类型化。`完成第一版：start/resolve 共用 choices_json 强解析，非法字段、字符串数值、非法风险和非法奖励结构直接失败`
- Seed data 校验测试。`完成第一版：校验技能、物品、掉落、奖励、效果类型引用，并约束 20+ 探索事件、10+ 物品、5+ NPC 与 NPC 叙事字段`
- Flyway 迁移。
- 增加 20+ 探索事件。`完成第一版：种子探索事件扩展到 20 条，覆盖外门山坡、灵田、迷雾林、临时洞府、上古遗迹`
- 增加 10+ 物品。`完成第一版：种子物品扩展到 10+，包含丹药、材料、装备，并接入新增 NPC 掉落`
- 增加 5+ NPC。`完成第一版：种子 NPC 扩展到 5 个，并增加对应刷新点`
- 增加 NPC 背景字段。`完成第一版：npc_template 新增字段并在挑战接口和战斗页展示`
  - `profile_text`
  - `opening_line`
  - `defeat_line`
  - `victory_line`
- 新增探索情报机制。`完成第一版：新增 /api/explore/intel，花费灵石获取当前区域一次性情报，状态中返回风险降低、收益提示和过期时间；探索预览和结算会应用风险降低，结算后消耗情报`
  - 花费灵石获取区域风险提示。
  - 情报能降低探索风险或揭示可能奖励类型。

### 前端任务

- 探索事件显示更丰富。`完成第一版：探索页区域列表从后端资源读取，并按玩家境界过滤，不再写死 2002/2003`
- 探索选择展示后果预览。`完成第一版：选项按钮展示风险分层、灵石消耗和可能奖励类型，不展示精确成功率`
  - 风险等级
  - 可能消耗
  - 可能奖励类型
  - 不展示精确成功率，保留悬念。
- 背包详情解析 effect，不直接展示 JSON。`完成第一版：前端解析 effectJson 并展示为中文效果标签`
- 支持更多物品类型。

### 验收

- 错误 item code 会让测试失败。`通过第一版 seed 校验测试覆盖`
- 掉落表中的未知物品 code 会在解析阶段失败。`通过 DropTableParserTest 覆盖`
- 新增一个事件不需要改前端代码即可展示。`通过第一版：探索页区域不再硬编码 id，事件仍由后端 choices_json 驱动展示`
- 探索情报能花费灵石降低下一次对应区域探索风险，并展示可能奖励类型。`通过第一版：探索页新增打听情报入口，ExplorationServiceTest 覆盖购买情报和风险预览降低`
- 每个可战斗 NPC 至少有背景和战斗台词。`通过第一版：SeedDataValidationTest 断言 NPC 数量和关键叙事字段，战斗目标卡展示背景和开场台词`

### 当前进度

已完成：

- 背包页解析 `effectJson.effects`，支持展示：
  - `HEAL_HP` 气血恢复
  - `RESTORE_MP` 灵力恢复
  - `ADD_EXP` 修为增加
  - `CLEAR_PILL_TOXIN` 清除丹毒
  - `REDUCE_PILL_TOXIN` 化解丹毒
- 普通丹药额外展示“副作用：丹毒 +1”。
- 物品卡展示境界要求标签。
- 新增 `SeedDataValidationTest`，不启动 Spring，直接校验 `src/main/resources/db/data.sql`：
  - NPC `skills_json` 引用的技能必须存在。
  - NPC 决策树 `action` 引用的技能必须存在。
  - 奖励物品 code 必须存在于 `item_template`。
  - 掉落表 item 必须是已知掉落别名或物品 code。
  - 物品效果 type 必须在效果白名单内。
- `RewardService` 新增严格奖励 DSL 解析：
  - 顶层只允许 `exp`、`spiritStone`、`items`。
  - `exp` / `spiritStone` 必须是非负整数，拒绝字符串、小数和负数。
  - `items` 必须是数组，数组项必须是对象。
  - 物品项只允许 `code`、`quantity`，`code` 必须是文本，`quantity` 必须是正整数。
  - 发奖前先校验所有物品 code，未知物品不再静默跳过。
- 新增 `RewardServiceTest`，覆盖合法奖励、未知字段、非法数值、非法物品结构、未知物品等 14 条解析路径。
- 新增 `ItemEffectParser`，物品效果解析从 `InventoryService` 的宽松 `JsonNode` 读取改为统一强校验：
  - 顶层只允许 `effects`，且必须是数组。
  - 效果项必须是对象，只允许 `type`、`value`。
  - `type` 必须是已知枚举：`HEAL_HP`、`RESTORE_MP`、`ADD_EXP`、`CLEAR_PILL_TOXIN`、`REDUCE_PILL_TOXIN`。
  - `value` 必须是正整数，拒绝字符串、小数、0 和负数。
  - 服用效果执行和丹毒副作用判断共用同一个解析结果。
- 新增 `ItemEffectParserTest`，覆盖合法效果、空效果、未知字段、未知类型、非法 value、非法结构等 13 条解析路径。
- 新增 `DropTableParser`，NPC 掉落表解析从 `BattleService` 的宽松 `JsonNode.asInt/asDouble` 读取改为统一强校验：
  - 掉落表必须是数组，掉落项必须是对象。
  - 掉落项只允许 `item`、`chance`、`min`、`max`、`quantity`。
  - `item` 必须是非空文本，并统一归一化现有掉落别名。
  - 非灵石掉落会在解析阶段校验 `item_template` 中存在且启用，低概率掉落也不能潜伏未知物品 code。
  - 灵石掉落必须提供正整数 `min` / `max`，且 `max >= min`。
  - 物品掉落 `chance` 必须是 0 到 1 的数字，`quantity` 必须是正整数。
  - 战斗奖励生成从 `BattleService` 抽到 `BattleRewardResolver`，通过 `BattleRewardSpec` / `BattleRewardItem` 结构化序列化，不再拼接字符串。
- 新增 `DropTableParserTest`，覆盖合法掉落表、未知字段、字符串数值、非法概率、非法数量、非法灵石区间、未知掉落物品等 15 条解析路径。
- 新增 `BattleRewardResolverTest`，覆盖战斗基础奖励、灵石掉落区间、确定掉落/未掉落物品，以及最终调用 `RewardService.grant` 的统一发奖入口。
- 真实 HTTP 验证击败灰鬃狼妖后正常触发掉落表解析和战利品发放。
- 新增 `ExploreChoiceParser`，探索事件选项解析从 `ExplorationService` 的宽松 `JsonNode.asText/asInt/asLong` 读取改为统一强校验：
  - `choices_json` 必须是非空数组，选项必须是对象。
  - 选项只允许 `code`、`label`、`risk`、`costSpiritStone`、`reward`。
  - `code` / `label` 必须是非空文本。
  - `risk` 必须是 0 到 100 的整数，拒绝字符串、小数和越界值。
  - `costSpiritStone` 必须是非负整数，拒绝字符串、小数和负数。
  - `reward` 如存在必须是对象。
  - `/api/explore/start` 的选项展示和 `/api/explore/resolve` 的结算共用同一解析结果。
- 新增 `ExploreChoiceParserTest`，覆盖合法选项、查找选项、空数组、未知字段、字符串数值、非法风险、非法消耗、非法奖励结构等 18 条解析路径。
- 探索页选项按钮新增后果预览：
  - 将 `rewardJson` 解析为“修为 / 灵石 / 物品 / 无固定收益 / 奖励待辨”等类型标签。
  - 选项展示 `低风险 / 有风险 / 高风险` 分层、原始风险值和灵石消耗。
  - 保留不展示精确成功率的设计，只给玩家决策方向。

已验证：

- 前端构建通过。
- 前端背包页 `/inventory` 路由返回 200。
- 前端探索页 `/explore` 路由返回 200，`npm run build` 通过。
- `mvn test` 通过，当前 60 个后端测试成功。
- 已执行 `package -DskipTests` 并重启本地后端，当前 `localhost:8080` 跑的是新打包 jar，`/api/health` 返回 `UP`。
- 真实接口验证：
  - 新打包后端启动后，临时账号调用 `/api/explore/start` 正常返回 `FIELD_HERB_PATCH` 及两个强解析后的选项。
  - 临时账号在灵田探索选择“就地吐纳”后获得修为 90，奖励记录写入 `EXPLORE / FIELD_HERB_PATCH:ABSORB_AURA`。
  - 同一账号完成并领取每日探索目标后，获得修为 80、灵石 20、小还丹 x1，奖励记录写入 `DAILY_TASK / DAILY_EXPLORE_1`。
  - 将每日目标奖励临时改成未知物品后，`/api/goals/DAILY_EXPLORE_1/claim` 返回 `奖励物品不存在：NO_SUCH_ITEM`，任务领取状态、玩家资源、奖励记录均未被错误写入。
  - 将每日目标奖励临时改成 `{"exp":"80","spiritStone":20}` 后，接口返回 `奖励字段 exp 必须是整数`，玩家修为/灵石不变，奖励记录数不变，任务保持 `completed=true, claimed=false`；恢复配置后同一目标可正常领取。
  - 将 `LOW_HEAL_PILL.effect_json` 临时改成字符串 value 后，`/api/inventory/use` 返回 `物品效果 value 必须是整数`，物品未被扣除。
  - 恢复 `LOW_HEAL_PILL.effect_json` 后，`/api/inventory/use` 正常执行，返回恢复气血消息并累积丹毒状态。

---

## 阶段 N5：安全与工程基线

### 目标

为后续上线或多人测试做基础加固。

### 后端任务

- BCrypt/Argon2。`完成第一版：新密码使用 BCrypt，旧 SHA-256 登录成功后自动升级`
- 统一 Auth 拦截器。`完成第一版：业务控制器通过 @CurrentPlayerId 统一解析当前玩家，移除手写 Authorization 解析`
- WebSocket 鉴权。`完成第一版：握手和 STOMP CONNECT 均校验 JWT，战斗订阅改为用户队列并校验房间归属`
- 生产 origin 限制。`完成第一版：WebSocket allowed-origin-patterns 改为配置项，默认允许本机与私有网段开发前端；生产环境必须通过 WEBSOCKET_ALLOWED_ORIGIN_PATTERNS 收紧到正式域名`
- 统一错误码。`完成第一版：ApiResponse 新增稳定 code 字段，业务/权限/重复键/系统错误分别返回 BUSINESS_ERROR / FORBIDDEN / DUPLICATE_KEY / INTERNAL_ERROR，认证缺失和失效返回 AUTH_MISSING / AUTH_EXPIRED，前端 ApiError 保留 code`
- 请求日志和审计日志。`完成第一版：HTTP 请求记录方法、路径、状态、耗时和来源；账号注册/登录/限流写安全审计日志，不记录密码、token 或请求体`
- 登录限流。`完成第一版：按用户名记录失败次数，达到阈值后 Redis 短期锁定，成功登录清理失败状态`

### 前端任务

- 路由守卫。`完成第一版：业务路由需登录，未登录跳转 /login 并保留 redirect`
- 登录失效自动跳转。`完成第一版：API 层识别缺少令牌/登录失效后清 token，并由 App 统一跳登录`
- 全局错误提示。`完成第一版：API 错误广播到 App 顶层 toast，页面内原有错误提示保留`
- 全局玩家状态。`完成第一版：新增轻量 composable player store，App、主控台、背包、探索、战斗、角色、功法、成就页复用缓存玩家并在操作后统一写回`
- 引入 Pinia 或等价 composable store：
  - 玩家基础信息。`完成第一版：usePlayerStore 缓存 PlayerProfile、去重并发刷新、登录失效清空`
  - 今日目标。`完成第一版：usePlayerStore 缓存 TodayGoals、去重并发刷新，首页和领取目标后统一刷新 store`
  - 最近奖励。`完成第一版：usePlayerStore 缓存 RewardRecord[]、去重并发刷新，首页展示近期收获并在领取目标后刷新`
  - 全局消息。`完成第一版：App 顶层 toast 已承接 API 错误和登录失效事件`
- 关键页面补齐 loading、empty、disabled reason。`完成第一版：背包和坊市补齐加载态、空态、操作处理中状态和按钮禁用原因；其他记录/榜单/宗门/探索/功法等关键页已有基础状态文案`

### 验收

- 未登录访问业务 API 返回统一错误。
- WebSocket 不能订阅不属于自己的战斗房间。
- 500 不向前端泄漏内部异常。
- API 失败响应包含稳定 `code` 字段。

### 当前进度

已完成：

- 新增 `PasswordHashService`：
  - 新注册账号写入 `{bcrypt}` 前缀的 BCrypt 哈希。
  - 兼容历史无前缀 SHA-256 哈希。
  - 兼容 `{sha256}` 前缀的历史哈希。
  - 历史哈希登录成功后自动升级为 BCrypt。
- `AccountService` 登录逻辑改为通过 `PasswordHashService` 校验，不再直接比较固定盐 SHA-256。
- `PlayerService` 新增密码哈希更新入口，用于登录时透明升级历史账号。
- 新增 `PasswordHashServiceTest`，覆盖 BCrypt 新哈希、错误密码、历史 SHA-256 校验和 rehash 判断。
- 新增 `@CurrentPlayerId` 和 `CurrentPlayerIdArgumentResolver`：
  - MVC 参数解析器统一读取 `Authorization` 并调用 `JwtService.requirePlayerId`。
  - 玩家、修炼、背包、目标、探索、记录、战斗、NPC 挑战等业务控制器不再直接依赖 `JwtService`。
  - 缺少或失效 token 继续通过 `BusinessException` 返回统一 `ApiResponse.fail`。
- 新增 `CurrentPlayerIdArgumentResolverTest`，覆盖参数支持、合法 Bearer token 解析和缺失 token 错误。
- 新增 `WebSocketAuthHandshakeInterceptor`，SockJS 握手必须携带 `access_token`，缺失或失效会拒绝连接。
- 新增 `WebSocketAuthChannelInterceptor`，STOMP `CONNECT` 校验 JWT 并绑定 `WebSocketPlayerPrincipal`。
- 战斗推送从公开 `/topic/battle/{roomId}` 改为 `/user/queue/battle/{roomId}`，订阅时读取 Redis 战斗房间并校验 `playerId` 归属。
- `WebSocketConfig` 的 `allowed-origin-patterns` 改为 `WEBSOCKET_ALLOWED_ORIGIN_PATTERNS` 配置，默认允许本机与私有网段开发前端，避免局域网调试 WebSocket 被 CORS 拒绝；生产环境必须显式设置正式域名白名单。
- `GlobalExceptionHandler` 对未知 500 只返回“服务器内部错误，请稍后再试”，详细异常写入服务端日志。
- `ApiResponse` 新增 `code` 字段，成功返回 `OK`，业务错误默认返回 `BUSINESS_ERROR`，权限、重复键、内部错误分别返回稳定错误码。
- `BusinessException` 支持携带稳定错误码，JWT 缺失和失效分别返回 `AUTH_MISSING` / `AUTH_EXPIRED`。
- 前端 `ApiError` 保存 `code`，认证失效判断优先使用稳定错误码并兼容历史中文 message。
- 新增 `LoginRateLimitService`，通过 Redis 记录 `auth:login:fail:{username}` 和 `auth:login:lock:{username}`，登录失败达到阈值后短期锁定账号维度登录尝试。
- `AccountService.login` 在密码校验前检查限流，密码错误记录失败，登录成功清理失败和锁定状态。
- 新增 `RequestLoggingFilter`，每个 HTTP 请求记录 method、path、status、durationMs、remote，避免记录请求体、密码和 token。
- 新增 `AuditLogService`，安全审计日志使用独立 `security-audit` logger，并对换行、制表符做基础清洗。
- 账号注册、登录成功、登录失败、登录限流拦截均写入审计事件。
- 前端 `battleSocket` 连接时携带 token，订阅用户队列，不再订阅公开战斗 topic。
- 前端 API 层增加 `ApiError`、认证过期事件和 API 错误事件；`App.vue` 统一处理登录失效跳转与全局 toast。

已验证：

- `JAVA_HOME=../.tools/jdk ../.tools/maven/bin/mvn test` 通过，当前 146 个后端测试成功。
- `npm run build` 通过。
- 已执行 `package -DskipTests` 并重启本地后端，当前 `localhost:8080` 跑的是新打包 jar，`/api/health` 返回 `UP`。
- 真实接口验证：
  - 新注册账号可正常登录，数据库 `password_hash` 以 `{bcrypt}` 开头。
  - 将临时账号密码回退成旧 SHA-256 后，使用原密码登录成功。
  - 旧 SHA-256 账号登录成功后，数据库 `password_hash` 自动升级为 `{bcrypt}`。
  - 未带 token 访问 `/api/player/me` 返回 `success=false` 和 `缺少登录令牌`。
  - 带 token 访问 `/api/player/me` 和 `/api/goals/today` 正常返回玩家信息和 3 个今日目标。
- 单测覆盖 WebSocket 握手缺 token 拒绝、合法 token 绑定玩家、战斗用户队列订阅校验房间归属、越权订阅失败、公开 battle topic 被拒绝。
- 单测覆盖登录失败首次设置统计窗口、达到阈值写入锁定 key、锁定后拒绝登录、成功登录清理限流状态。
- 单测覆盖登录成功/失败会调用审计日志服务；全量后端测试覆盖请求日志 Filter 编译接入。
- 前端构建验证登录失效事件、全局 toast 与战斗 socket 订阅类型通过类型检查。
- 前端构建验证全局 store 缓存玩家基础信息、今日目标和最近奖励通过类型检查。
- 前端构建验证背包与坊市 loading、empty、disabled reason 状态通过类型检查。

---

## 七、建议调整后的优先级

当前不建议优先做：

- 完整宗门系统
- 玩家市场
- 拍卖
- 高惩罚 PVP
- 多人副本

原因：

这些系统都会依赖经济、状态、幂等、记录、权限。如果当前基础不稳，越做越难修。

建议优先级：

1. 探索 session 与战斗幂等。
2. 今日目标行为事件化。
3. 状态效果与丹毒。
4. 记录页。
5. 修仙叙事层：突破、探索、离线收益、战斗总结。
6. 前端基础体验：路由守卫、全局状态、加载/空/禁用态。
7. 战斗策略化：五行、姿态、cooldown、木人阁。
8. 配置校验。
9. 安全基线。
10. 装备系统。
11. 宗门基础。
12. 市场与交易税。

---

## 八、下一阶段完成定义

下一阶段不是以“新增多少页面”判断，而是以以下条件判断：

1. 当前探索和战斗不能被重复刷奖励。
2. 玩家行为无论从哪个页面触发，都能正确推进今日目标。
3. 奖励、物品、探索、战斗都有可追溯记录。
4. 丹药有境界限制和副作用。
5. 战斗至少有 MP、cooldown、Buff 回合三类策略约束。
6. 前端能解释“为什么按钮不能点”。
7. 配置错误能在测试中暴露。
8. 未登录、登录失效、WebSocket 订阅都有统一安全处理。
9. 突破、探索、离线收益至少有分段叙事反馈。
10. 默认游戏主题下不再出现“工单/事项/协作方”等伪装文案。

满足以上条件后，再进入装备、宗门、市场，会更稳。

---

## 九、对 review/deep_player_review.md 的采纳结果

已采纳并纳入本计划：

- 突破叙事系统。
- 探索事件扩写和分支叙事。
- NPC 背景与台词。
- 世界日志 / 世界纪事方向。
- 探索前情报系统。
- 战斗姿态、五行克制、技能成长。
- 丹毒系统。
- 登录自动结算和闭关收获弹层。
- 修炼速率可视化。
- 路由守卫、全局状态、加载态、错误提示。
- 战斗页去除伪装文案。

暂不立即采纳：

- 音乐和音效：可以做，但不是下一阶段阻塞项。
- 原著角色和强 IP 事件：存在版权和世界观依赖，先用原创等价内容。
- 完整宗门战、世界 Boss、多人副本：依赖权限、记录、经济、匹配和战斗策略，后置。

调整后的原则：

```text
先让系统不能被刷
再让行为有叙事和重量
再扩展装备、宗门、市场
```
