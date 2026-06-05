package com.xiuxian.game.worldboss.dto;

public record WorldBossAttackResponse(
        long damage,
        long remainingHp,
        String status,
        long nextAttackAvailableInSeconds,
        WorldBossCurrentResponse boss
) {
}
