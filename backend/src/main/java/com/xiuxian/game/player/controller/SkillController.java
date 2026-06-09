package com.xiuxian.game.player.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.player.dto.ForgetSkillResponse;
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
@RequestMapping("/api/skills")
public class SkillController {

    private final PlayerService playerService;
    private final GoalService goalService;
    private final RankingService rankingService;

    public SkillController(PlayerService playerService, GoalService goalService, RankingService rankingService) {
        this.playerService = playerService;
        this.goalService = goalService;
        this.rankingService = rankingService;
    }

    @GetMapping
    public ApiResponse<List<SkillResponse>> catalog(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(playerService.skillCatalog(playerId));
    }

    @PostMapping("/learn")
    public ApiResponse<PlayerProfileResponse> learn(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.learnSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "LEARN_SKILL", 1, skillActionDetail(response, request.skillId(), "learn"));
        rankingService.evictAll();
        return ApiResponse.ok(response);
    }

    @PostMapping("/equip")
    public ApiResponse<PlayerProfileResponse> equip(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.equipSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "EQUIP_SKILL", 1, JsonText.of("skillId", request.skillId()));
        rankingService.evict("power");
        return ApiResponse.ok(response);
    }

    @PostMapping("/unequip")
    public ApiResponse<PlayerProfileResponse> unequip(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.unequipSkill(playerId, request.skillId());
        rankingService.evict("power");
        return ApiResponse.ok(response);
    }

    @PostMapping("/upgrade")
    public ApiResponse<PlayerProfileResponse> upgrade(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        PlayerProfileResponse response = playerService.upgradeSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "LEARN_SKILL", 1, skillActionDetail(response, request.skillId(), "upgrade"));
        rankingService.evictAll();
        return ApiResponse.ok(response);
    }

    @PostMapping("/forget")
    public ApiResponse<ForgetSkillResponse> forget(@CurrentPlayerId Long playerId, @RequestBody SkillActionRequest request) {
        ForgetSkillResponse response = playerService.forgetSkill(playerId, request.skillId());
        goalService.recordAction(playerId, "FORGET_SKILL", 1, JsonText.of(
                "skillId", response.skillId(),
                "skillCode", response.skillCode(),
                "refundedExp", response.refundedExp(),
                "refundedSpiritStone", response.refundedSpiritStone()
        ));
        rankingService.evictAll();
        return ApiResponse.ok(response);
    }

    private String skillActionDetail(PlayerProfileResponse response, Long skillId, String action) {
        String skillCode = response.skills().stream()
                .filter(skill -> skill.id().equals(skillId))
                .map(SkillResponse::code)
                .findFirst()
                .orElse("");
        return JsonText.of("skillId", skillId, "skillCode", skillCode, "action", action);
    }
}
