package com.xiuxian.game.progression.dto;

public record RecommendationResponse(
        String type,
        String title,
        String description,
        String route
) {
}
