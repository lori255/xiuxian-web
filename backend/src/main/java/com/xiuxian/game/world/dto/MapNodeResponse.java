package com.xiuxian.game.world.dto;

import java.util.List;

public record MapNodeResponse(
        Long id,
        String code,
        Long regionId,
        String name,
        String nodeType,
        String nodeTypeName,
        String archetype,
        String archetypeLabel,
        String continentName,
        String zoneName,
        Integer dangerLevel,
        Integer spiritDensity,
        String description,
        List<String> resourceTags,
        List<String> encounterTags,
        String discoveryLevel,
        Integer exploreDepth,
        Integer maxDepth,
        Boolean fullyExplored,
        Boolean conquered,
        String depthHint,
        String coreEntryLabel,
        String coreEntryRoute,
        Boolean current,
        Boolean reachable,
        String disabledReason,
        Integer travelSeconds,
        Integer spiritStoneCost,
        Boolean hasTeleport,
        Integer teleportCost,
        List<NodeActionResponse> actions
) {
}
