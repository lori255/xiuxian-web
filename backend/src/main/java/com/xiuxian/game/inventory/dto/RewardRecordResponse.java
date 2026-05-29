package com.xiuxian.game.inventory.dto;

import java.time.LocalDateTime;

public record RewardRecordResponse(
        Long id,
        String sourceType,
        String sourceId,
        String rewardJson,
        LocalDateTime createdAt
) {
}
