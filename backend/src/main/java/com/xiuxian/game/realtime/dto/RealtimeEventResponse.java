package com.xiuxian.game.realtime.dto;

public record RealtimeEventResponse(
        String type,
        String scope,
        String resource,
        String message
) {
}
