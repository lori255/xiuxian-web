package com.xiuxian.game.sect.dto;

public record SectShopItemResponse(
        Long id,
        Long itemTemplateId,
        String code,
        String name,
        String rarity,
        String realmRequired,
        Integer sectLevelRequired,
        Long costContribution,
        Integer weeklyLimit,
        Integer purchasedThisWeek,
        Integer remainingThisWeek,
        boolean available,
        String unavailableReason
) {
}
