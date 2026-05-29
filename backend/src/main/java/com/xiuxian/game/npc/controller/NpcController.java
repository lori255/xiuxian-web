package com.xiuxian.game.npc.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.npc.dto.NpcChallengeResponse;
import com.xiuxian.game.npc.dto.NpcSpawnResponse;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/npc")
public class NpcController {

    private final NpcService npcService;

    public NpcController(NpcService npcService) {
        this.npcService = npcService;
    }

    @GetMapping("/templates")
    public ApiResponse<List<NpcTemplate>> templates() {
        return ApiResponse.ok(npcService.listTemplates());
    }

    @GetMapping("/challenges")
    public ApiResponse<List<NpcChallengeResponse>> challenges(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(npcService.listChallenges(playerId));
    }

    @GetMapping("/spawns")
    public ApiResponse<List<NpcSpawnResponse>> spawns() {
        return ApiResponse.ok(npcService.listSpawns());
    }

    @PostMapping("/refresh")
    public ApiResponse<List<NpcSpawnResponse>> refresh() {
        return ApiResponse.ok(npcService.refreshSpawns());
    }
}
