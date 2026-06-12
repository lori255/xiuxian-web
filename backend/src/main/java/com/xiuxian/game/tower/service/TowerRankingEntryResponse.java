package com.xiuxian.game.tower.service;

public record TowerRankingEntryResponse(
        int rank,
        Long playerId,
        String nickname,
        int highestFloor,
        String updatedAt
) {
}
