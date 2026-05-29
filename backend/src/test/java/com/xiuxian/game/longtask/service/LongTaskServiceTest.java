package com.xiuxian.game.longtask.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.facility.service.FacilityService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.longtask.dto.LongTaskActionResponse;
import com.xiuxian.game.longtask.dto.LongTaskListResponse;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import com.xiuxian.game.longtask.mapper.LongTaskTemplateMapper;
import com.xiuxian.game.longtask.mapper.PlayerLongTaskMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class LongTaskServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long TASK_ID = 99L;
    private static final String TEMPLATE_CODE = "DEEP_CULTIVATION_2H";

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private LongTaskTemplateMapper templateMapper;
    private PlayerLongTaskMapper playerLongTaskMapper;
    private RewardService rewardService;
    private FacilityService facilityService;
    private LongTaskService longTaskService;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        templateMapper = mock(LongTaskTemplateMapper.class);
        playerLongTaskMapper = mock(PlayerLongTaskMapper.class);
        rewardService = mock(RewardService.class);
        facilityService = mock(FacilityService.class);
        longTaskService = new LongTaskService(
                playerService,
                playerMapper,
                templateMapper,
                playerLongTaskMapper,
                rewardService,
                new LongTaskCostParser(new com.fasterxml.jackson.databind.ObjectMapper()),
                facilityService,
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class)
        );
        Player player = player();
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.toProfile(player)).thenReturn(null);
        when(facilityService.hasTaskAccess(PLAYER_ID, TEMPLATE_CODE)).thenReturn(true);
    }

    @Test
    void startConsumesCostAndCreatesRunningTaskWhenSlotAvailable() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerLongTaskMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 20L)).thenReturn(1);

        LongTaskActionResponse response = longTaskService.start(PLAYER_ID, TEMPLATE_CODE);

        assertThat(response.task().status()).isEqualTo("RUNNING");
        assertThat(response.task().templateCode()).isEqualTo(TEMPLATE_CODE);
        verify(playerService).requireNotInCultivation(PLAYER_ID);
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 20L);
        verify(playerLongTaskMapper).insert(any(PlayerLongTask.class));
    }

    @Test
    void startRejectsOccupiedSlotBeforeChargingCost() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerLongTaskMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        assertThatThrownBy(() -> longTaskService.start(PLAYER_ID, TEMPLATE_CODE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该槽位已有长期任务进行中");

        verify(playerMapper, never()).spendSpiritStone(eq(PLAYER_ID), anyLong());
        verify(playerLongTaskMapper, never()).insert(any(PlayerLongTask.class));
    }

    @Test
    void claimGrantsRewardOnlyAfterConditionalUpdateSucceeds() {
        PlayerLongTask task = task(LocalDateTime.now().minusMinutes(1), "RUNNING");
        PlayerLongTask claimed = task(LocalDateTime.now().minusMinutes(1), "CLAIMED");
        claimed.setClaimedAt(LocalDateTime.now());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(task, claimed);
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerLongTaskMapper.markClaimed(eq(TASK_ID), eq(PLAYER_ID), any(LocalDateTime.class))).thenReturn(1);
        when(rewardService.grant(PLAYER_ID, task.getRewardJson(), "LONG_TASK", String.valueOf(TASK_ID)))
                .thenReturn(new RewardSummary(260, 20, List.of(), List.of("获得修为 260")));

        LongTaskActionResponse response = longTaskService.claim(PLAYER_ID, TASK_ID);

        assertThat(response.task().status()).isEqualTo("CLAIMED");
        verify(rewardService).grant(PLAYER_ID, task.getRewardJson(), "LONG_TASK", String.valueOf(TASK_ID));
    }

    @Test
    void claimDoesNotGrantRewardWhenTaskIsNotFinished() {
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(task(LocalDateTime.now().plusMinutes(5), "RUNNING"));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());

        assertThatThrownBy(() -> longTaskService.claim(PLAYER_ID, TASK_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("长期任务尚未完成");

        verify(playerLongTaskMapper, never()).markClaimed(eq(TASK_ID), eq(PLAYER_ID), any(LocalDateTime.class));
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("LONG_TASK"), eq(String.valueOf(TASK_ID)));
    }

    @Test
    void claimDoesNotGrantRewardWhenConditionalUpdateLosesRace() {
        PlayerLongTask task = task(LocalDateTime.now().minusMinutes(1), "RUNNING");
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(task);
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerLongTaskMapper.markClaimed(eq(TASK_ID), eq(PLAYER_ID), any(LocalDateTime.class))).thenReturn(0);

        assertThatThrownBy(() -> longTaskService.claim(PLAYER_ID, TASK_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("长期任务奖励已领取或状态变化");

        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("LONG_TASK"), eq(String.valueOf(TASK_ID)));
    }

    @Test
    void listReportsReadyOnlyWhenRunningTaskHasFinished() {
        PlayerLongTask running = task(LocalDateTime.now().plusMinutes(5), "RUNNING");
        PlayerLongTask ready = task(LocalDateTime.now().minusMinutes(1), "RUNNING");
        ready.setId(TASK_ID + 1);
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));
        when(playerLongTaskMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(running, ready));

        LongTaskListResponse response = longTaskService.list(PLAYER_ID);

        assertThat(response.tasks())
                .extracting(task -> task.id() + ":" + task.status())
                .containsExactly(String.valueOf(TASK_ID) + ":RUNNING", String.valueOf(TASK_ID + 1) + ":READY");
        assertThat(response.tasks().get(0).remainingSeconds()).isPositive();
        assertThat(response.tasks().get(1).remainingSeconds()).isZero();
    }

    private LongTaskTemplate template() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10001L);
        template.setCode(TEMPLATE_CODE);
        template.setName("深度闭关");
        template.setTaskType("CULTIVATION");
        template.setDurationMinutes(120);
        template.setCostJson("{\"spiritStone\":20}");
        template.setRewardJson("{\"exp\":260,\"spiritStone\":20}");
        template.setSlotType("CULTIVATION");
        template.setEnabled(1);
        return template;
    }

    private PlayerLongTask task(LocalDateTime finishAt, String status) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(TASK_ID);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode(TEMPLATE_CODE);
        task.setStatus(status);
        task.setSlotType("CULTIVATION");
        task.setCostJson("{\"spiritStone\":20}");
        task.setRewardJson("{\"exp\":260,\"spiritStone\":20}");
        task.setStartedAt(finishAt.minusMinutes(120));
        task.setFinishAt(finishAt);
        return task;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("测试修士");
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setDeleted(0);
        return player;
    }
}
