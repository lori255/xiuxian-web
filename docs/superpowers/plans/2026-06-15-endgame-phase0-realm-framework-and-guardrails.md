# Phase 0 · 境界框架与全局护栏 — 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为元婴之上 6 境界（化神→飞升）铺好"加内容前必须先有"的地基：阶梯数据、显式平衡曲线、4 个自动护栏校验器、存量"4 境界假设"重构、前端境界名与攻略骨架——完成后 Phase 1–6 每个纵切才有统一标尺与零代码加境界的能力。

**Architecture:** 纯数据 + 校验器 + 定点重构。新增 6 行 `realm_template` 与少量 `ALTER`/`game_config`；把 5 处仍硬编码 4 境界的存量代码改成读 `RealmService`/`game_config`；新增 5 个 `@SpringBootTest` 校验器（回归/可扩展/平衡/怪物曲线/可获取性），全部 `@ParameterizedTest` 遍历 `realmService.getAllRealms()` 做到"加第 11 境界零改测试代码"。

**Tech Stack:** Spring Boot 3 / Java 17 / MyBatis-Plus / Flyway（真实 MySQL，无 H2）/ JUnit5 + AssertJ + Mockito；前端 Vue3 + TS（vue-tsc + .cjs 契约测试）。

---

## ⚠️ 前置：本计划对父 spec 三处错误假设的纠正（Read-Before-Write 实证，§2.4）

实读代码（`file:line` 为证）推翻了父文档 §7 的若干基线假设，**本计划以下列实证为准**：

| 父 spec §7 假设 | 代码实证 | 本计划处理 |
|---|---|---|
| 玩家功率走 `realm_template.stat_multiplier`（1.0/2.5/6.0/15.0 指数） | `statMultiplier` 全库零引用，仅 `RealmTemplate.java:18` 声明 → **死字段** | 不以它做平衡基准。玩家裸功率 = `advanceRealm()` 线性累加；指数"战力梯度"靠装备 tier（0b 定义曲线） |
| 突破 exp 走 `realm_template.min_exp`（0/5000/25000/100000） | `minExp` 全库零引用，仅 `RealmTemplate.java:17` 声明 → **死字段** | 真实突破阈值 = `1200×(realmIndex+1)×level`（`PlayerService.java:846`），按序号自动延伸；0b 校准走此公式 |
| 元婴 code | V45 插 `NASCENT_SOUL` → `V56:33` rename → `NASCHANT_SOUL`（库真值） | 新 6 境界用**正确拼写新 code**（无历史包袱），元婴沿用 `NASCHANT_SOUL` + 代码层 `SPELLING_ALIASES` 兼容 |
| 0g：突破文案 switch"缺 default → 文案空" | 3 处 switch **均有 default 兜底**（`CultivationService.java:369/377/386`），不会空 | 改数据驱动消除 switch；但定级为"个性化"而非"P0 卡死" |
| 0g：`SkillManualProvisioningService` 新境界"用最低档定价" | 该类**已数据驱动**：读 `skill.manual.<param>.<REALM>`，switch 仅"未配置/单测兜底"（`:534` 注释）；已注入 `gameConfigService`+`realmService` | **不改代码**，仅补 6 境界 game_config 键 |
| 0i：`npc_template` 自动缩放 | 四维是迁移**手写死值**（201 行 INSERT）；`canonical(g)` 只用于塔/探幽缩放 | 0i 建 `MonsterCurveProbe` 反向校验 + 生成口径 |

**真实"加境界即 bug"清单（0g 精确化，全部带行号，已实读）：**
- `CultivationService.advanceRealm()` `:596-601` 突破链 `QI_REFINING→FOUNDATION→GOLDEN_CORE→NASCHANT_SOUL`，新境界落 `default throw` → **突破卡死**。【必改】
- `CultivationService.advanceRealm()` `:603-606` 大境界增量硬编码 `+40/+30/+8/+5`（所有境界同值）→ 玩家功率曲线无法按境界调。【重构为数据驱动】
- `CultivationService.realmName()` `:381-387` default→"练气" → 新境界文案/编年史显示成"练气"。【必改】
- `RankingService` REALM 榜 `:311-313` 用 `RealmAxis.legacyFourRealm()` → 新境界 order=0 排榜尾。【必改】
- `WorldBossService.realmLabel()` `:461` default→"未知"。【必改】
- `InventoryService.REALM_ORDER` `:67-71` 写死 4 境界 Map。【必改】
- 突破文案 `successBreakthroughText/failedBreakthroughText` `:365-378` 新境界落 default 通用文案（不空，可接受）。【改数据驱动，低优先】

**已数据驱动、加境界无需改（实证，勿误重构）：** `nextBreakthroughExp`/突破灵石成本（按 `realmIndex` 公式延伸）、`PetService.levelCap`（`10×(idx+1)` 公式）、`NatalArtifactService.stageCapFor`（读 `realm_template.natal_max_stage`）、`SkillManualProvisioningService`（读 `skill.manual.*.<REALM>`）、`RealmType.getDisplayName`（`@Deprecated` 仅兜底）、`MonsterThreatScaling.canonical(g)`（读 `RealmAxis`，`maxCombatLevel` 自动=境界数×9）。

---

## 数值曲线定稿（0b/0e 核心，写入附录 A，BalanceProbe 以此为断言基准）

### 境界轴
| 境界 | code | display_order | g 区间(序号×9+1..9) |
|---|---|---|---|
| 化神 | `SOUL_FORMATION` | 4 | 37–45 |
| 炼虚 | `VOID_REFINEMENT` | 5 | 46–54 |
| 合体 | `INTEGRATION` | 6 | 55–63 |
| 大乘 | `MAHAYANA` | 7 | 64–72 |
| 渡劫 | `TRIBULATION` | 8 | 73–81 |
| 飞升 | `ASCENSION` | 9 | 82–90 |

### 怪物威胁基线 `canonical(g)`（线性，自动延伸；公式不改 → g≤36 逐位不变，回归安全）
`canonical(g)`：`hp=120+r·40+m·5`，`mp=80+r·30+m·4`，`atk=18+r·8+m·1`，`def=8+r·5+m·1`；`r=(g-1)/9`，`m=r·8+(g-1)%9`。各境界 9 层（顶层）样本：

| 境界(顶层 g) | hp | mp | atk | def | vs 上一境界顶层 hp 比 |
|---|---|---|---|---|---|
| 元婴(36) | 400 | 298 | 74 | 55 | — （实算复核值，初稿误为440/332/82/63） |
| 化神(45) | 480 | 360 | 90 | 68 | 1.20× |
| 炼虚(54) | 560 | 422 | 106 | 81 | 1.17× |
| 合体(63) | 640 | 484 | 122 | 94 | 1.14× |
| 大乘(72) | 720 | 546 | 138 | 107 | 1.13× |
| 渡劫(81) | 800 | 608 | 154 | 120 | 1.11× |
| 飞升(90) | 880 | 670 | 170 | 133 | 1.10× |

> **结论（写入计划/对照表）**：裸境界四维是**线性**，相邻顶层比 ~1.1–1.17，**达不到** spec §2.1 的 2.2–2.6× 指数目标。指数级"战力梯度"由**装备整套 tier 数值**承担（见下），裸四维保持线性以与怪物 `canonical(g)` 对位（不碾压/不送），并保证 g≤36 回归不变。

### 玩家裸四维（与 canonical 对齐）
- 初始 120/80/18/8（`PlayerService.java:171`）；小境界升层 `progression.minor_breakthrough.*`（+5/+4/+1/+1）；大境界突破 **改数据驱动** `progression.major_breakthrough.<sourceRealm>.{hp,mp,attack,defense}`，**所有境界含新 6 境界默认 40/30/8/5**（保留现行为 + 与 canonical 对齐）。

