package com.xiuxian.game.codex.controller;

import com.xiuxian.game.codex.service.CodexItemEntryVO;
import com.xiuxian.game.codex.service.CodexItemService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/codex")
public class CodexController {

    private final CodexItemService codexItemService;

    public CodexController(CodexItemService codexItemService) {
        this.codexItemService = codexItemService;
    }

    @GetMapping("/items")
    public ApiResponse<List<CodexItemEntryVO>> items(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(codexItemService.items(playerId));
    }
}
