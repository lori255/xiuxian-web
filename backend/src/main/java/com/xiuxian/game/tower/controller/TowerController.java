package com.xiuxian.game.tower.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.tower.service.TowerChallengeResponse;
import com.xiuxian.game.tower.service.TowerRankingEntryResponse;
import com.xiuxian.game.tower.service.TowerService;
import com.xiuxian.game.tower.service.TowerStatusResponse;
import com.xiuxian.game.tower.service.TowerWeeklyRewardResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tower")
public class TowerController {

    private final TowerService towerService;

    public TowerController(TowerService towerService) {
        this.towerService = towerService;
    }

    @GetMapping("/status")
    public ApiResponse<TowerStatusResponse> status(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(towerService.status(playerId));
    }

    @PostMapping("/challenge")
    public ApiResponse<TowerChallengeResponse> challenge(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(towerService.challenge(playerId));
    }

    @PostMapping("/sweep")
    public ApiResponse<TowerStatusResponse> sweep(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(towerService.sweep(playerId));
    }

    @PostMapping("/claim-weekly")
    public ApiResponse<TowerWeeklyRewardResponse> claimWeekly(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(towerService.claimWeekly(playerId));
    }

    @GetMapping("/ranking")
    public ApiResponse<List<TowerRankingEntryResponse>> ranking() {
        return ApiResponse.ok(towerService.ranking());
    }
}
