package com.xiuxian.game.inventory.dto;

import java.util.List;

public record ItemUsageVO(
        String usageType,
        String usageTypeName,
        Long targetId,
        String targetCode,
        String label,
        String detail,
        String route,
        String actionText,
        String quantityText,
        List<String> tags,
        Integer priority,
        String derivedFrom
) {
}
