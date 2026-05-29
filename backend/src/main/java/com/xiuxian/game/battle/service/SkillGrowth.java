package com.xiuxian.game.battle.service;

final class SkillGrowth {

    private static final float ACTIVE_VALUE_PER_LEVEL = 0.12f;
    private static final int SHIELD_BASE_ROUNDS = 1;
    private static final int SHIELD_LEVELS_PER_EXTRA_ROUND = 4;

    private SkillGrowth() {
    }

    static int activeValue(int baseValue, int level) {
        int value = Math.abs(baseValue);
        if (value <= 0) {
            return 0;
        }
        return Math.round(value * (1.0f + levelBonus(level) * ACTIVE_VALUE_PER_LEVEL));
    }

    static int shieldRounds(int level) {
        return SHIELD_BASE_ROUNDS + levelBonus(level) / SHIELD_LEVELS_PER_EXTRA_ROUND;
    }

    private static int levelBonus(int level) {
        return Math.max(0, level - 1);
    }
}
