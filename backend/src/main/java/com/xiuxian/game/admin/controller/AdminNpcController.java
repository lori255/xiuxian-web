package com.xiuxian.game.admin.controller;

import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.npc.dto.NpcSpawnResponse;
import com.xiuxian.game.npc.service.NpcService;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/npc")
public class AdminNpcController {

    private final NpcService npcService;

    public AdminNpcController(NpcService npcService) {
        this.npcService = npcService;
    }

    @PostMapping("/refresh")
    public ApiResponse<List<NpcSpawnResponse>> refresh() {
        return ApiResponse.ok(npcService.refreshSpawns());
    }
}
