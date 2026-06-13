package com.xiuxian.game.natal.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.natal.dto.NatalArtifactActionRequest;
import com.xiuxian.game.natal.service.NatalArtifactService;
import com.xiuxian.game.natal.service.dto.NatalArtifactStatusResponse;
import com.xiuxian.game.natal.service.dto.NatalForgeResultResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/natal-artifact")
public class NatalArtifactController {

    private final NatalArtifactService natalArtifactService;

    public NatalArtifactController(NatalArtifactService natalArtifactService) {
        this.natalArtifactService = natalArtifactService;
    }

    @GetMapping
    public ApiResponse<NatalArtifactStatusResponse> status(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(natalArtifactService.status(playerId));
    }

    @PostMapping("/awaken")
    public ApiResponse<NatalArtifactStatusResponse> awaken(@CurrentPlayerId Long playerId, @RequestBody NatalArtifactActionRequest request) {
        return ApiResponse.ok(natalArtifactService.awaken(playerId, request == null ? null : request.artifactCode()));
    }

    @PostMapping("/forge")
    public ApiResponse<NatalForgeResultResponse> forge(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(natalArtifactService.forge(playerId));
    }

    @PostMapping("/reforge")
    public ApiResponse<NatalArtifactStatusResponse> reforge(@CurrentPlayerId Long playerId, @RequestBody NatalArtifactActionRequest request) {
        return ApiResponse.ok(natalArtifactService.reforge(playerId, request == null ? null : request.artifactCode()));
    }
}
