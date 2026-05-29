package com.xiuxian.game.achievement.controller;

import com.xiuxian.game.achievement.dto.AchievementResponse;
import com.xiuxian.game.achievement.dto.TitleActionRequest;
import com.xiuxian.game.achievement.dto.TitleResponse;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping("/achievements")
    public ApiResponse<List<AchievementResponse>> achievements(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(achievementService.achievements(playerId));
    }

    @GetMapping("/titles")
    public ApiResponse<List<TitleResponse>> titles(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(achievementService.titles(playerId));
    }

    @PostMapping("/titles/equip")
    public ApiResponse<PlayerProfileResponse> equipTitle(@CurrentPlayerId Long playerId, @RequestBody TitleActionRequest request) {
        return ApiResponse.ok(achievementService.equipTitle(playerId, request.titleCode()));
    }
}
