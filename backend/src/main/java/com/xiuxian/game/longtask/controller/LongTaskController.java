package com.xiuxian.game.longtask.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.longtask.dto.LongTaskActionResponse;
import com.xiuxian.game.longtask.dto.LongTaskListResponse;
import com.xiuxian.game.longtask.dto.StartLongTaskRequest;
import com.xiuxian.game.longtask.service.LongTaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/long-tasks")
public class LongTaskController {

    private final LongTaskService longTaskService;

    public LongTaskController(LongTaskService longTaskService) {
        this.longTaskService = longTaskService;
    }

    @GetMapping
    public ApiResponse<LongTaskListResponse> list(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(longTaskService.list(playerId));
    }

    @PostMapping("/start")
    public ApiResponse<LongTaskActionResponse> start(@CurrentPlayerId Long playerId, @RequestBody(required = false) StartLongTaskRequest request) {
        String templateCode = request == null ? null : request.templateCode();
        String durationTier = request == null ? null : request.durationTier();
        return ApiResponse.ok(longTaskService.start(playerId, templateCode, durationTier));
    }

    @PostMapping("/{id}/claim")
    public ApiResponse<LongTaskActionResponse> claim(@CurrentPlayerId Long playerId, @PathVariable("id") Long id) {
        return ApiResponse.ok(longTaskService.claim(playerId, id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<LongTaskActionResponse> cancel(@CurrentPlayerId Long playerId, @PathVariable("id") Long id) {
        return ApiResponse.ok(longTaskService.cancel(playerId, id));
    }
}
