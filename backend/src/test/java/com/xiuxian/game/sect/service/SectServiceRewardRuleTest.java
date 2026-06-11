package com.xiuxian.game.sect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.cost.model.CostConsumeSummary;
import com.xiuxian.game.cost.service.CostRuleConsumeService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.sect.entity.PlayerSectTask;
import com.xiuxian.game.sect.entity.Sect;
import com.xiuxian.game.sect.entity.SectMember;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.PlayerSectShopPurchaseMapper;
import com.xiuxian.game.sect.mapper.PlayerSectTaskMapper;
import com.xiuxian.game.sect.mapper.SectMapper;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SectServiceRewardRuleTest {

    private SectMemberMapper sectMemberMapper;
    private SectTaskTemplateMapper taskTemplateMapper;
    private PlayerSectTaskMapper playerSectTaskMapper;
    private SectMapper sectMapper;
    private RewardRuleGrantService rewardRuleGrantService;
    private RewardCostRulePreviewService rulePreviewService;
    private CostRuleConsumeService costRuleConsumeService;
    private GoalService goalService;
    private SectService sectService;

    @BeforeEach
    void setUp() {
        sectMapper = mock(SectMapper.class);
        sectMemberMapper = mock(SectMemberMapper.class);
        taskTemplateMapper = mock(SectTaskTemplateMapper.class);
        playerSectTaskMapper = mock(PlayerSectTaskMapper.class);
        rewardRuleGrantService = mock(RewardRuleGrantService.class);
        rulePreviewService = mock(RewardCostRulePreviewService.class);
        costRuleConsumeService = mock(CostRuleConsumeService.class);
        goalService = mock(GoalService.class);
        GameConfigService gameConfigService = mock(GameConfigService.class);

        sectService = new SectService(
                sectMapper,
                sectMemberMapper,
                taskTemplateMapper,
                playerSectTaskMapper,
                mock(PlayerSectShopPurchaseMapper.class),
                mock(SectShopItemMapper.class),
                mock(ItemTemplateMapper.class),
                mock(ItemCatalogSourceService.class),
                mock(com.xiuxian.game.effect.service.ItemEffectExecutionService.class),
                mock(ItemPresentationService.class),
                mock(PlayerMapper.class),
                mock(SkillMapper.class),
                mock(PlayerService.class),
                mock(PlayerItemMapper.class),
                rewardRuleGrantService,
                rulePreviewService,
                goalService,
                mock(RankingService.class),
                mock(RarityService.class),
                new ObjectMapper(),
                mock(RealtimeEventService.class),
                gameConfigService,
                costRuleConsumeService
        );

        when(sectMemberMapper.selectOne(any())).thenReturn(member());
        when(sectMemberMapper.selectById(100L)).thenReturn(member());
        when(sectMapper.selectById(500L)).thenReturn(sect());
        when(taskTemplateMapper.selectOne(any())).thenReturn(task());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(costRuleConsumeService.consumeSectTask(1L, task()))
                .thenReturn(new CostConsumeSummary(List.of("消耗灵石 36")));
        when(rulePreviewService.costPreview(any(), any())).thenReturn(List.of());
        when(rulePreviewService.rewardPreview(any(), any())).thenReturn(List.of());
        when(gameConfigService.requiredPositiveInt("sect.daily_task_limit")).thenReturn(5);
    }

    @Test
    void completeTaskGrantsSectTaskRewardRuleSummary() {
        RewardSummary ruleSummary = new RewardSummary(220, 44, List.of("丹光碎片 x1"), List.of("获得修为 220"));
        when(rewardRuleGrantService.grantSectTask(1L, task())).thenReturn(ruleSummary);

        var response = sectService.completeTask(1L, "SECT_CORE_LIGHT_NOTES");

        assertThat(response.reward()).isSameAs(ruleSummary);
        verify(costRuleConsumeService).consumeSectTask(1L, task());
        verify(rewardRuleGrantService).grantSectTask(1L, task());
        verify(sectMemberMapper).addContribution(100L, 62);
        verify(sectMapper).addFund(500L, 62);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(62), eq("{\"taskCode\":\"SECT_CORE_LIGHT_NOTES\"}"));
    }

    @Test
    void completeTaskReturnsEmptyRewardSummaryWhenNoRewardRuleConfigured() {
        RewardSummary emptySummary = new RewardSummary(0, 0, List.of(), List.of());
        when(rewardRuleGrantService.grantSectTask(1L, task())).thenReturn(emptySummary);

        var response = sectService.completeTask(1L, "SECT_CORE_LIGHT_NOTES");

        assertThat(response.reward().exp()).isZero();
        assertThat(response.reward().spiritStone()).isZero();
        assertThat(response.reward().items()).isEmpty();
        verify(rewardRuleGrantService).grantSectTask(1L, task());
        verify(sectMemberMapper).addContribution(100L, 62);
    }

    private SectMember member() {
        SectMember member = new SectMember();
        member.setId(100L);
        member.setSectId(500L);
        member.setPlayerId(1L);
        member.setRole("MEMBER");
        member.setContribution(100L);
        return member;
    }

    private Sect sect() {
        Sect sect = new Sect();
        sect.setId(500L);
        sect.setName("青云宗");
        sect.setLevel(4);
        sect.setFund(1000L);
        sect.setOwnerPlayerId(1L);
        return sect;
    }

    private SectTaskTemplate task() {
        SectTaskTemplate task = new SectTaskTemplate();
        task.setId(9001L);
        task.setCode("SECT_CORE_LIGHT_NOTES");
        task.setName("护送丹光札记");
        task.setTaskType("SUPPORT");
        task.setContribution(62);
        task.setEnabled(1);
        return task;
    }
}
