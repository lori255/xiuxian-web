package com.xiuxian.game.world.dto;

import java.util.List;
import com.xiuxian.game.progression.dto.GameResultCardResponse;

public record WorldMapResponse(
        Integer width,
        Integer height,
        WorldTileResponse currentTile,
        List<WorldTileResponse> tiles,
        List<String> messages,
        GameResultCardResponse resultCard
) {
}
