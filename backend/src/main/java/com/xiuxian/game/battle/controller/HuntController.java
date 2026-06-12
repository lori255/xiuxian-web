package com.xiuxian.game.battle.controller;

import com.xiuxian.game.battle.dto.HuntResultResponse;
import com.xiuxian.game.battle.service.HuntService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hunt")
public class HuntController {

    private final HuntService huntService;

    public HuntController(HuntService huntService) {
        this.huntService = huntService;
    }

    public record HuntRequest(Long npcTemplateId, Long borrowedPlayerId) {
    }

    @PostMapping("/start")
    public ApiResponse<HuntResultResponse> start(@CurrentPlayerId Long playerId, @RequestBody HuntRequest request) {
        return ApiResponse.ok(huntService.hunt(
                playerId,
                request == null ? null : request.npcTemplateId(),
                request == null ? null : request.borrowedPlayerId()));
    }
}
