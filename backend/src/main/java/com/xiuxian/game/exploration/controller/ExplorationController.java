package com.xiuxian.game.exploration.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.exploration.dto.ExploreEventResponse;
import com.xiuxian.game.exploration.dto.ExploreIntelRequest;
import com.xiuxian.game.exploration.dto.ExploreIntelResponse;
import com.xiuxian.game.exploration.dto.ExploreRequest;
import com.xiuxian.game.exploration.dto.ExploreResolveResponse;
import com.xiuxian.game.exploration.dto.ExploreStatusResponse;
import com.xiuxian.game.exploration.dto.ResolveExploreRequest;
import com.xiuxian.game.exploration.service.ExplorationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/explore")
public class ExplorationController {

    private final ExplorationService explorationService;

    public ExplorationController(ExplorationService explorationService) {
        this.explorationService = explorationService;
    }

    @GetMapping("/status")
    public ApiResponse<ExploreStatusResponse> status(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(explorationService.status(playerId));
    }

    @PostMapping("/start")
    public ApiResponse<ExploreEventResponse> start(@CurrentPlayerId Long playerId, @RequestBody(required = false) ExploreRequest request) {
        Long regionId = request == null ? null : request.regionId();
        return ApiResponse.ok(explorationService.start(playerId, regionId));
    }

    @PostMapping("/intel")
    public ApiResponse<ExploreIntelResponse> intel(@CurrentPlayerId Long playerId, @RequestBody ExploreIntelRequest request) {
        return ApiResponse.ok(explorationService.buyIntel(playerId, request.regionId()));
    }

    @PostMapping("/resolve")
    public ApiResponse<ExploreResolveResponse> resolve(@CurrentPlayerId Long playerId, @RequestBody ResolveExploreRequest request) {
        return ApiResponse.ok(explorationService.resolve(playerId, request.sessionId(), request.choiceCode()));
    }
}
