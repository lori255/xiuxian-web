# 威胁度驱动的怪物等级 & 风险重构 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把"怪物等级由地图威胁度线性驱动、属性沿玩家曲线跟着等级走、风险=固定(威胁)+玩家境界"做成一套统一、可调、可测的公式，世界节点核心与秘境守关战共用，替换提交 76e9e3 的临时实现。

**Architecture:** 新增纯函数 helper `MonsterThreatScaling`（战斗等级轴 g=境界序号×9+层数、威胁→等级线性映射、玩家基础四维曲线、按比例缩放）。`WorldMapService` 与 `SecretRealmService` 都调它；`BattleService` 增加一个接收已缩放 `NpcTemplate` 的公开入口。全部阈值走 `game_config`。

**Tech Stack:** Java 17 / Spring Boot / MyBatis-Plus / Flyway / JUnit5 + Mockito / Vue3。

设计稿：`docs/superpowers/specs/2026-06-12-threat-driven-monster-level-design.md`

---

## File Structure

- **Create** `backend/src/main/java/com/xiuxian/game/world/service/MonsterThreatScaling.java` — 纯函数公式（等级轴 / 威胁→等级 / 玩家曲线 / 缩放）。
- **Create** `backend/src/test/java/com/xiuxian/game/world/service/MonsterThreatScalingTest.java` — 公式单测。
- **Modify** `backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java` — 用 helper 重写缩放器与风险；删除魔法数字方法与死代码；新增 `scaledNpcTemplate(templateId,node)` 公开方法。
- **Modify** `backend/src/main/java/com/xiuxian/game/battle/service/BattleService.java` — 新增 `startNpcBattle(playerId, NpcTemplate, sourceType, sourceId, sourceName)` 公开重载。
- **Modify** `backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java` — 守关战按入口节点威胁度缩放。
- **Create** `backend/src/main/resources/db/migration/V96__threat_driven_monster_level.sql` — 新增 game_config 键。
- **Modify** `backend/src/test/java/com/xiuxian/game/support/GameConfigStub.java` — 新键默认值。
- **Modify** 三个既有测试：`WorldMapServiceTest`、`SecretRealmServiceTest`（`BattleServiceStartTest` 仅需确认编译通过，mock 返回值不受公式影响）。
- **Modify** `frontend/src/views/GuideDetailView.vue` — 攻略页同步说明。

新增键（默认值）：`monster.level.per_danger`=2.3、`monster.level.base`=0、`delve.risk_base`=30、`delve.risk_per_level`=3。复用：`delve.depth_risk_step`/`delve.risk_min`/`delve.risk_max`。弃用（保留库内不删）：`delve.same_realm_base_risk`/`delve.risk_per_realm_diff`。

---

## Task 1: 纯函数公式 helper `MonsterThreatScaling`

**Files:**
- Create: `backend/src/main/java/com/xiuxian/game/world/service/MonsterThreatScaling.java`
- Test: `backend/src/test/java/com/xiuxian/game/world/service/MonsterThreatScalingTest.java`

- [ ] **Step 1: 写失败测试**

`backend/src/test/java/com/xiuxian/game/world/service/MonsterThreatScalingTest.java`:

