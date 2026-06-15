package com.xiuxian.game.world.service;

import com.xiuxian.game.realm.model.RealmAxis;

/**
 * 威胁度驱动的怪物等级 / 属性缩放公式（纯函数，无副作用）。
 *
 * <p>战斗等级轴由 {@link RealmAxis} 提供（来自 RealmService 的数据驱动快照），
 * 不再写死境界序号 switch、每境界层数 9 或天花板 36——加新境界时轴自动扩展。
 * 属性沿玩家基础四维曲线（V31 公式）按"模板在自身等级的占比"线性平移，每维各按自己的斜率成长。
 */
public final class MonsterThreatScaling {

    private MonsterThreatScaling() {
    }

    /** 威胁度 → 目标战斗等级：clamp(round(perDanger*danger + base), 1, maxCombatLevel)。 */
    public static int targetCombatLevel(RealmAxis axis, int danger, double perDanger, int base) {
        long g = Math.round(perDanger * Math.max(0, danger)) + base;
        return axis.clampCombatLevel((int) Math.max(1, g));
    }

    /** 玩家基础四维曲线（V31）在战斗等级 g 处的值，顺序 [hp,mp,atk,def]。 */
    static long[] canonical(RealmAxis axis, int g) {
        int gg = axis.clampCombatLevel(g);
        int per = Math.max(1, axis.levelsPerRealm());
        int r = (gg - 1) / per;
        int level = (gg - 1) % per + 1;
        int m = r * (per - 1) + (level - 1);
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
    public static ScaledStats scale(RealmAxis axis, int templateCombatLevel, int targetCombatLevel,
                                    int hp, int mp, int atk, int def) {
        int g0 = axis.clampCombatLevel(templateCombatLevel);
        int g1 = Math.max(g0, axis.clampCombatLevel(targetCombatLevel));
        long[] c0 = canonical(axis, g0);
        long[] c1 = canonical(axis, g1);
        int per = Math.max(1, axis.levelsPerRealm());
        int realmOrder = (g1 - 1) / per;
        int realmLevel = (g1 - 1) % per + 1;
        return new ScaledStats(
                axis.realmCodeByOrder(realmOrder),
                realmLevel,
                scaleStat(hp, c0[0], c1[0]),
                scaleStat(mp, c0[1], c1[1]),
                scaleStat(atk, c0[2], c1[2]),
                scaleStat(def, c0[3], c1[3]));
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
