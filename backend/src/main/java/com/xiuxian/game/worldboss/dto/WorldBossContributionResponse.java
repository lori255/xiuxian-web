package com.xiuxian.game.worldboss.dto;

public record WorldBossContributionResponse(
        Long playerId,
        String nickname,
        long damage,
        int attackCount,
        double damagePercent,
        String lastAttackAt
) {
}
