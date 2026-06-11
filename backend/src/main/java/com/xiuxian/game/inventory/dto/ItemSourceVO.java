package com.xiuxian.game.inventory.dto;

import java.util.List;

public record ItemSourceVO(
        String sourceType,
        String sourceTypeName,
        Long sourceId,
        String sourceCode,
        String label,
        String detail,
        String route,
        String actionText,
        List<String> tags,
        Integer priority,
        String derivedFrom
) {
}
