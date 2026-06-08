package com.xiuxian.game.world.dto;

import java.util.List;

public record NodeDelveResponse(
        Long nodeId,
        String nodeName,
        Integer currentDepth,
        Integer maxDepth,
        String status,
        Integer riskPercent,
        String lastEventTitle,
        String lastEventDetail,
        List<String> pendingHaul,
        Boolean atCore,
        String coreLabel,
        String coreRoute,
        Boolean awaitingChoice,
        DelvePendingEventResponse pendingEvent
) {
}
