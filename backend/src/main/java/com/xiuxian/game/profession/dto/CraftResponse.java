package com.xiuxian.game.profession.dto;

import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import java.util.List;

public record CraftResponse(
        ProfessionOverviewResponse overview,
        List<InventoryItemResponse> inventory,
        List<String> messages
) {
}
