package com.xiuxian.game.spiritroot.dto;

import java.time.LocalDateTime;

public record SpiritRootHistoryResponse(
        String id,
        String fromRoot,
        String fromRootName,
        String toRoot,
        String toRootName,
        String costJson,
        String status,
        LocalDateTime createdAt
) {
}
