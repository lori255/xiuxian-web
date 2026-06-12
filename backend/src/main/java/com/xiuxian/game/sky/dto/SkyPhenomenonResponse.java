package com.xiuxian.game.sky.dto;

import java.time.LocalDate;
import java.util.List;

public record SkyPhenomenonResponse(
        LocalDate activeDate,
        List<SkyPhenomenonSummary> phenomena
) {
}