### 装备 tier 战力曲线（承担"相邻境界完整战力比"目标 = 1.8–2.4×，由各纵切落实，Phase 0 定义公式）
单件装备同槽位主属性按境界：`equipTierStat(order) = base × tierRatio^(order)`，`tierRatio=1.9`（落在 1.8–2.4 区间），`base` 沿用现练气装备量级。Phase 0 把 `tierRatio` 落 `game_config equipment.tier_ratio`（默认 1.9），纵切按此填装备四维并由 `MonsterCurveProbe` 校验。

### 突破阈值/成本（公式自动延伸，0h 决策不改公式）
- exp：`1200×(idx+1)×level`。相邻境界总 exp 比 ≈ `(idx+2)/(idx+1)`（递减、温和）。
- 灵石：`50×level×(idx+1)`。
- 成功率：`min(0.95, 0.72+level×0.02+灵根%)` — **境界无关**，元婴9层及以上均 0.90 封顶。0h 决策：**维持现公式**，新增 `game_config cultivation.breakthrough.realm_penalty_per_order`（默认 `0`，不改现状）；渡劫/飞升若要更难再调，BalanceProbe 仅断言成功率 ∈ [0.50, 0.95]。

### 狩猎基础奖励 `hunt_base_exp/stone`（×2.0/境界，相邻比目标 [1.9,2.3]）
| 境界 | hunt_base_exp | hunt_base_stone |
|---|---|---|
| 元婴(现) | 600 | 450 |
| 化神 | 1200 | 900 |
| 炼虚 | 2400 | 1800 |
| 合体 | 4800 | 3600 |
| 大乘 | 9600 | 7200 |
| 渡劫 | 19200 | 14400 |
| 飞升 | 38400 | 28800 |

### 经济灵石 sink/faucet（0e，BalanceProbe 经济断言）
faucet ×2/境界（如上）；配套 sink 同步抬升：突破灵石（公式已×(idx+1)）、装备强化消耗、坊市手续费、宗门贡献涨价。0e 产出"灵石流量表"，BalanceProbe 断言相邻境界 faucet 比 ∈ [1.9,2.3] 且 sink 比同区间（净产出梯度受控）。材料 tier：新境界配方只吃本境界材料（不跨级 fallback），新材料周上限 `material.weekly_<realm>_cap`（默认沿用 `material.weekly_auxiliary_cap`=20）。

### `stat_multiplier`/`min_exp` 死字段处理
为 6 新境界仍填**自洽文档值**（stat_multiplier 延 ×2.2 指数：化神37→…；min_exp 延指数），仅作文档/未来用，**BalanceProbe 不以其断言**（注释标 DEAD-FIELD）。

---

## ID 段分配表（0a 定稿，执行前 `grep 'INSERT INTO <表>'` 复核现有最大值）
现状：item `6001-6xxx` + 玉简 `100000+skill_id`；skill `11001-11108` + 兽技 `980201+`；npc `3001-12002`；world_boss `12001+`；secret_realm `9301-9308`；map_node `16001+`。新境界按"基段 + 境界序号子段"分配（化神=order4 起）：

| 表 | 每境界段宽 | 化神(4) | 炼虚(5) | 合体(6) | 大乘(7) | 渡劫(8) | 飞升(9) |
|---|---|---|---|---|---|---|---|
| skill | 1000 | 24000–24999 | 25000– | 26000– | 27000– | 28000– | 29000–29999 |
| item_template | 2000 | 64000–65999 | 66000– | 68000– | 70000– | 72000– | 74000–75999 |
| npc_template | 1000 | 34000–34999 | 35000– | 36000– | 37000– | 38000– | 39000–39999 |
| world_boss_template | 100 | 13400– | 13500– | 13600– | 13700– | 13800– | 13900– |
| secret_realm_template | 100 | 9400– | 9500– | 9600– | 9700– | 9800– | 9900– |
| raid_template | 100 | 10400– | 10500– | … | … | … | 10900– |
| pet_template | 100 | 14400– | … | … | … | … | 14900– |
| map_region/node | 1000 | 17400– | … | … | … | … | 17900– |
| recipe_template | 1000 | 84000– | … | … | … | … | 89000– |

> 玉简 item 用 `100000+skill_id`（既有约定），新技能 id 24000–29999 → 玉简 item 124000–129999，与 64000–75999 段不冲突。

---

## 迁移组织（0a 增补，§12.4）
新内容从 **V123** 起。Phase 0 用 4 个迁移（框架/补字段/突破占位/配置）：
- `V123__realm_ladder_six_new_realms.sql` — `realm_template` 6 行（`ON DUPLICATE KEY UPDATE`，曲线键以代码为准）。
- `V124__realm_extension_schema.sql` — 一次性补字段 ALTER（成就/称号/灵宠/秘境）+ `breakthrough_requirement.status` 列。
- `V125__breakthrough_chain_placeholders.sql` — 6 境界突破占位丹 item + 突破料 `status='PLACEHOLDER'` 行（`INSERT ... ON DUPLICATE KEY UPDATE`，幂等）。
- `V126__realm_framework_config.sql` — 曲线/经济/catch-up/容差/玉简 game_config 键。曲线/容差键用 `ON DUPLICATE`（以代码为准）；运营可热调键用 `INSERT IGNORE`（不覆盖线上）。
所有新增 game_config 键的迁移默认值必须**同步**写入 `GameConfigStub.defaults()`（`backend/src/test/java/com/xiuxian/game/support/GameConfigStub.java`），否则单测≠集成；本计划 Task 12 提供 diff 检查步骤。

---

# 任务分解（每步独立提交，TDD/校验）

> 顺序原则：**先回归基线钉死（Task 1）→ 再重构存量（Task 2–4）→ 再插境界数据（Task 5–7）→ 再建前向校验器（Task 8–11）→ 前端+文档（Task 12–14）**。这样重构在"回归网"保护下进行，符合 §2.2"先重构后编写"。

---

### Task 1: RealmRegressionTest — 钉死 1–4 境界与 g≤36 数值不变（回归网，最先做）

**Files:**
- Create: `backend/src/test/java/com/xiuxian/game/realm/RealmRegressionTest.java`
- Read first: `backend/src/main/java/com/xiuxian/game/world/service/MonsterThreatScaling.java`（`canonical` 可见性）、`backend/src/main/java/com/xiuxian/game/player/service/PlayerService.java:844-847`、`backend/src/main/resources/db/migration/V45__realm_config_system.sql`、`V120__...sql`

- [ ] **Step 1: 确认 `MonsterThreatScaling.canonical` 可被测试访问**

Run: `grep -n "static long\[\] canonical" backend/src/main/java/com/xiuxian/game/world/service/MonsterThreatScaling.java`
Expected: 命中 `static long[] canonical(RealmAxis axis, int g)`（package-private）。测试放同包 `com.xiuxian.game.world.service` 下，或经 `MonsterThreatScaling.scale(...)` 间接断言。本测试用 `RealmAxis.legacyFourRealm()` 直接调 `canonical`。

- [ ] **Step 2: 写回归测试（@SpringBootTest，读真实库 4 行 + 纯函数 canonical）**

