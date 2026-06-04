package com.xiuxian.game.world.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.ForbiddenException;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.world.dto.MoveWorldRequest;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.dto.TravelNodeRequest;
import com.xiuxian.game.world.dto.WorldChronicleResponse;
import com.xiuxian.game.world.dto.WorldMapResponse;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.dto.WorldTileActionRequest;
import com.xiuxian.game.world.dto.WorldTileIntentActionRequest;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/world")
public class WorldController {

    private final WorldService worldService;
    private final WorldMapService worldMapService;
    private final PlayerService playerService;

    public WorldController(WorldService worldService, WorldMapService worldMapService, PlayerService playerService) {
        this.worldService = worldService;
        this.worldMapService = worldMapService;
        this.playerService = playerService;
    }

    @GetMapping("/regions")
    public ApiResponse<List<MapRegion>> regions() {
        return ApiResponse.ok(worldService.listRegions());
    }

    @GetMapping("/map")
    public ApiResponse<WorldMapResponse> map(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.map(playerId));
    }

    @GetMapping("/node-map")
    public ApiResponse<NodeWorldMapResponse> nodeMap(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.nodeMap(playerId));
    }

    @PostMapping("/travel")
    public ApiResponse<NodeWorldMapResponse> travel(@CurrentPlayerId Long playerId, @RequestBody TravelNodeRequest request) {
        return ApiResponse.ok(worldMapService.travel(playerId, request.nodeId()));
    }

    @PostMapping("/move")
    public ApiResponse<WorldMapResponse> move(@CurrentPlayerId Long playerId, @RequestBody MoveWorldRequest request) {
        return ApiResponse.ok(worldMapService.move(playerId, request.direction()));
    }

    @PostMapping("/action")
    public ApiResponse<WorldMapResponse> action(@CurrentPlayerId Long playerId, @RequestBody WorldTileActionRequest request) {
        return ApiResponse.ok(worldMapService.act(playerId, request.actionCode()));
    }

    @PostMapping("/intent-action")
    public ApiResponse<WorldMapResponse> intentAction(@CurrentPlayerId Long playerId, @RequestBody WorldTileIntentActionRequest request) {
        return ApiResponse.ok(worldMapService.actIntent(playerId, request.intent()));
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
