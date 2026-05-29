package com.xiuxian.game.world.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.ForbiddenException;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.world.dto.WorldChronicleResponse;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.service.WorldService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/world")
public class WorldController {

    private final WorldService worldService;
    private final PlayerService playerService;

    public WorldController(WorldService worldService, PlayerService playerService) {
        this.worldService = worldService;
        this.playerService = playerService;
    }

    @GetMapping("/regions")
    public ApiResponse<List<MapRegion>> regions() {
        return ApiResponse.ok(worldService.listRegions());
    }

    @GetMapping("/today")
    public ApiResponse<WorldStateResponse> today() {
        return ApiResponse.ok(worldService.today());
    }

    @GetMapping("/chronicle")
    public ApiResponse<List<WorldChronicleResponse>> chronicle(@RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(worldService.recentChronicles(limit));
    }

    @PostMapping("/refresh-today")
    public ApiResponse<WorldStateResponse> refreshToday(@CurrentPlayerId Long playerId) {
        if (!playerService.isAdmin(playerId)) {
            throw new ForbiddenException("仅管理员可刷新今日天象");
        }
        return ApiResponse.ok(worldService.refreshToday(playerId));
    }
}
