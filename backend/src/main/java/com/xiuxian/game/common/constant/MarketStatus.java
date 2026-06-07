package com.xiuxian.game.common.constant;

/**
 * 市场相关状态常量
 */
public final class MarketStatus {
    private MarketStatus() {}

    // MarketListing 状态
    public static final String LISTED = "LISTED";
    public static final String SOLD = "SOLD";
    public static final String CANCELED = "CANCELED";

    // MarketBuyOrder 状态
    public static final String ACTIVE = "ACTIVE";
    public static final String FILLED = "FILLED";
    // CANCELED 复用上面的定义
}
