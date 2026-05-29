package com.xiuxian.game.ranking.dto;

public record RankingEntryResponse(
        Integer rank,
        Long playerId,
        String nickname,
        String realm,
        Integer realmLevel,
        Long exp,
        Long spiritStone,
        Integer powerScore,
        Long metricValue,
        String metricLabel,
        String updatedAt
) {
}
