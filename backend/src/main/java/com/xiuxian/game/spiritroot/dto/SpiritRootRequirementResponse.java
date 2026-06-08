package com.xiuxian.game.spiritroot.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

public record SpiritRootRequirementResponse(
        String code,
        String name,
        String itemTemplateId,
        Integer required,
        Integer owned,
        Boolean sufficient,
        List<ItemCatalogSourceResponse> sources
) {
}