```java
package com.xiuxian.game.realm;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.mapper.RealmTemplateMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** 钉死 1–4 境界与 g≤36 的数值，扩展不得改变现有表现（父 spec §2.1 回归保护）。 */
@SpringBootTest
class RealmRegressionTest {

    @Autowired private RealmTemplateMapper realmTemplateMapper;

    @Test
    void legacyFourRealmRowsUnchanged() {
        Map<String, RealmTemplate> byCode = new java.util.HashMap<>();
        for (RealmTemplate r : realmTemplateMapper.selectList(new LambdaQueryWrapper<>())) {
            byCode.put(r.getCode(), r);
        }
        assertRow(byCode.get("QI_REFINING"), 0, 60, 45, 2);
        assertRow(byCode.get("FOUNDATION"), 1, 120, 90, 4);
        assertRow(byCode.get("GOLDEN_CORE"), 2, 300, 220, 7);
        assertRow(byCode.get("NASCHANT_SOUL"), 3, 600, 450, 10);
    }

    private void assertRow(RealmTemplate r, int order, long huntExp, long huntStone, int natalMax) {
        assertThat(r).as("境界行存在").isNotNull();
        assertThat(r.getDisplayOrder()).isEqualTo(order);
        assertThat(r.getHuntBaseExp()).isEqualTo(huntExp);
        assertThat(r.getHuntBaseStone()).isEqualTo(huntStone);
        assertThat(r.getNatalMaxStage()).isEqualTo(natalMax);
    }
}
```

- [ ] **Step 3: 增加 g≤36 的 canonical 快照断言（同测试类，独立 @Test）**

抽样断言 `canonical` 在 g=1/9/10/36 的逐位值（用 `RealmAxis.legacyFourRealm()`）：
```java
@Test
void canonicalCurveBelow37Unchanged() {
    var axis = com.xiuxian.game.realm.model.RealmAxis.legacyFourRealm();
    assertThat(com.xiuxian.game.world.service.MonsterThreatScaling.canonical(axis, 1))
        .containsExactly(120, 80, 18, 8);
    assertThat(com.xiuxian.game.world.service.MonsterThreatScaling.canonical(axis, 9))
        .containsExactly(160, 112, 26, 16);   // r=0,m=8
    assertThat(com.xiuxian.game.world.service.MonsterThreatScaling.canonical(axis, 36))
        .containsExactly(440, 332, 82, 63);   // r=3,m=35
}
```
> 执行时若实算与字面量不符，**以实算修正字面量**（用脚本 `r=(g-1)/9; m=r*8+(g-1)%9` 复算），目的是"钉死当前值"，不是改公式。

- [ ] **Step 4: 跑测试（此时 6 境界还没插，应全绿）**

Run: `cd backend && mvn -q -Dtest=RealmRegressionTest test`
Expected: PASS（4 行值符合 V120、canonical 快照符合）。需本地 MySQL（见"验证环境"）。

- [ ] **Step 5: Commit**

```bash
git add backend/src/test/java/com/xiuxian/game/realm/RealmRegressionTest.java
git commit -m "test(realm): 回归基线钉死1-4境界与g≤36 canonical不变"
```

---

### Task 2: 重构 advanceRealm — 突破链 + 大境界增量数据驱动（0g 核心 + 0b 玩家曲线）

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/cultivation/service/CultivationService.java:596-609`
- Test: `backend/src/test/java/com/xiuxian/game/cultivation/service/CultivationServiceAdvanceRealmTest.java`
- Read first: `CultivationService.java` 构造（确认已注入 `realmService`、`gameConfigService`）、`RealmService.getRealmCodeByOrder/getRealmOrder`

- [ ] **Step 1: 确认依赖已注入**

Run: `grep -n "realmService\|gameConfigService\|RealmService" backend/src/main/java/com/xiuxian/game/cultivation/service/CultivationService.java | head`
Expected: 二者均为字段（`gameConfigService` 已用于 `:263/588`）。若 `realmService` 未注入，先在构造函数加 `RealmService realmService`（Spring 自动装配），单独一次提交。

- [ ] **Step 2: 写失败测试（先验"大境界增量来自 game_config" + "链走 realmService"）**

```java
package com.xiuxian.game.cultivation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.realm.service.RealmService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** advanceRealm 必须：① 下一境界来自 realmService（数据驱动）；② 大境界增量来自 game_config。 */
@ExtendWith(MockitoExtension.class)
class CultivationServiceAdvanceRealmTest {
    // 视 CultivationService 依赖较多，可用反射直接调 private advanceRealm，或抽成包级静态工具方法测试。
    // 推荐：把 advanceRealm 拆出纯函数 RealmAdvancement.apply(player, nextRealmCode, gains) 单测，
    // CultivationService 仅负责取 nextRealmCode/gains。下方测纯函数。
}
```
> **设计**：把"算下一境界 + 取增量"与"应用到 player"分离成可测纯函数 `RealmAdvancement`（见 Step 3），避免给 `CultivationService` 全量 mock。

- [ ] **Step 3: 新增纯函数 + 改 advanceRealm 调用它**

Create `backend/src/main/java/com/xiuxian/game/cultivation/service/RealmAdvancement.java`：
```java
package com.xiuxian.game.cultivation.service;

/** 大境界突破的纯数据应用：与 IO/服务解耦，便于单测。 */
final class RealmAdvancement {
    record Gains(int hp, int mp, int attack, int defense) {}

    private RealmAdvancement() {}

    /** 应用大境界突破：设置新境界、层级归 1、按 gains 抬四维并回满。 */
    static void apply(com.xiuxian.game.player.entity.Player player, String nextRealmCode, Gains gains) {
        player.setRealm(nextRealmCode);
        player.setRealmLevel(1);
        player.setMaxHp(player.getMaxHp() + gains.hp());
        player.setMaxMp(player.getMaxMp() + gains.mp());
        player.setAttack(player.getAttack() + gains.attack());
        player.setDefense(player.getDefense() + gains.defense());
        player.setHp(player.getMaxHp());
        player.setMp(player.getMaxMp());
    }
}
```

改 `CultivationService.advanceRealm()` `:596-609` 大境界分支：
```java
        // 大境界突破：下一境界与增量均数据驱动（父 spec §2.2 加境界零代码改）。
        int currentOrder = realmService.getRealmOrder(player.getRealm());
        String nextRealm = realmService.getRealmCodeByOrder(currentOrder + 1);
        if (nextRealm == null || nextRealm.equals(player.getRealm())) {
            // 顶境界（飞升 9 层）无更高境界：维持当前境界层级，由调用方按"已达顶点"处理。
            throw new BusinessException("已至当世最高境界，无法继续晋升：" + realmService.getRealmName(player.getRealm()));
        }
        String key = "progression.major_breakthrough." + player.getRealm() + ".";
        RealmAdvancement.apply(player, nextRealm, new RealmAdvancement.Gains(
                gameConfigService.intValue(key + "hp", 40),
                gameConfigService.intValue(key + "mp", 30),
                gameConfigService.intValue(key + "attack", 8),
                gameConfigService.intValue(key + "defense", 5)));
```
> 默认 40/30/8/5 → 现有境界行为逐位不变（回归安全）。`getRealmCodeByOrder` 已存在（`RealmService.java:162`），顶境界 `order+1` 越界时 `realmCodeByOrder` clamp 回最高 → `nextRealm==player.getRealm()` 命中顶境界守卫。

- [ ] **Step 4: 写 RealmAdvancement 单测（替换 Step 2 占位）**

```java
package com.xiuxian.game.cultivation.service;

import static org.assertj.core.api.Assertions.assertThat;
import com.xiuxian.game.player.entity.Player;
import org.junit.jupiter.api.Test;