```java
package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.world.service.MonsterThreatScaling.ScaledStats;
import org.junit.jupiter.api.Test;

class MonsterThreatScalingTest {

    @Test
    void combatLevelUsesRealmOrderTimesNinePlusLevel() {
        assertThat(MonsterThreatScaling.combatLevel("QI_REFINING", 1)).isEqualTo(1);
        assertThat(MonsterThreatScaling.combatLevel("GOLDEN_CORE", 2)).isEqualTo(20);
        // 两种元婴拼写都映射到序号 3
        assertThat(MonsterThreatScaling.combatLevel("NASCHANT_SOUL", 9)).isEqualTo(36);
        assertThat(MonsterThreatScaling.combatLevel("NASCENT_SOUL", 9)).isEqualTo(36);
        assertThat(MonsterThreatScaling.combatLevel(null, null)).isEqualTo(1);
    }

    @Test
    void targetCombatLevelIsLinearInDangerAndClamped() {
        assertThat(MonsterThreatScaling.targetCombatLevel(0, 2.3, 0)).isEqualTo(1);   // clamp 下限
        assertThat(MonsterThreatScaling.targetCombatLevel(4, 2.3, 0)).isEqualTo(9);   // 练气9
        assertThat(MonsterThreatScaling.targetCombatLevel(10, 2.3, 0)).isEqualTo(23); // 金丹5
        assertThat(MonsterThreatScaling.targetCombatLevel(14, 2.3, 0)).isEqualTo(32); // 元婴5
        assertThat(MonsterThreatScaling.targetCombatLevel(999, 2.3, 0)).isEqualTo(36);// clamp 上限
    }

    @Test
    void scaleKeepsTemplateWhenTargetNotHigher() {
        // 模板=金丹2层(g20)，目标 g2 → 威胁只抬不降，保持模板原值
        ScaledStats s = MonsterThreatScaling.scale(20, 2, 540, 200, 60, 34);
        assertThat(s.realm()).isEqualTo("GOLDEN_CORE");
        assertThat(s.realmLevel()).isEqualTo(2);
        assertThat(s.maxHp()).isEqualTo(540);
        assertThat(s.attack()).isEqualTo(60);
    }

    @Test
    void scaleMovesStatsAlongPlayerCurvePerStat() {
        // 模板=练气1层(g1) hp95/mp30/atk16/def5，目标金丹5层(g23)
        ScaledStats s = MonsterThreatScaling.scale(1, 23, 95, 30, 16, 5);
        assertThat(s.realm()).isEqualTo("GOLDEN_CORE");
        assertThat(s.realmLevel()).isEqualTo(5);
        // 各维按各自玩家曲线比例上升：hp 95*(300/120)=238, atk 16*(54/18)=48
        assertThat(s.maxHp()).isEqualTo(238);
        assertThat(s.attack()).isEqualTo(48);
        // HP 涨幅(×2.5)明显大于攻击涨幅(×3.0 的绝对值但基数小)——四维不再等比
        double hpRatio = s.maxHp() / 95.0;
        double atkRatio = s.attack() / 16.0;
        assertThat(hpRatio).isNotEqualTo(atkRatio);
    }

    @Test
    void scaleEqualLevelReturnsTemplateUnchanged() {
        ScaledStats s = MonsterThreatScaling.scale(20, 20, 540, 200, 60, 34);
        assertThat(s.maxHp()).isEqualTo(540);
        assertThat(s.attack()).isEqualTo(60);
        assertThat(s.realmLevel()).isEqualTo(2);
    }
}
```

- [ ] **Step 2: 运行确认失败**

Run: `cd backend && ./mvnw -q -Dtest=MonsterThreatScalingTest test`
Expected: 编译失败 / `MonsterThreatScaling` 不存在。

- [ ] **Step 3: 实现 helper**

`backend/src/main/java/com/xiuxian/game/world/service/MonsterThreatScaling.java`:

