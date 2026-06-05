package com.xiuxian.game.merchant.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.merchant.dto.MerchantBuyRequest;
import com.xiuxian.game.merchant.dto.MerchantOverviewResponse;
import com.xiuxian.game.merchant.dto.MerchantSellRequest;
import com.xiuxian.game.merchant.dto.MerchantTradeActionResponse;
import com.xiuxian.game.merchant.dto.MerchantTradeRecordResponse;
import com.xiuxian.game.merchant.service.MerchantService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/merchant")
public class MerchantController {

    private final MerchantService merchantService;

    public MerchantController(MerchantService merchantService) {
        this.merchantService = merchantService;
    }

    @GetMapping("/offers")
    public ApiResponse<MerchantOverviewResponse> offers(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(merchantService.overview(playerId));
    }

    @PostMapping("/buy")
    public ApiResponse<MerchantTradeActionResponse> buy(@CurrentPlayerId Long playerId, @RequestBody MerchantBuyRequest request) {
        return ApiResponse.ok(merchantService.buy(playerId, request));
    }

    @PostMapping("/sell")
    public ApiResponse<MerchantTradeActionResponse> sell(@CurrentPlayerId Long playerId, @RequestBody MerchantSellRequest request) {
        return ApiResponse.ok(merchantService.sell(playerId, request));
    }

    @GetMapping("/trades")
    public ApiResponse<List<MerchantTradeRecordResponse>> trades(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(merchantService.recentTrades(playerId));
    }
}
