# 探幽吸并高级行动 设计文档

日期：2026-06-15
作者：Codex / Claude
状态：已确认，待实现

## 1. 背景与目标

当前世界地标上存在两套并行入口：

- **探幽（Delve）**：地标里的「步步深入·见好就收」会话玩法。`startDelve → delveDeeper`（每层按 `complex_event_chance` 概率触发签名复杂事件 / 遇挫 / 步进收获）→ `bankDelve` 结算。带词条（boon）、里程碑（milestone）。
- **高级行动（Advanced Actions）**：地标上按「意图（Intent）」分组的一组手动按钮，共 11 个子行动：采集(GATHER)、搜寻(SEARCH)、辨药(IDENTIFY_HERB)、登记(REGISTER)、破阵(BREAK_ARRAY)、进入地点(ENTER_LOCATION)、侦查(SCOUT)、追踪(TRACK)、挑战(CHALLENGE)、交涉(NEGOTIATE)、扎营(CAMP)。

问题：玩法过于分散——同一地标既有探幽按钮又有一排高级行动按钮。

**目标**：把全部 11 个高级行动合并进探幽，改为探幽逐层时**按概率触发**；删除高级行动的手动入口，地标上只保留探幽。

## 2. 核心决策（已与用户确认）

1. **范围**：11 个行动**全部**做成探幽随机事件，包括导航/进入系统型（进入地点/挑战/追踪/破阵/交涉）。
2. **结算形态**：触发后做成**选项事件卡**，复用现有复杂事件的选项 UI（接受/忽略 + 成败 roll）。
3. **触发池**：**合并为一个事件池**——`该地标签名复杂事件 + 该地标语境适用的行动事件`，按权重抽一个（单次事件 roll，不双弹窗）。语境加权复用现有 Intent 推荐逻辑。
4. **导航中断**：导航类事件接受后**保留探幽会话**，跳转到战斗/坊市/秘境后**可返回继续**探幽（会话本就持久化在 `player_node_delve`，TTL 内有效）。
5. **实现路线（方案 A）**：行动事件由代码**动态合成**，复用现有 `nodeXxxOutcome()` / 行动执行逻辑生成事件卡的名称/描述/产出/路由，再走现有 `resolveDelveEvent` 结算分派。**不**把行动静态化成 `delve_event_template` 行。删的只是手动入口，奖励逻辑原样复用。

## 3. 详细设计

### 3.1 触发与事件池（方案 A）

- `delveDeeper` 仍按 `world.delve.complex_event_chance` 决定本层是否出事件（保持单事件 roll）。
- 命中后，构造统一候选池并按权重抽一个：
  - **签名复杂事件**：来自现有 `delve_event_template`（按 nodeId/depthBand/weight，逻辑不变）。
  - **行动事件**：从 11 个行动中，筛出"该地标语境适用"的，再按权重纳入候选。
- **语境适用 + 权重**复用现有 Intent 推荐逻辑：
  - `resourceTags` → 采集 / 辨药 / 搜寻 / 登记 偏好
  - `encounterTags` → 侦查 / 追踪 / 挑战 偏好
  - `nodeType` → 进入地点 / 破阵 / 交涉 / 扎营 等偏好
  - 通用兜底：侦查 / 扎营 等在多数地标可出。
- **新增 game_config 键**控制签名事件 vs 行动事件的相对权重，可调：
  - `world.delve.action_event_weight`（行动事件整体权重，默认值待定，例如与签名事件持平）
  - 可选：各行动的细粒度权重（先用一套合理默认，留 config 口子）。

### 3.2 事件卡结算

复用现有复杂事件选项结构（`choicesJson` + 成败 roll + `world.delve.setback_keep_ratio` 遇挫缩水）。合成的行动事件卡分两类：

