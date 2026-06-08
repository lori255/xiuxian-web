package com.xiuxian.game.exploration.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.exploration.dto.EventChainChoiceRequest;
import com.xiuxian.game.exploration.dto.EventChainResponse;
import com.xiuxian.game.exploration.dto.EventChainStartRequest;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.dto.SecretRealmResponse;
import com.xiuxian.game.exploration.dto.SecretRealmStartRequest;
import com.xiuxian.game.exploration.service.EventChainService;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.exploration.service.SecretRealmService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 探索相关入口。随机探索事件已融入探幽（见 WorldController /api/world/delve/*），
 * 本控制器仅保留事件链、秘境与情报记录三类仍在使用的能力。
 */
@RestController
@RequestMapping("/api/explore")
public class ExplorationController {

    private final EventChainService eventChainService;
    private final SecretRealmService secretRealmService;
    private final PlayerIntelService playerIntelService;

    public ExplorationController(
            EventChainService eventChainService,
            SecretRealmService secretRealmService,
            PlayerIntelService playerIntelService
    ) {
        this.eventChainService = eventChainService;
        this.secretRealmService = secretRealmService;
        this.playerIntelService = playerIntelService;
    }

    @GetMapping("/intel-records")
    public ApiResponse<List<PlayerIntelResponse>> intelRecords(@CurrentPlayerId Long playerId, @RequestParam(defaultValue = "8") int limit) {
        return ApiResponse.ok(playerIntelService.recent(playerId, limit));
    }

    @GetMapping("/chains")
    public ApiResponse<List<EventChainResponse>> chains(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(eventChainService.active(playerId));
    }

    @PostMapping("/chains/start")
    public ApiResponse<EventChainResponse> startChain(@CurrentPlayerId Long playerId, @RequestBody(required = false) EventChainStartRequest request) {
        return ApiResponse.ok(eventChainService.start(
                playerId,
                request == null ? null : request.chainCode()
        ));
    }

    @PostMapping("/chains/choose")
    public ApiResponse<EventChainResponse> chooseChain(@CurrentPlayerId Long playerId, @RequestBody EventChainChoiceRequest request) {
        return ApiResponse.ok(eventChainService.choose(playerId, request.chainId(), request.choiceCode(), request.expectedStep()));
    }

    @GetMapping("/secret-realm")
    public ApiResponse<SecretRealmResponse> secretRealm(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(secretRealmService.active(playerId));
    }

    @PostMapping("/secret-realm/start")
    public ApiResponse<SecretRealmResponse> startSecretRealm(@CurrentPlayerId Long playerId, @RequestBody(required = false) SecretRealmStartRequest request) {
        return ApiResponse.ok(secretRealmService.start(playerId, request == null ? null : request.realmCode()));
    }

    @PostMapping("/secret-realm/advance")
    public ApiResponse<SecretRealmResponse> advanceSecretRealm(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(secretRealmService.advance(playerId));
    }

    @PostMapping("/secret-realm/retreat")
    public ApiResponse<SecretRealmResponse> retreatSecretRealm(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(secretRealmService.retreat(playerId));
    }

    @PostMapping("/secret-realm/claim")
    public ApiResponse<SecretRealmResponse> claimSecretRealm(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(secretRealmService.claim(playerId));
    }
}
