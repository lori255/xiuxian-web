package com.xiuxian.game.profession.dto;

import java.util.List;

public record RecipeResponse(
        String code,
        String professionCode,
        String professionName,
        String name,
        Integer minLevel,
        Boolean unlocked,
        Boolean canCraft,
        String disabledReason,
        List<RecipeMaterialResponse> requirements,
        List<RecipeOutputResponse> outputs,
        List<String> usageTags,
        Integer successRatePercent
) {
}
