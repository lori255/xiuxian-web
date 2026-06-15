package com.xiuxian.game.common.constant;

/**
 * 境界类型常量
 */
public final class RealmType {
    private RealmType() {}

    public static final String QI_REFINING = "QI_REFINING";
    public static final String FOUNDATION = "FOUNDATION";
    public static final String GOLDEN_CORE = "GOLDEN_CORE";
    public static final String NASCENT_SOUL = "NASCENT_SOUL";

    /**
     * 获取境界中文名称。
     *
     * @deprecated 境界中文名应走数据驱动的 {@link com.xiuxian.game.realm.service.RealmService#getRealmName(String)}
     *     （读 realm_template）。此静态方法仅作无 Spring 上下文时的兜底，新增境界不会自动覆盖。
     */
    @Deprecated
    public static String getDisplayName(String realm) {
        if (realm == null) {
            return "无要求";
        }
        return switch (realm) {
            case QI_REFINING -> "练气";
            case FOUNDATION -> "筑基";
            case GOLDEN_CORE -> "金丹";
            case NASCENT_SOUL -> "元婴";
            default -> realm;
        };
    }
}
