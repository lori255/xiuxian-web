package com.xiuxian.game.player.service;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public record SpiritRootProfile(
        String code,
        String name,
        int weight,
        int hpBonus,
        int mpBonus,
        int attackBonus,
        int defenseBonus,
        int cultivationRatePercent,
        int breakthroughRatePercent,
        int hpPercentBonus,
        int mpPercentBonus,
        int attackPercentBonus,
        int defensePercentBonus,
        int elementDamagePercent,
        int professionBonusPercent,
        int exploreBonusPercent,
        List<String> affinityElements
) {
    private static final List<SpiritRootProfile> ROOTS = List.of(
            new SpiritRootProfile("FIVE_ELEMENTS", "五行杂灵根", 260, 6, 6, 1, 1, 0, 0, 1, 1, 0, 0, 2, 0, 0, List.of("METAL", "WOOD", "WATER", "FIRE", "EARTH")),
            new SpiritRootProfile("MIXED", "四属性灵根", 210, 10, 10, 1, 1, 2, 1, 1, 1, 1, 1, 3, 1, 1, List.of("WOOD", "WATER", "FIRE", "EARTH")),
            new SpiritRootProfile("WOOD", "木灵根", 95, 24, 8, 0, 2, 5, 2, 3, 1, 0, 1, 8, 3, 3, List.of("WOOD")),
            new SpiritRootProfile("FIRE", "火灵根", 95, 8, 10, 4, 0, 4, 2, 1, 1, 3, 0, 8, 3, 1, List.of("FIRE")),
            new SpiritRootProfile("METAL", "金灵根", 95, 10, 6, 3, 2, 3, 2, 1, 0, 3, 2, 8, 3, 2, List.of("METAL")),
            new SpiritRootProfile("WATER", "水灵根", 95, 14, 18, 0, 1, 6, 3, 1, 4, 0, 1, 8, 3, 3, List.of("WATER")),
            new SpiritRootProfile("EARTH", "土灵根", 95, 26, 4, 0, 4, 3, 2, 4, 0, 0, 4, 8, 2, 3, List.of("EARTH")),
            new SpiritRootProfile("WIND", "风灵根", 36, 10, 16, 3, 1, 7, 4, 1, 3, 3, 1, 9, 2, 5, List.of("WIND")),
            new SpiritRootProfile("ICE", "冰灵根", 28, 14, 15, 2, 2, 4, 2, 1, 2, 1, 2, 5, 2, 2, List.of("ICE", "WATER")),
            new SpiritRootProfile("THUNDER", "雷灵根", 24, 12, 18, 6, 1, 9, 5, 1, 3, 5, 1, 10, 2, 5, List.of("THUNDER")),
            new SpiritRootProfile("HEAVENLY", "天灵根", 10, 30, 30, 5, 5, 14, 8, 3, 3, 3, 3, 5, 4, 4, List.of("METAL", "WOOD", "WATER", "FIRE", "EARTH")),
            new SpiritRootProfile("CHAOS", "混沌灵根", 2, 40, 40, 7, 7, 18, 10, 4, 4, 4, 4, 4, 6, 6, List.of("METAL", "WOOD", "WATER", "FIRE", "EARTH", "WIND", "ICE", "THUNDER", "MIXED"))
    );

    static SpiritRootProfile random() {
        int totalWeight = ROOTS.stream().mapToInt(SpiritRootProfile::weight).sum();
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        int cursor = 0;
        for (SpiritRootProfile root : ROOTS) {
            cursor += root.weight();
            if (roll < cursor) {
                return root;
            }
        }
        return ROOTS.get(0);
    }

    public static SpiritRootProfile of(String code) {
        String normalized = normalize(code);
        return ROOTS.stream()
                .filter(root -> root.code().equals(normalized))
                .findFirst()
                .orElseGet(() -> ROOTS.stream()
                        .filter(root -> "MIXED".equals(root.code()))
                        .findFirst()
                        .orElse(ROOTS.get(0)));
    }

    static boolean isKnown(String code) {
        String normalized = normalize(code);
        return ROOTS.stream().anyMatch(root -> root.code().equals(normalized));
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
