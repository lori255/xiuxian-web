# 一期详细设计:多人战斗引擎(同场共战房)

日期:2026-06-12
前置依赖:无(与快赢包、二期可并行)
上游文档:《玩法扩展总体规划》
下游消费方:三期周本、四期灵宠、五期宗门论剑

## 目标

把战斗房从 1v1 扩展为**我方 1~3 个战斗单位 vs 敌方 1~3 个战斗单位的同场回合制**:在线真人各自出招,缺席/离线/借用单位由统一傀儡 AI 代打。现有所有 1v1 玩法作为"单单位特例"在新模型上运行。本期交付验证场景"结伴狩猎"。

## 现状基础(已核实)

- `BattleEngine.java`(880 行):回合制结算、姿态(ATTACK/DEFENSE/CHARGE)、五行克制、等级压制、buff 三段式(`NAME:rounds:magnitude`)、控制压力、SHIELD_BREAK 等效果齐备——**结算原语全部按"单位对单位"书写,天然可复用**。
- `BattleService.java`(1650 行):房间生命周期、Redis 存储、回合超时自动结算(`settleExpiredActiveRooms`)、PVE/PVP/世界 Boss/秘境四类入口。
- 离线自动应战:切磋已支持用对方快照+已装配功法自动出招——傀儡 AI 的行为内核现成。

## 核心模型改造

### 1. 战斗单位(BattleUnit)

`BattleFighter` 泛化为 `BattleUnit`:

```
BattleUnit {
  unitId          // 房间内唯一
  side            // ALLY / ENEMY
  slotIndex       // 0..2,决定行动序
  controller      // PLAYER(在线真人) / PUPPET(玩家快照AI) / NPC
  playerId?       // PLAYER/PUPPET 时有值
  npcTemplateId?  // NPC 时有值
  statsSnapshot   // 进场时快照(effectiveStats 口径)
  hp/mp/buffs/controlPressure/stance
  pendingAction?  // 本回合已锁定的动作
  alive
}
```

房间持有 `List<BattleUnit>`(≤6)。**1v1 即 ALLY×1 + ENEMY×1,所有现有入口改为构造单单位房间,行为不变。**

### 2. 回合流程

1. 回合开始,`roundDeadline = now + battle.round_seconds`(沿用现有配置);
2. 所有 PLAYER 单位提交动作:`{skillCode, stance, targetUnitId?}`;PUPPET/NPC 不提交;
3. 全部 PLAYER 提交完成或到达 deadline 后进入结算:未提交的 PLAYER 按傀儡逻辑代打(沿用现有超时自动出招语义);
4. 结算顺序固定交错:ALLY[0]→ENEMY[0]→ALLY[1]→ENEMY[1]→ALLY[2]→ENEMY[2],死亡单位跳过;行动时若目标已死,单体技能自动重定向到对面首个存活单位;
5. 回合结束统一 `tickBuffs`,判定整侧全灭 → 结束结算;否则进入下一回合。

不引入速度属性(现有属性体系无速度,本期不加),行动序由 slotIndex 决定——周本中"出场槽位顺序"本身成为策略点。

### 3. 目标选择与技能作用域

`skill` 表新增列 `target_scope VARCHAR(24) DEFAULT 'SINGLE_ENEMY'`:

| 值 | 语义 | 默认归类 |
|---|---|---|
| SINGLE_ENEMY | 单体敌方(需 targetUnitId,缺省=敌首个存活) | 现有全部伤害/控制技 |
| ALL_ENEMY | 敌方全体(数值 ×0.6,逐个结算克制/压制) | 本期不配,留给周本 Boss 技与后续 AOE 功法 |
| SELF | 自身 | 现有护盾/回复技 |
| SINGLE_ALLY | 单体我方(可指向队友) | HEAL/HOT/SHIELD 类迁移为可选我方 |
| ALL_ALLY | 我方全体(数值 ×0.6) | 留给护持职责技能 |

迁移脚本按技能类型批量回填 target_scope;HEAL/SHIELD 类置为 SINGLE_ALLY(默认目标自己,完全向后兼容)。

### 4. 傀儡 AI(UnitAutoActService)

抽取现有两处自动出招逻辑(NPC 决策 `NpcDecisionService`、切磋离线应战)合并为 `UnitAutoActService`:

- 输入:单位状态 + 可用技能(玩家单位=已装配功法,NPC=技能配置)+ 战场快照;
- 策略(与现状对齐,不做超玩家智能):优先可用的最高伤害技,MP 不足降级普攻;HEAL 类在自身或血量最低队友 <40% 时使用;控制技对未受控敌方按现有概率使用;
- PLAYER 超时、PUPPET、NPC 三种场景共用,保证"傀儡=离线应战"的行为一致性。

### 5. 快照借用

