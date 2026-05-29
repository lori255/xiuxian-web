package com.xiuxian.game.ranking.dto;

import java.util.List;

public record RankingResponse(
        String type,
        String title,
        List<RankingEntryResponse> entries,
        String updatedAt
) {
}
