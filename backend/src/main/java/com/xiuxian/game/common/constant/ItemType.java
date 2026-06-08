package com.xiuxian.game.common.constant;

/**
 * 物品类型常量
 */
public final class ItemType {
    private ItemType() {}

    public static final String PILL = "PILL";
    public static final String MATERIAL = "MATERIAL";
    public static final String EQUIPMENT = "EQUIPMENT";
    public static final String TALISMAN = "TALISMAN";
    public static final String SPIRIT_ROOT = "SPIRIT_ROOT";

    /**
     * 获取物品类型中文名称
     */
    public static String getDisplayName(String itemType) {
        if (itemType == null) {
            return "未知";
        }
        return switch (itemType) {
            case PILL -> "丹药";
            case MATERIAL -> "材料";
            case EQUIPMENT -> "装备";
            case TALISMAN -> "符箓";
            case SPIRIT_ROOT -> "灵根";
            default -> itemType;
        };
    }
}
