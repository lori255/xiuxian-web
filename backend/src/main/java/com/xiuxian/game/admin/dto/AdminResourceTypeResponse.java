package com.xiuxian.game.admin.dto;

public record AdminResourceTypeResponse(
        String type,
        String name,
        Integer count,
        Integer enabledCount
) {
}