```java
package com.xiuxian.game.world.service;

/**
 * 威胁度驱动的怪物等级 / 属性缩放公式（纯函数，无副作用）。
 *
 * 战斗等级轴 g = 境界序号*9 + 层数（与 BattleEngine.combatLevel 同轴，练气1=1 … 元婴9=36）。
 * 属性沿玩家基础四维曲线（V31 公式）按"模板在自身等级的占比"线性平移，每维各按自己的斜率成长。
 */
public final class MonsterThreatScaling {

    public static final int MAX_COMBAT_LEVEL = 36;

    private MonsterThreatScaling() {
    }

    /** 境界序号（0 基）：QI=0 / FOUNDATION=1 / GOLDEN_CORE=2 / 元婴=3（兼容 NASCHANT/NASCENT 两种拼写）。 */
    public static int realmOrder(String realm) {
        return switch (realm == null ? "" : realm) {
            case "FOUNDATION" -> 1;
            case "GOLDEN_CORE" -> 2;
            case "NASCHANT_SOUL", "NASCENT_SOUL" -> 3;
            default -> 0;
        };
    }

    /** 境界序号 → 库内规范 code（元婴输出 NASCHANT_SOUL）。 */
    public static String realmCode(int realmOrder) {
        return switch (Math.max(0, Math.min(3, realmOrder))) {
            case 1 -> "FOUNDATION";
            case 2 -> "GOLDEN_CORE";
            case 3 -> "NASCHANT_SOUL";
            default -> "QI_REFINING";
        };
    }

    public static int combatLevel(String realm, Integer realmLevel) {
        int level = realmLevel == null ? 1 : Math.max(1, realmLevel);
        return realmOrder(realm) * 9 + level;
    }

    /** 威胁度 → 目标战斗等级：clamp(round(perDanger*danger + base), 1, 36)。 */
    public static int targetCombatLevel(int danger, double perDanger, int base) {
        long g = Math.round(perDanger * Math.max(0, danger)) + base;
        return (int) Math.max(1, Math.min(MAX_COMBAT_LEVEL, g));
    }

    /** 玩家基础四维曲线（V31）在战斗等级 g 处的值，顺序 [hp,mp,atk,def]。 */
    static long[] canonical(int g) {
        int gg = Math.max(1, Math.min(MAX_COMBAT_LEVEL, g));
        int r = (gg - 1) / 9;
        int level = (gg - 1) % 9 + 1;
        int m = r * 8 + (level - 1);
        return new long[]{
                120L + r * 40L + m * 5L,
                80L + r * 30L + m * 4L,
                18L + r * 8L + m * 1L,
                8L + r * 5L + m * 1L
        };
    }

    /**
     * 把模板四维从其自身等级 g0 缩放到目标等级 g1（威胁只抬不降：实际用 max(g0,g1)）。
     * 每维 = round(模板值 * canonical(g1)/canonical(g0))。
     */
    public static ScaledStats scale(int templateCombatLevel, int targetCombatLevel,
                                    int hp, int mp, int atk, int def) {
        int g0 = clampLevel(templateCombatLevel);
        int g1 = Math.max(g0, clampLevel(targetCombatLevel));
        long[] c0 = canonical(g0);
        long[] c1 = canonical(g1);
        int realmOrder = (g1 - 1) / 9;
        int realmLevel = (g1 - 1) % 9 + 1;
        return new ScaledStats(
                realmCode(realmOrder),
                realmLevel,
                scaleStat(hp, c0[0], c1[0]),
                scaleStat(mp, c0[1], c1[1]),
                scaleStat(atk, c0[2], c1[2]),
                scaleStat(def, c0[3], c1[3]));
    }

    private static int clampLevel(int g) {
        return Math.max(1, Math.min(MAX_COMBAT_LEVEL, g));
    }

    private static int scaleStat(int base, long c0, long c1) {
        int safeBase = Math.max(1, base);
        if (c0 <= 0) {
            return safeBase;
        }
        return (int) Math.max(1, Math.round(safeBase * (double) c1 / (double) c0));
    }

    public record ScaledStats(String realm, int realmLevel, int maxHp, int maxMp, int attack, int defense) {
    }
}
```

- [ ] **Step 4: 运行确认通过**

Run: `cd backend && ./mvnw -q -Dtest=MonsterThreatScalingTest test`
Expected: PASS（5 个测试）。

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/service/MonsterThreatScaling.java \
        backend/src/test/java/com/xiuxian/game/world/service/MonsterThreatScalingTest.java
