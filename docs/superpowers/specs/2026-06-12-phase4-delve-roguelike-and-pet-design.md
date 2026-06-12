# 四期详细设计:探幽 Roguelike 化与灵宠系统

日期:2026-06-12
前置依赖:探幽改造无前置;灵宠战斗形态依赖一期多人引擎
上游文档:《玩法扩展总体规划》

# A. 探幽 Roguelike 化

## 目标

线上探索次数已达 99/日,玩家重复"点深入"的疲劳是单调感主因。本改造把每次探幽变成一次小构筑:**每层三岔路选择 + 探幽词条(单次探幽内生效的临时增益)**,让"这次探幽"与"上次探幽"不同。

## 三岔路机制

`delveDeeper` 改为两段式:先选路,后推进。

- 每层推进前,由本次探幽的会话种子生成 3 条岔路(同层三选一):

| 路型 | 效果(在现有 risk/yield 机制上修正) |
|---|---|
| 稳径(SAFE) | 本层产出 ×0.8,风险增量 -50%,不触发挫折 |
| 险径(RISK) | 本层产出 ×1.6,风险增量 ×2,挫折保留率额外 -10%(更疼) |
| 异径(EVENT) | 本层产出 ×0.6,复杂事件触发率 +40%(几乎必遇事件) |

- 岔路文案由节点地形渲染(矿洞的"塌方暗道/矿脉支洞/幽声裂隙"等,模板文案表驱动);
- 会话种子在 `startDelve` 时生成存入 `player_node_delve`(新增 `session_seed`、`current_route` 字段),保证刷新页面不重 roll;
- 兼容:不选择岔路前不能"深入"(前端引导);旧字段与挫折/收手结算逻辑保持不变,岔路只做参数修正。

## 探幽词条(临时增益)

```sql
CREATE TABLE delve_boon_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE, name VARCHAR(64) NOT NULL,
  description VARCHAR(255) NOT NULL,
  effect_json JSON NOT NULL,     -- {"yieldPercent":15} / {"riskFlat":-8} / {"setbackKeepPercent":10} / {"complexEventPercent":10} / {"terrainBonus":{"terrain":"MINE","yieldPercent":25}}
  rarity VARCHAR(16) NOT NULL,   -- COMMON/RARE/EPIC
  weight INT NOT NULL DEFAULT 100, enabled TINYINT DEFAULT 1
);
```

- 每深入 2 层,提供一次"三选一"词条(种子驱动;稀有度权重 COMMON 70/RARE 25/EPIC 5);
- 已选词条存 `player_node_delve.boons_json`,仅本次探幽会话内生效,收手/过期即清空;
- 词条修正在 `WorldMapService` 计算 risk/yield/事件率处统一聚合(与天象修正同点位叠加,天象在外层、词条在内层,均有 ±cap);
- 首批词条 15 条,EPIC 示例:"地脉共鸣"(本次探幽辅料掉落 +1,仍计周上限)、"踏雪无痕"(挫折必定保全已得收获)。

## 配置项

`delve.route_safe_yield_percent=80`、`delve.route_risk_yield_percent=160`、`delve.route_event_bonus_percent=40`、`delve.boon_interval_layers=2` 等;词条/岔路模板接入 GM 后台。

## 验收标准

- 岔路修正与词条叠加数值正确(单测覆盖三路型 × 词条组合);种子稳定(刷新不变);
- 与天象、辅料周上限正确叠加;旧探幽会话(无岔路字段)兼容结算;
- player_guide 探索章节重写。

# B. 灵宠系统

## 目标

给单人日常加一个长线养成与战斗变量:探索中"降服"妖兽,携带 1 只参与单人战斗(多人引擎的我方第 2/3 单位),喂养升级,可随派遣。**红线:灵宠战力为本体 30%~40%;周本 3 真人满编时不可携宠;首版不进入切磋/排位等 PVP。**

## 数据模型

