package com.xiuxian.game.chat.dto;

import java.time.LocalDateTime;

public record ChatMessageResponse(
        Long id,
        String channelType,
        Long senderPlayerId,
        String senderName,
        Long receiverPlayerId,
        String receiverName,
        String content,
        Long giftItemTemplateId,
        String giftItemName,
        Integer giftQuantity,
        boolean mine,
        LocalDateTime createdAt
) {
}
