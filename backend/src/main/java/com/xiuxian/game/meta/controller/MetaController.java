package com.xiuxian.game.meta.controller;

import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.meta.dto.ClientConfigResponse;
import com.xiuxian.game.meta.dto.CodeLabelsResponse;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.meta.service.GameConfigService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final DisplayNameService displayNameService;
    private final GameConfigService gameConfigService;

    public MetaController(DisplayNameService displayNameService, GameConfigService gameConfigService) {
        this.displayNameService = displayNameService;
        this.gameConfigService = gameConfigService;
    }

    @GetMapping("/code-labels")
    public ApiResponse<CodeLabelsResponse> codeLabels() {
        return ApiResponse.ok(new CodeLabelsResponse(displayNameService.codeLabels()));
    }

    @GetMapping("/client-config")
    public ApiResponse<ClientConfigResponse> clientConfig() {
        return ApiResponse.ok(new ClientConfigResponse(
                gameConfigService.requiredDouble("player.natural_hp_recovery_ratio_per_hour"),
                gameConfigService.requiredDouble("player.natural_mp_recovery_ratio_per_hour")
        ));
    }
}
