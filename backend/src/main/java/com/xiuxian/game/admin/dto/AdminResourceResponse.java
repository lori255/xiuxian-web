package com.xiuxian.game.admin.dto;

import java.util.Map;

public record AdminResourceResponse(
        String type,
        Long id,
        String code,
        String name,
        Boolean enabled,
        Map<String, Object> summary
) {
}
