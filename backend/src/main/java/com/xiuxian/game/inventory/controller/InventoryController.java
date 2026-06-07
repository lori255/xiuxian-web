package com.xiuxian.game.inventory.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.inventory.dto.EquipItemRequest;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.dto.ItemCatalogResponse;
import com.xiuxian.game.inventory.dto.RewardRecordResponse;
import com.xiuxian.game.inventory.dto.SellItemRequest;
import com.xiuxian.game.inventory.dto.SellItemResponse;
import com.xiuxian.game.inventory.dto.UseItemRequest;
import com.xiuxian.game.inventory.dto.UseItemResponse;
import com.xiuxian.game.player.dto.UpgradeEquipmentRequest;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.RepairEquipmentRequest;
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

    @GetMapping("/items/catalog")
    public ApiResponse<List<ItemCatalogResponse>> itemCatalog(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.itemCatalog(playerId));
    }

    @PostMapping("/inventory/use")
    public ApiResponse<UseItemResponse> use(@CurrentPlayerId Long playerId, @RequestBody UseItemRequest request) {
        return ApiResponse.ok(inventoryService.useItem(playerId, request.itemId(), request.quantity() == null ? 1 : request.quantity()));
    }

    @PostMapping("/inventory/equip")
    public ApiResponse<PlayerProfileResponse> equip(@CurrentPlayerId Long playerId, @RequestBody EquipItemRequest request) {
        return ApiResponse.ok(inventoryService.equipItem(playerId, request.itemId()));
    }

    @PostMapping("/inventory/unequip")
    public ApiResponse<PlayerProfileResponse> unequip(@CurrentPlayerId Long playerId, @RequestBody EquipItemRequest request) {
        return ApiResponse.ok(inventoryService.unequipItem(playerId, request.itemId()));
    }

    @PostMapping("/inventory/auto-equip")
    public ApiResponse<PlayerProfileResponse> autoEquip(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.autoEquip(playerId));
    }

    @PostMapping("/inventory/upgrade")
    public ApiResponse<PlayerProfileResponse> upgrade(@CurrentPlayerId Long playerId, @RequestBody UpgradeEquipmentRequest request) {
        return ApiResponse.ok(inventoryService.upgradeEquipment(playerId, request));
    }

    @PostMapping("/inventory/repair")
    public ApiResponse<PlayerProfileResponse> repair(@CurrentPlayerId Long playerId, @RequestBody RepairEquipmentRequest request) {
        return ApiResponse.ok(inventoryService.repairEquipment(playerId, request.equipmentId()));
    }

    @PostMapping("/inventory/sell")
    public ApiResponse<SellItemResponse> sell(@CurrentPlayerId Long playerId, @RequestBody SellItemRequest request) {
        return ApiResponse.ok(inventoryService.sellItem(playerId, request.itemId(), request.quantity() == null ? 1 : request.quantity()));
    }

    @GetMapping("/rewards/recent")
    public ApiResponse<List<RewardRecordResponse>> rewards(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.recentRewards(playerId));
    }

    @GetMapping("/rewards/history")
    public ApiResponse<List<RewardRecordResponse>> rewardHistory(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.rewardHistory(playerId));
    }
}
