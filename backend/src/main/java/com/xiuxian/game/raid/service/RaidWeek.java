package com.xiuxian.game.raid.service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.WeekFields;
import java.util.Locale;

/**
 * 周本周期工具。按 UTC 口径，每周一 UTC 00:00 重置（与设计「周一 UTC 00:00 重置」一致）。
 */
final class RaidWeek {

    private RaidWeek() {
    }

    static String currentWeekKey() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        WeekFields fields = WeekFields.of(Locale.UK); // 周一为一周起始
        int year = today.get(fields.weekBasedYear());
        int week = today.get(fields.weekOfWeekBasedYear());
        return "%04d-W%02d".formatted(year, week);
    }
}
