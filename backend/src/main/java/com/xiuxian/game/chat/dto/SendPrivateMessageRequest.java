package com.xiuxian.game.chat.dto;

public record SendPrivateMessageRequest(
        Long receiverPlayerId,
        String content,
        Long giftItemTemplateId,
        Integer giftQuantity
) {
}
