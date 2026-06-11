package com.xiuxian.game.drop.model;

import java.util.Optional;

public enum DropRuleMode {
    INDEPENDENT,
    WEIGHTED;

    public static Optional<DropRuleMode> parse(String value) {
        if (value == null || value.isBlank()) {
            return Optional.of(INDEPENDENT);
        }
        try {
            return Optional.of(DropRuleMode.valueOf(value.trim().toUpperCase()));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
