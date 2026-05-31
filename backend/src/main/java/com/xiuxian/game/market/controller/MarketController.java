package com.xiuxian.game.market.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.market.dto.CreateMarketBuyOrderRequest;
import com.xiuxian.game.market.dto.CreateMarketListingRequest;
import com.xiuxian.game.market.dto.MarketBuyOrderActionResponse;
import com.xiuxian.game.market.dto.MarketBuyOrderResponse;
import com.xiuxian.game.market.dto.MarketCatalogItemResponse;
import com.xiuxian.game.market.dto.MarketActionResponse;
import com.xiuxian.game.market.dto.MarketListingResponse;
import com.xiuxian.game.market.dto.MarketPriceSignalResponse;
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

    @GetMapping("/catalog")
    public ApiResponse<List<MarketCatalogItemResponse>> catalog() {
        return ApiResponse.ok(marketService.catalog());
    }

    @GetMapping("/price-signals")
    public ApiResponse<List<MarketPriceSignalResponse>> priceSignals() {
        return ApiResponse.ok(marketService.priceSignals());
    }

    @GetMapping("/buy-orders")
    public ApiResponse<List<MarketBuyOrderResponse>> buyOrders() {
        return ApiResponse.ok(marketService.buyOrders());
    }

    @GetMapping("/buy-orders/mine")
    public ApiResponse<List<MarketBuyOrderResponse>> myBuyOrders(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(marketService.myBuyOrders(playerId));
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

    @PostMapping("/buy-orders")
    public ApiResponse<MarketBuyOrderActionResponse> createBuyOrder(@CurrentPlayerId Long playerId, @RequestBody CreateMarketBuyOrderRequest request) {
        return ApiResponse.ok(marketService.createBuyOrder(playerId, request));
    }

    @PostMapping("/buy-orders/{orderId}/fulfill")
    public ApiResponse<MarketBuyOrderActionResponse> fulfillBuyOrder(@CurrentPlayerId Long playerId, @PathVariable Long orderId) {
        return ApiResponse.ok(marketService.fulfillBuyOrder(playerId, orderId));
    }

    @PostMapping("/buy-orders/{orderId}/cancel")
    public ApiResponse<MarketBuyOrderActionResponse> cancelBuyOrder(@CurrentPlayerId Long playerId, @PathVariable Long orderId) {
        return ApiResponse.ok(marketService.cancelBuyOrder(playerId, orderId));
    }
}
