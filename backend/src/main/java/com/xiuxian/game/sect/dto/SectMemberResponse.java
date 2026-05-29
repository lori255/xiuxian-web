package com.xiuxian.game.sect.dto;

import java.time.LocalDateTime;

public record SectMemberResponse(
        Long playerId,
        String nickname,
        String role,
        Long contribution,
        LocalDateTime joinedAt
) {
}
