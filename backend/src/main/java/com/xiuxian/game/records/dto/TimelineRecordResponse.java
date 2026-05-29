package com.xiuxian.game.records.dto;

import java.time.LocalDateTime;

public record TimelineRecordResponse(
        String id,
        String type,
        String title,
        String summary,
        String detailJson,
        LocalDateTime createdAt
) {
}
