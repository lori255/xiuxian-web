# Phase 0 · 境界框架与全局护栏（子计划）

日期：2026-06-15
状态：规划中（待评审）
父文档：`2026-06-15-endgame-expansion-roadmap.md`

> **护栏复述（强制，见父文档 §2 四条护栏）**：本期产出的就是"平衡曲线 + 校验器 + 阶梯数据 + 存量重构"，是后续每期满足 **平衡性/可扩展性/完整性** 的工具地基。本期自身遵守：阶梯全数据化（不写 `switch(realm)`）；曲线显式可复算；不改 1–4 境界现有数值（回归钉死）。**④ 实现纪律（Read-Before-Write）**：动 0g 任何存量代码前，必须先读全其调用链/表结构/相关 `game_config` 线上值/测试，以 `file:line` 证据为准，禁止凭空猜测（本期 0i 即为纠正"npc_template 自动缩放"的错误假设而设）。

## 0. 目标
为元婴之上 6 境界（化神→飞升）铺好"加内容前必须先有"的地基：阶梯数据、显式平衡曲线、平衡校验器、可获取性校验器、前端境界名与攻略骨架。完成后，1–6 期每个境界纵切才有统一标尺与自动护栏。

## 1. 前置确认（实现前先读真实库，勿据迁移文件臆断，见 [[prod-config-differs-from-migration]]）
- 探针确认 `realm_template` 现有 4 行的 `display_order/min_exp/stat_multiplier/hunt_base_exp/hunt_base_stone/natal_max_stage` 真实值。
- 确认 `nextBreakthroughExp(player)` 与 `effectiveStats(player)` 如何用 `min_exp`/`stat_multiplier`（决定新境界这两列如何延伸）。
- 确认 `MonsterThreatScaling.canonical(g)` 在 g>36 的输出（现公式线性，评估高 g 是否偏平）。

## 2. 任务分解（每步独立提交，TDD/校验）

### 0a 境界阶梯数据（迁移 V12x）
- `realm_template` 插 6 行：化神(4)/炼虚(5)/合体(6)/大乘(7)/渡劫(8)/飞升(9)，填 `code/name/display_order/min_exp/stat_multiplier/hunt_base_exp/hunt_base_stone/natal_max_stage` 及（境界二期已加的）功法玉简相关默认或对应 `game_config` 键。
- `breakthrough_requirement` 补 元婴→化神 … 渡劫→飞升 各境界突破材料（材料须在对应境界可获取——本期可先占位，由对应境界纵切补齐真实材料，但**必须在 ObtainabilityValidator 标记为待补**，不得静默悬空）。
- **校验**：`@SpringBootTest` 确认 `RealmService.axis().maxCombatLevel()==90`、`getRealmCodeByOrder(9)=="FEISHENG"`(或定名)、`combatLevel(飞升,9)==90`；现有 4 境界数值不变。

### 0b 平衡曲线与 BalanceProbe（父文档 §7）
- **定稿 6 新境界数值曲线**（写入本文件附录 A 对照表 + 落 `realm_template`/`game_config`）：
  - `stat_multiplier`：延续指数，给每境界目标值 + 相邻战力比目标区间（建议 2.2–2.6×）。
  - `min_exp`：突破 exp 曲线（按"单境界目标养成时长"反推）。
  - `hunt_base_exp/stone` 及各源产出基准。
- **评估并（如需）修正怪物缩放**：若 `canonical(g)` 在 g=37..90 与玩家指数功率脱节（高境界怪太弱/太强），在此**先重构**缩放（如按 realm 段位引入倍率），属父文档 §2.2 允许的前置重构；保持 g≤36 输出不变（回归断言）。
- **BalanceProbe（@SpringBootTest 或纯函数测试）**：断言每境界 玩家功率/怪物威胁/突破exp/基础奖励 落在曲线容差内，且跨境界严格单调、梯度在目标区间。

### 0c ObtainabilityValidator（父文档 §8）
- 新增测试组件：给定 `realm_required`，扫描 `item_template`/`skill`，对每个断言 ≥1 条有效获取入边（drop_rule/sect_shop/merchant/recipe_output/reward_rule/skill_manual），且入边前置可达（节点 min_realm、配方输入递归不悬空、商店/坊市境界与宗门等级可达），并检查使用出口（材料被配方消耗/装备有槽/玉简对应 skill 存在）。
- 输出孤儿清单；本期对 **1–4 境界现有内容**先跑一遍作为基线（若现网已有孤儿，记录为已知项、不阻断，但新内容零容忍）。
- 设计成"可按境界过滤"，供 1–6 期各自校验本境界。

