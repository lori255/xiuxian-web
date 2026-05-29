package com.xiuxian.game.inventory.dto;

public record SellItemRequest(
        Long itemId,
        Integer quantity
) {
}
