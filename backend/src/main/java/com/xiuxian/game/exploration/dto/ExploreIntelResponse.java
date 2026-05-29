package com.xiuxian.game.exploration.dto;

import java.time.LocalDateTime;

public record ExploreIntelResponse(
        Long regionId,
        String regionName,
        int costSpiritStone,
        int riskReduction,
        String rewardHint,
        LocalDateTime expiresAt,
        ExploreStatusResponse status
) {
}
