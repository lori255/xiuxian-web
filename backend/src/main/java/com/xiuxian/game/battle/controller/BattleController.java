package com.xiuxian.game.battle.controller;

import com.xiuxian.game.battle.dto.BattleActionRequest;
import com.xiuxian.game.battle.dto.BattleHistoryResponse;
import com.xiuxian.game.battle.dto.BattlePrepareResponse;
import com.xiuxian.game.battle.dto.PlayerChallengeResponse;
import com.xiuxian.game.battle.dto.RespondPlayerChallengeRequest;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.dto.StartPlayerChallengeRequest;
import com.xiuxian.game.battle.dto.TrainingSimulationResponse;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.BusinessException;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/battle")
public class BattleController {

    private final BattleService battleService;

    public BattleController(BattleService battleService) {
        this.battleService = battleService;
    }

    @PostMapping("/npc/start")
    public ApiResponse<BattleRoom> startNpcBattle(
            @CurrentPlayerId Long playerId,
            @RequestBody StartNpcBattleRequest request
    ) {
        return ApiResponse.ok(battleService.startNpcBattle(playerId, request));
    }

    @PostMapping("/source/start")
    public ApiResponse<BattleRoom> startSourceBattle(
            @CurrentPlayerId Long playerId,
            @RequestBody StartNpcBattleRequest request
    ) {
        return ApiResponse.ok(battleService.startSourceBattle(playerId, request));
    }

    @PostMapping("/player/challenge")
    public ApiResponse<PlayerChallengeResponse> challengePlayer(
            @CurrentPlayerId Long playerId,
            @RequestBody StartPlayerChallengeRequest request
    ) {
        return ApiResponse.ok(battleService.challengePlayer(playerId, parseTargetPlayerId(request.targetPlayerId())));
    }

    @PostMapping("/player/challenge/respond")
    public ApiResponse<PlayerChallengeResponse> respondPlayerChallenge(
            @CurrentPlayerId Long playerId,
            @RequestBody RespondPlayerChallengeRequest request
    ) {
        return ApiResponse.ok(battleService.respondPlayerChallenge(playerId, request.challengeId(), request.accepted()));
    }

    @GetMapping("/npc/{npcTemplateId}/prepare")
    public ApiResponse<BattlePrepareResponse> prepareNpcBattle(
            @CurrentPlayerId Long playerId,
            @PathVariable Long npcTemplateId,
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String sourceName
    ) {
        return ApiResponse.ok(battleService.prepareNpcBattle(playerId, npcTemplateId, sourceType, sourceName));
    }

    @GetMapping("/source/prepare")
    public ApiResponse<BattlePrepareResponse> prepareSourceBattle(
            @CurrentPlayerId Long playerId,
            @RequestParam String sourceType,
            @RequestParam String sourceId,
            @RequestParam(required = false) String sourceName
    ) {
        return ApiResponse.ok(battleService.prepareSourceBattle(playerId, sourceType, sourceId, sourceName));
    }

    @PostMapping("/training/simulate")
    public ApiResponse<TrainingSimulationResponse> simulate(
            @CurrentPlayerId Long playerId,
            @RequestBody StartNpcBattleRequest request
    ) {
        return ApiResponse.ok(battleService.simulateTraining(playerId, request));
    }

    @GetMapping("/history")
    public ApiResponse<List<BattleHistoryResponse>> history(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(battleService.history(playerId));
    }

    @GetMapping("/{roomId}")
    public ApiResponse<BattleRoom> room(@CurrentPlayerId Long playerId, @PathVariable String roomId) {
        return ApiResponse.ok(battleService.getRoom(playerId, roomId));
    }

    @PostMapping("/{roomId}/action")
    public ApiResponse<BattleRoom> useSkill(
            @CurrentPlayerId Long playerId,
            @PathVariable String roomId,
            @RequestBody BattleActionRequest request
    ) {
        return ApiResponse.ok(battleService.useSkill(playerId, roomId, request));
    }

    private Long parseTargetPlayerId(String targetPlayerId) {
        if (targetPlayerId == null || targetPlayerId.isBlank()) {
            throw new BusinessException("挑战对象缺失", "TARGET_PLAYER_ID_REQUIRED");
        }
        try {
            return Long.parseLong(targetPlayerId);
        } catch (NumberFormatException exception) {
            throw new BusinessException("挑战对象格式错误", "TARGET_PLAYER_ID_INVALID");
        }
    }
}
