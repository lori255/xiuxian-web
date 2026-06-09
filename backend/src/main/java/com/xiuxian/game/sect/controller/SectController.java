package com.xiuxian.game.sect.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.sect.dto.BuySectShopItemRequest;
import com.xiuxian.game.sect.dto.CreateSectRequest;
import com.xiuxian.game.sect.dto.SectOverviewResponse;
import com.xiuxian.game.sect.dto.SectResourcePointResponse;
import com.xiuxian.game.sect.dto.SectResponse;
import com.xiuxian.game.sect.dto.SectShopBuyResponse;
import com.xiuxian.game.sect.dto.SectShopItemResponse;
import com.xiuxian.game.sect.dto.SectTaskCompleteResponse;
import com.xiuxian.game.sect.dto.SectTaskResponse;
import com.xiuxian.game.sect.service.SectResourcePointService;
import com.xiuxian.game.sect.service.SectService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sects")
public class SectController {

    private final SectService sectService;
    private final SectResourcePointService resourcePointService;

    public SectController(SectService sectService, SectResourcePointService resourcePointService) {
        this.sectService = sectService;
        this.resourcePointService = resourcePointService;
    }

    @GetMapping
    public ApiResponse<List<SectResponse>> list(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(sectService.list(playerId));
    }

    @PostMapping
    public ApiResponse<SectOverviewResponse> create(@CurrentPlayerId Long playerId, @RequestBody CreateSectRequest request) {
        return ApiResponse.ok(sectService.create(playerId, request));
    }

    @PostMapping("/{sectId}/join")
    public ApiResponse<SectOverviewResponse> join(@CurrentPlayerId Long playerId, @PathVariable Long sectId) {
        return ApiResponse.ok(sectService.join(playerId, sectId));
    }

    @PostMapping("/leave")
    public ApiResponse<SectOverviewResponse> leave(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(sectService.leave(playerId));
    }

    @PostMapping("/upgrade")
    public ApiResponse<SectOverviewResponse> upgrade(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(sectService.upgrade(playerId));
    }

    @GetMapping("/me")
    public ApiResponse<SectOverviewResponse> mine(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(sectService.mine(playerId));
    }

    @GetMapping("/tasks")
    public ApiResponse<List<SectTaskResponse>> tasks(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(sectService.tasks(playerId));
    }

    @GetMapping("/resource-points")
    public ApiResponse<List<SectResourcePointResponse>> resourcePoints(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(resourcePointService.list(playerId));
    }

    @PostMapping("/tasks/{taskCode}/complete")
    public ApiResponse<SectTaskCompleteResponse> completeTask(@CurrentPlayerId Long playerId, @PathVariable String taskCode) {
        return ApiResponse.ok(sectService.completeTask(playerId, taskCode));
    }

    @GetMapping("/shop")
    public ApiResponse<List<SectShopItemResponse>> shop(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(sectService.shop(playerId));
    }

    @GetMapping("/shop/{shopItemId}")
    public ApiResponse<SectShopItemResponse> shopItem(@CurrentPlayerId Long playerId, @PathVariable Long shopItemId) {
        return ApiResponse.ok(sectService.shopItem(playerId, shopItemId));
    }

    @PostMapping("/shop/{shopItemId}/buy")
    public ApiResponse<SectShopBuyResponse> buy(@CurrentPlayerId Long playerId, @PathVariable Long shopItemId) {
        return ApiResponse.ok(sectService.buyShopItem(playerId, shopItemId));
    }

    @PostMapping("/shop/buy")
    public ApiResponse<SectShopBuyResponse> buyLegacy(@CurrentPlayerId Long playerId, @RequestBody BuySectShopItemRequest request) {
        return ApiResponse.ok(sectService.buyShopItem(playerId, request.shopItemId()));
    }
}
