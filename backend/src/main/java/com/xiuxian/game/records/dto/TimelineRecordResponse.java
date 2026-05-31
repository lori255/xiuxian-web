package com.xiuxian.game.records.dto;

import com.xiuxian.game.progression.dto.GameResultCardResponse;
import java.time.LocalDateTime;

public record TimelineRecordResponse(
        String id,
        String type,
        String title,
        String summary,
        String detailJson,
        LocalDateTime createdAt,
        GameResultCardResponse resultCard
) {
}
