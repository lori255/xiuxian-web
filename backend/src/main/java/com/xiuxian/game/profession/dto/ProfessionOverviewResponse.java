package com.xiuxian.game.profession.dto;

import java.util.List;

public record ProfessionOverviewResponse(
        List<ProfessionResponse> professions,
        List<RecipeResponse> recipes
) {
}
