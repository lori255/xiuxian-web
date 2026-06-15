package com.xiuxian.game.raid.dto;

import java.time.LocalDateTime;

public record RaidPuppetCandidateResponse(
        Long playerId,
        String nickname,
        String realm,
        Integer realmLevel,
        Integer powerScore,
        LocalDateTime lastOnlineAt
) {
}
