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
        DelvePendingEventResponse pendingEvent,
        // 行动事件(导航型)接受后产出的跳转入口:玩家可前往战斗/坊市/秘境,
        // 会话保留在 TTL 内,处理完返回世界页可继续深入。无入口时为空串。
        String lastEventRoute,
        String lastEventRouteLabel
) {
}
