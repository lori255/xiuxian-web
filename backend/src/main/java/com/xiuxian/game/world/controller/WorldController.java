package com.xiuxian.game.world.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.ForbiddenException;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.world.dto.DelveDeeperRequest;
import com.xiuxian.game.world.dto.DelveBoonRequest;
import com.xiuxian.game.world.dto.DelveChooseRequest;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.dto.NodeDropResponse;
import com.xiuxian.game.world.dto.TeleportNodeRequest;
import com.xiuxian.game.world.dto.TravelNodeRequest;
import com.xiuxian.game.world.dto.WorldActionRequest;
import com.xiuxian.game.world.dto.WorldChronicleResponse;
import com.xiuxian.game.world.dto.WorldIntentActionRequest;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @GetMapping("/node-map")
    public ApiResponse<NodeWorldMapResponse> nodeMap(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.nodeMap(playerId));
    }

    @GetMapping("/node/{nodeId}/drops")
    public ApiResponse<List<NodeDropResponse>> nodeDrops(@CurrentPlayerId Long playerId, @PathVariable Long nodeId) {
        return ApiResponse.ok(worldMapService.nodeDrops(nodeId));
    }

    @PostMapping("/travel")
    public ApiResponse<NodeWorldMapResponse> travel(@CurrentPlayerId Long playerId, @RequestBody TravelNodeRequest request) {
        return ApiResponse.ok(worldMapService.travel(playerId, request.nodeId()));
    }

    @PostMapping("/teleport")
    public ApiResponse<NodeWorldMapResponse> teleport(@CurrentPlayerId Long playerId, @RequestBody TeleportNodeRequest request) {
        return ApiResponse.ok(worldMapService.teleport(playerId, request.nodeId()));
    }

    @PostMapping("/action")
    public ApiResponse<NodeWorldMapResponse> action(@CurrentPlayerId Long playerId, @RequestBody WorldActionRequest request) {
        return ApiResponse.ok(worldMapService.act(playerId, request.actionCode()));
    }

    @PostMapping("/intent-action")
    public ApiResponse<NodeWorldMapResponse> intentAction(@CurrentPlayerId Long playerId, @RequestBody WorldIntentActionRequest request) {
        return ApiResponse.ok(worldMapService.actIntent(playerId, request.intent()));
    }

    @PostMapping("/delve/start")
    public ApiResponse<NodeWorldMapResponse> startDelve(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.startDelve(playerId));
    }

    @PostMapping("/delve/deeper")
    public ApiResponse<NodeWorldMapResponse> delveDeeper(@CurrentPlayerId Long playerId, @RequestBody(required = false) DelveDeeperRequest request) {
        return ApiResponse.ok(worldMapService.delveDeeper(playerId, request == null ? null : request.expectedDepth()));
    }

    @PostMapping("/delve/bank")
    public ApiResponse<NodeWorldMapResponse> bankDelve(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.bankDelve(playerId));
    }

    @PostMapping("/delve/choose")
    public ApiResponse<NodeWorldMapResponse> chooseDelveEvent(@CurrentPlayerId Long playerId, @RequestBody DelveChooseRequest request) {
        return ApiResponse.ok(worldMapService.resolveDelveEvent(
                playerId,
                request == null ? null : request.expectedDepth(),
                request == null ? null : request.choiceCode()));
    }

    @PostMapping("/delve/boon")
    public ApiResponse<NodeWorldMapResponse> chooseBoon(@CurrentPlayerId Long playerId, @RequestBody DelveBoonRequest request) {
        return ApiResponse.ok(worldMapService.chooseBoon(playerId, request == null ? null : request.boonCode()));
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
