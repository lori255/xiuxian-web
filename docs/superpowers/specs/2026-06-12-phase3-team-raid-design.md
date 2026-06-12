# 三期详细设计:组队周本与 roll 点分配

日期:2026-06-12
前置依赖:一期多人战斗引擎(硬依赖)、二期本命法宝(主材消费方,建议先行或同期)
上游文档:《玩法扩展总体规划》

## 目标

3 人固定队的周常大型副本:72 小时副本窗口 + 约战窗口,多阶段(小 Boss×3 → 机关层 → 终 Boss),职责构成,失败有代价,产出本命法宝主材与法宝胚,稀有掉落 roll 点分配。它与世界 Boss 的本质区别:**队友的行为改变你的战场**(同场共战 + 阶段状态延续),且存在真实的"开荒失败"。

## 队伍系统(固定队)

```sql
CREATE TABLE raid_team (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(32) NOT NULL,
  leader_id BIGINT NOT NULL,
  created_at DATETIME, disbanded_at DATETIME NULL
);
CREATE TABLE raid_team_member (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  team_id BIGINT NOT NULL,
  player_id BIGINT NOT NULL,
  role VARCHAR(16) NOT NULL,         -- MAIN(主攻)/BREAK(破势)/GUARD(护持)
  joined_at DATETIME,
  UNIQUE KEY uk_team_player (team_id, player_id),
  UNIQUE KEY uk_team_role (team_id, role)   -- 职责不可重复
);
```

- 每名玩家同时只能在一支固定队(member 表对 player_id 全局唯一约束由服务层保证,允许退队后另组,退队冷却 24 小时防周内反复横跳);
- 邀请走 WS(复用切磋邀请模式);队长可解散、可换人(本周已开本则锁定名单);
- 职责三选一且队内唯一,职责效果(入 game_config):
  - **主攻 MAIN**:造成伤害 +20%;
  - **破势 BREAK**:对护盾与机关判定伤害 ×2,其余伤害 -30%;
  - **护持 GUARD**:自身伤害 -25%;战斗中"护持令"指令(本命位之外的内置指令):为全队施加 1 回合减伤 15% 或净化我方单体 1 个减益,每场限 3 次。
- **傀儡补位**:不足 3 人可借离线好友/宗门成员快照占一个职责位(一期借用服务复用);被借玩家获当期材料产出的 30%,不占 roll 点资格,不消耗其周本次数;每队至多 1 个傀儡位(保持"组队"本质)。

## 周本模板与阶段

```sql
CREATE TABLE raid_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE, name VARCHAR(64) NOT NULL,
  min_realm VARCHAR(32) NOT NULL, boss_element VARCHAR(16) NOT NULL,
  description VARCHAR(255), enabled TINYINT DEFAULT 1
);
CREATE TABLE raid_stage_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  raid_code VARCHAR(64) NOT NULL,
  stage_index INT NOT NULL,                  -- 1..5
  stage_type VARCHAR(24) NOT NULL,           -- SMALL_BOSS / MECHANISM / FINAL_BOSS
  npc_group_json JSON NULL,                  -- 战斗阶段的敌方单位组(模板id+倍率)
  mechanism_json JSON NULL,                  -- 机关层:所需物品与数量
  UNIQUE KEY uk_raid_stage (raid_code, stage_index)
);
```

首发两个周本(对应两个境界段,Boss 五行属性逐周轮换,利用现有五行克制让不同灵根/路线轮流高光):

- **荒古兽王窟**(练气后期~筑基):3 小 Boss(石鳞蛮兽/穴居蛛母/嗜血狼王)→ 兽骨阵机关层 → 终 Boss 荒古兽王;
- **焚天炉狱**(筑基中后期):3 小 Boss → 炉心熄火机关层 → 终 Boss 炉狱炎魔。

阶段规则:

- **小 Boss ×3(stage 1~3)**:可任意顺序挑战,每场为一次 3vN 同场共战(小 Boss + 1~2 随从);**每个小 Boss 要求"最后一击者"互不相同**(服务层校验),保证三人都有主场;
- **机关层(stage 4)**:非战斗,三人累计提交指定物品(探幽情报记录 ×3 + 指定灵纹辅料 ×6,均为探索产出——把探索绑进周本准备),凑齐即过;队内有破势职责时需求量 -30%(向上取整);
- **终 Boss(stage 5)**:3v1 共战,Boss 带护盾相位(需破势)、毒雾相位(需护持净化)、狂暴相位(主攻输出窗口);**Boss 血量跨尝试持久化**——一次未打穿(全灭或达到回合上限 30 回合),血量保留,下次接着打。

## 副本运行实例

```sql
CREATE TABLE raid_run (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  team_id BIGINT NOT NULL, raid_code VARCHAR(64) NOT NULL,
  week_key VARCHAR(16) NOT NULL,
  started_at DATETIME, expires_at DATETIME,        -- +72h
  scheduled_window_start DATETIME NULL,            -- 约战窗口(30分钟)
  stage_state_json JSON NOT NULL,                  -- 各阶段:cleared/最后一击者/Boss剩余HP/凶性层数/团队减益
  status VARCHAR(24) NOT NULL,                     -- ACTIVE/CLEARED/FAILED
  UNIQUE KEY uk_team_week (team_id, week_key)      -- 每队每周一本
);
CREATE TABLE raid_run_attempt (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  run_id BIGINT NOT NULL, player_id BIGINT NOT NULL,
  stage_index INT NOT NULL, battle_room_id VARCHAR(64),
  result VARCHAR(16), created_at DATETIME
);
```

