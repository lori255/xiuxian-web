package com.xiuxian.game.profession.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.profession.dto.CraftRequest;
import com.xiuxian.game.profession.dto.CraftResponse;
import com.xiuxian.game.profession.dto.ProfessionOverviewResponse;
import com.xiuxian.game.profession.dto.SelectProfessionRequest;
import com.xiuxian.game.profession.service.ProfessionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/professions")
public class ProfessionController {

    private final ProfessionService professionService;

    public ProfessionController(ProfessionService professionService) {
        this.professionService = professionService;
    }

    @GetMapping
    public ApiResponse<ProfessionOverviewResponse> overview(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(professionService.overview(playerId));
    }

    @PostMapping("/craft")
    public ApiResponse<CraftResponse> craft(@CurrentPlayerId Long playerId, @RequestBody CraftRequest request) {
        return ApiResponse.ok(professionService.craft(playerId, request.recipeCode()));
    }

    @PostMapping("/select")
    public ApiResponse<ProfessionOverviewResponse> select(@CurrentPlayerId Long playerId, @RequestBody SelectProfessionRequest request) {
        return ApiResponse.ok(professionService.select(playerId, request.professionCode()));
    }
}
