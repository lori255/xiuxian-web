package com.xiuxian.game.gm.dto;

import java.time.LocalDateTime;

public record RewardRecordSummary(
        Long id,
        String sourceType,
        String sourceId,
        LocalDateTime createdAt,
        String summary
) {
}
