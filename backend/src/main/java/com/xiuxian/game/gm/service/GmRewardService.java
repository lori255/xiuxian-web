package com.xiuxian.game.gm.service;

import com.xiuxian.game.admin.service.AdminAuditActions;
import com.xiuxian.game.admin.service.AdminAuditService;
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
}
