package com.xiuxian.game.sect.dto;

import java.util.List;

public record SectShopBuyResponse(
        SectShopItemResponse item,
        SectMemberResponse member,
        SectResponse sect,
        List<String> messages
) {
}
