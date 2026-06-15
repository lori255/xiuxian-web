package com.xiuxian.game.common.constant;

/**
 * 前端导航路由的单一来源。后端给前端的"后续去向"提示（结果卡 routeTarget、目标推荐、社交卡等）
 * 统一引用这里的常量，避免散落的字符串字面量产生 typo、便于前端改路由时集中调整。
 *
 * <p>注意：这些是<strong>前端页面路由</strong>，不是后端 API 端点路径（如 /inventory/use 是 @PostMapping，勿混用）。
 */
public final class GameRoutes {

    private GameRoutes() {
    }

    public static final String HOME = "/";
    public static final String WORLD = "/world";
    public static final String SECT = "/sect";
    public static final String MARKET = "/market";
    public static final String TOWER = "/tower";
    public static final String BATTLE = "/battle";
    public static final String RECORDS = "/records";
    public static final String CHARACTER = "/character";
    public static final String FACILITIES = "/facilities";
    public static final String WORLD_BOSS = "/world-boss";
    public static final String SECRET_REALM = "/secret-realm";
    public static final String INVENTORY = "/inventory";
    public static final String PROFESSIONS = "/professions";
    public static final String SOCIAL = "/social";
    public static final String LONG_TASKS = "/long-tasks";

    // 世界页带意图参数的常用入口（世界已成为斗法/线索/秘境的统一入口）
    public static final String WORLD_ENCOUNTER = "/world?intent=ENCOUNTER";
    public static final String WORLD_CLUE = "/world?intent=CLUE";
    public static final String WORLD_SECRET_REALM = "/world?intent=SECRET_REALM";
    public static final String WORLD_PREPARE = "/world?intent=PREPARE";

    /** 世界页 + 指定意图。 */
    public static String worldIntent(String intent) {
        return WORLD + "?intent=" + intent;
    }

    /** 世界页聚焦到某地标。 */
    public static String worldNode(Object nodeId) {
        return WORLD + "?nodeId=" + nodeId;
    }
}
