package com.xiuxian.game.worldboss.dto;

import com.xiuxian.game.inventory.dto.RewardSummary;

public record WorldBossClaimResponse(
        String tierCode,
        String tierLabel,
        RewardSummary reward,
        WorldBossCurrentResponse boss
) {
}