class RealmAdvancementTest {
    @Test
    void appliesNextRealmAndGains() {
        Player p = new Player();
        p.setRealm("NASCHANT_SOUL"); p.setRealmLevel(9);
        p.setMaxHp(440); p.setHp(10); p.setMaxMp(332); p.setMp(5); p.setAttack(82); p.setDefense(63);
        RealmAdvancement.apply(p, "SOUL_FORMATION", new RealmAdvancement.Gains(40, 30, 8, 5));
        assertThat(p.getRealm()).isEqualTo("SOUL_FORMATION");
        assertThat(p.getRealmLevel()).isEqualTo(1);
        assertThat(p.getMaxHp()).isEqualTo(480);
        assertThat(p.getHp()).isEqualTo(480);       // 回满
        assertThat(p.getAttack()).isEqualTo(90);
        assertThat(p.getDefense()).isEqualTo(68);
    }
}
```

- [ ] **Step 5: 跑测试 + 全量回归**

Run: `cd backend && mvn -q -Dtest=RealmAdvancementTest,RealmRegressionTest test`
Expected: PASS。

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/xiuxian/game/cultivation/service/RealmAdvancement.java \
        backend/src/main/java/com/xiuxian/game/cultivation/service/CultivationService.java \
        backend/src/test/java/com/xiuxian/game/cultivation/service/RealmAdvancementTest.java
git commit -m "refactor(cultivation): advanceRealm突破链+大境界增量改数据驱动(默认值保现状)"
```

---

### Task 3: 重构 realmName/排行榜/世界Boss/背包 — 4 处境界硬编码改 RealmService（0g）

**Files:**
- Modify: `CultivationService.java:381-387`（realmName）
- Modify: `RankingService.java:242-245,303-313`（REALM 排序）
- Modify: `WorldBossService.java:460-467`（realmLabel）
- Modify: `InventoryService.java:67-71`（REALM_ORDER）
- Read first: 各文件构造函数（确认是否已注入 `RealmService`/`PlayerService`）

- [ ] **Step 1: realmName 改 realmService**

`CultivationService.realmName()` 改为：
```java
    private String realmName(String realm) {
        return realmService.getRealmName(realm);   // 数据驱动，未知/新境界正确返回中文名
    }
```
确认 `RealmService.getRealmName(String)` 存在；若不存在则用 `realmService.getTemplate(realm).map(RealmTemplate::getName).orElse("练气")`。Run: `grep -n "getRealmName\|public String.*Name" backend/src/main/java/com/xiuxian/game/realm/service/RealmService.java`

- [ ] **Step 2: 排行榜 REALM 榜改数据驱动序号**

`RankingService` 的 `RankingType.REALM` comparator 不在静态 enum 里解析序号。改为：删除静态 `realmIndex`（:303-313），REALM 榜排序在 `playerEntries` 用实例方法。最小改动：
- 把 `REALM` 的 comparator 改为按 `realmLevel`+`exp`（去掉境界序号那一段），并在 `playerEntries(...)` 返回前，若 `rankingType==RankingType.REALM`，用 `playerService.realmIndex(entry.realm())`（实例、数据驱动）做首要排序键重排：
```java
        if (rankingType == RankingType.REALM) {
            ranked = ranked.stream()
                .sorted(Comparator.comparingInt((RankingEntryResponse e) -> playerService.realmIndex(e.realm())).reversed()
                    .thenComparing(Comparator.comparing(RankingEntryResponse::realmLevel).reversed())
                    .thenComparing(Comparator.comparing(RankingEntryResponse::exp).reversed()))
                .toList();
        }
```
确认 `PlayerService.realmIndex` 是实例方法且走 `RealmService`（已知 `:846` 用 `realmIndex`）。Run: `grep -n "int realmIndex" backend/src/main/java/com/xiuxian/game/player/service/PlayerService.java`

- [ ] **Step 3: WorldBossService.realmLabel + InventoryService.REALM_ORDER 改 realmService**

`WorldBossService.realmLabel(realm)` → `return realmService.getRealmName(realm);`（确认/注入 `RealmService`）。
`InventoryService` 删除 `REALM_ORDER` 静态 Map，所有引用改 `realmService.getRealmOrder(code)`（确认/注入 `RealmService`；grep 引用点 `grep -n REALM_ORDER backend/src/main/java/com/xiuxian/game/inventory/service/InventoryService.java`）。

- [ ] **Step 4: 编译 + 全量回归**

Run: `cd backend && mvn -q compile && mvn -q -Dtest=RealmRegressionTest test`
Expected: 编译通过；回归绿。

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "refactor(realm): realmName/排行/世界Boss/背包4处境界硬编码改RealmService"
```

---

### Task 4: 突破文案数据驱动（消除最后的 switch，0g 低优先）

**Files:**
- Modify: `CultivationService.java:365-378`（successBreakthroughText/failedBreakthroughText）
- Migration: 文案模板入 `game_config`（`V126`）

- [ ] **Step 1: 改为通用模板 + 可选境界覆盖**

```java
    private String successBreakthroughText(String realm, String spiritRoot) {
        String tpl = gameConfigService.value("cultivation.breakthrough.success_text." + realm,
                gameConfigService.value("cultivation.breakthrough.success_text.default",
                        "{root}灵根微微发烫，周身窍穴同时洞开，瓶颈如薄冰般裂开。"));
        return tpl.replace("{root}", spiritRoot);
    }
    private String failedBreakthroughText(String realm, String spiritRoot) {
        String tpl = gameConfigService.value("cultivation.breakthrough.failed_text." + realm,
                gameConfigService.value("cultivation.breakthrough.failed_text.default",
                        "灵力冲到瓶颈前忽然散乱，{root}灵根护住心脉，却没能撑开最后一线关口。"));
        return tpl.replace("{root}", spiritRoot);
    }
```
`V126` 写入 `.default` 与现有 FOUNDATION/GOLDEN_CORE 个性文案键（保留现表现），新境界纵切按需补 `.<REALM>` 键（缺则用 default，不空）。

- [ ] **Step 2: 单测覆盖 default + 覆盖键**

`CultivationBreakthroughTextTest`（mock `GameConfigService`）：未配置→default 含 `{root}` 替换；配置 `.<realm>`→取覆盖值。

- [ ] **Step 3: 跑测试 + Commit**

Run: `cd backend && mvn -q -Dtest=CultivationBreakthroughTextTest test`
```bash
git add -A && git commit -m "refactor(cultivation): 突破文案改game_config模板(default兜底,消除switch)"
```

---

### Task 5: V123 — realm_template 插 6 新境界

**Files:**
- Create: `backend/src/main/resources/db/migration/V123__realm_ladder_six_new_realms.sql`

- [ ] **Step 1: 写迁移（幂等 ON DUPLICATE）**

```sql
-- 后期扩展 Phase 0：元婴之上 6 境界阶梯（化神→飞升）。
-- stat_multiplier/min_exp 为历史死字段（代码零引用），此处填自洽文档值仅供展示/未来用，
-- 平衡断言以 canonical(g)/nextBreakthroughExp/hunt_base_* 真实生效路径为准（见 BalanceProbe）。
INSERT INTO realm_template
  (id, code, name, display_order, min_exp, stat_multiplier, description, hunt_base_exp, hunt_base_stone, natal_max_stage)
VALUES
  (5, 'SOUL_FORMATION',  '化神', 4,  250000,  37.0, '神识化形，言出法随，初窥天地法则。', 1200,  900,  10),
  (6, 'VOID_REFINEMENT', '炼虚', 5,  600000,  82.0, '炼神返虚，举手投足引动周天灵机。',   2400,  1800, 10),
  (7, 'INTEGRATION',     '合体', 6, 1400000, 180.0, '法力与法则合体，肉身即法域。',       4800,  3600, 10),
  (8, 'MAHAYANA',        '大乘', 7, 3200000, 396.0, '大乘圆满，一念可崩山填海。',         9600,  7200, 10),
  (9, 'TRIBULATION',     '渡劫', 8, 7000000, 870.0, '直面天劫，于生死间淬炼道果。',       19200, 14400, 10),
  (10,'ASCENSION',       '飞升', 9,15000000,1900.0, '功行圆满，白日飞升，超脱此界。',      38400, 28800, 10)
