package com.xiuxian.game.progression.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.dto.ClaimTaskResponse;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.progression.entity.PlayerDailyTask;
import com.xiuxian.game.progression.mapper.DailyTaskTemplateMapper;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.mapper.PlayerDailyTaskMapper;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class GoalServiceRewardRuleTest {

    private static final long PLAYER_ID = 42L;
    private static final String TASK_CODE = "DAILY_EXPLORE_1";

    private DailyTaskTemplateMapper taskTemplateMapper;
    private PlayerDailyTaskMapper playerDailyTaskMapper;
    private RewardRuleGrantService rewardRuleGrantService;
    private GoalService goalService;

    @BeforeEach
    void setUp() {
        taskTemplateMapper = mock(DailyTaskTemplateMapper.class);
        playerDailyTaskMapper = mock(PlayerDailyTaskMapper.class);
        rewardRuleGrantService = mock(RewardRuleGrantService.class);
        PlayerService playerService = mock(PlayerService.class);
        WorldService worldService = mock(WorldService.class);
        goalService = new GoalService(
                playerService,
                taskTemplateMapper,
                playerDailyTaskMapper,
                mock(PlayerActionLogMapper.class),
                rewardRuleGrantService,
                mock(RewardCostRulePreviewService.class),
                mock(PlayerItemMapper.class),
                mock(ItemTemplateMapper.class),
                worldService,
                mock(AchievementService.class),
                mock(RealtimeEventService.class),
                new ObjectMapper()
        );
        when(worldService.today()).thenReturn(worldState());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
    }

    @Test
    void claimReturnsRewardRuleGrantSummary() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = completedTask();
        RewardSummary ruleSummary = new RewardSummary(80, 20, List.of("小还丹 x1"), List.of("获得修为 80"));
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task, task);
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);
        when(playerDailyTaskMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(rewardRuleGrantService.grantDailyTask(PLAYER_ID, template)).thenReturn(ruleSummary);

        ClaimTaskResponse response = goalService.claim(PLAYER_ID, TASK_CODE);

        assertThat(response.reward()).isSameAs(ruleSummary);
        verify(rewardRuleGrantService).grantDailyTask(PLAYER_ID, template);
    }

    @Test
    void claimReturnsEmptySummaryWhenNoRewardRuleExists() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = completedTask();
        RewardSummary emptySummary = new RewardSummary(0L, 0L, List.of(), List.of());
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task, task);
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);
        when(playerDailyTaskMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(rewardRuleGrantService.grantDailyTask(PLAYER_ID, template)).thenReturn(emptySummary);

        ClaimTaskResponse response = goalService.claim(PLAYER_ID, TASK_CODE);

        assertThat(response.reward()).isSameAs(emptySummary);
        assertThat(response.reward().exp()).isZero();
        assertThat(response.reward().spiritStone()).isZero();
        assertThat(response.reward().items()).isEmpty();
        assertThat(response.task().claimed()).isTrue();
        verify(rewardRuleGrantService).grantDailyTask(PLAYER_ID, template);
    }

    private DailyTaskTemplate template() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5001L);
        template.setCode(TASK_CODE);
        template.setName("完成一次区域探索");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("QI_REFINING");
        template.setEnabled(1);
        return template;
    }

    private PlayerDailyTask completedTask() {
        PlayerDailyTask task = new PlayerDailyTask();
        task.setId(9001L);
        task.setPlayerId(PLAYER_ID);
        task.setTaskCode(TASK_CODE);
        task.setTaskDate(LocalDate.now());
        task.setProgress(1);
        task.setClaimed(0);
        return task;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        return player;
    }

    private WorldStateResponse worldState() {
        return new WorldStateResponse(
                LocalDate.now(),
                "AURA_TIDE",
                "灵气潮汐",
                "天地灵气顺行。",
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                LocalDateTime.now()
        );
    }
}
