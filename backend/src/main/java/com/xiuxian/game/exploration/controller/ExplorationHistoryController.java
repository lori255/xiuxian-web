package com.xiuxian.game.exploration.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.exploration.dto.ExplorationHistoryResponse;
import com.xiuxian.game.exploration.service.ExplorationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/exploration")
public class ExplorationHistoryController {

    private final ExplorationService explorationService;

    public ExplorationHistoryController(ExplorationService explorationService) {
        this.explorationService = explorationService;
    }

    @GetMapping("/history")
    public ApiResponse<List<ExplorationHistoryResponse>> history(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(explorationService.history(playerId));
    }
}
