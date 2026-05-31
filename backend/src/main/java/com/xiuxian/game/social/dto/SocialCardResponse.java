package com.xiuxian.game.social.dto;

import java.time.LocalDateTime;
import java.util.List;

public record SocialCardResponse(
        String id,
        String channelType,
        String cardType,
        String cardTypeName,
        String title,
        String summary,
        String sourceType,
        String sourceId,
        String sourceName,
        String routeTarget,
        List<String> tags,
        List<String> actions,
        LocalDateTime createdAt
) {
}
