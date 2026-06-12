package com.xiuxian.game.sky.dto;

import java.util.List;

public record SkyPhenomenonSummary(
        String code,
        String name,
        String description,
        List<String> effectSummaries
) {
}
