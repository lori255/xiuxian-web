package com.xiuxian.game.ranking.dto;

import java.time.LocalDateTime;

public record RankingMetricRow(
        Long playerId,
        Long metricValue,
        LocalDateTime updatedAt
) {
}
