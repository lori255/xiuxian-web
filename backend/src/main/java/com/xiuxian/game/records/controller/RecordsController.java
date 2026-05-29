package com.xiuxian.game.records.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.records.dto.TimelineRecordResponse;
import com.xiuxian.game.records.service.RecordsService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/records")
public class RecordsController {

    private final RecordsService recordsService;

    public RecordsController(RecordsService recordsService) {
        this.recordsService = recordsService;
    }

    @GetMapping("/timeline")
    public ApiResponse<List<TimelineRecordResponse>> timeline(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(recordsService.timeline(playerId));
    }
}
