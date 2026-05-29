package com.xiuxian.game.market.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.market.dto.CreateMarketListingRequest;
import com.xiuxian.game.market.dto.MarketActionResponse;
import com.xiuxian.game.market.dto.MarketListingResponse;
import com.xiuxian.game.market.service.MarketService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final MarketService marketService;

    public MarketController(MarketService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/listings")
    public ApiResponse<List<MarketListingResponse>> listings() {
        return ApiResponse.ok(marketService.listings());
    }

    @GetMapping("/mine")
    public ApiResponse<List<MarketListingResponse>> mine(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(marketService.myListings(playerId));
    }

    @PostMapping("/listings")
    public ApiResponse<MarketActionResponse> create(@CurrentPlayerId Long playerId, @RequestBody CreateMarketListingRequest request) {
        return ApiResponse.ok(marketService.createListing(playerId, request));
    }

    @PostMapping("/{listingId}/buy")
    public ApiResponse<MarketActionResponse> buy(@CurrentPlayerId Long playerId, @PathVariable Long listingId) {
        return ApiResponse.ok(marketService.buy(playerId, listingId));
    }

    @PostMapping("/{listingId}/cancel")
    public ApiResponse<MarketActionResponse> cancel(@CurrentPlayerId Long playerId, @PathVariable Long listingId) {
        return ApiResponse.ok(marketService.cancel(playerId, listingId));
    }
}
