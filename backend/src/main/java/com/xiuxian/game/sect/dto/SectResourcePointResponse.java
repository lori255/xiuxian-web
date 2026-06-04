package com.xiuxian.game.sect.dto;

import java.time.LocalDateTime;

public record SectResourcePointResponse(
        Long id,
        Long nodeId,
        String nodeName,
        String resourceType,
        String resourceName,
        String terrainType,
        String terrainName,
        Integer riskLevel,
        String discoveredByName,
        LocalDateTime discoveredAt,
        LocalDateTime lastReportedAt,
        Integer reportCount,
        String routeTarget
) {
}
