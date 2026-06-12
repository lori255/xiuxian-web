package com.xiuxian.game.admin.dto;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        Long adminUserId,
        String operationType,
        String targetType,
        String targetId,
        String targetCode,
        String requestSummary,
        String beforeData,
        String afterData,
        String result,
        String errorMessage,
        String ipAddress,
        String userAgent,
        LocalDateTime createdAt
) {
}