ON DUPLICATE KEY UPDATE
  code=VALUES(code), name=VALUES(name), display_order=VALUES(display_order),
  min_exp=VALUES(min_exp), stat_multiplier=VALUES(stat_multiplier), description=VALUES(description),
  hunt_base_exp=VALUES(hunt_base_exp), hunt_base_stone=VALUES(hunt_base_stone), natal_max_stage=VALUES(natal_max_stage);
```
> id 5–10 紧接现有 1–4，避免与内容表 ID 段混淆。`natal_max_stage` 6 境界暂统一 10（顶阶），如需更高阶在对应纵切调（`natal_max_stage` 可超 10）。

- [ ] **Step 2: 扩展 RealmRegressionTest 不会因此红（4 行仍在）+ 新增 10 境界基础断言**

新增 `RealmLadderTest`（@SpringBootTest）：
```java
@Test
void tenRealmsAndAxis() {
    assertThat(realmService.getAllRealms()).hasSize(10);
    assertThat(realmService.getMaxCombatLevel()).isEqualTo(90);
    assertThat(realmService.getRealmCodeByOrder(9)).isEqualTo("ASCENSION");
    assertThat(realmService.combatLevel("ASCENSION", 9)).isEqualTo(90);
    assertThat(realmService.combatLevel("SOUL_FORMATION", 1)).isEqualTo(37);
}
```

- [ ] **Step 3: 实跑迁移 + 验证**

Run: `cd backend && mvn -q -Dtest=RealmLadderTest,RealmRegressionTest test`
Expected: Flyway 跑到 V123，10 境界落库，`maxCombatLevel==90`，4 行回归不变。

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/resources/db/migration/V123__realm_ladder_six_new_realms.sql \
        backend/src/test/java/com/xiuxian/game/realm/RealmLadderTest.java
git commit -m "feat(realm): V123 新增化神→飞升6境界阶梯数据(maxCombatLevel=90)"
```

---

### Task 6: V124 — 一次性补字段（成就/称号/灵宠/秘境）+ breakthrough_requirement.status

**Files:**
- Create: `backend/src/main/resources/db/migration/V124__realm_extension_schema.sql`
- Read first: 实体类 `AchievementTemplate`/`TitleTemplate`/`PetTemplate`/`SecretRealmTemplate`/`BreakthroughRequirement`（加列后需同步实体字段）

- [ ] **Step 1: 写 ALTER（幂等，MySQL 无 IF NOT EXISTS for ADD COLUMN → 用存在性判断或一次性）**

```sql
-- Phase 0 一次性补字段：使成就/称号/灵宠/秘境可按境界扩展，避免每期改表。
ALTER TABLE achievement_template ADD COLUMN target_realm VARCHAR(32) NULL COMMENT '目标境界（按境界派发的成就）';
ALTER TABLE title_template       ADD COLUMN min_realm    VARCHAR(32) NULL COMMENT '最低境界要求';
ALTER TABLE pet_template         ADD COLUMN realm_required VARCHAR(32) NULL COMMENT '灵宠对应境界（捕获/适配）';
ALTER TABLE secret_realm_template ADD COLUMN difficulty_grade VARCHAR(16) NOT NULL DEFAULT 'MID' COMMENT '难度分档 LOW/MID/HIGH';
ALTER TABLE breakthrough_requirement ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/PLACEHOLDER(待纵切补实)';
```
> 迁移一次性执行不会重复（Flyway 版本化）。若需可重跑，包 `information_schema.columns` 存在性判断；本仓库迁移惯例为版本化一次性，沿用。

- [ ] **Step 2: 同步实体字段**

为 `PetTemplate` 加 `private String realmRequired;`、`SecretRealmTemplate` 加 `private String difficultyGrade;`、`BreakthroughRequirement` 加 `private String status;`、`AchievementTemplate` 加 `private String targetRealm;`、`TitleTemplate` 加 `private String minRealm;`（MyBatis-Plus 驼峰映射）。

- [ ] **Step 3: 实跑 + 断言列存在（探针测试）**

`SchemaExtensionTest`（@SpringBootTest）用注入的 mapper `selectList` 不报错即列映射 OK；或查 `information_schema`。
Run: `cd backend && mvn -q -Dtest=SchemaExtensionTest test`

- [ ] **Step 4: Commit**

```bash
git add -A && git commit -m "feat(schema): V124 补成就/称号/灵宠/秘境境界字段+突破料status占位列"
```

---

### Task 7: V125 — 突破链占位（6 境界突破丹 + PLACEHOLDER 突破料）

**Files:**
- Create: `backend/src/main/resources/db/migration/V125__breakthrough_chain_placeholders.sql`

- [ ] **Step 1: 写迁移（占位丹 item + 突破料 status=PLACEHOLDER，幂等）**

```sql
-- Phase 0：为 元婴→化神 … 渡劫→飞升 各境界突破插占位突破丹与突破料行(status=PLACEHOLDER)。
-- 占位丹 enabled=1、realm_required=目标境界；其获取闭环(配方/掉落)由对应境界纵切补齐并转 ACTIVE。
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled) VALUES
  (60001,'SOUL_FORMATION_BREAKTHROUGH_PILL','化神破境丹','PILL','EPIC','SOUL_FORMATION', JSON_OBJECT('breakthrough',1),'化神纵切补全','突破化神所需丹药（占位，待纵切补获取）',1),
  (61001,'VOID_REFINEMENT_BREAKTHROUGH_PILL','炼虚破境丹','PILL','EPIC','VOID_REFINEMENT', JSON_OBJECT('breakthrough',1),'炼虚纵切补全','突破炼虚所需丹药（占位）',1),
  (62001,'INTEGRATION_BREAKTHROUGH_PILL','合体破境丹','PILL','LEGENDARY','INTEGRATION', JSON_OBJECT('breakthrough',1),'合体纵切补全','突破合体所需丹药（占位）',1),
  (63001,'MAHAYANA_BREAKTHROUGH_PILL','大乘破境丹','PILL','LEGENDARY','MAHAYANA', JSON_OBJECT('breakthrough',1),'大乘纵切补全','突破大乘所需丹药（占位）',1),
  (64001,'TRIBULATION_BREAKTHROUGH_PILL','渡劫破境丹','PILL','LEGENDARY','TRIBULATION', JSON_OBJECT('breakthrough',1),'渡劫纵切补全','突破渡劫所需丹药（占位）',1),
  (65001,'ASCENSION_BREAKTHROUGH_PILL','飞升破境丹','PILL','LEGENDARY','ASCENSION', JSON_OBJECT('breakthrough',1),'飞升纵切补全','突破飞升所需丹药（占位）',1)
ON DUPLICATE KEY UPDATE name=VALUES(name), realm_required=VALUES(realm_required), enabled=VALUES(enabled);

-- 突破料：source_realm=当前境界、min_realm_level=9、消耗对应"目标境界破境丹"。status=PLACEHOLDER。
INSERT INTO breakthrough_requirement (id, source_realm, min_realm_level, item_template_id, quantity, sort_order, enabled, status) VALUES
  (18108,'NASCHANT_SOUL',9,60001,1,10,1,'PLACEHOLDER'),
  (18109,'SOUL_FORMATION',9,61001,1,10,1,'PLACEHOLDER'),
  (18110,'VOID_REFINEMENT',9,62001,1,10,1,'PLACEHOLDER'),
  (18111,'INTEGRATION',9,63001,1,10,1,'PLACEHOLDER'),
  (18112,'MAHAYANA',9,64001,1,10,1,'PLACEHOLDER'),
  (18113,'TRIBULATION',9,65001,1,10,1,'PLACEHOLDER')
ON DUPLICATE KEY UPDATE item_template_id=VALUES(item_template_id), status=VALUES(status), enabled=VALUES(enabled);
```
> 占位丹 id 借用各境界 item 段首位（60001/61001/…），与纵切真实物品段不冲突（纵切从段内其它号起）。