### 0d 前端境界名 + 攻略骨架
- `format.ts` 的 `realmLabels`/`realmOrder` 补 6 新境界（前端单一源，已就绪）。
- `player_guide.md` 与前端攻略页加"境界阶梯（10 境）"章节骨架，后续每期填该境界内容。

## 3. 验证清单（本期 DoD）
- [ ] `@SpringBootTest` 跑 Flyway 到最新 + 应用启动；探针确认 6 新境界行/配置落库、`RealmService` 读数正确、`maxCombatLevel==90`。
- [ ] 全量 `mvn test` 绿；**1–4 境界数值/行为不变**（现有断言不改仍过）。
- [ ] BalanceProbe 绿（曲线单调+梯度达标）。
- [ ] ObtainabilityValidator 可运行，1–4 境界基线孤儿清单已记录。
- [ ] 前端 `vue-tsc` + 契约测试绿；境界名显示正确。
- [ ] 无新增 `switch(realm)`/硬编码（可扩展自检）。

## 附录 A：6 新境界数值曲线（0b 已定稿，2026-06-15）

> **重大纠正（实读代码）**：`stat_multiplier`/`min_exp` 是**死字段**（全 Java 零引用）。父文档 §7"玩家功率走 stat_multiplier 指数曲线"是错误假设。真实曲线：
> - 玩家裸四维 = `advanceRealm()` 线性累加（大境界 `progression.major_breakthrough.<realm>.*` 默认 40/30/8/5、小层 5/4/1/1），**经数学证明与 `canonical(g)` 逐位精确相等**（`MonsterCurveProbe` 钉死全 90 级）。
> - 突破 exp = `1200×(序号+1)×层`（`PlayerService`）。
> - 怪物威胁 = `canonical(g)` 线性，自动延伸到 g=90。
> - **指数级"战力梯度"由装备整套 tier 数值承担**（`equipment.tier_ratio=1.9`），裸四维保持线性以与怪物对位（不碾压/不送）。

| 境界(序号) | code | g 区间 | stat_multiplier(死字段·仅展示) | hunt_base_exp | hunt_base_stone | canonical 顶层四维 hp/mp/atk/def |
|---|---|---|---|---|---|---|
| 化神(4) | SOUL_FORMATION | 37–45 | 37.00 | 1200 | 900 | 480/360/90/68 |
| 炼虚(5) | VOID_REFINEMENT | 46–54 | 82.00 | 2400 | 1800 | 560/422/106/81 |
| 合体(6) | INTEGRATION | 55–63 | 180.00 | 4800 | 3600 | 640/484/122/94 |
| 大乘(7) | MAHAYANA | 64–72 | 396.00 | 9600 | 7200 | 720/546/138/107 |
| 渡劫(8) | TRIBULATION | 73–81 | 870.00 | 19200 | 14400 | 800/608/154/120 |
| 飞升(9) | ASCENSION | 82–90 | 1900.00 | 38400 | 28800 | 880/670/170/133 |

> 参照基线：元婴(序号3) g=28–36，canonical 顶层(36)=**400/298/74/55**，hunt 600/450。
> 相邻境界 hunt 比 = 2.0×（落 BalanceProbe 区间 [1.9,2.3]）；裸四维顶层比 ~1.1–1.2×（线性特征）。
> 突破成功率沿用 `min(0.95,0.72+层×0.02+灵根)`，新增 `cultivation.breakthrough.realm_penalty_per_order`（默认 0）。

---

## 查漏补充（对应主路线图 §12，本期落地项）

> 主路线图 §12 的护栏，Phase 0 必须把"工具/矩阵/基线/规范"先建好。以下为 Phase 0 新增/增补任务。