git commit -m "feat: 新增 MonsterThreatScaling 威胁度→等级→属性纯函数公式"
```

---

## Task 2: V96 迁移 + GameConfigStub 新键

**Files:**
- Create: `backend/src/main/resources/db/migration/V96__threat_driven_monster_level.sql`
- Modify: `backend/src/test/java/com/xiuxian/game/support/GameConfigStub.java:66-70`

- [ ] **Step 1: 写迁移**

`backend/src/main/resources/db/migration/V96__threat_driven_monster_level.sql`:

```sql
-- 威胁度驱动怪物等级 + 风险重构：等级随地图威胁度线性提升，属性沿玩家曲线跟随；
-- 风险 = 固定(威胁度) + 玩家境界。列名沿用 config_key/config_value（见 V95 教训）。
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('monster.level.per_danger', '2.3', '每点地图威胁度提升的怪物战斗等级（g=境界序号*9+层数）', 1),
    ('monster.level.base', '0', '怪物战斗等级线性映射的基准偏移', 1),
    ('delve.risk_base', '30', '同战斗等级时的基础探幽风险百分比', 1),
    ('delve.risk_per_level', '3', '怪物与玩家每 1 点战斗等级差带来的风险百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
```

- [ ] **Step 2: GameConfigStub 加默认值**

`backend/src/test/java/com/xiuxian/game/support/GameConfigStub.java`，在第 70 行 `values.put("delve.risk_max", "95");` 之后插入：

```java
        values.put("monster.level.per_danger", "2.3");
        values.put("monster.level.base", "0");
        values.put("delve.risk_base", "30");
        values.put("delve.risk_per_level", "3");
```

- [ ] **Step 3: 编译通过**

Run: `cd backend && ./mvnw -q -Dtest=MonsterThreatScalingTest test`
Expected: PASS（stub 改动不破坏编译）。

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/resources/db/migration/V96__threat_driven_monster_level.sql \
        backend/src/test/java/com/xiuxian/game/support/GameConfigStub.java
git commit -m "feat: V96 新增威胁度等级/风险 game_config 键 + 测试桩默认值"
```

---

## Task 3: WorldMapService 重写缩放器与风险

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java`
  - 缩放区 `scaleNpcTemplateForNodeThreat` / `nodeThreatRealmLevel` / `realmCodeForOrder` / `scaleStat`（2232-2275）
  - `battleNpcTemplateForSource`（2175-2186）
  - 风险 `computeDelveRisk(node, player, …)`（877-892）
  - 删死代码 `computeDelveRisk(node, stepIndex, maxDepth)`（865-875，无调用方）
  - 删 `nodeRequiredRealmOrder`（894-911）与 `readNodeRequirements`（913-922，仅被前者调用）

- [ ] **Step 1: 写/改测试（缩放）**

替换 `backend/src/test/java/com/xiuxian/game/world/service/WorldMapServiceTest.java` 中 `battleNpcTemplateForSourceScalesSameTemplateByMapThreat`（约 584-611）为：

```java
    @Test
    void battleNpcTemplateForSourceScalesLowBaseTemplateUpByThreat() {
        MapNode lowThreat = battleNode(17001L, "LOW_THREAT_NODE", 2303L, "浅滩雷巢", "FERRY", 1, "[\"野怪\"]");
        MapNode highThreat = battleNode(16210L, "STORMLIGHT_GATE_NODE", 2303L, "风雷天门", "FERRY", 10, "[\"野怪\"]");
        NpcTemplate base = npcTemplate(3101L, "WILD_BEAST", "野怪", "QI_REFINING", 1);
        base.setMaxHp(95);
        base.setMaxMp(30);
        base.setAttack(16);
        base.setDefense(5);
        when(mapNodeMapper.selectById(17001L)).thenReturn(lowThreat);
        when(mapNodeMapper.selectById(16210L)).thenReturn(highThreat);
        when(npcTemplateMapper.selectById(3101L)).thenReturn(base);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(17001L, 3101L, "WORLD_NODE", 100, 100)));

        NpcTemplate low = service.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE", "17001");

        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(16210L, 3101L, "WORLD_NODE", 100, 100)));
        NpcTemplate high = service.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE", "16210");

        assertThat(low.getRealm()).isEqualTo("QI_REFINING");
        assertThat(low.getRealmLevel()).isEqualTo(2);          // danger1 → g2
        assertThat(high.getRealm()).isEqualTo("GOLDEN_CORE");
        assertThat(high.getRealmLevel()).isEqualTo(5);         // danger10 → g23
        assertThat(high.getMaxHp()).isGreaterThan(low.getMaxHp());
        assertThat(high.getAttack()).isGreaterThan(low.getAttack());
    }

    @Test
    void battleNpcTemplateForSourceKeepsTemplateFloorWhenThreatLower() {
        MapNode lowThreat = battleNode(17002L, "WEAK_NODE", 2303L, "浅滩", "FERRY", 1, "[\"金丹守将\"]");
        NpcTemplate coreGuard = npcTemplate(3016L, "THUNDER_ROC", "雷羽鹏", "GOLDEN_CORE", 2); // hp540/atk60
        when(mapNodeMapper.selectById(17002L)).thenReturn(lowThreat);
        when(npcTemplateMapper.selectById(3016L)).thenReturn(coreGuard);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(17002L, 3016L, "WORLD_NODE", 100, 100)));

        NpcTemplate scaled = service.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE", "17002");

        assertThat(scaled.getRealm()).isEqualTo("GOLDEN_CORE"); // 威胁只抬不降，保持模板
        assertThat(scaled.getRealmLevel()).isEqualTo(2);
        assertThat(scaled.getMaxHp()).isEqualTo(540);
    }
