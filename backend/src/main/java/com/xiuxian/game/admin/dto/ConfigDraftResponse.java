package com.xiuxian.game.admin.dto;

import java.time.LocalDateTime;

public record ConfigDraftResponse(
        Long id,
        String configType,
        String configCode,
        String draftData,
        String status,
        Long createdBy,
        Long updatedBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
