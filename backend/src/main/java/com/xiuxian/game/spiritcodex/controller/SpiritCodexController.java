package com.xiuxian.game.spiritcodex.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.spiritcodex.service.SpiritCodexService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 万物志：各类收集度总览与某类已解锁条目。 */
@RestController
@RequestMapping("/api/spirit-codex")
public class SpiritCodexController {

    private final SpiritCodexService spiritCodexService;

    public SpiritCodexController(SpiritCodexService spiritCodexService) {
        this.spiritCodexService = spiritCodexService;
    }

    @GetMapping("/overview")
    public ApiResponse<SpiritCodexService.CodexOverview> overview(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(spiritCodexService.overview(playerId));
    }

    @GetMapping("/{type}")
    public ApiResponse<List<String>> unlockedCodes(@CurrentPlayerId Long playerId, @PathVariable String type) {
        return ApiResponse.ok(spiritCodexService.unlockedCodes(playerId, type));
    }
}
