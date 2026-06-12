package com.xiuxian.game.world.service;

/**
 * 威胁度驱动的怪物等级 / 属性缩放公式（纯函数，无副作用）。
 *
 * <p>战斗等级轴 g = 境界序号*9 + 层数（与 BattleEngine.combatLevel 同轴，练气1=1 … 元婴9=36）。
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