```

- [ ] **Step 2: 运行确认失败**

Run: `cd backend && ./mvnw -q -Dtest=WorldMapServiceTest test`
Expected: FAIL（旧实现把 danger1 金丹模板降到 QI L1，新断言不符）。

- [ ] **Step 3: 重写 `battleNpcTemplateForSource` + 缩放器 + 新增公开 `scaledNpcTemplate`**

把 `battleNpcTemplateForSource`（2175-2186）改为：

```java
    public NpcTemplate battleNpcTemplateForSource(Long playerId, String sourceType, String sourceId) {
        MapNode node = requireBattleSourceNode(sourceType, sourceId);
        return scaledNpcTemplate(npcTemplateIdForNode(node, sourceType), node);
    }

    /** 按节点威胁度把指定模板缩放到目标战斗等级（世界节点核心与秘境守关战共用）。 */
    public NpcTemplate scaledNpcTemplate(Long npcTemplateId, MapNode node) {
        if (npcTemplateMapper == null) {
            throw new BusinessException("当前地标没有配置斗法目标", "BATTLE_SOURCE_NPC_NOT_FOUND");
        }
        NpcTemplate template = npcTemplateMapper.selectById(npcTemplateId);
        if (template == null) {
            throw new BusinessException("当前地标没有配置斗法目标", "BATTLE_SOURCE_NPC_NOT_FOUND");
        }
        return scaleNpcTemplateForNodeThreat(template, node);
    }
```

把缩放器（2232-2275，即 `scaleNpcTemplateForNodeThreat` / `nodeThreatRealmLevel` / `realmCodeForOrder` / `scaleStat` 四个方法整段）替换为：

```java
    private NpcTemplate scaleNpcTemplateForNodeThreat(NpcTemplate template, MapNode node) {
        double perDanger = gameConfigService.doubleValue("monster.level.per_danger", 2.3);
        int levelBase = gameConfigService.intValue("monster.level.base", 0);
        int gTarget = MonsterThreatScaling.targetCombatLevel(nodeRisk(node), perDanger, levelBase);
        int gTemplate = MonsterThreatScaling.combatLevel(template.getRealm(), template.getRealmLevel());
        MonsterThreatScaling.ScaledStats stats = MonsterThreatScaling.scale(
                gTemplate, gTarget,
                nullToOne(template.getMaxHp()), nullToOne(template.getMaxMp()),
                nullToOne(template.getAttack()), nullToOne(template.getDefense()));
        NpcTemplate scaled = copyNpcTemplate(template);
        scaled.setRealm(stats.realm());
        scaled.setRealmLevel(stats.realmLevel());
        scaled.setMaxHp(stats.maxHp());
        scaled.setMaxMp(stats.maxMp());
        scaled.setAttack(stats.attack());
        scaled.setDefense(stats.defense());
        return scaled;
    }

    private int nullToOne(Integer value) {
        return value == null ? 1 : Math.max(1, value);
    }
```

（保留 `copyNpcTemplate` 不动。）

- [ ] **Step 4: 重写风险 + 删死代码/魔法数字**

把 `computeDelveRisk(node, player, …)`（877-892）替换为：

```java
    private int computeDelveRisk(MapNode node, Player player, int stepIndex, int maxDepth) {
        if (stepIndex >= maxDepth) {
            return 0;
        }
        int riskBase = gameConfigService.intValue("delve.risk_base", 30);
        int riskPerLevel = gameConfigService.intValue("delve.risk_per_level", 3);
        int depthStep = gameConfigService.intValue("delve.depth_risk_step", 3);
        int depthAdjustment = Math.max(0, stepIndex - 2) * depthStep;
        double perDanger = gameConfigService.doubleValue("monster.level.per_danger", 2.3);
        int levelBase = gameConfigService.intValue("monster.level.base", 0);
        int monsterLevel = MonsterThreatScaling.targetCombatLevel(nodeRisk(node), perDanger, levelBase);
        int playerLevel = MonsterThreatScaling.combatLevel(player.getRealm(), player.getRealmLevel());
        int finalRisk = riskBase + riskPerLevel * (monsterLevel - playerLevel)
                + depthAdjustment + skyPercent("DELVE_RISK");
        int minRisk = gameConfigService.intValue("delve.risk_min", 5);
        int maxRisk = gameConfigService.intValue("delve.risk_max", 95);
        return Math.max(minRisk, Math.min(maxRisk, finalRisk));
    }
