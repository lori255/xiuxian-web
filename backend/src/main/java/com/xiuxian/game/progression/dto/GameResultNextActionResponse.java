package com.xiuxian.game.progression.dto;

public record GameResultNextActionResponse(
        String actionType,
        String label,
        String routeTarget,
        Boolean confirmRequired
) {
}
