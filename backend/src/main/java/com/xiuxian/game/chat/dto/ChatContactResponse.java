package com.xiuxian.game.chat.dto;

import java.time.LocalDateTime;

public record ChatContactResponse(
        Long playerId,
        String username,
        String nickname,
        String realm,
        Integer realmLevel,
        boolean online,
        String lastMessage,
        LocalDateTime lastMessageAt,
        boolean unread
) {
}
