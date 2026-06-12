package com.xiuxian.game.sky.controller;

import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.sky.dto.SkyPhenomenonResponse;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/world/sky-phenomenon")
public class SkyPhenomenonController {

    private final SkyPhenomenonService skyPhenomenonService;

    public SkyPhenomenonController(SkyPhenomenonService skyPhenomenonService) {
        this.skyPhenomenonService = skyPhenomenonService;
    }

    @GetMapping("/today")
    public ApiResponse<SkyPhenomenonResponse> today() {
        return ApiResponse.ok(skyPhenomenonService.today());
    }
}
