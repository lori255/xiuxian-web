package com.xiuxian.game.merchant.dto;

import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record MerchantTradeActionResponse(
        PlayerProfileResponse player,
        List<InventoryItemResponse> inventory,
        MerchantOfferResponse offer,
        MerchantSellableItemResponse soldItem,
        List<String> messages
) {
}