### 0e 经济基线（主路线图 §12.2）
- 产出"灵石流量表"：6 新境界各 faucet（怪掉落/秘境/世界Boss/材料变现/派遣）月产估算 vs 现 1–4 境 baseline。
- 列举/设计 sink（突破消耗、装备强化、坊市手续费、宗门贡献涨价等），定目标比（如净产出增量受控、月产/月耗落容差）。
- BalanceProbe 增经济断言（产消比、相邻境界灵石产出梯度落区间）。
- 材料 tier 规则定稿：新境界配方只吃本境界 tier 材料（不跨级 fallback）；新材料周上限策略（`material.weekly_<realm>_cap` 或沿用通用上限，显式决策）。

### 0f 系统覆盖矩阵 + 一次性补缺字段（主路线图 §12.1）
- 产出**权威"系统覆盖矩阵"**（即主路线图 §12.1 表，落为可勾选清单），每期纵切照它核对。
- **一次性补字段/框架**（避免每期反复改表）：
  - `achievement_template.target_realm`、`title_template.min_realm`（成就/称号按境界派发）。
  - 评估 `pet_template.realm_required`、`secret_realm_template.difficulty_grade`（或威胁随队伍均级缩放）是否加列。
  - 宗门等级上限决策（现 1–4 → 扩到几？影响 `sect_shop_item.sect_level_required` 门槛映射）。
  - 排行榜架构决策（战力是否按境界段位分榜 + 新增哪些榜）。
  - 地图大洲接入规范（新洲经 map_route/传送如何挂载既有世界，枢纽/支线/传送点分类）。
  - 每日任务/长期派遣推荐**数据驱动化**（按 realm_required 筛，勿硬编码 case）。
  - 渡劫特殊机制：本期只记决策点，Phase 5 前定（主路线图 §12.6）。

### 0a 增补（迁移工程，主路线图 §12.4）
- **ID 段分配表（定稿）**：为 6 境界的 skill / item_template / npc_template / map_region / secret_realm / 等预留不冲突 ID 段，按境界顺序分子段；新 code 带 `<REALM>` 前/后缀。
- **迁移组织**：新内容从 **V123** 起；每境界按表分段、必要时多个 V；模板表 `ON DUPLICATE KEY UPDATE`（幂等），调参 game_config 键 `INSERT IGNORE`（不覆盖线上热调值），曲线键 ON DUPLICATE。
- **GameConfigStub 同步**：新键迁移默认值必须与 `GameConfigStub.defaults()` 一致；提供 diff 检查步骤。
- **enabled 列规范**：新增内容表一律带 `enabled`（默认1）。
- **占位/defer 机制**：突破链等可先占位（`PLACEHOLDER_<realm>` code 或 `breakthrough_requirement.status=PENDING`）；ObtainabilityValidator 对占位输出 WARNING 不 FAIL；纵切补实后转 ACTIVE，合入前校验无 PLACEHOLDER 残留。

### 0b 增补（BalanceProbe 具体化 + 回归基线，主路线图 §12.2/§12.4）
- **BalanceProbe 显式断言清单**（容差可配，走 game_config）：
  1. `stat_multiplier` 严格递增且相邻比 ∈ [2.2,2.6]；
  2. `hunt_base_exp/stone` 严格递增且相邻比 ∈ [目标区间，定稿]；
  3. `min_exp` 严格递增且相邻比 ∈ [目标区间]；
  4. 玩家基础四维(g) / 怪物威胁(g) ∈ 容差（不碾压/不送）；
  5. 跨境界单调、梯度落区间。
- **养成反推公式**：给出 `min_exp = 目标天数 × 日时长 × (α·狩猎速率 + (1-α)·闭关速率)` 之类显式模型 + 基线假设（α、遭遇率），并定**层级内节奏**（1–9 层是否递减加速，落 `game_config`）。
- **回归 baseline + 容差**：保存现 1–4 境界关键数值快照（realm_template 4 行、`canonical(g)` g≤36、突破 exp/产出），新增 `RealmRegressionTest` 断言这些不变（容差显式，如 canonical ≤0.5%）；改任何共享公式必须过此测试。
- **语义平衡人工评审清单**（BalanceProbe 测不了的）：技能矩阵覆盖率（元素×类型无空缺/无纯重复）、同境界装备四维组合互补（非全 HP+DEF）、获取难度与稀有度相符、无严格劣化项。BalanceProbe 可输出这些"信息表"供人工评审，DoD 要求数值/策划签字。

