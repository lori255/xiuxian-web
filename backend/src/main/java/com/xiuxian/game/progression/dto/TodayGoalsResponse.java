package com.xiuxian.game.progression.dto;

import java.util.List;

public record TodayGoalsResponse(
        List<DailyTaskResponse> tasks,
        RecommendationResponse recommendation,
        String worldSummary
) {
}
