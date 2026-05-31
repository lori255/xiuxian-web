package com.xiuxian.game.exploration.dto;

import java.time.LocalDateTime;

public record ExploreStatusResponse(
        int dailyLimit,
        int usedCount,
        int remainingCount,
        LocalDateTime nextAvailableAt,
        long cooldownSeconds,
        boolean hasActiveSession,
        Long currentTileId,
        String currentTerrainType,
        String currentTerrainName,
        Integer currentTileRiskLevel,
        Integer currentTileSpiritDensity,
        String currentTileSpecialLocationName,
        Long currentNodeId,
        String currentNodeName,
        String currentNodeType,
        String currentNodeTypeName,
        String currentContinentName,
        String currentZoneName,
        String currentNodeDescription,
        Long intelRegionId,
        int intelRiskReduction,
        String intelRewardHint,
        LocalDateTime intelExpiresAt
) {
}
