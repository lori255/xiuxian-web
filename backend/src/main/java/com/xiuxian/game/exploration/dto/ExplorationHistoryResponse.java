package com.xiuxian.game.exploration.dto;

import java.time.LocalDateTime;

public record ExplorationHistoryResponse(
        Long id,
        Long regionId,
        Long eventTemplateId,
        String status,
        String selectedChoice,
        String resultJson,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt
) {
}
