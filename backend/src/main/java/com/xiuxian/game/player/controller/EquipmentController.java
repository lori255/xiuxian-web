package com.xiuxian.game.player.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.inventory.dto.EquipItemRequest;
import com.xiuxian.game.inventory.dto.SellItemRequest;
import com.xiuxian.game.inventory.dto.SellItemResponse;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.player.dto.EquipmentResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.RepairEquipmentRequest;
import com.xiuxian.game.player.dto.UpgradeEquipmentRequest;
import com.xiuxian.game.player.service.PlayerService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    private final PlayerService playerService;
    private final InventoryService inventoryService;

    public EquipmentController(PlayerService playerService, InventoryService inventoryService) {
        this.playerService = playerService;
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public ApiResponse<List<EquipmentResponse>> equipment(@CurrentPlayerId Long playerId) {
        playerService.requirePlayer(playerId);
        return ApiResponse.ok(playerService.equipment(playerId));
    }

    @PostMapping("/equip")
    public ApiResponse<PlayerProfileResponse> equip(@CurrentPlayerId Long playerId, @RequestBody EquipItemRequest request) {
        return ApiResponse.ok(inventoryService.equipItem(playerId, request.itemId()));
    }

    @PostMapping("/unequip")
    public ApiResponse<PlayerProfileResponse> unequip(@CurrentPlayerId Long playerId, @RequestBody EquipItemRequest request) {
        return ApiResponse.ok(inventoryService.unequipItem(playerId, request.itemId()));
    }

    @PostMapping("/auto-equip")
    public ApiResponse<PlayerProfileResponse> autoEquip(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(inventoryService.autoEquip(playerId));
    }

    @PostMapping("/upgrade")
    public ApiResponse<PlayerProfileResponse> upgrade(@CurrentPlayerId Long playerId, @RequestBody UpgradeEquipmentRequest request) {
        return ApiResponse.ok(inventoryService.upgradeEquipment(playerId, request));
    }

    @PostMapping("/repair")
    public ApiResponse<PlayerProfileResponse> repair(@CurrentPlayerId Long playerId, @RequestBody RepairEquipmentRequest request) {
        return ApiResponse.ok(inventoryService.repairEquipment(playerId, request.equipmentId()));
    }

    @PostMapping("/sell")
    public ApiResponse<SellItemResponse> sell(@CurrentPlayerId Long playerId, @RequestBody SellItemRequest request) {
        return ApiResponse.ok(inventoryService.sellItem(playerId, request.itemId(), request.quantity() == null ? 1 : request.quantity()));
    }
}
