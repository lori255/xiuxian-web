package com.xiuxian.game.world.dto;

import java.util.List;

public record WorldTileResponse(
        Long id,
        Integer x,
        Integer y,
        Long regionId,
        String regionName,
        String terrainType,
        String terrainName,
        Integer spiritDensity,
        Integer riskLevel,
        String fogLevel,
        Boolean current,
        Long controllingSectId,
        Long discoveredByPlayerId,
        String specialLocationType,
        String specialLocationName,
        List<String> resourceTags,
        List<String> encounterTags,
        List<TileActionResponse> actions
) {
}