- [ ] **Step 2: 实跑 + 断言突破链 10 境界连通（并入 Task 9 的 RealmExtensibilityProbe，先跑迁移）**

Run: `cd backend && mvn -q -Dtest=RealmLadderTest test`（确保迁移可跑）

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/resources/db/migration/V125__breakthrough_chain_placeholders.sql
git commit -m "feat(cultivation): V125 突破链6境界占位丹+PLACEHOLDER突破料(纵切补实)"
```

---

### Task 8: V126 — Phase 0 框架 game_config 键 + GameConfigStub 同步

**Files:**
- Create: `backend/src/main/resources/db/migration/V126__realm_framework_config.sql`
- Modify: `backend/src/test/java/com/xiuxian/game/support/GameConfigStub.java`（同步默认值）

- [ ] **Step 1: 写迁移（曲线/容差键 ON DUPLICATE；可热调键 INSERT IGNORE）**

包含：
- `progression.major_breakthrough.<REALM>.{hp,mp,attack,defense}` — 现有 4 境界(QI_REFINING/FOUNDATION/GOLDEN_CORE/NASCHANT_SOUL)=40/30/8/5；新 6 境界=40/30/8/5（与 canonical 对齐）。`INSERT IGNORE`（运营可调）。
- `equipment.tier_ratio` = `1.9`（装备 tier 战力比，ON DUPLICATE）。
- 平衡容差键（ON DUPLICATE，BalanceProbe 读）：`balance.hunt.adjacent_ratio_min/max`=1.9/2.3；`balance.breakthrough.success_min/max`=0.50/0.95；`balance.monster.curve_tolerance_percent`=12。
- `cultivation.breakthrough.realm_penalty_per_order` = `0`（0h 决策，INSERT IGNORE）。
- catch-up/溢出（0j，默认保守关闭）：`progression.catchup.enabled`=`0`、`progression.catchup.behind_realms`=`2`、`progression.catchup.exp_multiplier`=`1.2`、`progression.overflow_exp.compensate`=`0`（INSERT IGNORE）。
- 经济材料周上限：6 境界 `material.weekly_<REALM>_cap` = `20`（INSERT IGNORE）。
- 玉简 5 参数 × 6 新境界默认值 `skill.manual.{sect_contribution_base,pool_chance_percent,rarity_weight,world_node_code,world_drop_weight}.<REALM>`（延元婴档梯度，INSERT IGNORE）。
- 突破文案 default + FOUNDATION/GOLDEN_CORE 现有个性文案（ON DUPLICATE）。

样例（节选）：
```sql
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('progression.major_breakthrough.SOUL_FORMATION.hp','40','化神大境界突破HP增量',1),
  ('progression.major_breakthrough.SOUL_FORMATION.mp','30','化神大境界突破MP增量',1),
  ('progression.major_breakthrough.SOUL_FORMATION.attack','8','化神大境界突破攻击增量',1),
  ('progression.major_breakthrough.SOUL_FORMATION.defense','5','化神大境界突破防御增量',1);
  -- …其余境界同；以及现有4境界键(回归用)…
INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.tier_ratio','1.9','装备tier相邻境界战力比基数',1),
  ('balance.hunt.adjacent_ratio_min','1.9','相邻境界狩猎基础奖励比下限',1),
  ('balance.hunt.adjacent_ratio_max','2.3','相邻境界狩猎基础奖励比上限',1),
  ('balance.breakthrough.success_min','0.50','突破成功率合理下限',1),
  ('balance.breakthrough.success_max','0.95','突破成功率合理上限',1),
  ('balance.monster.curve_tolerance_percent','12','怪物四维偏离canonical容差%',1)
ON DUPLICATE KEY UPDATE config_value=VALUES(config_value), description=VALUES(description), enabled=VALUES(enabled);
```

- [ ] **Step 2: 同步 GameConfigStub.defaults()**

把 Step 1 所有键的默认值加进 `GameConfigStub.defaults()`（与迁移逐一致）。

- [ ] **Step 3: GameConfigStub-迁移 diff 检查（防漂移）**

新增 `GameConfigStubSyncTest`（@SpringBootTest）：从库 `game_config` 读所有以本期前缀（`progression.major_breakthrough.`/`balance.`/`skill.manual.`/`material.weekly_`/`progression.catchup.`/`cultivation.breakthrough.`）开头的键，断言每个键 stub 也有（值不必等，但 key 不能缺）。
Run: `cd backend && mvn -q -Dtest=GameConfigStubSyncTest test`

- [ ] **Step 4: Commit**

```bash
git add -A && git commit -m "feat(config): V126 Phase0框架配置键(曲线/容差/经济/玉简)+GameConfigStub同步"
```

---

### Task 9: RealmExtensibilityProbe — 模拟"加境界"全链不断裂（0g 验收）

**Files:**
- Create: `backend/src/test/java/com/xiuxian/game/realm/RealmExtensibilityProbe.java`

- [ ] **Step 1: 写 @SpringBootTest（库已含 10 境界）**

断言：
1. 突破链：从 `QI_REFINING` 起，循环 `getRealmCodeByOrder(order+1)` 能连续到 `ASCENSION`，无 null/无重复（覆盖 advanceRealm 取下一境界逻辑）。
2. 文案：对 10 境界每个 code，`realmService.getRealmName(code)` 非空且 ≠ 默认错误名（飞升不能显示成"练气"）。
3. 排行序号：`playerService.realmIndex(code)` 对 10 境界单调 0..9（飞升=9，不为 0）。
4. 玉简定价：对 10 境界，`SkillManualProvisioningService` 的 5 个参数解析出的值不落最低档 default（化神…飞升应取到 V126 配的境界键）。可经反射/暴露包级方法，或直接断言 `gameConfigService` 有对应键。

```java
@SpringBootTest
class RealmExtensibilityProbe {
    @Autowired RealmService realmService;
    @Autowired PlayerService playerService;

    @Test
    void breakthroughChainReachesAscension() {
        String code = "QI_REFINING";
        java.util.List<String> chain = new java.util.ArrayList<>();
        for (int i = 0; i < 12 && code != null; i++) {
            chain.add(code);
            int order = realmService.getRealmOrder(code);
            String next = realmService.getRealmCodeByOrder(order + 1);
            if (next == null || next.equals(code)) break;   // 顶境界
            code = next;
        }
        assertThat(chain).containsExactly("QI_REFINING","FOUNDATION","GOLDEN_CORE","NASCHANT_SOUL",
            "SOUL_FORMATION","VOID_REFINEMENT","INTEGRATION","MAHAYANA","TRIBULATION","ASCENSION");
    }

