package com.xiuxian.game.spiritroot.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootChangeRequest;
import com.xiuxian.game.spiritroot.dto.SpiritRootChangeResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootHistoryResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootOptionsResponse;
import com.xiuxian.game.spiritroot.service.SpiritRootChangeService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/spirit-root")
public class SpiritRootController {
    private final SpiritRootChangeService spiritRootChangeService;

    public SpiritRootController(SpiritRootChangeService spiritRootChangeService) {
        this.spiritRootChangeService = spiritRootChangeService;
    }

    @GetMapping("/options")
    public ApiResponse<SpiritRootOptionsResponse> options(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(spiritRootChangeService.options(playerId));
    }

    @PostMapping("/change")
    public ApiResponse<SpiritRootChangeResponse> change(@CurrentPlayerId Long playerId, @RequestBody SpiritRootChangeRequest request) {
        return ApiResponse.ok(spiritRootChangeService.change(playerId, request == null ? null : request.targetRoot()));
    }

    @GetMapping("/history")
    public ApiResponse<List<SpiritRootHistoryResponse>> history(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(spiritRootChangeService.history(playerId));
    }
}