```sql
CREATE TABLE pet_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE, name VARCHAR(64) NOT NULL,
  element VARCHAR(16) NOT NULL,            -- 五行/雷
  rarity VARCHAR(16) NOT NULL,             -- COMMON/RARE/EPIC
  stat_percent_json JSON NOT NULL,         -- 相对主人面板的占比,如 {"hp":35,"attack":38,"defense":30}
  skill_pool_json JSON NOT NULL,           -- 可习得技能池(skill code 数组,从中随机 1~2)
  capture_source_json JSON NOT NULL,       -- 允许降服的来源标签
  description VARCHAR(255), enabled TINYINT DEFAULT 1
);
CREATE TABLE player_pet (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  player_id BIGINT NOT NULL, pet_code VARCHAR(64) NOT NULL,
  nickname VARCHAR(32), level INT NOT NULL DEFAULT 1, exp BIGINT NOT NULL DEFAULT 0,
  skill_json JSON NOT NULL,                -- 实际习得的技能
  active TINYINT NOT NULL DEFAULT 0,       -- 出战中(每人至多1只 active)
  captured_at DATETIME, INDEX idx_player (player_id)
);
```

## 降服机制

- 触发场景:探幽深层(≥3 层)战斗、秘境 Boss 层、周本小 Boss 随从——战斗胜利后,若敌方 NPC 模板带 `capturable` 标记且场景匹配,弹出"降服"选项;
- 概率:基础 COMMON 15% / RARE 8% / EPIC 3%;使用消耗品**缚灵索**(炼器副业新配方:黑铁矿×2+灵草×2)概率 ×2;每日降服尝试上限 5 次(`pet.capture_daily_limit`);
- 失败无惩罚(妖兽遁走);成功写纪事(稀有度 RARE 以上全服广播)。
- 首批宠物 10 种,按境界段与地形分布(矿洞石甲兽、林间灵狐、水泽蛟雏等)。

## 养成与战斗

- **等级**:喂养丹药/材料获得经验(每点经验来源走配置映射,炼丹副业产物为主力饲料——给丹修新出口);升级经验 = 100 × 等级²(与路线/副业同公式);等级上限随主人境界:练气 10/筑基 20/金丹 30/元婴 40;
- **面板**:出战时按 `主人 effectiveStats × stat_percent × (1 + 0.6% × 等级)` 生成快照,满级时约为主人的 40%(模板基线 30%~35%);
- **战斗形态**:单人 PVE(野怪/秘境/试炼塔/探幽触发战)中,active 灵宠自动作为我方第 2 单位入场,傀儡 AI 驱动;结伴狩猎 3 真人满编时不入场,2 人队可带 1 只补位(占第 3 槽);周本一律不入场;
- **技能**:从模板池随机 1~2 个(捕获时定型,可用"易兽丹"重 roll——炼丹新配方);
- **派遣**:active 灵宠可指派随派遣任务(同一时间二选一:出战或派遣),派遣奖励 +5%(COMMON)/+8%(RARE)/+10%(EPIC)。

## API 与前端

- `GET /api/pet/list`、`POST /api/pet/capture`(战斗结算回调内触发资格)、`POST /api/pet/feed|set-active|rename|reroll-skill`;
- 前端:整备区新增"兽栏"页(列表/喂养/出战切换);战斗页第 2 单位显示宠物名与稀有度边框;降服时机弹层。

## 配置项

`pet.capture_daily_limit=5`、`pet.capture_base_percent_common=15`(等三档)、`pet.stat_growth_percent_per_level=0.6`、`pet.longtask_bonus_percent_common=5`(等三档)、`pet.max_per_player=8`(兽栏上限,超出需放生)。

## 实施步骤

A、B 两块互不阻塞,可拆两个发版:

1. 探幽岔路(种子/选路/参数修正)→ 2. 探幽词条 → 3. 前端探幽面板改版;
4. 宠物表与模板/缚灵索与易兽丹配方 → 5. 降服流程(战斗结算回调)→ 6. 养成与出战(多人引擎单位接入)→ 7. 派遣加成 → 8. 兽栏前端;
9. 每步实跑迁移验证;player_guide 新增"灵宠"章节、重写"探索"章节;图鉴(五期)预留 pet 收集类型。

## 验收标准

- 岔路/词条按设计修正且会话内幂等;
- 降服概率、每日上限、缚灵索翻倍实测正确;灵宠面板 = 主人面板 × 占比 × 等级成长,红线场景(周本/PVP)确认不入场;
- 派遣加成正确叠加;兽栏满时引导放生;
- player_guide 已更新。

## 工作量估计

探幽改造:后端 4~5 人日,前端 3 人日。灵宠:后端 7~9 人日,前端 4~5 人日。灵宠战斗接入因一期引擎就绪而显著降本。