### 0c 增补（ObtainabilityValidator 设计，主路线图 §12.3/§12.4）
- **参数化**：`@ParameterizedTest` 遍历 `realmService.getAllRealms()`，按境界过滤校验，加境界零改测试代码。
- **递归前置不悬空**：对每个 item/skill 校验 ≥1 有效入边，且入边前置（配方输入材料、节点 min_realm、商店境界/宗门等级）递归可达；用拓扑排序检测环、缓存递归结果、超时告警（防 N² 卡死）。
- **专项检查**：配方输入不跨级 fallback（全本境界材料）；突破料与配方输入重叠时校验非竞争来源；占位 code 输出 WARNING；区分一次性/重复获取（后者启发式校验周产出满足消耗）。

### 0d 增补（前端，主路线图 §12.1）
- `format.ts` 补 `realmLabels` + **`realmOrder`** 6 新境界（前端排序/渲染用单一源）。
- 评估前端"境界可见 flag"（`game_config ui.realm.<realm>.visible`），配合 enabled 下线时前端隐藏。
- 攻略骨架"境界阶梯(10境)"章节。

### Phase 0 验证清单增补
- [ ] 系统覆盖矩阵已产出并评审；一次性补缺字段迁移就位（成就/称号等）。
- [ ] 灵石流量表 + sink 设计 + 经济 BalanceProbe 断言就位。
- [ ] ID 段分配表、迁移幂等/拆分规范、GameConfigStub 同步检查就位。
- [ ] BalanceProbe 显式断言清单 + RealmRegressionTest（1–4 境不变）+ 养成反推公式 + 语义评审清单 就位。
- [ ] ObtainabilityValidator 参数化 + 递归前置 + 占位 WARNING + 配方不跨级 就位。
- [ ] 防 `switch(realm)` grep 守卫纳入评审。

---

## 二轮查漏补充（代码现状核实，2026-06-15）

> 对实际代码做了第二轮核实，发现若干**加境界即出 bug 的存量坏代码**、一个**错误假设**（怪物数值非自动缩放）、以及突破/过渡机制缺口。以下为 Phase 0 必须先做的新任务，**优先级高于内容生产**——否则加任何新境界都会断。

### 0g 存量"4 境界假设"审计与重构（**P0 阻断，加境界前必做**；§2.2 先重构）
> 这些是"遇坏代码先重构、勿堆砌"的头号对象，全部有行号证据，加第 5 境界即触发：
- **`CultivationService.advanceRealm()`（`cultivation/service/CultivationService.java:596-609`）**：大境界突破是 `QI_REFINING→FOUNDATION→GOLDEN_CORE→NASCHANT_SOUL` 的**硬编码链且缺 default**→ 加化神后元婴 9 层突破**无分支可走、静默卡死**。**重构为读 `realm_template.display_order` 取"下一境界"的数据驱动**（单测覆盖 10 境界全链 + 顶境界飞升 9 层无下一境界的边界）。
- **突破文案 switch（`CultivationService.java:366-385`，3 处缺 default）**：新境界突破/失败/界面文案为空 → 改数据驱动（文案模板按境界取，或通用模板插值）。
- **排行榜境界榜（`ranking/service/RankingService.java:311-313`）**：写死 `RealmAxis.legacyFourRealm().order(realm)` → 新境界 `order=0` 排到榜尾。**改注入 `RealmService`，用 `axis().order()`**。
- **其余 switch（有 default 兜底但语义不对）**：`RealmType.java:25-31`（新境界不转中文名）、`SkillManualProvisioningService.java:534-574`（新境界玉简用最低档定价）→ 改数据驱动或补境界键。
- **注释类天花板假设**：`NatalArtifactService.java:56`（"元婴及以上 10"）、`PetService.java:36`（写死 4 境界等级上限）—— 代码多已数据驱动，**更新注释**避免误导，并加测试钉死新境界的推导值。
- **校验**：本任务完成后，新增 `RealmExtensibilityProbe`（@SpringBootTest）模拟"插入第 5 境界行"后，突破链/排行/文案/定价全部正常，无空文案、无排底、无卡死。

