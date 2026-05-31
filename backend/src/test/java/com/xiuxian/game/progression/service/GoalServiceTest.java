package com.xiuxian.game.progression.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.dto.ClaimTaskResponse;
import com.xiuxian.game.progression.dto.RecommendationResponse;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.entity.PlayerDailyTask;
import com.xiuxian.game.progression.mapper.DailyTaskTemplateMapper;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.mapper.PlayerDailyTaskMapper;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class GoalServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final String TASK_CODE = "DAILY_EXPLORE_1";

    private DailyTaskTemplateMapper taskTemplateMapper;
    private PlayerDailyTaskMapper playerDailyTaskMapper;
    private PlayerActionLogMapper actionLogMapper;
    private RewardService rewardService;
    private WorldService worldService;
    private PlayerService playerService;
    private GoalService goalService;

    @BeforeEach
    void setUp() {
        taskTemplateMapper = mock(DailyTaskTemplateMapper.class);
        playerDailyTaskMapper = mock(PlayerDailyTaskMapper.class);
        actionLogMapper = mock(PlayerActionLogMapper.class);
        rewardService = mock(RewardService.class);
        worldService = mock(WorldService.class);
        playerService = mock(PlayerService.class);
        goalService = new GoalService(
                playerService,
                taskTemplateMapper,
                playerDailyTaskMapper,
                actionLogMapper,
                rewardService,
                mock(InventoryService.class),
                worldService,
                mock(AchievementService.class),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class)
        );
        when(worldService.today()).thenReturn(new WorldStateResponse(
                LocalDate.now(),
                "AURA_TIDE",
                "灵气潮汐",
                "天地灵气顺行，闭关收益提升。",
                BigDecimal.valueOf(1.12),
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                LocalDateTime.now()
        ));
    }

    @Test
    void claimGrantsRewardOnlyAfterConditionalClaimUpdateSucceeds() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = completedTask(0);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task, task);
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);
        when(playerDailyTaskMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(rewardService.grant(PLAYER_ID, template.getRewardJson(), "DAILY_TASK", TASK_CODE))
                .thenReturn(new RewardSummary(80, 20, List.of(), List.of("获得修为 80")));

        ClaimTaskResponse response = goalService.claim(PLAYER_ID, TASK_CODE);

        assertThat(response.task().claimed()).isTrue();
        verify(playerDailyTaskMapper).update(isNull(), any(UpdateWrapper.class));
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "DAILY_TASK", TASK_CODE);
    }

    @Test
    void claimDoesNotGrantRewardWhenConditionalClaimUpdateLosesRace() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = completedTask(0);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task, task);
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);
        when(playerDailyTaskMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(0);

        assertThatThrownBy(() -> goalService.claim(PLAYER_ID, TASK_CODE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("奖励已领取");

        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("DAILY_TASK"), eq(TASK_CODE));
    }

    @Test
    void recordActionUsesAtomicProgressIncrementForMatchingTask() {
        DailyTaskTemplate template = template();
        template.setTargetCount(3);
        PlayerDailyTask task = task(1, 0);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 2, "{\"event\":\"x\"}");

        verify(actionLogMapper).insert(any(PlayerActionLog.class));
        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                TASK_CODE,
                LocalDate.now(),
                2,
                3
        );
        verify(playerDailyTaskMapper, never()).updateById(any(PlayerDailyTask.class));
    }

    @Test
    void recordActionDoesNotIncrementCompletedTask() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = task(1, 0);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"x\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());
        verify(playerDailyTaskMapper, never()).updateById(any(PlayerDailyTask.class));
    }

    @Test
    void exploreRecommendationPointsToWorldMap() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = task(0, 0);
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setExp(0L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(100L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.route()).isEqualTo("/world");
        assertThat(response.title()).isEqualTo("前往当前地块");
    }

    private DailyTaskTemplate template() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5001L);
        template.setCode(TASK_CODE);
        template.setName("完成一次区域探索");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRewardJson("{\"exp\":80,\"spiritStone\":20}");
        template.setEnabled(1);
        return template;
    }

    private PlayerDailyTask completedTask(int claimed) {
        return task(1, claimed);
    }

    private PlayerDailyTask task(int progress, int claimed) {
        PlayerDailyTask task = new PlayerDailyTask();
        task.setId(9001L);
        task.setPlayerId(PLAYER_ID);
        task.setTaskCode(TASK_CODE);
        task.setProgress(progress);
        task.setClaimed(claimed);
        task.setTaskDate(LocalDate.now());
        return task;
    }
}