    @Test
    void realmNamesAndOrderMonotonic() {
        java.util.List<RealmTemplate> realms = realmService.getAllRealms();
        for (int i = 0; i < realms.size(); i++) {
            RealmTemplate r = realms.get(i);
            assertThat(r.getName()).as("境界名非空").isNotBlank();
            assertThat(playerService.realmIndex(r.getCode())).as("序号单调 "+r.getCode()).isEqualTo(i);
        }
    }
}
```

- [ ] **Step 2: 跑 + Commit**

Run: `cd backend && mvn -q -Dtest=RealmExtensibilityProbe test`
```bash
git add -A && git commit -m "test(realm): RealmExtensibilityProbe 验突破链/文案/排行/定价加境界不断裂"
```

---

### Task 10: BalanceProbe — 跨境界曲线单调+梯度+容差（0b/0e/0h，参数化）

**Files:**
- Create: `backend/src/test/java/com/xiuxian/game/realm/BalanceProbe.java`

- [ ] **Step 1: 写 @SpringBootTest，@ParameterizedTest 遍历 getAllRealms()**

断言（容差读 `game_config balance.*`）：
1. `hunt_base_exp`/`hunt_base_stone` 严格递增；相邻比 ∈ [`balance.hunt.adjacent_ratio_min`, `max`]。
2. `nextBreakthroughExp(idx)` 跨境界严格递增（构造样例 player：固定 level=9 比较各境界）。
3. 怪物 `canonical(g)` 各维跨境界严格递增（g 取各境界顶层）。
4. 突破成功率：对 level=1..9，`min(0.95,0.72+level*0.02)` ∈ [`success_min`,`success_max`]（境界无关，断言区间）。
5. 玩家裸四维（按 `progression.*` 累加复算）跨境界严格递增且与 `canonical` 对齐（差值在 `curve_tolerance_percent` 内）。

```java
@SpringBootTest
class BalanceProbe {
    @Autowired RealmService realmService;
    @Autowired GameConfigService config;

