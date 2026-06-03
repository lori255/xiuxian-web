package com.xiuxian.game.player.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.SkillActionRequest;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/player")
public class PlayerController {

    private final PlayerService playerService;
    private final GoalService goalService;
    private final RankingService rankingService;

    public PlayerController(PlayerService playerService, GoalService goalService, RankingService rankingService) {
        this.playerService = playerService;
        this.goalService = goalService;
        this.rankingService = rankingService;
    }

    @GetMapping("/me")
    public ApiResponse<PlayerProfileResponse> me(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(playerService.profileWithNaturalRecovery(playerId));
    }

    @GetMapping("/skills/catalog")
    public ApiResponse<List<SkillResponse>> skillCatalog(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(playerService.skillCatalog(playerId));
    }

    @PostMapping("/skills/learn")
    public ApiResponse<PlayerProfileResponse> learnSkill(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.learnSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "LEARN_SKILL", 1, skillActionDetail(response, request.skillId(), "learn"));
        rankingService.evictAll();
        return ApiResponse.ok(response);
    }

    @PostMapping("/skills/equip")
    public ApiResponse<PlayerProfileResponse> equipSkill(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.equipSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "EQUIP_SKILL", 1, "{\"skillId\":" + request.skillId() + "}");
        rankingService.evict("power");
        return ApiResponse.ok(response);
    }

    @PostMapping("/skills/unequip")
    public ApiResponse<PlayerProfileResponse> unequipSkill(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.unequipSkill(playerId, request.skillId());
        rankingService.evict("power");
        return ApiResponse.ok(response);
    }

    @PostMapping("/skills/upgrade")
    public ApiResponse<PlayerProfileResponse> upgradeSkill(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.upgradeSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "LEARN_SKILL", 1, skillActionDetail(response, request.skillId(), "upgrade"));
        rankingService.evictAll();
        return ApiResponse.ok(response);
    }

    private String skillActionDetail(PlayerProfileResponse response, Long skillId, String action) {
        String skillCode = response.skills().stream()
                .filter(skill -> skill.id().equals(skillId))
                .map(SkillResponse::code)
                .findFirst()
                .orElse("");
        return "{\"skillId\":" + skillId + ",\"skillCode\":\"" + skillCode + "\",\"action\":\"" + action + "\"}";
    }
}
