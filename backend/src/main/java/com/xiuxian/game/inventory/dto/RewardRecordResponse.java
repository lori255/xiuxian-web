package com.xiuxian.game.inventory.dto;

import java.time.LocalDateTime;

public record RewardRecordResponse(
        Long id,
        String sourceType,
        String sourceTypeName,
        String sourceId,
        String sourceName,
        String rewardJson,
        LocalDateTime createdAt
) {
}
