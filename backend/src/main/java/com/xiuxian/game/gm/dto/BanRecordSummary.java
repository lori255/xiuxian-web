package com.xiuxian.game.gm.dto;

import java.time.LocalDateTime;

public record BanRecordSummary(
        Long id,
        String reason,
        Long bannedBy,
        LocalDateTime bannedAt,
        Long unbannedBy,
        LocalDateTime unbannedAt
) {
}
