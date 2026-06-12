# 快赢包详细设计(天象灵潮 · 试炼塔 · 探索密度调参)

日期:2026-06-12
前置依赖:无(不依赖多人引擎,可立即实施)
上游文档:《玩法扩展总体规划》

## A. 天象灵潮

### 目标

让"今天和昨天有什么不同"有答案:每天全服生效 1~2 条随机天象词条,影响战斗、副业、掉落、探索、坊市等子系统,幅度 ≤ ±15%。

### 数据模型

```sql
CREATE TABLE sky_phenomenon_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE,        -- 如 FIRE_TIDE
  name VARCHAR(64) NOT NULL,               -- 火灵潮
  description VARCHAR(255) NOT NULL,       -- 公告文案
  effect_json JSON NOT NULL,               -- 效果数组,见下
  weight INT NOT NULL DEFAULT 100,         -- 抽取权重
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME, updated_at DATETIME
);

CREATE TABLE world_sky_phenomenon (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  phenomenon_code VARCHAR(64) NOT NULL,
  active_date DATE NOT NULL,               -- UTC 日界,与探索每日重置一致
  created_at DATETIME,
  UNIQUE KEY uk_date_code (active_date, phenomenon_code)
);
```

`effect_json` 为类型化条目数组,首批支持 6 种效果类型(每种对应一个明确的代码挂载点):

| type | 参数 | 挂载点 |
|---|---|---|
| BATTLE_ELEMENT_DAMAGE | element, percent | `BattleEngine` 元素伤害修正处(五行克制旁) |
| CRAFT_OUTPUT_BONUS | professionCode, extraCount | `ProfessionService.craft` 产出处 |
| DROP_RATE | itemTag, percent | 掉落结算(`drop_rule` 命中后数量/概率修正) |
| DELVE_RISK | percent | `WorldMapService` 探幽风险计算 |
| DELVE_COMPLEX_EVENT | percent | 探幽复杂事件触发率 |
| MARKET_FEE | percent | 坊市挂单手续费计算 |

首批配置 10 条天象(示例):火灵潮(火系伤害+10%、炼丹产出+1)、地脉震动(矿类掉落+50%)、心魔低语(探幽风险+10%、复杂事件率+15%)、灵市繁荣(坊市手续费-50%)、金风肃杀(金系伤害+10%)、木气滋长(草药类掉落+50%)、水月澄明(水系伤害+10%、炼丹产出+1)、土脉厚载(土系伤害+10%、修理材料消耗-1,下限1)、雷霆夜(雷系伤害+12%)、灵雾蔽日(探幽风险-10%、产出-5%)。

### 服务与轮换

- `SkyPhenomenonService`:仿 `GameConfigService` 做 60 秒 TTL 内存缓存,对外暴露 `activeEffects(type)` 查询;各挂载点读它,无天象时返回空(零修正)。
- 每日轮换:定时任务在 UTC 00:00 按权重不重复抽取 N 条(`sky.daily_count`,默认 2)写入 `world_sky_phenomenon`,随后:写一条世界纪事 + WS 广播(`/topic/events`,新增事件类型 `SKY_PHENOMENON_UPDATED`)。
- 启动兜底:应用启动时若当日无记录则立即补抽(防止发版跨过零点)。

### API 与前端

- `GET /api/world/sky-phenomenon/today`:返回当日天象(code/name/description/效果摘要)。
- 前端:洞府页与世界页顶部各加一条天象横幅;登录后首屏可见。

### 配置项(game_config)

`sky.daily_count=2`,`sky.effect_percent_cap=15`(服务端强制截断,防配置失误)。模板表接入 GM 后台 catalog(AdminResourceService)。

### 数值边界

- 所有 percent 效果服务端按 ±15% 截断;CRAFT_OUTPUT_BONUS 的 extraCount ≤ 1。
- 天象只做"修正",不做"开关"(不会出现"今天不能炼丹"这类负体验)。

## B. 试炼塔(心魔塔)

### 目标

单人 PVE 爬塔,每周一重置;全服同一套层词条(同卷可比),排行榜+周结算辅料,为不爱社交的玩家提供锻造材料单人通道。

### 数据模型

```sql
CREATE TABLE tower_modifier_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE,
  name VARCHAR(64) NOT NULL,
  description VARCHAR(255) NOT NULL,
  effect_json JSON NOT NULL,        -- 如 {"enemyAttackPercent":20,"playerControlAlwaysHit":true}
  weight INT NOT NULL DEFAULT 100,
  enabled TINYINT NOT NULL DEFAULT 1
);

CREATE TABLE tower_week (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  week_key VARCHAR(16) NOT NULL UNIQUE,   -- ISO 周,如 2026-W24
  seed BIGINT NOT NULL,
  modifier_json JSON NOT NULL             -- 各层段生效的词条,生成后固定
);

CREATE TABLE player_tower_progress (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  player_id BIGINT NOT NULL,
  week_key VARCHAR(16) NOT NULL,
  highest_floor INT NOT NULL DEFAULT 0,
  sweep_used TINYINT NOT NULL DEFAULT 0,
  weekly_reward_claimed TINYINT NOT NULL DEFAULT 0,
  updated_at DATETIME,
  UNIQUE KEY uk_player_week (player_id, week_key)
);
```

### 核心规则

