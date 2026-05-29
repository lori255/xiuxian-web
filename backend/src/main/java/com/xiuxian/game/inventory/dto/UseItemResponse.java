package com.xiuxian.game.inventory.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record UseItemResponse(
        PlayerProfileResponse player,
        List<InventoryItemResponse> items,
        List<String> messages
) {
}
