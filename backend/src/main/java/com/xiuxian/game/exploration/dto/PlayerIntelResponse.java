package com.xiuxian.game.exploration.dto;

import java.time.LocalDateTime;

public record PlayerIntelResponse(
        Long id,
        String intelType,
        String intelTypeName,
        String sourceType,
        String sourceTypeName,
        String sourceId,
        String sourceName,
        String title,
        String summary,
        String routeTarget,
        String visibility,
        LocalDateTime expiresAt,
        LocalDateTime createdAt
) {
}
