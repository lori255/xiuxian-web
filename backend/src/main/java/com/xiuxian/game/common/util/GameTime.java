package com.xiuxian.game.common.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

/**
 * 游戏时间工具类，统一处理时区相关的日期计算。
 *
 * 背景：JVM 默认时区可能是 UTC（容器/测试环境），但游戏逻辑（日常重置、周常刷新）应基于游戏服务器时区。
 * MySQL 已配置 serverTimezone=Asia/Shanghai，但 Java LocalDate.now() 会使用 JVM 默认时区。
 * 本类提供统一的"游戏当前日期"获取方法，避免重置时间错位。
 */
public final class GameTime {

    /**
     * 游戏服务器时区：Asia/Shanghai (UTC+8)
     */
    public static final ZoneId GAME_ZONE = ZoneId.of("Asia/Shanghai");

    private GameTime() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * 获取游戏服务器时区的当前日期（用于日常任务、宗门任务的 task_date）
     *
     * @return 服务器时区的今日日期
     */
    public static LocalDate today() {
        return LocalDate.now(GAME_ZONE);
    }

    /**
     * 获取当前周的周一日期（游戏服务器时区），用于周常任务、宗门商店周刷新
     *
     * @return 本周周一的日期
     */
    public static LocalDate thisWeekMonday() {
        return today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
