package com.xiuxian.game.worldboss.dto;

public record WorldBossAttackResponse(
        long damage,
        long remainingHp,
        String status,
        int dailyAttackCount,
        int dailyAttackLimit,
        long nextAttackAvailableInSeconds,
        WorldBossCurrentResponse boss
) {
}
