package com.xiuxian.game.auction.service.dto;

import java.time.LocalDateTime;

/** 拍卖会拍品视图。currentBid 为空表示尚无人出价；leading 表示当前查看者是否领先。 */
public record AuctionLotView(
        Long lotId,
        String itemName,
        String rarity,
        int quantity,
        int startPrice,
        Integer currentBid,
        Long currentBidderId,
        String currentBidderName,
        boolean viewerLeading,
        int minNextBid,
        LocalDateTime endsAt,
        String status
) {
}
