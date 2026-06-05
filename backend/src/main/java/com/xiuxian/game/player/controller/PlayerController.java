package com.xiuxian.game.player.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.player.dto.PlayerInspectResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.service.PlayerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/player")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping("/me")
    public ApiResponse<PlayerProfileResponse> me(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(playerService.profileWithNaturalRecovery(playerId));
    }

    @GetMapping("/{targetPlayerId}/inspect")
    public ApiResponse<PlayerInspectResponse> inspect(@CurrentPlayerId Long playerId, @PathVariable Long targetPlayerId) {
        playerService.requirePlayer(playerId);
        return ApiResponse.ok(playerService.inspect(targetPlayerId));
    }
}
