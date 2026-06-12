package com.xiuxian.game.gm.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PlayerListResponse(
        Long id,
        String username,
        String nickname,
        String spiritRoot,
        String realm,
        Integer realmLevel,
        Long exp,
        Long spiritStone,
        String banStatus,
        LocalDateTime lastOnlineAt,
        LocalDateTime createdAt
) {
}
