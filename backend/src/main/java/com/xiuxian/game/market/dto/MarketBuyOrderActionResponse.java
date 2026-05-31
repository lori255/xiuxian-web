package com.xiuxian.game.market.dto;

import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record MarketBuyOrderActionResponse(
        MarketBuyOrderResponse order,
        PlayerProfileResponse player,
        List<InventoryItemResponse> inventory,
        List<String> messages
) {
}
