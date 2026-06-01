package com.xiuxian.game.world.dto;

import com.xiuxian.game.progression.dto.GameResultCardResponse;
import java.util.List;

public record NodeWorldMapResponse(
        MapNodeResponse currentNode,
        WorldTileResponse currentTile,
        List<MapNodeResponse> nodes,
        List<String> continents,
        List<String> zones,
        List<String> messages,
        boolean traveling,
        Long destinationNodeId,
        String destinationName,
        String travelArriveAt,
        int remainingTravelSeconds,
        GameResultCardResponse resultCard
) {
}
