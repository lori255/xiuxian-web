# 地标探幽（Push-Your-Luck）设计方案

> 目标：把当前"探明度=进度条、点按钮自动成功"的地图循环，改成"每一步都要在 **深入 / 收手** 之间做有得失的决策"的探幽探险。让深度来自**选择和方差**，而不是重复点击。

本方案为纸面设计，评审通过后再编码。复用已有：`player_node_discovery`（探明度/征服）、`player_secret_run`（run 模型范式）、核心战回流（`WORLD_NODE_CORE`）、`RewardService`、`GoalService`、世界纪事。

---

## 1. 核心循环重定义

现在：
```
走到地标 → 点4意图之一 → 自动结算小奖 → 探明度+1（每天每类一次）→ 满了出现「深入核心」→ 战斗/秘境 → 征服
```

改为：
```
走到地标 → 点【探幽】开启一次 run
  → 每一步系统按地标特性 roll 一个遭遇，给出：本步发现、累计【暂存收获】、下一步【风险%】
  → 玩家选：
       收手 → 暂存收获入背包，run 结束，探明度按本次深入层数推进
       深入 → 风险上升，可能遭遇挫折（损失部分暂存），向底层前进
  → 深入到底层（maxDepth）= 节点核心：核心守关战 / 贯通秘境 → 胜=征服+大奖，败=狼狈撤离
```

关键差异：**4 意图按钮被「探幽」单一入口吸收**。资源/线索/敌踪等不再是玩家要选的按钮，而是探幽过程中 roll 出来的"遭遇结果"。界面比现在更简洁（一个主按钮 + 深入/收手两个按钮），但每次点击都是决策。

---

## 2. 数据模型（新增一张轻量表）

```sql
player_node_delve(
  id            BIGINT PK,
  player_id     BIGINT,
  node_id       BIGINT,
  current_depth INT,            -- 已深入层数
  max_depth     INT,            -- 本节点底层（开局快照 nodeMaxDepth，3-6）
  status        VARCHAR,        -- ACTIVE / BANKED / FAILED / CLEARED
  risk_percent  INT,            -- 当前"下一步"风险
  pending_haul_json  TEXT,      -- 暂存未结算的收获（物品/灵石/exp）
  state_json    TEXT,           -- 已遇事件、受伤标记、奇遇标记等
  started_at, updated_at, expires_at
)
```

- 一个玩家同时只能有一个 `ACTIVE` 探幽（幂等、防并发重复领奖，沿用 P0 原则）。
- run 过期（如 30 分钟）自动按 `pending_haul` 结算，不浪费玩家已得收获。
- `current_depth` 收手/结算时回写 `player_node_discovery.explore_depth = GREATEST(已有, current_depth)`，**直接复用已做好的探明度/征服 UI 和核心入口**。

---

## 3. 一步（深入）的判定流程

```
深入一步：
  1) 先按 risk_percent 掷"挫折判定"
       命中 → SETBACK：损失暂存收获的一部分（默认 30-40%），并可能强制结束 run（"狼狈撤离"）
       未命中 → 进入正面/中性事件池
  2) 正面/中性池按地标 resourceTags / encounterTags / nodeType 加权 roll：
       RESOURCE  采到材料（按资源标签给物品）            常见·正面
       CLUE      线索（小额 exp，可能挂事件链/秘境入口）   常见·正面
       EMPTY     空手（只是更深一层）                    中性
       ENCOUNTER 敌遇（转入战斗，胜负影响 run）           偶发·偏险
       WINDFALL  奇遇（稀有材料/灵石/感悟）              稀有·大正面
  3) 收获进入 pending_haul（暂存，未入背包），current_depth+1，重算 risk_percent
```

**保底慷慨度（默认）**：挫折只损失"暂存"的一部分；**已经收手入背包的东西永远安全**。降低挫败感，鼓励玩家敢深入。

---

## 4. 风险曲线 与 深入/收手 数学

风险公式（候选）：
```
risk = base + perDepth * current_depth + dangerLevel * dangerK
```

给两套参数，由你选激进度：

| 参数 | 保守（鼓励深入） | 激进（收手有意义） |
|---|---|---|
| base | 6% | 10% |
| perDepth | 6% | 9% |
| dangerK | 2% | 3% |

示例：danger=3、maxDepth=5 的地标，**激进**参数下：