- **层敌人生成**:从按境界段标记的 NPC 模板池抽取,属性按层数线性放大:HP ×(1+0.15×层数)、攻击 ×(1+0.10×层数)、防御 ×(1+0.08×层数)。增长系数入 game_config(`tower.hp_growth_percent=15` 等)。
- **周词条**:每周一 UTC 00:00 任务用当周 seed 生成:1~9 层无词条,10~19 层 1 条,20 层起 2 条;写入 `tower_week.modifier_json`,全服一致。战斗构造时(source=TOWER)读取并应用。
- **战斗**:复用现有 1v1 引擎,新增 battle source 类型 TOWER;胜利层数 +1,失败可无限重试(敌人不变)。挑战不消耗探索次数,无每日限制(塔的难度曲线即闸门)。
- **扫荡(登塔令)**:每周重置后可一次性扫荡至 `floor(上周最高层 × 0.8)`,获得途径各层首通灵石的 50%,从该层继续挑战;每周限一次(`sweep_used`)。
- **奖励**:
  - 每层首通灵石 = `15 + 5 × 层数`(写入公式,不配表);
  - 每 5 层里程碑走 `reward_rule`(owner_type=TOWER_MILESTONE):丹药/材料;
  - 周结算辅料 = `floor(本周最高层 ÷ 5)`,上限 10,记入辅料周上限计数(见 D 节);玩家点击领取(`weekly_reward_claimed`),过期作废不补发;
  - 排行榜:复用现有 ranking 框架新增 TOWER 榜(按本周最高层,平层比先达成时间)。
- **辅料物品先行建档**:5 种"灵纹"材料(金纹石/木纹砂/水纹珠/火纹晶/土纹璞,MATERIAL 类,品质 RARE),用途文本标注"本命法宝锻造(待开放)"——二期前即可积攒,制造期待。

### API 与前端

- `GET /api/tower/status`(本周词条、我的层数、可扫荡性)、`POST /api/tower/challenge`、`POST /api/tower/sweep`、`POST /api/tower/claim-weekly`、`GET /api/tower/ranking`。
- 前端新增 TowerView(行动菜单入口):词条展示、当前层敌人预览(复用战力评估的胜率提示)、排行榜。

### 数值校验

第 10 层敌人约为同境界野怪的 2.5 倍 HP/2 倍攻击,预期练气中期玩家周上限 8~12 层、筑基 18~25 层;周辅料 2~5 个,占周上限 20 的 10%~25%,不挤占探索动力。上线后按首周实际分布微调增长系数。

## C. 探索密度调参

1. **复杂事件触发率**:`world.delve.complex_event_chance` 30 → 50(线上 game_config 直接调整,迁移脚本同步更新默认值供新环境)。
2. **探幽深度里程碑**:每个地图节点"首次到达第 3 层"与"首次探明全部层数"各发一次性奖励。
   - 奖励走 `reward_rule`(owner_type=DELVE_MILESTONE,owner_id=node_id,按里程碑类型分组);
   - 新表 `player_delve_milestone`(player_id, node_id, milestone_type, claimed_at,唯一键三列);
   - 在 `WorldMapService.delveDeeper`/`enterCore` 达成处触发,即时发放并推送。
   - 数值:第 3 层里程碑 = 30~60 灵石 + 1 辅料;探明全层 = 80~150 灵石 + 2 辅料 + 该节点主题材料 ×2(计入辅料周上限)。
3. **内容扩容(纯数据,GM 后台/SQL 批量)**:
   - 事件链 11 → 30 条:按 7 类地形 × 练气/筑基/金丹三段分布,每条 3 步、至少 2 个有意义分支结局;
   - 探幽复杂事件 `delve_event_template` 扩至 25 条左右,深层(DEEP)占比 ≥ 40%(深层应当更有故事密度)。
   - 内容写作可由 GM 后台批量录入,不阻塞代码发版。

## D. 辅料周上限基础设施(预埋)

```sql
CREATE TABLE player_weekly_material_counter (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  player_id BIGINT NOT NULL,
  week_key VARCHAR(16) NOT NULL,
  counter_type VARCHAR(32) NOT NULL DEFAULT 'AUX_MATERIAL',
  count INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_player_week_type (player_id, week_key, counter_type)
);
```

- `MaterialCapService.tryGrant(playerId, count)`:达到 `material.weekly_auxiliary_cap`(默认 20)后,后续辅料掉落自动替换为等值灵石(每个 25 灵石),并在奖励文案中说明"本周灵纹收集已达上限"。
- 试炼塔周结算、探幽里程碑、复杂事件、秘境 Boss 层的辅料发放全部经过此服务。

## 实施步骤

1. 辅料物品建档 + 周上限计数服务(D,被 A/B/C 依赖);
2. 天象:表+模板数据+轮换任务+`SkyPhenomenonService`+六个挂载点+API+前端横幅;
3. 试炼塔:表+词条池+周重置任务+战斗接入+奖励/扫荡/排行+前端页;
4. 探索调参:配置调整+里程碑表与触发+内容扩容(内容可持续滚动,不卡发版);
5. 验证:实跑 Flyway 迁移与应用(测试环境注意 JVM=UTC/MySQL=+8,定时任务用 UTC 口径);同步更新 player_guide。

## 验收标准

- 当日天象对战斗伤害与炼丹产出实测生效,纪事/横幅可见,GM 后台可增删模板;
- 试炼塔可爬层、词条全服一致、扫荡与周结算正确,辅料计入周上限,排行榜可见;
- 探幽复杂事件率实测约 50%,里程碑只发一次,辅料超限自动折灵石;
- player_guide 新增"天象""试炼塔"章节并更新探索章节。

## 回归关注点

战斗伤害公式挂载天象修正后,需回归:普通 PVE、切磋、世界 Boss、秘境战斗(确认无天象时零修正路径)。掉落修正需回归 drop_rule 全链路。

## 工作量估计

后端约 5~7 人日,前端约 3~4 人日,内容(事件链/事件扩容)持续滚动;无高风险改造。
