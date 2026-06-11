package com.xiuxian.game.player.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.player.dto.CultivationPathResponse;
import com.xiuxian.game.player.dto.SelectCultivationPathRequest;
import com.xiuxian.game.player.service.CultivationPathService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/paths")
public class CultivationPathController {

    private final CultivationPathService cultivationPathService;

    public CultivationPathController(CultivationPathService cultivationPathService) {
        this.cultivationPathService = cultivationPathService;
    }

    @GetMapping
    public ApiResponse<List<CultivationPathResponse>> list(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationPathService.list(playerId));
    }

    @PostMapping("/select")
    public ApiResponse<List<CultivationPathResponse>> select(@CurrentPlayerId Long playerId, @RequestBody SelectCultivationPathRequest request) {
        return ApiResponse.ok(cultivationPathService.select(playerId, request.pathCode()));
    }

    @PostMapping("/upgrade")
    public ApiResponse<List<CultivationPathResponse>> upgrade(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(cultivationPathService.upgrade(playerId));
    }
}