| 层 | 下一步风险% | 成功新增价值 | 失败损失(暂存的%) | 一路成功的累计暂存 |
|---:|---:|---:|---:|---:|
| 1 | 19 | 10 | 30% | 10 |
| 2 | 28 | 14 | 35% | 24 |
| 3 | 37 | 18 | 40% | 42 |
| 4 | 46 | 24 | 40% | 66 |
| 5(核心) | — | 核心战/秘境大奖 | 败:损失50% | — |

"理性收手点"= 当 `风险 × 失败损失 > (1-风险) × 成功新增` 时。激进参数下大约在第 3-4 层之间越过临界，于是"贪到第几层"成为真正的博弈；而奇遇（WINDFALL）的存在让偶尔的贪心也有回报。保守参数则整体鼓励一路推到核心。

---

## 5. 底层 = 节点核心（衔接已做的功能）

到 `max_depth` 那一步不是普通 roll，而是固定的"核心遭遇"，按节点类型分流：

- **敌遇型**（有 encounterTags 或 danger 高）→ 核心守关战，沿用 `WORLD_NODE_CORE`：胜=`markConquered`+大奖；败=run `FAILED`，暂存损失 50%。
- **资源/秘境型** → 触发秘境结算或一次性大资源收获 → `applyNodeSecretCleared` 征服。

核心战/秘境征服的回流逻辑**上一轮已经做好**，这里直接接上。

---

## 6. 防刷 / 每日约束

- 探幽开启不限次，但**同一地标当日产出递减**：当日第 1 轮全额，第 2 轮起 `pending_haul` 基础产出按 70% / 50% / 30% 衰减（征服奖励不受此影响，仅一次）。
- 或备选：节点"灵机值"每日恢复，探幽消耗灵机，灵机耗尽则产出极低。第一版倾向前者（更简单）。

---

## 7. 前端交互（探幽面板，替换现 location-command-bar 的多按钮）

未开始：
```
[百草灵田]  险地 · 风险3 · 探明 2/5
摘要 / 资源标签
[ 探幽 ]   （+ 已征服时显示"再次挑战核心"）
```

探幽中：
```
[百草灵田]  探幽中 · 第 3 层 / 共 5 层
本层发现：黑铁矿 x2
暂存收获：凝露草x3、黑铁矿x2、灵石+20
下一步风险 46%  ▓▓▓▓▓░░░░░
[ 深入（风险46%） ]      [ 收手结算 ]
```

到底层：主按钮变【迎战核心 / 贯通核心】。
挫折：显示"狼狈撤离，损失部分收获" + 下一步入口（疗伤/再探/换地标）。

一屏、最多两个按钮，比现在还简洁，但每次都是决策。

---

## 8. 可玩性自检（对照之前列的 6 个问题）

| 问题 | 探幽 run 是否解决 |
|---|---|
| 1 无决策 | ✓ 每步深入/收手 |
| 2 深度无变奏 | ✓ 每层不同 roll + 风险递增 |
| 3 无得失 | ✓ 挫折损失暂存 |
| 4 节点无差异 | 部分 ✓（事件池由节点决定），"为什么选 A 节点"仍需经济层 |
| 5 征服=死路 | ✗ 仍需"征服=资产"（后续阶段） |
| 6 世界静态 | ✗ 需世界 tick（后续阶段） |

探幽 run 主攻 **1/2/3（核心手感）**，这是当前最该补的。4/5/6 留给后续，不在本期范围。

---

## 9. 分期落地

- **本期 P-探幽1**：run 引擎 + 深入/收手 + 事件池 + 风险曲线 + 衔接探明度/核心/征服 + 探幽面板。
- 后续 P-探幽2：征服节点变资产（派遣/收益/快速点）。
- 后续 P-探幽3：世界 tick（灵潮/妖乱/再经合）。
- C（持久伤势/补给）：可并入 P-探幽1 的 SETBACK，或单列。

---

## 10. 决策记录（已拍板）

