package com.xiuxian.game.worldboss.dto;

public record WorldBossRewardTierResponse(
        String code,
        String label,
        long minDamage,
        double minPercent,
        String rewardJson,
        boolean eligible
) {
}
