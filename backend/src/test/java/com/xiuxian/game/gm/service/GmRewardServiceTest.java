package com.xiuxian.game.gm.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.gm.dto.GmGrantRewardRequest;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.service.RewardGrantExecutor;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GmRewardServiceTest {

    private RewardGrantExecutor rewardGrantExecutor;
    private GmRewardService service;

    @BeforeEach
    void setUp() {
        rewardGrantExecutor = mock(RewardGrantExecutor.class);
        service = new GmRewardService(rewardGrantExecutor, mock(AdminAuditService.class));
    }

    @Test
    void grantRewardRejectsEmptyItemsBeforeExecutor() {
        GmGrantRewardRequest request = new GmGrantRewardRequest(1L, "补偿", List.of());

        assertThatThrownBy(() -> service.grantReward(100L, request, "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("奖励内容不能为空");

        verify(rewardGrantExecutor, never()).grant(any(RewardGrantCommand.class));
    }

    @Test
    void grantRewardRejectsInvalidItemQuantityBeforeExecutor() {
        GmGrantRewardRequest request = new GmGrantRewardRequest(
                1L,
                "补偿",
                List.of(new GmGrantRewardRequest.RewardItem("CURRENCY", "SPIRIT_STONE", 0, null))
        );

        assertThatThrownBy(() -> service.grantReward(100L, request, "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("奖励数量必须大于 0");

        verify(rewardGrantExecutor, never()).grant(any(RewardGrantCommand.class));
    }
}
