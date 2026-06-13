package com.xiuxian.game.world.service.delve;

import java.util.Locale;
import java.util.Map;

/** 探幽产出原型 code → 中文展示名,供前端标签使用。 */
public final class DelveArchetypeLabels {

    private static final Map<String, String> LABELS = Map.of(
            "STEADY", "稳产",
            "JACKPOT", "搏稀有",
            "SET_COLLECT", "集碎片",
            "MILESTONE", "进度",
            "DYNAMIC", "灵机波动");

    private DelveArchetypeLabels() {
    }

    public static String labelOf(String code) {
        return code == null ? "" : LABELS.getOrDefault(code.toUpperCase(Locale.ROOT), "");
    }
}
