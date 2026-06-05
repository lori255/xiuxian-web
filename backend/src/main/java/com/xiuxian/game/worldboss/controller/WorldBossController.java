package com.xiuxian.game.worldboss.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.worldboss.dto.WorldBossBattleResponse;
import com.xiuxian.game.worldboss.dto.WorldBossClaimResponse;
import com.xiuxian.game.worldboss.dto.WorldBossCurrentResponse;
import com.xiuxian.game.worldboss.service.WorldBossService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/world-boss")
public class WorldBossController {

    private final WorldBossService worldBossService;
    private final BattleService battleService;

    public WorldBossController(WorldBossService worldBossService, BattleService battleService) {
        this.worldBossService = worldBossService;
        this.battleService = battleService;
    }

    @GetMapping("/current")
    public ApiResponse<WorldBossCurrentResponse> current(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(worldBossService.current(playerId));
    }

    @PostMapping("/{spawnId}/battle")
    public ApiResponse<WorldBossBattleResponse> battle(@CurrentPlayerId Long playerId, @PathVariable Long spawnId) {
        WorldBossService.BattleStartSpec spec = worldBossService.prepareBattleStart(playerId, spawnId);
        BattleRoom room = battleService.startWorldBossBattle(playerId,
                new StartNpcBattleRequest(spec.npcTemplateId(), "WORLD_BOSS", String.valueOf(spec.spawnId()), spec.sourceName()),
                spec);
        WorldBossCurrentResponse boss = worldBossService.current(playerId);
        return ApiResponse.ok(new WorldBossBattleResponse(room, boss, "若 Boss 在战斗中被其他修士击退，只有击退前已经登记的有效伤害会计入贡献。"));
    }

    @PostMapping("/{spawnId}/claim")
    public ApiResponse<WorldBossClaimResponse> claim(@CurrentPlayerId Long playerId, @PathVariable Long spawnId) {
        return ApiResponse.ok(worldBossService.claim(playerId, spawnId));
    }
}
