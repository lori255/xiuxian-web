package com.xiuxian.game.admin.dto;

public record AdminResourceTypeResponse(
        String type,
        String name,
        Integer count,
        Integer enabledCount,
        Boolean writable,
        Boolean hasCode,
        Boolean hasEnabled
) {
}
