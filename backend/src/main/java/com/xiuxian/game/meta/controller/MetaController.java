package com.xiuxian.game.meta.controller;

import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.meta.dto.CodeLabelsResponse;
import com.xiuxian.game.meta.service.DisplayNameService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final DisplayNameService displayNameService;

    public MetaController(DisplayNameService displayNameService) {
        this.displayNameService = displayNameService;
    }

    @GetMapping("/code-labels")
    public ApiResponse<CodeLabelsResponse> codeLabels() {
        return ApiResponse.ok(new CodeLabelsResponse(displayNameService.codeLabels()));
    }
}
