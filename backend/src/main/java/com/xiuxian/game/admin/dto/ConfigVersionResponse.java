package com.xiuxian.game.admin.dto;

import java.time.LocalDateTime;

public record ConfigVersionResponse(
        Long id,
        String configType,
        String configCode,
        Integer versionNumber,
        String versionData,
        String operationType,
        Long publishedBy,
        LocalDateTime publishedAt
) {
}
