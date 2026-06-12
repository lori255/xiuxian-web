package com.xiuxian.game.gm.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xiuxian.game.admin.web.RequestAuditContext;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.gm.dto.*;
import com.xiuxian.game.gm.service.GmAuthService;
import com.xiuxian.game.gm.service.GmAuthService.Permission;
import com.xiuxian.game.gm.service.GmPlayerService;
import com.xiuxian.game.gm.service.GmRewardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/gm/players")
public class GmPlayerController {

    private final GmAuthService gmAuthService;
    private final GmPlayerService gmPlayerService;
    private final GmRewardService gmRewardService;

    public GmPlayerController(
            GmAuthService gmAuthService,
            GmPlayerService gmPlayerService,
            GmRewardService gmRewardService
    ) {
        this.gmAuthService = gmAuthService;
        this.gmPlayerService = gmPlayerService;
        this.gmRewardService = gmRewardService;
    }

    @GetMapping
    public ApiResponse<IPage<PlayerListResponse>> listPlayers(
            @CurrentPlayerId Long adminPlayerId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String realm,
            @RequestParam(required = false) String banStatus
    ) {
        gmAuthService.require(adminPlayerId, Permission.VIEW);
        return ApiResponse.ok(gmPlayerService.listPlayers(page, size, keyword, realm, banStatus));
    }

    @GetMapping("/{playerId}")
    public ApiResponse<PlayerDetailResponse> getPlayerDetail(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId
    ) {
        gmAuthService.require(adminPlayerId, Permission.VIEW);
        return ApiResponse.ok(gmPlayerService.getPlayerDetail(playerId));
    }

    @PostMapping("/{playerId}/grant-reward")
    public ApiResponse<GmGrantRewardResponse> grantReward(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId,
            @Valid @RequestBody GmGrantRewardRequest request,
            HttpServletRequest httpRequest
    ) {
        gmAuthService.require(adminPlayerId, Permission.GM_OP);
        if (!playerId.equals(request.playerId())) {
            return ApiResponse.fail("路径中的玩家 ID 与请求体不一致");
        }
        return ApiResponse.ok(gmRewardService.grantReward(
                adminPlayerId, request,
                RequestAuditContext.clientIp(httpRequest),
                RequestAuditContext.userAgent(httpRequest)));
    }

    @PostMapping("/{playerId}/ban")
    public ApiResponse<Void> banPlayer(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId,
            @Valid @RequestBody PlayerBanRequest request,
            HttpServletRequest httpRequest
    ) {
        gmAuthService.require(adminPlayerId, Permission.GM_OP);
        gmPlayerService.banPlayer(playerId, adminPlayerId, request,
                RequestAuditContext.clientIp(httpRequest),
                RequestAuditContext.userAgent(httpRequest));
        return ApiResponse.ok(null);
    }

    @PostMapping("/{playerId}/unban")
    public ApiResponse<Void> unbanPlayer(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId,
            HttpServletRequest httpRequest
    ) {
        gmAuthService.require(adminPlayerId, Permission.GM_OP);
        gmPlayerService.unbanPlayer(playerId, adminPlayerId,
                RequestAuditContext.clientIp(httpRequest),
                RequestAuditContext.userAgent(httpRequest));
        return ApiResponse.ok(null);
    }
}
