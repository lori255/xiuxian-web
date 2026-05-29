package com.xiuxian.game.world.dto;

import java.time.LocalDateTime;

public record WorldChronicleResponse(
        Long id,
        String eventType,
        Long playerId,
        String title,
        String content,
        String payloadJson,
        LocalDateTime createdAt
) {
}
