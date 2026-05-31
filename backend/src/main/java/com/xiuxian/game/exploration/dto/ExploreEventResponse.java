package com.xiuxian.game.exploration.dto;

import java.util.List;

public record ExploreEventResponse(
        Long sessionId,
        Long eventId,
        String code,
        Long regionId,
        Long tileId,
        String terrainType,
        String terrainName,
        Integer tileRiskLevel,
        Integer tileSpiritDensity,
        String tileSpecialLocationName,
        String name,
        String eventType,
        String description,
        List<ExploreSupplyResponse> supplies,
        List<ExploreChoiceResponse> choices
) {
}
