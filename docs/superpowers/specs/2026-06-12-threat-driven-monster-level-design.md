# 威胁度驱动的怪物等级 & 风险重构 设计

状态：已与用户对齐，待实现
关联提交：重构 `76e9e380a4791bcce361288915dab769a69c4c68`

## 背景与问题

提交 `76e9e3` 想让世界节点斗法随地图威胁度变难，但处理方式有问题：

1. **缩放锚在模板自身境界**：`scaleNpcTemplateForNodeThreat` 用 `rankGap = 目标档位 − 模板档位` 再 `×(1+rankGap×0.10)`，结果取决于"模板被作者填在哪一级"，同节点绑不同模板出怪强度会飘。
2. **不是真线性、未对齐玩家曲线**：玩家基础四维是线性加法成长（V31：每层 +5/+4/+1/+1，跨大境界 +40/+30/+8/+5，每维斜率不同），而 commit 对四维统一乘同一个百分比，HP 与攻击同速放大，跨境界失衡。
3. **魔法数字**：`nodeThreatRealmLevel` / `nodeRequiredRealmOrder` 用硬编码 switch + 阈值 5/9/12，未走 game_config。
4. **境界 code 错误**：commit 用 `"NASCENT_SOUL"`，但库内规范是 `"NASCHANT_SOUL"`，`getRealmOrder("NASCENT_SOUL")` 落到 `orElse(0)`。
5. **秘境完全没缩放**：秘境守关战走 `startNpcBattle` 直连模板，缩放只加在世界节点斗法上。

## 核心意图（用户原话校准）

> 等级是要调的变量（由地图威胁度驱动），属性必须跟着等级走——不能只改等级、属性不动。模板=基础怪物数值（曲线上的一个锚点）。公式要线性、要对齐玩家数值。风险值 = 地图威胁度（固定）+ 用户境界 两部分。

## 数值地基

- 地图威胁度 = `map_node.danger_level`，实际分布 **0~14**，固定在节点上。
- 全局战斗等级轴 `g = 境界序号×9 + 层数`（练气1=1 … 元婴9=36），与现有等级压制（`BattleEngine.combatLevel`，每级差 ±6% 伤害、上限 ±85%）同轴。
- 玩家基础四维曲线（V31，权威），按 g 反推：
  ```
  g → r=(g-1)/9, L=(g-1)%9+1, m=r*8+(L-1)
  C_hp = 120 + r*40 + m*5      C_mp = 80 + r*30 + m*4
  C_atk= 18 + r*8  + m*1       C_def=  8 + r*5  + m*1
  ```
- 境界序号 0 基：QI=0 / FOUNDATION=1 / GOLDEN_CORE=2 / NASCHANT_SOUL=3（`NASCENT_SOUL` 视作 3 的别名）。对外输出 `NASCHANT_SOUL`。

## 公式一：等级 = f(威胁度)（固定、线性、可调）

```
g_target = clamp( round(per_danger × danger_level + base), 1, 36 )
默认 per_danger = 2.3, base = 0
怪物最终 g = max(模板自身 g, g_target)   # 威胁只抬不降，模板是下限
```

danger 0~14 映射（与现有"危度→境界"分档对齐）：

| danger | g | 境界·层 | danger | g | 境界·层 |
|---|---|---|---|---|---|
| 1 | 2 | 练气2 | 8 | 18 | 筑基9 |
| 2 | 5 | 练气5 | 9 | 21 | 金丹3 |
| 3 | 7 | 练气7 | 10 | 23 | 金丹5 |
| 4 | 9 | 练气9 | 11 | 25 | 金丹7 |
| 5 | 12 | 筑基3 | 12 | 28 | 元婴1 |
| 6 | 14 | 筑基5 | 13 | 30 | 元婴3 |
| 7 | 16 | 筑基7 | 14 | 32 | 元婴5 |

> 顶端 danger14→元婴5（满级玩家=元婴9）。如需让终局节点更咬人，调 `base` 上抬即可。

