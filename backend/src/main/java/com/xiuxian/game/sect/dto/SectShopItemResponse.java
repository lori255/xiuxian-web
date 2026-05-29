package com.xiuxian.game.sect.dto;

public record SectShopItemResponse(
        Long id,
        Long itemTemplateId,
        String code,
        String name,
        String rarity,
        String realmRequired,
        Long costContribution,
        Integer weeklyLimit,
        Integer purchasedThisWeek,
        Integer remainingThisWeek,
        boolean available
) {
}
