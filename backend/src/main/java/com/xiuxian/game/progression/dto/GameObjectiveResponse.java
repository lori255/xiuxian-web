package com.xiuxian.game.progression.dto;

public record GameObjectiveResponse(
        String objectiveType,
        String objectiveTypeName,
        String sourceType,
        String sourceId,
        String sourceName,
        String title,
        String description,
        String reason,
        String riskText,
        String routeTarget,
        Integer priority
) {
}