- **周资格**:每周一 UTC 00:00 重置;每队每周开本 1 次;**每名成员每周 3 次"战斗阶段出战"次数**(发起或参与一场阶段战斗计 1 次,傀儡不计被借者次数);
- **失败代价**:战斗阶段未击破,该阶段 Boss"凶性"+8% 攻击(上限 +40%,记入 stage_state_json);72 小时到期未通关 → run 标记 FAILED,终 Boss 已损血量按 30% 回复折算为下周该队同 Boss 的初始减血(安慰性继承),当周仅发放基础参与奖(主材 2/人);
- **约战窗口**:队长可设定一个 30 分钟窗口并通知全队(WS + 上线提醒);窗口无数值加成——在线真人自己操作天然强于傀儡 AI,即是奖励;窗口内阶段战斗结算后自动询问"继续下一阶段?",支持连续作战的流畅体验。

## 掉落与 roll 点

```sql
CREATE TABLE raid_loot_roll (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  run_id BIGINT NOT NULL, item_template_id BIGINT NOT NULL, quantity INT NOT NULL,
  deadline DATETIME NOT NULL,                       -- 通关后 +48h
  assigned_player_id BIGINT NULL, settled TINYINT DEFAULT 0
);
CREATE TABLE raid_loot_roll_entry (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  roll_id BIGINT NOT NULL, player_id BIGINT NOT NULL,
  roll_value INT NULL,                              -- 1~100,NULL=未表态
  UNIQUE KEY uk_roll_player (roll_id, player_id)
);
```

- **固定产出(不 roll)**:通关每人主材 ×6;全程零失败(无凶性叠加)追加"完美通关"主材 ×2/人;首通法宝胚:队内尚无法宝者各得 1(若全队已有则折算主材 ×3);
- **roll 池(1~2 件/周)**:稀有品从 `raid_loot_pool`(raid_code, item_template_id, weight)按权重抽取:高阶辅料礼包、稀有配方、限定称号道具等;
- roll 规则:真人成员可"需求 roll(1~100)"或"放弃";48 小时未表态视为放弃;全放弃则系统按主材缺口最大者分配;roll 结果(含点数)写入世界纪事并推送聊天频道——欧非话题是小群体社交核心;
- 傀儡(被借玩家)不参与 roll。

## 数值核算

- 主材周入:通关 6~8/人(基础 6 + 完美 2),对照二期锻造表全程期望主材约 84(基础 57 + 失败损耗)≈ 顺利 8 周、平均 12 周成型,与总规划吻合(辅料充足与运气好的玩家走下限);
- Boss HP 标定方法:取目标境界段玩家平均面板,按"3 人 × 每场 30 回合 × 2~3 场打穿终 Boss"反推(开服按此公式配置,首两周按实际战斗流水校准);小 Boss = 终 Boss 的 25%~30% HP;
- 终 Boss 技能伤害标定:单回合对单人伤害 ≤ 该境界玩家 maxHp 的 35%(保证护持净化与减伤有操作空间,不出现一回合秒人)。

## API 与前端

- 队伍:`POST /api/raid/team/create|invite|respond|leave|disband|set-role|set-puppet`;
- 副本:`GET /api/raid/current`、`POST /api/raid/start`、`POST /api/raid/stage/challenge`(进入共战房)、`POST /api/raid/stage/mechanism-contribute`、`POST /api/raid/schedule-window`;
- roll:`GET /api/raid/loot`、`POST /api/raid/loot/roll`、`POST /api/raid/loot/pass`;
- WS 新增 `RAID_UPDATED`(阶段进度/凶性/窗口提醒/roll 动态推送全队);
- 前端:新 RaidView——阶段地图(5 个节点的推进图)、队伍面板(职责/出战次数/傀儡标记)、机关层提交面板、roll 点弹层(倒计时+全队点数)、约战窗口日历。

## 配置项(game_config)

`raid.window_hours=72`、`raid.member_weekly_attempts=3`、`raid.ferocity_per_fail_percent=8`、`raid.ferocity_cap_percent=40`、`raid.fail_carryover_percent=30`、`raid.role_main_damage_percent=20`、`raid.role_break_bonus_percent=100`、`raid.role_break_penalty_percent=30`、`raid.role_guard_reduction_percent=25`、`raid.mechanism_break_discount_percent=30`、`raid.loot_roll_hours=48`、`raid.base_main_material=6`、`raid.perfect_bonus_material=2`、`raid.fail_week_material=2`、`raid.puppet_max_per_team=1`。

## 实施步骤

1. 队伍系统(表/邀请/职责/傀儡位)+ 前端队伍面板;
2. 周本模板与两个首发副本配置(NPC 组、机关、loot 池);
3. raid_run 状态机:开本/阶段挑战(构造共战房)/机关提交/凶性与血量持久化/到期结算;
4. 职责战斗修正接入引擎(以单位标记+结算系数实现,不改引擎内核);
5. 固定产出与 roll 点全流程 + 纪事/聊天广播;
6. 约战窗口与提醒;法宝胚来源从世界 Boss 切换为周本(`natal.embryo_source=RAID`);
7. 全量回归(一期清单 + raid 专项)+ 实跑迁移验证 + player_guide 新增"组队周本"章节;
8. 上线后两周数值观测:通关率(目标 60%~80%)、平均尝试次数、主材通胀核对。

## 验收标准

- 三职责唯一约束、最后一击者互异、机关折扣、凶性叠加、跨尝试血量、72h 到期结算全部按规则执行;
- 傀儡补位分成 30%、不占 roll、每队限 1 正确;
- roll 全流程(表态/超时/系统分配/广播)正确,48h 边界用 UTC 口径测试;
- 周资格与次数在周一 UTC 重置;player_guide 已更新。

## 工作量估计

后端约 12~15 人日,前端约 6~8 人日;风险集中在 raid_run 状态机与引擎回调的并发正确性(开打/结算/到期三处加分布式锁,沿用项目既有锁模式)。
