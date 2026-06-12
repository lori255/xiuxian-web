package com.xiuxian.game.gm.service;

import com.xiuxian.game.admin.service.AdminAuditActions;
import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.gm.dto.GmGrantRewardRequest;
import com.xiuxian.game.gm.dto.GmGrantRewardResponse;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.reward.service.RewardGrantExecutor;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GmRewardService {

    private final RewardGrantExecutor rewardGrantExecutor;
    private final AdminAuditService auditService;

    public GmRewardService(RewardGrantExecutor rewardGrantExecutor, AdminAuditService auditService) {
        this.rewardGrantExecutor = rewardGrantExecutor;
        this.auditService = auditService;
    }

    @Transactional
    public GmGrantRewardResponse grantReward(Long adminUserId, GmGrantRewardRequest request, String ip, String userAgent) {
        validateRequest(request);
        List<RewardGrantTargetCommand> targets = request.items().stream()
                .map(item -> new RewardGrantTargetCommand(
                        null, null, null,
                        item.targetType(),
                        null,
                        item.targetCode(),
                        item.quantity(),
                        item.bindType(),
                        null, null, null
                ))
                .toList();

        RewardGrantCommand command = new RewardGrantCommand(
                request.playerId(),
                "GM_GRANT",
                String.valueOf(adminUserId),
                request.reason(),
                targets
        );

        try {
            RewardSummary summary = rewardGrantExecutor.grant(command);
            auditService.logSuccess(
                    adminUserId,
                    AdminAuditActions.GRANT_REWARD,
                    AdminAuditActions.TARGET_PLAYER,
                    String.valueOf(request.playerId()),
                    null,
                    request.reason(),
                    request,
                    summary,
                    ip,
                    userAgent
            );
            return new GmGrantRewardResponse(
                    true,
                    "发奖成功",
                    summary.exp(),
                    summary.spiritStone(),
                    summary.messages()
            );
        } catch (RuntimeException e) {
            auditService.logFailure(
                    adminUserId,
                    AdminAuditActions.GRANT_REWARD,
                    AdminAuditActions.TARGET_PLAYER,
                    String.valueOf(request.playerId()),
                    null,
                    request.reason(),
                    e.getMessage(),
                    ip,
                    userAgent
            );
            throw e;
        }
    }

    private void validateRequest(GmGrantRewardRequest request) {
        if (request == null) {
            throw new BusinessException("发奖请求不能为空", "GM_REWARD_REQUEST_INVALID");
        }
        if (request.playerId() == null) {
            throw new BusinessException("玩家 ID 不能为空", "GM_REWARD_PLAYER_REQUIRED");
        }
        if (request.reason() == null || request.reason().isBlank()) {
            throw new BusinessException("发奖原因不能为空", "GM_REWARD_REASON_REQUIRED");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new BusinessException("奖励内容不能为空", "GM_REWARD_ITEMS_REQUIRED");
        }
        for (GmGrantRewardRequest.RewardItem item : request.items()) {
            if (item == null) {
                throw new BusinessException("奖励条目不能为空", "GM_REWARD_ITEM_INVALID");
            }
            if (item.targetType() == null || item.targetType().isBlank()) {
                throw new BusinessException("奖励目标类型不能为空", "GM_REWARD_TARGET_TYPE_REQUIRED");
            }
            if (item.targetCode() == null || item.targetCode().isBlank()) {
                throw new BusinessException("奖励目标代码不能为空", "GM_REWARD_TARGET_CODE_REQUIRED");
            }
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new BusinessException("奖励数量必须大于 0", "GM_REWARD_QUANTITY_INVALID");
            }
        }
    }
}
