package com.xiuxian.game.admin.service;

/**
 * 后台审计操作类型常量，避免散落的魔法字符串。
 */
public final class AdminAuditActions {

    private AdminAuditActions() {
    }

    public static final String CREATE_CONFIG = "CREATE_CONFIG";
    public static final String UPDATE_CONFIG = "UPDATE_CONFIG";
    public static final String TOGGLE_CONFIG = "TOGGLE_CONFIG";
    public static final String SAVE_DRAFT = "SAVE_DRAFT";
    public static final String PUBLISH_CONFIG = "PUBLISH_CONFIG";
    public static final String ROLLBACK_CONFIG = "ROLLBACK_CONFIG";
    public static final String GRANT_REWARD = "GRANT_REWARD";
    public static final String BAN_PLAYER = "BAN_PLAYER";
    public static final String UNBAN_PLAYER = "UNBAN_PLAYER";

    public static final String TARGET_PLAYER = "PLAYER";
}
