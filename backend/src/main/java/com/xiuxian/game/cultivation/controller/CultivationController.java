package com.xiuxian.game.cultivation.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.cultivation.dto.BreakthroughResponse;
import com.xiuxian.game.cultivation.dto.CultivationStatusResponse;
import com.xiuxian.game.cultivation.service.CultivationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cultivation")
public class CultivationController {

    private final CultivationService cultivationService;

    public CultivationController(CultivationService cultivationService) {
        this.cultivationService = cultivationService;
    }

    @GetMapping("/status")
    public ApiResponse<CultivationStatusResponse> status(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.status(playerId));
    }

    @PostMapping("/start")
    public ApiResponse<CultivationStatusResponse> start(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.start(playerId));
    }

    @PostMapping("/settle")
    public ApiResponse<CultivationStatusResponse> settle(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.settle(playerId));
    }

    @PostMapping("/breakthrough")
    public ApiResponse<BreakthroughResponse> breakthrough(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.breakthrough(playerId));
    }

    @GetMapping("/rest/status")
    public ApiResponse<CultivationStatusResponse> restStatus(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.restStatus(playerId));
    }

    @PostMapping("/rest/start")
    public ApiResponse<CultivationStatusResponse> startRest(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.startRest(playerId));
    }

    @PostMapping("/rest/settle")
    public ApiResponse<CultivationStatusResponse> settleRest(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationService.settleRest(playerId));
    }
}