- **产出型**（采集 / 搜寻 / 辨药 / 登记 / 侦查）：
  - 选项「接受 / 忽略」。
  - 接受 → 调用现有行动执行（采集/搜寻走 drop 规则的 GATHER/SEARCH 通道；辨药/登记/侦查走各自 outcome）→ 产出并入 `pendingHaul`。
  - 若该选项带风险 roll，失败则暂存按 `setback_keep_ratio` 缩水（现有机制）。
  - 忽略 → 无产出，继续深入。

- **导航型**（挑战 / 进入地点 / 追踪 / 破阵 / 交涉）：
  - 接受 → 把「入口」作为收获并入 haul（秘境门票 / 战斗目标 / 坊市凭证 / 路由），事件卡返回一个可点击跳转入口（沿用现有 action 的 `routeTarget`）。
  - 忽略 → 继续深入。

### 3.3 导航返回（保留会话）

- 点击跳转 → 离开世界页到战斗/坊市/秘境，`player_node_delve` 会话保持 `ACTIVE`（TTL 内）。
- **回到世界页时前端检测到活跃会话 → 自动恢复探幽 UI**（当前层数、暂存收获、可继续深入或收手）。这是本次需要新增的前端逻辑。
- 后端无需改持久化（会话已存 DB）；需确保有"查询当前活跃 delve 会话"的接口供前端恢复（若已有则复用，否则补一个轻量 GET）。

### 3.4 删除范围（"只保留探幽"）

- **前端删**：`WorldView.vue` 中高级行动整块——Intent 按钮、`intentActionCodes` 映射、`intentState`、`primaryLocationAction`、行动列表渲染。地标详情只剩探幽入口（掉落预览等信息保留）。
- **后端删**：直接调用入口 `act()` / `actIntent()` 的 Controller 路由；`api.ts` 中 `actWorldAction` / `actWorldIntent`。
- **保留复用**：每个行动的产出/路由逻辑（`nodeXxxOutcome`、`NodeActionExecution`、drop 规则 GATHER/SEARCH 通道、登记 `SectResourcePointService`、情报沉淀 `recordNodeIntelIfAny`、纪事 `recordChronicle`）——改由探幽事件结算内部调用。
- **每日次数限制**：原 per-node-per-day 衰减/上限（`actedTodayAtNode`）仅对手动入口有意义；改随机后由探幽会话 + `daily_yield` 衰减曲线限流，事件触发路径不再走 per-action 当日门槛。

## 4. 影响面（关键文件）

- 后端：
  - `world/service/WorldMapService.java`：新增行动事件合成器 + 候选池合并；改 `delveDeeper` 事件 roll；`resolveDelveEvent` 分派到行动执行；删 `act()`/`actIntent()` 公开入口（保留内部执行逻辑）。
  - `world/controller/WorldController.java`：删行动手动路由；（按需）补/复用活跃会话查询。
  - `game_config`：新增 `world.delve.action_event_weight` 等键（迁移）。
- 前端：
  - `frontend/src/views/WorldView.vue`：删高级行动 UI；加活跃会话恢复逻辑。
  - `frontend/src/api.ts`：删 `actWorldAction`/`actWorldIntent`；（按需）加活跃会话查询。
- 文档：`player_guide.md` 把行动改写成"探幽中按概率遇到"。
- 测试：保住现有"每个 delve 节点都有复杂事件"断言；新增行动事件触发/结算测试。

## 5. 验证（遵循项目约定）

- 后端必须**实跑迁移 + 应用**验证（不只 `mvn compile`）。
- 数值/玩法走 `game_config` + `GameConfigService`（新增权重键按标准流程）。
- 注意验证环境：JVM=UTC / MySQL=+8；MySQL 8.4 JSON_TABLE 列需显式 COLLATE。
- 同步更新 guide 攻略页。

## 6. 未决/默认项（实现时定，可调）

- `action_event_weight` 默认值与各行动细粒度权重的初值（先给一套合理默认，全部进 config 可后续调）。
- 导航型事件失败 roll 是否需要（默认：导航型直接给入口、无失败缩水；产出型可带风险）。
- 活跃会话查询接口是否已存在（实现时确认，复用优先）。
