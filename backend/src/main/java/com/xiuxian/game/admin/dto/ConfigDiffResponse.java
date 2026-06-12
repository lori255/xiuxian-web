package com.xiuxian.game.admin.dto;

import java.util.Map;

public record ConfigDiffResponse(
        Map<String, Object> draft,
        Map<String, Object> current
) {
}
