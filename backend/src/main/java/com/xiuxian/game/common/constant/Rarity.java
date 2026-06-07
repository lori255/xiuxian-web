package com.xiuxian.game.common.constant;

/**
 * 物品稀有度常量
 */
public final class Rarity {
    private Rarity() {}

    public static final String COMMON = "COMMON";
    public static final String UNCOMMON = "UNCOMMON";
    public static final String RARE = "RARE";
    public static final String EPIC = "EPIC";
    public static final String LEGENDARY = "LEGENDARY";

    /**
     * 稀有度排序权重
     */
    public static int getRank(String rarity) {
        if (rarity == null) {
            return 1;
        }
        return switch (rarity) {
            case UNCOMMON -> 2;
            case RARE -> 3;
            case EPIC -> 4;
            case LEGENDARY -> 5;
            default -> 1; // COMMON
        };
    }

    /**
     * 根据稀有度获取价格倍数（用于商品定价）
     */
    public static long getPriceMultiplier(String rarity) {
        if (rarity == null) {
            return 1L;
        }
        return switch (rarity) {
            case RARE -> 4L;
            case EPIC -> 8L;
            case LEGENDARY -> 16L;
            default -> 1L; // COMMON, UNCOMMON
        };
    }

    /**
     * 根据稀有度获取售价倍数（用于出售物品）
     */
    public static long getSellPriceMultiplier(String rarity) {
        if (rarity == null) {
            return 1L;
        }
        return switch (rarity) {
            case RARE -> 2L;
            case EPIC -> 4L;
            case LEGENDARY -> 8L;
            default -> 1L; // COMMON, UNCOMMON
        };
    }

    /**
     * 获取稀有度中文名称
     */
    public static String getDisplayName(String rarity) {
        if (rarity == null) {
            return "普通";
        }
        return switch (rarity) {
            case UNCOMMON -> "优秀";
            case RARE -> "稀有";
            case EPIC -> "史诗";
            case LEGENDARY -> "传说";
            default -> "普通";
        };
    }
}