```

删除三段现已无用的方法（整段移除）：
- `computeDelveRisk(MapNode node, int stepIndex, int maxDepth)`（865-875，无调用方）
- `nodeRequiredRealmOrder(MapNode node)`（894-911）
- `readNodeRequirements(MapNode node)`（913-922）

- [ ] **Step 5: 改既有风险测试基线**

`WorldMapServiceTest.startDelveKeepsSameRealmHighDangerNodeAroundThirtyRisk`（约 302）：danger=10 节点的怪物战斗等级 = g23（金丹5）。把玩家从 `GOLDEN_CORE/7` 改为同级 `GOLDEN_CORE/5`，使同级风险≈30：

```java
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(5);
```

（`startDelveRiskFallsWhenPlayerRealmIsAboveNodeThreatAndRisesWhenBelow` 无需改：元婴1层 g28>g23 风险<30、筑基9层 g18<g23 风险>30，断言仍成立。）

- [ ] **Step 6: 加 import**

确认 `WorldMapService.java` import 区已可见 `MonsterThreatScaling`（同包 `com.xiuxian.game.world.service`，无需 import）。

- [ ] **Step 7: 运行确认通过**

Run: `cd backend && ./mvnw -q -Dtest=WorldMapServiceTest test`
Expected: PASS。

- [ ] **Step 8: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
        backend/src/test/java/com/xiuxian/game/world/service/WorldMapServiceTest.java
git commit -m "refactor: WorldMapService 威胁度缩放与风险改用 MonsterThreatScaling 公式，清理魔法数字与死代码"
```

---

## Task 4: BattleService 接收已缩放 NpcTemplate 的公开入口

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/battle/service/BattleService.java`（`startNpcBattleInternal` 重载附近，约 221-226）

- [ ] **Step 1: 写失败测试**

在 `backend/src/test/java/com/xiuxian/game/battle/service/BattleServiceStartTest.java` 增加：

```java
    @Test
    void startNpcBattleWithPreparedTemplateUsesGivenStats() {
        NpcTemplate scaled = npc();
        scaled.setRealm("GOLDEN_CORE");
        scaled.setRealmLevel(5);
        scaled.setMaxHp(688);

        BattleRoom room = battleService.startNpcBattle(PLAYER_ID, scaled, "SECRET_REALM", "777:3", "守关战");

        assertThat(room.sourceType()).isEqualTo("SECRET_REALM");
    }
```

- [ ] **Step 2: 运行确认失败**

Run: `cd backend && ./mvnw -q -Dtest=BattleServiceStartTest test`
Expected: 编译失败（无此重载）。

- [ ] **Step 3: 实现重载**

在 `BattleService` 中 `startNpcBattleInternal(... beforeCreate)`（约 221）之上新增公开方法：

```java
    @Transactional
    public BattleRoom startNpcBattle(Long playerId, NpcTemplate sourceNpc, String sourceType, String sourceId, String sourceName) {
        StartNpcBattleRequest request = new StartNpcBattleRequest(sourceNpc.getId(), sourceType, sourceId, sourceName, null);
        return startNpcBattleInternal(playerId, request, sourceNpc, null);
    }
```

- [ ] **Step 4: 运行确认通过**

Run: `cd backend && ./mvnw -q -Dtest=BattleServiceStartTest test`
Expected: PASS（含既有用例）。

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/battle/service/BattleService.java \
        backend/src/test/java/com/xiuxian/game/battle/service/BattleServiceStartTest.java
git commit -m "feat: BattleService 增加接收已缩放 NpcTemplate 的 startNpcBattle 重载"
```

---

