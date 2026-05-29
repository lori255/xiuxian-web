package com.xiuxian.game.ranking.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.ranking.dto.RankingResponse;
import com.xiuxian.game.ranking.service.RankingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    @GetMapping("/{type}")
    public ApiResponse<RankingResponse> ranking(@CurrentPlayerId Long playerId, @PathVariable String type) {
        return ApiResponse.ok(rankingService.ranking(type));
    }
}
