# Phase 0 · 境界框架与全局护栏（子计划）

日期：2026-06-15
状态：规划中（待评审）
父文档：`2026-06-15-endgame-expansion-roadmap.md`

> **护栏复述（强制，见父文档 §2）**：本期产出的就是"平衡曲线 + 两个校验器 + 阶梯数据"，是后续每期满足 **平衡性/可扩展性/完整性** 的工具地基。本期自身遵守：阶梯全数据化（不写 `switch(realm)`）；曲线显式可复算；不改 1–4 境界现有数值（回归钉死）。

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

## 附录 A：6 新境界数值曲线（占位，0b 定稿后填实）
| 境界(序号) | stat_multiplier | min_exp(突破) | hunt_base_exp | hunt_base_stone | 相邻战力比 |
|---|---|---|---|---|---|
| 化神(4) | (待定~37) | (待定) | (待定) | (待定) | 目标 2.2–2.6× |
| 炼虚(5) | … | … | … | … | … |
| 合体(6) | … | … | … | … | … |
| 大乘(7) | … | … | … | … | … |
| 渡劫(8) | … | … | … | … | … |
| 飞升(9) | … | … | … | … | … |

> 定稿时填实并在 BalanceProbe 中以这些值为断言基准。
