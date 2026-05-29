package com.xiuxian.game.world.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record WorldStateResponse(
        LocalDate stateDate,
        String code,
        String name,
        String summary,
        BigDecimal cultivationRateMultiplier,
        BigDecimal battleRewardMultiplier,
        BigDecimal explorationRewardMultiplier,
        BigDecimal explorationRiskMultiplier,
        BigDecimal rareDropChanceMultiplier,
        LocalDateTime generatedAt
) {
}