## 公式二：属性跟着等级走（线性、对齐玩家曲线、锚在模板）

每维独立按"模板在自身等级的占比"沿玩家曲线平移：

```
g0 = 模板战斗等级,  g1 = 怪物最终战斗等级
缩放后属性 = round( 模板属性 × C_属性(g1) / C_属性(g0) )
```

性质：
- g1 = g0 时结果恰等于模板原值（等级不变→属性不变，自洽）。
- HP/MP/攻击/防御各按**自己的玩家斜率**成长（HP 涨得比攻击快，与玩家一致），修掉"统一乘同一个 %"。
- 对 g1 线性（`模板属性/C(g0)` 为常数 × 线性的 `C(g1)`）。
- 模板若被作者填得偏强/偏弱，比例会被保留 → 模板"身份"得以延续。

对比案例（模板=筑基5 狼 HP200/ATK30，节点 danger=9 → 金丹3）：

| | HP | ATK | DEF |
|---|---|---|---|
| commit（统一 ×1.7） | 340 | 51 | 31 |
| 本方案（按玩家曲线） | 264 | 41 | 26 |

## 公式三：风险值 = 固定(威胁度) + 玩家境界

把怪物 g 与玩家 g 放同轴做差：

```
风险% = clamp( risk_base + risk_per_level×(怪物g − 玩家g) + 逐层步进 + 天象, 下限, 上限 )
默认 risk_base=30, risk_per_level=3, 逐层步进=depth_risk_step×max(0,step-2)
```

- 固定部分 = `risk_base + risk_per_level×怪物g`（怪物 g 由威胁度定死）。
- 玩家境界部分 = `−risk_per_level×玩家g`（境界越高越压低风险）。
- 同级 → ≈30%，与既有"同境界基线 30%"一致；且 danger 5 与 danger 8 风险不再相同（修掉旧逻辑只按粗境界分档）。

## 落点与范围

- 新增统一缩放器 `scaleNpcTemplateToCombatLevel(template, gTarget)` + helper `combatLevel(realm, level)` / `splitCombatLevel(g)`（镜像 `BattleEngine.combatLevel`）。
- 世界节点核心斗法（`WORLD_NODE` / `WORLD_NODE_CORE`）：替换 `scaleNpcTemplateForNodeThreat` 内部实现为新公式。
- **秘境守关战**：在 `SecretRealmService.advance` 用入口 `run.getNodeId()` 取节点 `danger_level`，缩放后经 `BattleService` 已有的 `startNpcBattleInternal(playerId, request, NpcTemplate sourceNpc, …)` 注入口子下发。
- 清除 `nodeThreatRealmLevel` / `nodeRequiredRealmOrder` 魔法数字 switch；风险改用 g 轴。
- 全部阈值走 `game_config`（新增迁移）：
  - `monster.level.per_danger`=2.3, `monster.level.base`=0
  - `delve.risk_base`=30, `delve.risk_per_level`=3（替代/复用既有 `delve.same_realm_base_risk` / `delve.risk_per_realm_diff`）
  - 保留 `delve.depth_risk_step` / `delve.risk_min` / `delve.risk_max`
- 同步更新 guide 攻略页（威胁度→怪物等级/属性/风险的说明）。

## 测试要点

- `combatLevel` / `splitCombatLevel` 往返一致；NASCHANT/NASCENT 别名都→3。
- 等级映射边界：danger 0→clamp 到 1；danger 14→32；danger 极大被 clamp 到 36。
- 属性缩放：g1=g0 不变；g1>g0 每维按各自 C 比例上升；四维不再等比。
- 威胁只抬不降：g_target<模板 g 时取模板 g。
- 风险：同级≈30%；玩家高于怪物风险下降；danger 不同风险不同；钳制在 [min,max]。
- 秘境守关战实际拿到入口 danger 并缩放（端到端）。

## 验证

按 verify-with-real-run：实跑 Flyway 迁移 + 启动应用，世界节点核心 & 秘境各打一场确认等级/属性/风险符合公式，再判定完成。