## Task 5: 秘境守关战按入口节点威胁度缩放

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java`（`advance` 战斗步，约 154-180）
- Modify: `backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceTest.java`

- [ ] **Step 1: 改测试**

`SecretRealmServiceTest`：把内联 `mock(WorldMapService.class)`（第 95 行）提取为字段以便打桩。
- 在字段区（约 61-66 附近）新增：`private WorldMapService worldMapService;`
- 在 `@BeforeEach`（约 82 附近）新增：`worldMapService = mock(WorldMapService.class);`
- 构造调用第 95 行 `mock(WorldMapService.class),` 改为 `worldMapService,`

更新两个战斗步测试 `advanceBattleStepCreatesBattleRoomAndWaitsForResult`（241）与 `advanceBattleStepDiscardsBattleRoomWhenRunUpdateFails`（258），把 `startNpcBattle(StartNpcBattleRequest)` 的桩与校验改成新重载，并补节点/缩放桩。`advanceBattleStepCreatesBattleRoomAndWaitsForResult` 改为：

```java
    @Test
    void advanceBattleStepCreatesBattleRoomAndWaitsForResult() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        MapNode entrance = new MapNode();
        entrance.setId(NODE_ID);
        entrance.setDangerLevel(10);
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(entrance);
        when(worldMapService.scaledNpcTemplate(anyLong(), any(MapNode.class))).thenReturn(scaledGuardian());
        when(battleService.startNpcBattle(eq(PLAYER_ID), any(NpcTemplate.class), eq("SECRET_REALM"), anyString(), anyString()))
                .thenReturn(battleRoom());
        when(runMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.status()).isEqualTo("WAITING_BATTLE");
        assertThat(response.battleRoomId()).isEqualTo("battle-room-1");
        verify(battleService).startNpcBattle(eq(PLAYER_ID), any(NpcTemplate.class), eq("SECRET_REALM"), anyString(), anyString());
    }
```

`advanceBattleStepDiscardsBattleRoomWhenRunUpdateFails` 同样把 `startNpcBattle` 桩改为新重载、补 `mapNodeMapper.selectById(NODE_ID)` 与 `worldMapService.scaledNpcTemplate` 桩，`runMapper.update` 返回 0，校验 `discardStartedBattle`。

新增测试工厂（放在 `battleRoom()` 附近）：

```java
    private NpcTemplate scaledGuardian() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3002L);
        npc.setName("守关将");
        npc.setNpcType("GUARDIAN");
        npc.setRealm("GOLDEN_CORE");
        npc.setRealmLevel(5);
        npc.setMaxHp(688);
        npc.setMaxMp(220);
        npc.setAttack(70);
        npc.setDefense(46);
        return npc;
    }
