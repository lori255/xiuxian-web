package com.xiuxian.game.realm.model;

import java.util.Map;

/**
 * 境界轴的不可变快照（由 {@code RealmService.axis()} 产出）：把"境界→序号"、"序号→境界"、
 * 每境界层数、战斗等级天花板打包成纯数据，供战斗/世界等纯函数（MonsterThreatScaling、
 * BattleEngine 的等级压制）使用，<strong>取代散落的 switch(realm) 与写死的 9 / 36</strong>。
 *
 * <p>战斗等级 g = order(realm) * levelsPerRealm + realmLevel；天花板 = 境界数 * levelsPerRealm。
 * 加一个境界 = realm_template 插一行，天花板与映射自动扩展，无需改代码。
 */
public record RealmAxis(
        int levelsPerRealm,
        int maxCombatLevel,
        Map<String, Integer> orderByCode,
        Map<Integer, String> codeByOrder
) {

    public RealmAxis {
        orderByCode = Map.copyOf(orderByCode);
        codeByOrder = Map.copyOf(codeByOrder);
    }

    /**
     * 旧的 4 境界默认轴（练气/筑基/金丹/元婴，每境界 9 层，天花板 36）。
     * 仅用于无 RealmService 上下文的安全兜底（如 LevelSuppression.NONE）与单元测试；
     * 生产路径一律走 {@code RealmService.axis()}（数据驱动，加境界自动扩展）。
     */
    public static RealmAxis legacyFourRealm() {
        return new RealmAxis(9, 36,
                Map.of("QI_REFINING", 0, "FOUNDATION", 1, "GOLDEN_CORE", 2,
                        "NASCHANT_SOUL", 3, "NASCENT_SOUL", 3),
                Map.of(0, "QI_REFINING", 1, "FOUNDATION", 2, "GOLDEN_CORE", 3, "NASCHANT_SOUL"));
    }

    /** 境界序号（未知/空→0=最低境界，与旧 switch 的 default 一致）。 */
    public int order(String realm) {
        if (realm == null) {
            return 0;
        }
        Integer value = orderByCode.get(realm);
        return value == null ? 0 : value;
    }

    /** 战斗等级 g = order*levelsPerRealm + realmLevel（realmLevel 缺省/非正按 1）。 */
    public int combatLevel(String realm, Integer realmLevel) {
        int level = realmLevel == null ? 1 : Math.max(1, realmLevel);
        return order(realm) * levelsPerRealm + level;
    }

    /** 把战斗等级钳制到 [1, maxCombatLevel]。 */
    public int clampCombatLevel(int g) {
        return Math.max(1, Math.min(maxCombatLevel, g));
    }

    /** 境界数（= maxCombatLevel / levelsPerRealm）。 */
    public int realmCount() {
        return levelsPerRealm <= 0 ? 0 : maxCombatLevel / levelsPerRealm;
    }

    /** 序号→境界 code（越界钳制到 [0, realmCount-1]，未知回退最低境界 code）。 */
    public String realmCodeByOrder(int order) {
        int max = Math.max(0, realmCount() - 1);
        int clamped = Math.max(0, Math.min(max, order));
        String code = codeByOrder.get(clamped);
        return code != null ? code : codeByOrder.getOrDefault(0, "QI_REFINING");
    }
}