1. **受伤层级**：第一版 SETBACK **只损失暂存收获**（默认扣 35%），不引入持久伤势状态。`state_json.wounds` 字段预留给后续 C，不在本期实现。已入背包的收获永远安全。
2. **是否取代 4 意图**：**探幽完全吸收 4 意图**。资源/线索/敌踪/整备降为探幽过程中 roll 出的遭遇结果；地标面板只保留一个【探幽】主入口（+ 已征服时的"再次挑战核心"）。
3. **风险曲线激进度**：采用**激进**参数 —— `base=10%`、`perDepth=9%`、`dangerK=3%`。让"贪到第几层"成为真正的博弈，中途收手常常更优。
4. **防刷机制**：**当日产出递减** —— 同地标当日第 N 轮探幽的基础产出系数 `100% / 70% / 50% / 30% / 30%...`；征服奖励一次性、不受递减影响。

---

## 11. 最终实施清单（本期 P-探幽1）

**后端**
1. 迁移：新增 `player_node_delve` 表（Flyway 增量 + `schema.sql` 基线）。
2. `PlayerNodeDelveMapper` + 实体；开启/推进/收手/失败的状态机更新（带 `status`+`id` 条件，幂等）。
3. `NodeDelveService`：
   - `startDelve(playerId)`：校验当前节点、无进行中 run、快照 maxDepth、算当日轮次产出系数、建 ACTIVE run、roll 第 1 层。
   - `delveDeeper(playerId, expectedDepth)`：挫折判定（激进风险曲线）→ 命中扣暂存/可能 FAILED；未命中按节点标签 roll 事件入暂存；到底层转核心战(`WORLD_NODE_CORE`)/秘境征服。
   - `bankDelve(playerId)`：暂存入背包（走 `RewardService`）、回写 `explore_depth=GREATEST`、推进探索类今日目标、写地点日志。
   - 过期自动按暂存结算。
   - 事件池权重函数复用现有 `resourceTags/encounterTags/nodeType` 映射（采集物品沿用 `nodeGatherReward` 等）。
4. `WorldController` / 新建端点：`POST /api/world/delve/start`、`/deeper`、`/bank`；`nodeMap` 响应带当前 delve 状态。
5. 旧的 `actIntent`/`act` 节点行动：保留接口但前端不再用（或后续清理）。

**前端 `WorldView.vue`**
6. 地标面板：未开始显示【探幽】；进行中显示"第 X/Y 层 + 本层发现 + 暂存收获 + 风险条 + [深入]/[收手]"；到底层显示【迎战核心/贯通核心】。
7. `api.ts`：新增 delve 相关类型与三个调用；`MapNode`/`NodeWorldMap` 带 delve 状态。
8. 移除/收起原 4 意图 command-bar（被探幽取代）。

**测试**
9. `NodeDelveServiceTest`：开启、深入命中正面、挫折扣暂存、收手结算回写探明度、到底层征服衔接、当日递减、幂等/并发。
10. 回归：`WorldMapServiceTest` 等保持通过。

---

## 12. 完成记录（P-探幽1）

`完成第一版`：探幽 push-your-luck 已落地。

- 后端：新增 `player_node_delve` 表（迁移 `V10__node_delve.sql` + `schema.sql` 基线）、`PlayerNodeDelve`/`PlayerNodeDelveMapper`；delve 引擎并入 `WorldMapService`（`startDelve`/`delveDeeper`/`bankDelve` + 过期自动结算 + 激进风险曲线 `10 + 9*(层-1) + 3*危险` + 事件池 RESOURCE/CLUE/EMPTY/WINDFALL + 暂存合并 + 当日产出递减 100/70/50/30）。底层核心：敌遇型结算后留「深入核心」(`WORLD_NODE_CORE`) 由真实战斗征服；资源型即时大奖 + `applyNodeSecretCleared` 征服。`WorldController` 新增 `/api/world/delve/{start,deeper,bank}`；`NodeWorldMapResponse` 带 `delve` 状态。
- 前端：`WorldView` 详情面板与顶部主命令改为探幽（深入/收手/风险条/暂存收获），4 意图退居「高级行动」抽屉；`api.ts` 新增 `NodeDelve` 类型与三调用。
- 决策落地：挫折只扣暂存 35%（不上持久伤势）、探幽吸收 4 意图、激进风险曲线、当日产出递减。
- 验证：后端 `WorldMapServiceTest`(13，含 4 个 delve 用例)+`BattleServiceStartTest`+`SecretRealmServiceTest`+`WorldServiceTest`+`ExpandedContinentMapDataTest` 全绿；前端 `npm run build` 通过。
- 未做（留后续）：节点经济（征服=资产）、世界 tick、持久伤势（C）。