```

确保 import：`com.xiuxian.game.npc.entity.NpcTemplate`、`static org.mockito.ArgumentMatchers.anyLong/eq/isNull`。

- [ ] **Step 2: 运行确认失败**

Run: `cd backend && ./mvnw -q -Dtest=SecretRealmServiceTest test`
Expected: 编译失败（`scaledNpcTemplate` / 新 `startNpcBattle` 未被 service 调用）。

- [ ] **Step 3: 改 `advance` 战斗步**

`SecretRealmService.advance` 中 `isBattleStep(step)` 分支（约 154-162），把 `battleService.startNpcBattle(playerId, new StartNpcBattleRequest(stepNpcTemplateId(...), "SECRET_REALM", …))` 替换为：

```java
        if (isBattleStep(step)) {
            MapNode entranceNode = mapNodeMapper.selectById(run.getNodeId());
            NpcTemplate guardian = worldMapService.scaledNpcTemplate(stepNpcTemplateId(template, step), entranceNode);
            BattleRoom battleRoom = battleService.startNpcBattle(
                    playerId,
                    guardian,
                    "SECRET_REALM",
                    run.getId() + ":" + nextStep,
                    template.getName() + "·" + step.path("title").asText("守关战"));
```

（其余 `runMapper.update` / `discardStartedBattle` 逻辑不变。）确保 import `com.xiuxian.game.npc.entity.NpcTemplate`。

> 注：`scaledNpcTemplate` 已对 `node==null` 容错路径——若入口节点缺失，`MonsterThreatScaling.scale` 仍以模板自身等级为底（`nodeRisk` 要求非空 node，故当 `entranceNode==null` 时需保护）。在 `scaledNpcTemplate` 内增加：`int danger = node == null ? 0 : nodeRisk(node);` 并据此调用，而非直接 `nodeRisk(node)`。对应调整 Task 3 Step 3 的 `scaleNpcTemplateForNodeThreat`：把 `nodeRisk(node)` 改为 `node == null ? 0 : nodeRisk(node)`。

- [ ] **Step 4: 运行确认通过**

Run: `cd backend && ./mvnw -q -Dtest=SecretRealmServiceTest test`
Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java \
        backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceTest.java
git commit -m "feat: 秘境守关战按入口节点威胁度缩放等级与属性"
```

---

## Task 6: 全量后端测试 + 攻略页同步

**Files:**
- Modify: `frontend/src/views/GuideDetailView.vue`（"探幽与核心征服" 段，约 130-141）

- [ ] **Step 1: 跑全量后端测试**

Run: `cd backend && ./mvnw -q test`
Expected: BUILD SUCCESS（全绿）。若有其它测试硬编码旧缩放/风险数值，按新公式更新其断言。

- [ ] **Step 2: 更新攻略页**

在 `GuideDetailView.vue` 的 "探幽与核心征服" section 的 `body` 数组中追加两条：

```
      '地标威胁度越高，核心守关与世界敌踪的怪物战斗等级越高（练气→元婴线性提升），属性按等级同步成长，不是只改数字。',
      '探幽风险 = 地标威胁度（固定）+ 你与怪物的境界差：境界越高于地标越安全，越低越凶险。'
```

并在 "探幽中的事件类型" 或秘境相关段补一句：

```
      '秘境守关战同样按入口地标的威胁度提升守将等级与属性，低境界硬闯高危秘境会非常吃力。'
```

- [ ] **Step 3: 前端构建校验**

Run: `cd frontend && npm run build`
Expected: 构建成功。

- [ ] **Step 4: 提交**

```bash
git add frontend/src/views/GuideDetailView.vue
git commit -m "docs: 攻略页同步威胁度→怪物等级/属性/风险说明"
```

---

## Task 7: 实跑验证（migrate + app）

按 `verify-with-real-run`：不能只编译，要实跑迁移与应用。

- [ ] **Step 1: 跑 Flyway 迁移**

Run（按项目既有方式，如）: `cd backend && ./mvnw -q flyway:migrate` 或启动应用触发迁移。
Expected: V96 成功，无校验失败。

- [ ] **Step 2: 启动应用并验证**

启动后端，针对：
1. 一个高威胁世界节点核心斗法 → 确认怪物境界/层与映射表一致、四维随等级上升、非等比。
2. 一个秘境守关战 → 确认守将按入口威胁度提级。
3. 同地标不同境界玩家探幽 → 风险随玩家境界升降、不同 danger 风险不同。

- [ ] **Step 3: 收尾**

确认 `git status` 干净、`git log` 任务提交完整。完成。

---

## Self-Review

- **Spec coverage**：①等级=f(威胁度)→Task1 `targetCombatLevel`+Task3；②属性跟随等级（线性/对齐玩家曲线/锚模板）→Task1 `scale`+`canonical`；③风险=固定(威胁)+玩家境界→Task3；④范围(世界核心+秘境)→Task3/4/5；⑤魔法数字/死代码清理→Task3；⑥config 化→Task2；⑦guide 同步→Task6；⑧实跑验证→Task7。全覆盖。
- **Placeholder scan**：无 TBD/TODO；每个代码步给出完整代码。
- **Type consistency**：`scaledNpcTemplate(Long,MapNode)`、`startNpcBattle(Long,NpcTemplate,String,String,String)`、`MonsterThreatScaling.scale(int,int,int,int,int,int)→ScaledStats`、`ScaledStats(realm,realmLevel,maxHp,maxMp,attack,defense)` 在 Task1/3/4/5 一致引用。
- **风险**：`scaleNpcTemplateForNodeThreat` 与 `scaledNpcTemplate` 的 `node==null` 容错已在 Task5 Step3 注明，避免秘境入口缺失 NPE。