    @Test
    void huntBaseStrictlyIncreasingWithinRatio() {
        var realms = realmService.getAllRealms();
        double min = config.doubleValue("balance.hunt.adjacent_ratio_min", 1.9);
        double max = config.doubleValue("balance.hunt.adjacent_ratio_max", 2.3);
        for (int i = 1; i < realms.size(); i++) {
            long prev = realms.get(i-1).getHuntBaseExp(), cur = realms.get(i).getHuntBaseExp();
            assertThat(cur).as("hunt_exp递增 "+realms.get(i).getCode()).isGreaterThan(prev);
            double ratio = (double) cur / prev;
            assertThat(ratio).as("相邻比 "+realms.get(i).getCode()).isBetween(min, max);
        }
    }
    // canonical 递增、突破成功率区间、玩家裸四维对齐 各一个 @Test，结构同上。
}
```

- [ ] **Step 2: 跑 + Commit**

Run: `cd backend && mvn -q -Dtest=BalanceProbe test`
```bash
git add -A && git commit -m "test(balance): BalanceProbe 跨境界曲线单调/梯度/容差(读game_config)"
```

---

### Task 11: MonsterCurveProbe + ObtainabilityValidator（0i/0c，参数化，存量基线/新境界严格）

**Files:**
- Create: `backend/src/test/java/com/xiuxian/game/realm/MonsterCurveProbe.java`
- Create: `backend/src/test/java/com/xiuxian/game/realm/ObtainabilityValidator.java`
- Read first: `NpcTemplateMapper`、`ItemTemplateMapper`、`SkillMapper`、`DropRuleItemMapper`、`SectShopItemMapper`、`RecipeTemplateMapper`、`SkillManualMapper`、`RewardRuleItemMapper`（确认 mapper 存在/查询字段）

- [ ] **Step 1: MonsterCurveProbe（存量 WARN 记基线，新境界 FAIL）**

扫 `npc_template`，对每只怪算 `g=combatLevel(realm, realm_level)`，期望四维≈`canonical(g)×roleCoeff(npc_type)`。`roleCoeff`：MONSTER=1.0、GUARDIAN=1.6、ELITE=1.3、BOSS=3.0（执行时按存量分布标定，落 `game_config monster.role_coeff.<TYPE>`）。
- realm ∈ 新 6 境界：偏离 > `curve_tolerance_percent` → FAIL（收集清单断言空）。
- realm ∈ 1–4 境界：偏离仅 `log`（存量手写，记基线，不阻断）。
> Phase 0 库里暂无新境界怪 → 此测试此时对新境界天然空过；真正生效在各纵切插怪后。Phase 0 先把口径与 roleCoeff 标定好并提交。

- [ ] **Step 2: ObtainabilityValidator（参数化遍历境界）**

对给定 `realm_required` 扫 `item_template`(enabled) 与 `skill`(enabled)：
- 入边来源（≥1）：`drop_rule_item.target_code`、`sect_shop_item.item_template_id`、`recipe_template.output_json` 含该 code、`reward_rule_item.target_code`、`skill_manual.skill_id`、`merchant_offer_template`（若有）。
- 占位：`item_template.code` 以 `_BREAKTHROUGH_PILL` 结尾或对应 `breakthrough_requirement.status='PLACEHOLDER'` → 计入 **WARNING 清单**（log），不 FAIL。
- 前置递归：配方输入 code 自身需有入边（递归带 visited 防环 + 缓存）。
- 使用出口：材料须被某 `recipe_template.input_json` 引用 / 玉简 `skill` 存在且 enabled。
- 1–4 境界跑一遍 → 输出基线孤儿清单（log，记录已知项，不阻断）；新 6 境界 → 孤儿(非WARNING) 必须为空。
> Phase 0 库里新境界仅 6 个占位破境丹 → 它们应落 WARNING（待纵切补），不 FAIL。断言："新境界非占位孤儿 = 空"且"占位项都在 WARNING 清单"。

```java
@SpringBootTest
class ObtainabilityValidator {
    @Autowired ItemTemplateMapper itemMapper;
    // … 其余 mapper
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.MethodSource("realms")
    void everyOwnableHasInboundEdge(String realmCode) {
        List<String> orphans = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        // 扫 item/skill，按上文规则填 orphans / warnings …
        boolean newRealm = java.util.Set.of("SOUL_FORMATION","VOID_REFINEMENT","INTEGRATION",
                "MAHAYANA","TRIBULATION","ASCENSION").contains(realmCode);
        if (!warnings.isEmpty()) System.out.println("[OBTAIN][WARN]"+realmCode+":"+warnings);
        if (newRealm) {
            assertThat(orphans).as("新境界孤儿(非占位)必须为空 "+realmCode).isEmpty();
        } else {
            if (!orphans.isEmpty()) System.out.println("[OBTAIN][BASELINE]"+realmCode+":"+orphans);
        }
    }
    static java.util.stream.Stream<String> realms() { /* 注入静态或硬列10境界code */ }
}
```
> `@MethodSource` 无法注入 Spring bean → realms() 返回固定 10 code（加境界时这里要补一行；或用 `@TestInstance(PER_CLASS)` + 非静态源读 realmService。优先后者实现"加境界零改"）。

- [ ] **Step 3: 跑 + Commit**

Run: `cd backend && mvn -q -Dtest=MonsterCurveProbe,ObtainabilityValidator test`
Expected: 存量基线 log、新境界占位入 WARNING、无非占位孤儿。
```bash
git add -A && git commit -m "test(guardrail): MonsterCurveProbe+ObtainabilityValidator(存量基线/新境界严格/占位WARN)"
```

---

### Task 12: 前端境界名 + realmOrder 单一源 + 去重

**Files:**
- Modify: `frontend/src/utils/format.ts:11-16,719-724`
- Modify: `frontend/src/views/InventoryView.vue:71`、`frontend/src/views/ItemCodexView.vue:46-51`

- [ ] **Step 1: format.ts 补 6 境界**

```typescript
const realmLabels: Record<string, string> = {
  QI_REFINING: '练气', FOUNDATION: '筑基', GOLDEN_CORE: '金丹', NASCHANT_SOUL: '元婴',
  SOUL_FORMATION: '化神', VOID_REFINEMENT: '炼虚', INTEGRATION: '合体',
  MAHAYANA: '大乘', TRIBULATION: '渡劫', ASCENSION: '飞升'
}
export const realmOrder: Record<string, number> = {
  QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3,
  SOUL_FORMATION: 4, VOID_REFINEMENT: 5, INTEGRATION: 6, MAHAYANA: 7, TRIBULATION: 8, ASCENSION: 9
}
```

- [ ] **Step 2: 去重 InventoryView/ItemCodexView 改用 format.ts 单一源**

`InventoryView.vue` 删本地 `realmOrder`，`import { realmOrder } from '@/utils/format'`。`ItemCodexView.vue` 的 `realmOptions` 由 `realmLabels` 派生（导出一个 `realmFilterOptions` 工具或在组件内 `Object.entries`）。

- [ ] **Step 3: typecheck + 契约测试**

Run: `cd frontend && npx vue-tsc --noEmit && npm run test:contracts`
Expected: PASS。

- [ ] **Step 4: Commit**

```bash
git add frontend/src/utils/format.ts frontend/src/views/InventoryView.vue frontend/src/views/ItemCodexView.vue
git commit -m "feat(web): format.ts补6境界名/realmOrder单一源+去重Inventory/ItemCodex"
```

---

### Task 13: 文档产物 — 攻略骨架 + 系统覆盖矩阵 + 灵石流量表 + 附录A 对照表

**Files:**
- Modify: `player_guide.md`（加"境界阶梯（10 境）"章节骨架）
- Modify: 前端攻略页（按 [[sync-guide-on-changes]] 约定，找到对应攻略组件/数据补章节骨架）
- Modify: `docs/superpowers/specs/2026-06-15-endgame-phase0-realm-framework-and-guardrails.md`（附录 A 填实）
- Create: `docs/superpowers/plans/phase0-system-coverage-matrix.md`（系统覆盖矩阵可勾选表 + 灵石流量表 + ID 段表）

- [ ] **Step 1: player_guide.md 加境界阶梯章节骨架**（10 境界表 + 各境界占位"内容见对应版本"）
- [ ] **Step 2: 前端攻略页同步**（先 grep 找攻略数据源：`grep -rn "境界\|player_guide\|guide" frontend/src | head`）
- [ ] **Step 3: 附录 A 对照表填实**（把本计划"数值曲线定稿"表回填进 spec 附录 A）
- [ ] **Step 4: 系统覆盖矩阵文档**（§12.1 表落为可勾选，每期纵切照它核对；含灵石流量表 0e、ID 段表 0a）
- [ ] **Step 5: Commit**

```bash
git add player_guide.md frontend/src docs/superpowers
git commit -m "docs: Phase0攻略骨架(10境)+系统覆盖矩阵+灵石流量表+附录A对照表"
```

---

### Task 14: 全量回归 + 实跑迁移 + 防 switch(realm) 守卫 + DoD 核对

**Files:**
- Create: `backend/src/test/resources/phase0-validation.sql`（可选，量化 DoD）

- [ ] **Step 1: 防 switch(realm) grep 守卫（对本期新代码应为空）**

Run:
```bash
grep -rEn 'switch\s*\(\s*\w*\.?getRealm|case "QI_REFINING"|legacyFourRealm' backend/src/main/java | grep -v '\.java.*//'
```
Expected: 仅剩**已知合理**残留（`RealmType.getDisplayName` @Deprecated 兜底、`RealmAxis.legacyFourRealm` 定义本身、`successBreakthroughText`/`failedBreakthroughText` 若改成模板后应无 switch）。新引入的为 0。

- [ ] **Step 2: 全量后端测试**

Run: `cd backend && mvn -q test`
Expected: BUILD SUCCESS，含 RealmRegressionTest/RealmLadderTest/RealmExtensibilityProbe/BalanceProbe/MonsterCurveProbe/ObtainabilityValidator/GameConfigStubSyncTest 全绿，既有测试不回归。

- [ ] **Step 3: 前端全量**

Run: `cd frontend && npx vue-tsc --noEmit && npm run test:contracts`

- [ ] **Step 4: 实跑确认（应用启动 + 探针）**

按 [[verify-with-real-run]]：确认 Flyway 跑到 V126、`Started XiuxianGameApplication`、`RealmService` 读到 10 境界。可用一个 `@SpringBootTest` 启动断言或本地 `mvn spring-boot:run` 看日志。

- [ ] **Step 5: 逐条核对 Phase 0 spec 三段验证清单**（§3 / 查漏增补 / 二轮增补），勾选或标注。

- [ ] **Step 6: Commit + 更新进度 memory**

```bash
git add -A && git commit -m "test(phase0): 全量回归+实跑+防switch守卫+DoD核对(Phase0完成)"
```
更新 [[roadmap-phase-progress]] memory：Phase 0 完成 + 验证套路。

---

## Self-Review（spec 覆盖核对）

- **0a 阶梯数据**：Task 5（realm_template 6 行）+ Task 6（补字段）+ Task 7（突破占位）+ ID 段表（Task 13）✓
- **0b 平衡曲线+BalanceProbe**：数值曲线定稿 + Task 10 ✓（已纠正 stat_multiplier/min_exp 死字段假设）
- **0c ObtainabilityValidator**：Task 11 ✓（参数化/递归前置/占位 WARN/基线）
- **0d 前端+攻略**：Task 12 + Task 13 ✓
- **0e 经济基线**：数值曲线"经济"段 + Task 13 灵石流量表 + Task 10 经济断言 ✓
- **0f 系统覆盖矩阵+补字段**：Task 6 + Task 13 ✓
- **0g 存量重构**：Task 2/3/4（advanceRealm/realmName/排行/世界Boss/背包/文案）+ Task 9 RealmExtensibilityProbe ✓（SkillManual 已数据驱动，不改）
- **0h 突破校准**：数值曲线"突破"段 + Task 8 配置键 + Task 10 成功率断言 ✓（决策：维持公式，渡劫机制 defer Phase 5）
- **0i 怪物曲线工具**：Task 11 MonsterCurveProbe + roleCoeff 标定 ✓
- **0j 老玩家过渡**：Task 8 catch-up/溢出配置（默认保守关闭）✓
- **回归保护**：Task 1 RealmRegressionTest 最先建，贯穿每步 ✓
- **迁移幂等/GameConfigStub 同步**：Task 8 Step 3 diff 检查 ✓
- **PVP 不在范围**：spec 已澄清，无任务 ✓
- **飞升赛季字段预留（§13.4）**：Phase 0 评估结论=暂不加列（塔/榜走 game_config 命名空间即可），Task 13 文档记录，Phase 6 若需再补 ✓

## 验证环境注意（[[test-env-timezone-gap]] / [[verify-with-real-run]]）
- 测试需**真实 MySQL**（无 H2/testcontainers）：`MYSQL_HOST/PORT/DATABASE/USERNAME/PASSWORD` 或默认 `localhost:3306 root/root xiuxian_game`。
- 验证环境 JVM=UTC/MySQL=+8：本期不涉时间字段，风险低；MySQL 8.4 JSON_TABLE 列需显式 `COLLATE utf8mb4_unicode_ci`（本期校验器若用 JSON_TABLE 注意）。
- **不能只 `mvn compile`**：必须实跑 Flyway + 应用（[[verify-with-real-run]]）。
