package com.xiuxian.game.inventory.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record SellItemResponse(
        PlayerProfileResponse player,
        List<InventoryItemResponse> items,
        long gainedSpiritStone,
        List<String> messages
) {
}
