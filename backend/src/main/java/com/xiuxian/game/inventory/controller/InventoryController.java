package com.xiuxian.game.inventory.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.dto.RewardRecordResponse;
import com.xiuxian.game.inventory.dto.UseItemRequest;
import com.xiuxian.game.inventory.dto.UseItemResponse;
import com.xiuxian.game.inventory.service.InventoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/inventory")
    public ApiResponse<List<InventoryItemResponse>> inventory(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.list(playerId));
    }

    @PostMapping("/inventory/use")
    public ApiResponse<UseItemResponse> use(@CurrentPlayerId Long playerId, @RequestBody UseItemRequest request) {
        return ApiResponse.ok(inventoryService.useItem(playerId, request.itemId(), request.quantity() == null ? 1 : request.quantity()));
    }

    @GetMapping("/rewards/recent")
    public ApiResponse<List<RewardRecordResponse>> rewards(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.recentRewards(playerId));
    }
}
