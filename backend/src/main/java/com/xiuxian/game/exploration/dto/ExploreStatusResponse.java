package com.xiuxian.game.exploration.dto;

import java.time.LocalDateTime;

public record ExploreStatusResponse(
        int dailyLimit,
        int usedCount,
        int remainingCount,
        LocalDateTime nextAvailableAt,
        long cooldownSeconds,
        boolean hasActiveSession,
        Long intelRegionId,
        int intelRiskReduction,
        String intelRewardHint,
        LocalDateTime intelExpiresAt
) {
}
