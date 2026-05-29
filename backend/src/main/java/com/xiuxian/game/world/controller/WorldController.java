package com.xiuxian.game.world.controller;

import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.service.WorldService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/world")
public class WorldController {

    private final WorldService worldService;

    public WorldController(WorldService worldService) {
        this.worldService = worldService;
    }

    @GetMapping("/regions")
    public ApiResponse<List<MapRegion>> regions() {
        return ApiResponse.ok(worldService.listRegions());
    }
}
