package com.xiuxian.game.progression.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.progression.dto.ClaimTaskResponse;
import com.xiuxian.game.progression.dto.GameObjectiveResponse;
import com.xiuxian.game.progression.dto.RecommendationResponse;
import com.xiuxian.game.progression.dto.TodayGoalsResponse;
import com.xiuxian.game.progression.service.GameObjectiveService;
import com.xiuxian.game.progression.service.GoalService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;
    private final GameObjectiveService gameObjectiveService;

    public GoalController(GoalService goalService, GameObjectiveService gameObjectiveService) {
        this.goalService = goalService;
        this.gameObjectiveService = gameObjectiveService;
    }

    @GetMapping("/today")
    public ApiResponse<TodayGoalsResponse> today(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(goalService.today(playerId));
    }

    @PostMapping("/{taskCode}/claim")
    public ApiResponse<ClaimTaskResponse> claim(@CurrentPlayerId Long playerId, @PathVariable String taskCode) {
        return ApiResponse.ok(goalService.claim(playerId, taskCode));
    }

    @GetMapping("/recommendations")
    public ApiResponse<RecommendationResponse> recommendations(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(goalService.recommendations(playerId));
    }

    @GetMapping("/objectives")
    public ApiResponse<List<GameObjectiveResponse>> objectives(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(gameObjectiveService.list(playerId));
    }
}
