package com.xiuxian.game.inventory.dto;

public record ItemCatalogSourceResponse(
        String sourceType,
        String label,
        String detail,
        String routeTarget
) {
}