### 0h 突破机制曲线校准（§2.1 平衡的新维度）
- 现状：突破有**成功率 + 失败惩罚**模型——`baseRate=min(0.95, 0.72+realmLevel×0.02+灵根加成)`，失败则 HP 减半且修为/灵石/突破材料**不返还**，另有丹毒 debuff 降率（`CultivationService.java:279-289`）。规划之前完全没覆盖。
- **本期决策**：6 新境界的（a）突破成功率曲线（元婴 9 层已达 0.90，新高境界是更难还是维持？是否引入"渡劫成功率随境界递减"）、（b）失败惩罚是否随境界加重、（c）灵石/材料成本爬升公式（现 `50×层×(序号+1)`，`PlayerService.java:846` exp 阈值 `1200×(序号+1)×层`）。
- BalanceProbe 增**突破断言**：每境界突破成功率落合理区间（既不 0.95 人人必过，也不低到卡死）、成本/exp 跨境界单调。
- **写明渡劫现状**：当前"天劫/渡劫"**仅文案字符串、无系统**（无 tribulation 实体/伤害/事件）。若 Phase 5 渡劫要做真天劫玩法，是**从 0 起的新系统**，需独立子计划（见主路线图 §13 决策）。

### 0i 怪物/装备数值"按曲线生成 + 校验"工具（**修正错误假设**，§2.1/§12.4）
- **错误假设纠正**：`npc_template` 的 hp/atk/def/mp 是迁移里**手写死值**，**不是**运行时按等级缩放（`MonsterThreatScaling` 只用于塔/威胁度参考，不改 npc_template 存量值）。因此"数据驱动 = 自动落曲线"**不成立**——6 境界约 480 只怪、2000–2500 行 INSERT 全手写，极易脱离曲线。
- **对策（二选一或并用）**：
  1. **生成工具**：脚本按 Phase 0 曲线（`canonical(g)`/stat_multiplier）+ 怪种角色系数（小怪/精英/守关/Boss）生成 `npc_template` 与装备四维的 INSERT，人工只填名字/定位/技能挂载。把"平衡"从手填变成算出。
  2. **反向校验**：`MonsterCurveProbe`（@SpringBootTest）扫描每只新怪，断言其四维 = `canonical(g) × 角色系数` 落容差内；偏离即 FAIL。装备同理（按槽位×品阶曲线校验）。
- DoD：至少 #2 反向校验必须有（否则平衡护栏对怪物形同虚设）；#1 生成工具强烈建议（降 50–70% 手写量与出错率）。

### 0j 老玩家上线过渡 & catch-up（§2.1 / 运营）
- **溢出经验现状**：满级 exp 到顶后**多余经验直接丢弃**（无溢出储存，`PlayerService.nextBreakthroughExp`）。加境界后老满级玩家**数据层可立刻突破**（无需迁移）。
- **本期决策**：（a）上线是否**补偿**老玩家历史丢失的溢出经验（一次性发放/折算），还是既往不咎；（b）是否引入 **catch-up**（落后玩家经验加成，`game_config` 开关 + 阈值，如"低于全服最高境界 N 级 → ×1.2 exp"，限时或常驻）；（c）现有"闭关离线修炼上限 10h"是否随境界拉长。
- 三项均**数据驱动 + 默认关闭/保守**，避免冲击老经济（联动 §12.2 经济护栏）。

### 0d 增补（PVP 澄清）
- 核实**无 PVP/竞技/匹配系统**（`pvp/arena/duel/matchmaking` 均无实装，"斗法"仅坊市求购文案）。因此**无需**跨境界匹配分段——在文档明确排除，删去 §12.1"斗法/匹配"的模糊表述（排行榜分段仍按 §12.6 决策）。

### Phase 0 验证清单二轮增补
- [ ] **0g**：存量 switch/硬编码链全部重构为数据驱动；`RealmExtensibilityProbe`（模拟插第 5 境界）全绿——突破链/排行/文案/定价无断裂。
- [ ] **0h**：突破成功率/成本曲线定稿并入 BalanceProbe；渡劫"仅文案"现状写入文档与决策。
- [ ] **0i**：`MonsterCurveProbe`（怪物/装备数值反向校验落曲线）就位；（建议）数值生成工具可用。
- [ ] **0j**：溢出经验补偿决策 + catch-up 开关（默认保守）+ 上线过渡清单就位。
- [ ] PVP 不在范围已在文档明确。
