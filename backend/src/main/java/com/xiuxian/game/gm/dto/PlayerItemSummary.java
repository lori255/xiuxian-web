package com.xiuxian.game.gm.dto;

public record PlayerItemSummary(
        Long id,
        Long itemTemplateId,
        String itemCode,
        String itemName,
        Integer quantity,
        String bindStatus
) {
}
