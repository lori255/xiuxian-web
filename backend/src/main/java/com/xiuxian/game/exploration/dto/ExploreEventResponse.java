package com.xiuxian.game.exploration.dto;

import java.util.List;

public record ExploreEventResponse(
        Long sessionId,
        Long eventId,
        String code,
        Long regionId,
        String name,
        String eventType,
        String description,
        List<ExploreChoiceResponse> choices
) {
}
