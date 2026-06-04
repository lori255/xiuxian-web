package com.xiuxian.game.exploration.dto;

import java.util.List;

public record ExploreEventResponse(
        Long sessionId,
        Long eventId,
        String code,
        Long regionId,
        Long nodeId,
        String nodeName,
        String nodeTypeName,
        Integer riskLevel,
        Integer spiritDensity,
        String specialLocationName,
        String name,
        String eventType,
        String description,
        List<ExploreSupplyResponse> supplies,
        List<ExploreChoiceResponse> choices
) {
}
