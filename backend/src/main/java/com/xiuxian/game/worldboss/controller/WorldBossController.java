package com.xiuxian.game.worldboss.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.worldboss.dto.WorldBossAttackResponse;
import com.xiuxian.game.worldboss.dto.WorldBossClaimResponse;
import com.xiuxian.game.worldboss.dto.WorldBossCurrentResponse;
import com.xiuxian.game.worldboss.service.WorldBossService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/world-boss")
public class WorldBossController {

    private final WorldBossService worldBossService;

    public WorldBossController(WorldBossService worldBossService) {
        this.worldBossService = worldBossService;
    }

    @GetMapping("/current")
    public ApiResponse<WorldBossCurrentResponse> current(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldBossService.current(playerId));
    }

    @PostMapping("/{spawnId}/attack")
    public ApiResponse<WorldBossAttackResponse> attack(@CurrentPlayerId Long playerId, @PathVariable Long spawnId) {
        return ApiResponse.ok(worldBossService.attack(playerId, spawnId));
    }

    @PostMapping("/{spawnId}/claim")
    public ApiResponse<WorldBossClaimResponse> claim(@CurrentPlayerId Long playerId, @PathVariable Long spawnId) {
        return ApiResponse.ok(worldBossService.claim(playerId, spawnId));
    }
}
