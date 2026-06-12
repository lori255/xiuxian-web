package com.xiuxian.game.gm.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xiuxian.game.admin.service.AdminAuditActions;
import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.admin.web.RequestAuditContext;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.gm.dto.*;
import com.xiuxian.game.gm.service.GmAuthService;
import com.xiuxian.game.gm.service.GmAuthService.Permission;
import com.xiuxian.game.gm.service.GmPlayerService;
import com.xiuxian.game.gm.service.GmRewardService;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/gm/players")
public class GmPlayerController {

    private final GmAuthService gmAuthService;
    private final GmPlayerService gmPlayerService;
    private final GmRewardService gmRewardService;
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final AdminAuditService adminAuditService;

    public GmPlayerController(
            GmAuthService gmAuthService,
            GmPlayerService gmPlayerService,
            GmRewardService gmRewardService,
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerItemMapper playerItemMapper,
            AdminAuditService adminAuditService
    ) {
        this.gmAuthService = gmAuthService;
        this.gmPlayerService = gmPlayerService;
        this.gmRewardService = gmRewardService;
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerItemMapper = playerItemMapper;
        this.adminAuditService = adminAuditService;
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

    @PatchMapping("/{playerId}")
    public ApiResponse<Void> updatePlayerProfile(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId,
            @RequestBody UpdatePlayerProfileRequest request,
            HttpServletRequest httpRequest
    ) {
        gmAuthService.require(adminPlayerId, Permission.GM_OP);
        validateProfileRequest(request);
        Player before = playerService.requirePlayer(playerId);
        Player updated = new Player();
        updated.setId(playerId);
        updated.setVersion(before.getVersion());
        if (request.nickname() != null) updated.setNickname(request.nickname());
        if (request.realm() != null) {
            updated.setRealm(request.realm());
            updated.setRealmLevel(request.realmLevel());
        }
        if (request.exp() != null) updated.setExp(request.exp());
        if (request.spiritStone() != null) updated.setSpiritStone(request.spiritStone());
        if (request.hp() != null) updated.setHp(request.hp());
        if (request.mp() != null) updated.setMp(request.mp());
        if (request.attack() != null) updated.setAttack(request.attack());
        if (request.defense() != null) updated.setDefense(request.defense());
        int affected = playerMapper.updateById(updated);
        if (affected != 1) {
            throw new BusinessException("玩家资料更新失败");
        }
        Player after = playerService.requirePlayer(playerId);
        adminAuditService.logSuccess(adminPlayerId, AdminAuditActions.UPDATE_PLAYER_PROFILE,
                "player", String.valueOf(playerId), null, request.reason(), before, after,
                RequestAuditContext.clientIp(httpRequest), RequestAuditContext.userAgent(httpRequest));
        return ApiResponse.ok(null);
    }

    private void validateProfileRequest(UpdatePlayerProfileRequest request) {
        if (request == null) {
            throw new BusinessException("玩家资料修改请求不能为空");
        }
        if (negative(request.realmLevel())
                || negative(request.exp())
                || negative(request.spiritStone())
                || negative(request.hp())
                || negative(request.mp())
                || negative(request.attack())
                || negative(request.defense())) {
            throw new BusinessException("玩家数值不能为负");
        }
        if (request.realm() != null && request.realmLevel() == null) {
            throw new BusinessException("修改境界时必须提供境界等级");
        }
    }

    private boolean negative(Number value) {
        return value != null && value.longValue() < 0;
    }

    @PostMapping("/{playerId}/deduct")
    public ApiResponse<DeductResourceResponse> deductResource(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId,
            @RequestBody DeductResourceRequest request,
            HttpServletRequest httpRequest
    ) {
        gmAuthService.require(adminPlayerId, Permission.GM_OP);
        validateDeductRequest(request);
        Player before = playerService.requirePlayer(playerId);
        String deductedDesc;
        if ("SPIRIT_STONE".equals(request.targetCode())) {
            int affected = playerMapper.spendSpiritStone(playerId, request.quantity());
            if (affected != 1) throw new BusinessException("灵石不足或玩家不存在");
            deductedDesc = "扣除灵石 " + request.quantity();
        } else if ("ITEM".equals(request.targetType())) {
            Long itemTemplateId = parseItemTemplateId(request.targetCode());
            PlayerItem item = playerItemMapper.selectOne(
                    new LambdaQueryWrapper<PlayerItem>()
                            .eq(PlayerItem::getPlayerId, playerId)
                            .eq(PlayerItem::getItemTemplateId, itemTemplateId)
            );
            if (item == null || item.getQuantity() < request.quantity()) {
                throw new BusinessException("物品不足");
            }
            int affected = playerItemMapper.decrementQuantity(item.getId(), playerId, request.quantity());
            if (affected != 1) throw new BusinessException("扣除失败");
            deductedDesc = "扣除物品 ID " + request.targetCode() + " x" + request.quantity();
        } else {
            throw new BusinessException("不支持的目标类型");
        }
        Player after = playerService.requirePlayer(playerId);
        adminAuditService.logSuccess(adminPlayerId, AdminAuditActions.DEDUCT_RESOURCE,
                "player", String.valueOf(playerId), null, request.reason() + " | " + deductedDesc, before, after,
                RequestAuditContext.clientIp(httpRequest), RequestAuditContext.userAgent(httpRequest));
        return ApiResponse.ok(new DeductResourceResponse(deductedDesc));
    }

    private void validateDeductRequest(DeductResourceRequest request) {
        if (request == null) {
            throw new BusinessException("扣除请求不能为空");
        }
        if (request.quantity() <= 0) {
            throw new BusinessException("扣除数量必须大于 0");
        }
        if ((request.targetType() == null || request.targetType().isBlank())
                && (request.targetCode() == null || request.targetCode().isBlank())) {
            throw new BusinessException("扣除目标不能为空");
        }
    }

    private Long parseItemTemplateId(String targetCode) {
        try {
            return Long.parseLong(targetCode);
        } catch (NumberFormatException exception) {
            throw new BusinessException("物品 ID 不正确");
        }
    }

    @PostMapping("/{playerId}/clear-cultivation")
    public ApiResponse<ClearCultivationResponse> clearCultivation(
            @CurrentPlayerId Long adminPlayerId,
            @PathVariable Long playerId,
            HttpServletRequest httpRequest
    ) {
        gmAuthService.require(adminPlayerId, Permission.GM_OP);
        Player player = playerService.requirePlayer(playerId);
        if (!"CULTIVATING".equals(player.getCultivationStatus()) && !"RESTING".equals(player.getCultivationStatus())) {
            return ApiResponse.ok(new ClearCultivationResponse("玩家未在闭关/打坐"));
        }
        playerMapper.update(null, new LambdaUpdateWrapper<Player>()
                .eq(Player::getId, playerId)
                .set(Player::getCultivationStatus, "IDLE")
                .set(Player::getCultivationStartedAt, null));
        Player after = playerService.requirePlayer(playerId);
        adminAuditService.logSuccess(adminPlayerId, AdminAuditActions.CLEAR_CULTIVATION,
                "player", String.valueOf(playerId), null, "强制清除闭关/打坐状态", player, after,
                RequestAuditContext.clientIp(httpRequest), RequestAuditContext.userAgent(httpRequest));
        return ApiResponse.ok(new ClearCultivationResponse("已清除闭关/打坐状态"));
    }
}
