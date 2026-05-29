package com.xiuxian.game.battle.service;

import java.util.Map;
import java.util.Set;

final class ElementalAffinity {

    private static final Set<String> BASIC_ELEMENTS = Set.of("METAL", "WOOD", "WATER", "FIRE", "EARTH");
    private static final Map<String, String> RESTRAINS = Map.of(
            "METAL", "WOOD",
            "WOOD", "EARTH",
            "EARTH", "WATER",
            "WATER", "FIRE",
            "FIRE", "METAL"
    );
    private static final Map<String, String> REALM_AFFINITY = Map.of(
            "QI_REFINING", "WOOD",
            "FOUNDATION", "EARTH",
            "GOLDEN_CORE", "METAL",
            "NASCHANT_SOUL", "WATER"
    );

    private ElementalAffinity() {
    }

    static Result adjust(String attackElement, String defenderRealm, String defenderType, int damage) {
        String element = normalize(attackElement);
        String target = targetElement(defenderRealm, defenderType);
        if (element.isBlank() || target.isBlank() || damage <= 0) {
            return new Result(Math.max(1, damage), "");
        }
        if ("THUNDER".equals(element) && BASIC_ELEMENTS.contains(target)) {
            return new Result(scale(damage, 1.08f), "雷法压制，");
        }
        if (target.equals(RESTRAINS.get(element))) {
            return new Result(scale(damage, 1.15f), "五行克制，");
        }
        if (element.equals(RESTRAINS.get(target))) {
            return new Result(scale(damage, 0.9f), "五行受制，");
        }
        return new Result(Math.max(1, damage), "");
    }

    private static String targetElement(String realm, String type) {
        return REALM_AFFINITY.getOrDefault(normalize(realm), "");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private static int scale(int damage, float multiplier) {
        return Math.max(1, Math.round(damage * multiplier));
    }

    record Result(int damage, String prefix) {
    }
}
