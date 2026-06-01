package com.xiuxian.game.exploration.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.dto.EventChainChoiceRequest;
import com.xiuxian.game.exploration.dto.EventChainResponse;
import com.xiuxian.game.exploration.dto.EventChainStartRequest;
import com.xiuxian.game.exploration.dto.ExploreEventResponse;
import com.xiuxian.game.exploration.dto.ExploreIntelRequest;
import com.xiuxian.game.exploration.dto.ExploreIntelResponse;
import com.xiuxian.game.exploration.dto.ExploreRequest;
import com.xiuxian.game.exploration.dto.ExploreResolveResponse;
import com.xiuxian.game.exploration.dto.ExploreStatusResponse;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.dto.ResolveExploreRequest;
import com.xiuxian.game.exploration.dto.SecretRealmResponse;
import com.xiuxian.game.exploration.dto.SecretRealmStartRequest;
import com.xiuxian.game.exploration.service.EventChainService;
import com.xiuxian.game.exploration.service.ExplorationService;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.exploration.service.SecretRealmService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/explore")
public class ExplorationController {

    private final ExplorationService explorationService;
    private final EventChainService eventChainService;
    private final SecretRealmService secretRealmService;
    private final PlayerIntelService playerIntelService;

    public ExplorationController(
            ExplorationService explorationService,
            EventChainService eventChainService,
            SecretRealmService secretRealmService,
            PlayerIntelService playerIntelService
    ) {
        this.explorationService = explorationService;
        this.eventChainService = eventChainService;
        this.secretRealmService = secretRealmService;
        this.playerIntelService = playerIntelService;
    }

    @GetMapping("/status")
    public ApiResponse<ExploreStatusResponse> status(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(explorationService.status(playerId));
    }

    @PostMapping("/start")
    public ApiResponse<ExploreEventResponse> start(@CurrentPlayerId Long playerId, @RequestBody(required = false) ExploreRequest request) {
        Long regionId = request == null ? null : request.regionId();
        return ApiResponse.ok(explorationService.start(
                playerId,
                regionId,
                request == null ? null : request.supplyCodes(),
                request == null ? null : request.eventCode()
        ));
    }

    @PostMapping("/intel")
    public ApiResponse<ExploreIntelResponse> intel(@CurrentPlayerId Long playerId, @RequestBody ExploreIntelRequest request) {
        return ApiResponse.ok(explorationService.buyIntel(playerId, request.regionId()));
    }

    @GetMapping("/intel-records")
    public ApiResponse<List<PlayerIntelResponse>> intelRecords(@CurrentPlayerId Long playerId, @RequestParam(defaultValue = "8") int limit) {
        return ApiResponse.ok(playerIntelService.recent(playerId, limit));
    }

    @PostMapping("/resolve")
    public ApiResponse<ExploreResolveResponse> resolve(@CurrentPlayerId Long playerId, @RequestBody ResolveExploreRequest request) {
        return ApiResponse.ok(explorationService.resolve(playerId, parseSessionId(request.sessionId()), request.choiceCode()));
    }

    private Long parseSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new BusinessException("探索会话缺失", "EXPLORE_SESSION_ID_REQUIRED");
        }
        try {
            return Long.parseLong(sessionId);
        } catch (NumberFormatException exception) {
            throw new BusinessException("探索会话格式错误", "EXPLORE_SESSION_ID_INVALID");
        }
    }

    @GetMapping("/chains")
    public ApiResponse<List<EventChainResponse>> chains(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(eventChainService.active(playerId));
    }

    @PostMapping("/chains/start")
    public ApiResponse<EventChainResponse> startChain(@CurrentPlayerId Long playerId, @RequestBody(required = false) EventChainStartRequest request) {
        return ApiResponse.ok(eventChainService.start(
                playerId,
                request == null ? null : request.tileId(),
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