`PlayerSnapshotService.buildAllyUnit(ownerPlayerId)`:用目标玩家的 `effectiveStats` + 已装配功法构造 PUPPET 单位(切磋离线应战同口径)。本期供"结伴狩猎"借离线好友;三期周本复用并叠加分成规则。借用需对方为好友或同宗门成员(复用现有关系数据);同一玩家快照同一时刻只能被一个房间借用(Redis 锁,TTL=房间寿命)。

### 6. 房间存储与兼容

- Redis 序列化新增 `schemaVersion=2`;**发版前用现有 `settleExpiredActiveRooms` 机制强制结清全部存量房间**(运维步骤写入发版清单),不做双格式解析。
- 房间内每个真人参与者通过 `/queue/events` 收到 `BATTLE_ROOM_UPDATED`(新增事件类型,回合结算后推送全量战场快照);前端战斗页改为"推送驱动 + 轮询兜底"。

## 验证场景:结伴狩猎

- 入口:世界页节点上新行动"结伴狩猎";队长邀请 1~2 名在线好友(WS 邀请,沿用切磋邀请模式,60 秒应答),或选择 1 名离线好友/宗门成员快照作为傀儡同伴;
- 临时小队存 Redis(TTL 30 分钟),不落库——固定队伍表留给三期;
- 敌方:该节点野怪模板 ×(队伍人数),属性按现有野怪 ×1.1;
- 次数:每人每日 3 次(`hunt.daily_limit=3`),不消耗探索次数;
- 产出:人均 = 单人打同级野怪的 1.2 倍灵石/材料(`hunt.reward_multiplier=1.2`,协作激励但不碾压单人);被借快照的离线玩家获材料的 30%(`puppet.lend_reward_percent=30`),提前验证三期分成规则;
- 产出中的辅料计入周上限。

## API

- `POST /api/hunt/invite`、`POST /api/hunt/respond`、`POST /api/hunt/start`(含借用快照参数)、复用 `POST /api/battle/act`(请求体增加 targetUnitId,旧客户端不传则走默认目标);
- `GET /api/battle/room/{id}` 响应扩展为多单位结构(数组化,1v1 时数组长度 1,前端兼容层处理)。

## 前端改造

- 战斗页(BattleView):敌我双方各最多 3 个单位状态条(HP/MP/buff 图标/姿态);单体技能点选目标(默认高亮当前目标);我方其他单位显示"已出招/思考中/傀儡"状态;
- 结伴狩猎入口与邀请弹层(复用切磋邀请组件);
- 1v1 视觉与现状保持一致(单单位时布局退化为现有样式)。

## 配置项(game_config)

`battle.room.max_ally_units=3`、`battle.aoe_damage_percent=60`、`hunt.daily_limit=3`、`hunt.reward_multiplier=1.2`、`hunt.enemy_stat_percent=110`、`puppet.lend_reward_percent=30`。

## 实施步骤

1. `BattleUnit` 模型与房间结构改造,1v1 入口全部迁移(行为等价);
2. 回合收集/结算循环多单位化 + 交错行动序 + 目标重定向;
3. `target_scope` 列与迁移回填,目标选择 API;
4. `UnitAutoActService` 抽取合并(回归切磋离线应战行为不变);
5. WS `BATTLE_ROOM_UPDATED` 推送 + 前端战斗页多单位化;
6. 快照借用服务 + 借用锁;
7. 结伴狩猎(小队 Redis 模型、入口、产出、次数);
8. 全量回归 + 实跑迁移与应用验证 + player_guide 更新(新增"结伴狩猎"章节)。

步骤 1~2 是关键路径;3~7 可部分并行。

## 回归清单(必须全过)

| 场景 | 验证点 |
|---|---|
| 野怪 PVE | 出招/姿态/胜负/掉落与改造前一致 |
| NPC 斗法 | NPC 决策行为不变 |
| 切磋(在线/离线应战) | 邀请、超时自动出招、战报 |
| 世界 Boss | 伤害汇入共享血池、贡献档 |
| 秘境战斗层 | WAITING_BATTLE 状态流转、战败重试 |
| 事件链战斗 | effect=BATTLE 路由 |
| 回合超时 | settleExpiredActiveRooms 对多单位房间生效 |
| 天象修正(若快赢包已上) | 多单位下逐单位生效 |

## 风险与对策

- **风险:核心引擎改造影响所有战斗玩法。** 对策:1v1 等价迁移先行并全量回归后,才开发结伴狩猎;Redis 房间发版前清场;战斗结算单测覆盖交错行动序/目标重定向/全灭判定。
- **风险:前端战斗页改动大。** 对策:多单位布局做成单单位的超集,1v1 视觉不变,降低感知风险。

## 工作量估计

后端约 10~14 人日(其中模型与结算循环 ~6),前端约 5~7 人日。为全规划最大单项,但属一次性平台投资,三期/四期/五期论剑直接复用。
