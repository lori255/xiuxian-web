package com.xiuxian.game.world.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.world.dto.DelveDeeperRequest;
import com.xiuxian.game.world.dto.DelveBoonRequest;
import com.xiuxian.game.world.dto.DelveChooseRequest;
import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.dto.TeleportNodeRequest;
import com.xiuxian.game.world.dto.TravelNodeRequest;
import com.xiuxian.game.world.dto.WorldChronicleResponse;
import com.xiuxian.game.world.dto.WorldStateResponse;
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

    public WorldController(WorldService worldService, WorldMapService worldMapService) {
        this.worldService = worldService;
        this.worldMapService = worldMapService;
    }

    @GetMapping("/regions")
    public ApiResponse<List<MapRegion>> regions() {
        return ApiResponse.ok(worldService.listRegions());
    }

    @GetMapping("/node-map")
    public ApiResponse<NodeWorldMapResponse> nodeMap(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.nodeMap(playerId));
    }

    @GetMapping("/node-drops")
    public ApiResponse<List<NodeDropChannelResponse>> nodeDrops(@RequestParam Long nodeId) {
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

    // 地标「高级行动」(采集/搜寻/侦查/…)已并入探幽:不再有独立的手动入口,
    // 改为在探幽逐层时按概率作为事件触发。原 /action、/intent-action 端点已移除。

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

    /** 消费导航型行动事件的跳转入口：前端在玩家点「前往」时调用，使该入口一次性、防止返回后重复进入刷怪。 */
    @PostMapping("/delve/consume-route")
    public ApiResponse<NodeWorldMapResponse> consumeDelveRoute(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldMapService.consumeDelveEventRoute(playerId));
    }

    @GetMapping("/today")
    public ApiResponse<WorldStateResponse> today() {
        return ApiResponse.ok(worldService.today());
    }

    @GetMapping("/chronicle")
    public ApiResponse<List<WorldChronicleResponse>> chronicle(@RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(worldService.recentChronicles(limit));
    }

}
