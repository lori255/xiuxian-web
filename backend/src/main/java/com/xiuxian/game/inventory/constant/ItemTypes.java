package com.xiuxian.game.inventory.constant;

import java.util.Set;

public final class ItemTypes {

    public static final String PILL = "PILL";
    public static final String MATERIAL = "MATERIAL";
    public static final String EQUIPMENT = "EQUIPMENT";
    public static final String TALISMAN = "TALISMAN";
    public static final String SKILL_MANUAL = "SKILL_MANUAL";

    private static final Set<String> USABLE_TYPES = Set.of(PILL, SKILL_MANUAL);
    private static final Set<String> MARKET_TRADEABLE_TYPES = Set.of(PILL, MATERIAL, SKILL_MANUAL);

    private ItemTypes() {
    }

    public static boolean isUsable(String itemType) {
        return USABLE_TYPES.contains(itemType);
    }

    public static boolean isMarketTradeable(String itemType) {
        return MARKET_TRADEABLE_TYPES.contains(itemType);
    }

    public static Set<String> marketTradeableTypes() {
        return MARKET_TRADEABLE_TYPES;
    }
}
