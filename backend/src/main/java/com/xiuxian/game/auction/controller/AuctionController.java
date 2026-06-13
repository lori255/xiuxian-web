package com.xiuxian.game.auction.controller;

import com.xiuxian.game.auction.service.AuctionService;
import com.xiuxian.game.auction.service.dto.AuctionLotView;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auction")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    public record BidRequest(Long lotId, Integer amount) {
    }

    @GetMapping("/current")
    public ApiResponse<List<AuctionLotView>> current(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(auctionService.current(playerId));
    }

    @PostMapping("/bid")
    public ApiResponse<AuctionLotView> bid(@CurrentPlayerId Long playerId, @RequestBody BidRequest request) {
        int amount = request == null || request.amount() == null ? 0 : request.amount();
        return ApiResponse.ok(auctionService.bid(playerId, request == null ? null : request.lotId(), amount));
    }
}
