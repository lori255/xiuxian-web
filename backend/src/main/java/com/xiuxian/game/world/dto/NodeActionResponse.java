package com.xiuxian.game.world.dto;

import java.util.List;

public record NodeActionResponse(
        String code,
        String name,
        String description,
        String riskLabel,
        Integer riskLevel,
        String costText,
        String rewardHint,
        String routeHint,
        String routeTarget,
        Boolean enabled,
        String disabledReason,
        List<String> preparationHints,
        List<String> linkedSystems,
        List<String> failureRisks,
        List<String> followUpRoutes
) {
}
