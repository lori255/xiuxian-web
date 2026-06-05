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
import com.xiuxian.game.progression.service.GoalService;
import java.time.LocalDateTime;
import java.util.List;
import org.mockito.ArgumentCaptor;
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
    private GoalService goalService;
    private LongTaskService longTaskService;
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        templateMapper = mock(LongTaskTemplateMapper.class);
        playerLongTaskMapper = mock(PlayerLongTaskMapper.class);
        rewardService = mock(RewardService.class);
        facilityService = mock(FacilityService.class);
        goalService = mock(GoalService.class);
        objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
        longTaskService = new LongTaskService(
                playerService,
                playerMapper,
                templateMapper,
                playerLongTaskMapper,
                rewardService,
                new LongTaskCostParser(objectMapper),
                objectMapper,
                facilityService,
                goalService,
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
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 20L);
        verify(playerLongTaskMapper).insert(any(PlayerLongTask.class));
    }

    @Test
    void startExpeditionUsesExistingTemplateAsLowestTierAndScalesInstanceReward() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordBlankTemperingTemplate());
        when(playerLongTaskMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 192L)).thenReturn(1);
        when(facilityService.hasTaskAccess(PLAYER_ID, "MINE_SWORD_BLANK_TEMPERING_150M")).thenReturn(true);

        LongTaskActionResponse response = longTaskService.start(PLAYER_ID, "MINE_SWORD_BLANK_TEMPERING_150M", "EXPEDITION");

        ArgumentCaptor<PlayerLongTask> captor = ArgumentCaptor.forClass(PlayerLongTask.class);
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 192L);
        verify(playerLongTaskMapper).insert(captor.capture());
        PlayerLongTask inserted = captor.getValue();
        assertThat(inserted.getDurationTier()).isEqualTo("EXPEDITION");
        assertThat(inserted.getCostJson()).isEqualTo("{\"spiritStone\":192}");
        assertThat(inserted.getRewardJson()).isEqualTo("{\"exp\":1035,\"spiritStone\":110,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":5}]}");
        assertThat(inserted.getFinishAt()).isEqualTo(inserted.getStartedAt().plusMinutes(600));
        assertThat(response.task().durationTier()).isEqualTo("EXPEDITION");
        assertThat(response.messages()).containsExactly("已开始剑坯温养（远行）");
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
        verify(goalService).recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"DEEP_CULTIVATION_2H\"}");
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
        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("LONG_TASK"), eq(1), any());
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
        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("LONG_TASK"), eq(1), any());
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

    @Test
    void listMarksAshVaultAftermathTasksAvailableOnlyThroughFacilities() {
        LongTaskTemplate stillness = ashStillnessTemplate();
        LongTaskTemplate bellTuning = ashBellTuningTemplate();
        LongTaskTemplate swordBlankTempering = mineSwordBlankTemperingTemplate();
        LongTaskTemplate dossierProofing = mineSwordDossierProofingTemplate();
        LongTaskTemplate sigilReview = mineSwordDossierSigilReviewTemplate();
        LongTaskTemplate coreTempering = coreLightTemperingTemplate();
        LongTaskTemplate coreEdgeTuning = coreLightEdgeTuningTemplate();
        LongTaskTemplate corePatternTracing = corePatternTracingTemplate();
        LongTaskTemplate settledCharmTempering = corePatternSettledCharmTemperingTemplate();
        LongTaskTemplate settledCharmPatrol = corePatternSettledCharmPatrolTemplate();
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(stillness, bellTuning, swordBlankTempering, dossierProofing, sigilReview, coreTempering, coreEdgeTuning, corePatternTracing, settledCharmTempering, settledCharmPatrol));
        when(playerLongTaskMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(facilityService.hasTaskAccess(PLAYER_ID, "ASH_HEARTH_STILLNESS_180M")).thenReturn(false);
        when(facilityService.hasTaskAccess(PLAYER_ID, "ASH_BELL_TUNING_180M")).thenReturn(true);
        when(facilityService.hasTaskAccess(PLAYER_ID, "MINE_SWORD_BLANK_TEMPERING_150M")).thenReturn(true);
        when(facilityService.hasTaskAccess(PLAYER_ID, "MINE_SWORD_DOSSIER_PROOFING_180M")).thenReturn(false);
        when(facilityService.hasTaskAccess(PLAYER_ID, "MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M")).thenReturn(true);
        when(facilityService.hasTaskAccess(PLAYER_ID, "CORE_LIGHT_TEMPERING_240M")).thenReturn(false);
        when(facilityService.hasTaskAccess(PLAYER_ID, "CORE_LIGHT_EDGE_TUNING_240M")).thenReturn(true);
        when(facilityService.hasTaskAccess(PLAYER_ID, "CORE_PATTERN_TRACING_210M")).thenReturn(true);
        when(facilityService.hasTaskAccess(PLAYER_ID, "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M")).thenReturn(true);
        when(facilityService.hasTaskAccess(PLAYER_ID, "CORE_PATTERN_SETTLED_CHARM_PATROL_360M")).thenReturn(true);

        LongTaskListResponse response = longTaskService.list(PLAYER_ID);

        assertThat(response.templates())
                .extracting(template -> template.code() + ":" + template.available())
                .containsExactly("ASH_HEARTH_STILLNESS_180M:false", "ASH_BELL_TUNING_180M:true", "MINE_SWORD_BLANK_TEMPERING_150M:true", "MINE_SWORD_DOSSIER_PROOFING_180M:false", "MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M:true", "CORE_LIGHT_TEMPERING_240M:false", "CORE_LIGHT_EDGE_TUNING_240M:true", "CORE_PATTERN_TRACING_210M:true", "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M:true", "CORE_PATTERN_SETTLED_CHARM_PATROL_360M:true");
        assertThat(response.templates().get(0).lockedReason()).isEqualTo("请先解锁对应设施");
        assertThat(response.templates().get(1).lockedReason()).isBlank();
        assertThat(response.templates().get(2).lockedReason()).isBlank();
        assertThat(response.templates().get(3).lockedReason()).isEqualTo("请先解锁对应设施");
        assertThat(response.templates().get(4).lockedReason()).isBlank();
        assertThat(response.templates().get(5).lockedReason()).isEqualTo("请先解锁对应设施");
        assertThat(response.templates().get(6).lockedReason()).isBlank();
        assertThat(response.templates().get(7).lockedReason()).isBlank();
        assertThat(response.templates().get(8).lockedReason()).isBlank();
        assertThat(response.templates().get(9).lockedReason()).isBlank();
        assertThat(response.templates().get(1).durationOptions())
                .extracting(option -> option.tier() + ":" + option.label())
                .containsExactly("BASIC:本程", "GARRISON:驻守", "EXPEDITION:远行");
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

    private LongTaskTemplate ashStillnessTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10013L);
        template.setCode("ASH_HEARTH_STILLNESS_180M");
        template.setName("熔窟定息");
        template.setTaskType("CULTIVATION");
        template.setDurationMinutes(180);
        template.setCostJson("{\"spiritStone\":58}");
        template.setRewardJson("{\"exp\":260,\"spiritStone\":36,\"items\":[{\"code\":\"ASH_HEART_CINDER\",\"quantity\":1}]}");
        template.setSlotType("CULTIVATION");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate ashBellTuningTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10014L);
        template.setCode("ASH_BELL_TUNING_180M");
        template.setName("灰响调炉");
        template.setTaskType("ARTIFACT");
        template.setDurationMinutes(180);
        template.setCostJson("{\"spiritStone\":64}");
        template.setRewardJson("{\"exp\":250,\"items\":[{\"code\":\"ASH_HEART_CINDER\",\"quantity\":1}]}");
        template.setSlotType("ARTIFACT");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate coreLightTemperingTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10015L);
        template.setCode("CORE_LIGHT_TEMPERING_240M");
        template.setName("金丹照影温养");
        template.setTaskType("CULTIVATION");
        template.setDurationMinutes(240);
        template.setCostJson("{\"spiritStone\":86}");
        template.setRewardJson("{\"exp\":360,\"spiritStone\":48,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setSlotType("CULTIVATION");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate mineSwordBlankTemperingTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10022L);
        template.setCode("MINE_SWORD_BLANK_TEMPERING_150M");
        template.setName("剑坯温养");
        template.setTaskType("ARTIFACT");
        template.setDurationMinutes(150);
        template.setCostJson("{\"spiritStone\":48}");
        template.setRewardJson("{\"exp\":225,\"spiritStone\":24,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setSlotType("ARTIFACT");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate mineSwordDossierProofingTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10024L);
        template.setCode("MINE_SWORD_DOSSIER_PROOFING_180M");
        template.setName("试剑卷宗校样");
        template.setTaskType("ARTIFACT");
        template.setDurationMinutes(180);
        template.setCostJson("{\"spiritStone\":52}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":28,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1},{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setSlotType("ARTIFACT");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate mineSwordDossierSigilReviewTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10025L);
        template.setCode("MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M");
        template.setName("试剑剑印复校");
        template.setTaskType("TALISMAN");
        template.setDurationMinutes(210);
        template.setCostJson("{\"spiritStone\":56}");
        template.setRewardJson("{\"exp\":245,\"spiritStone\":30,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1},{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setSlotType("TALISMAN");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate coreLightEdgeTuningTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10016L);
        template.setCode("CORE_LIGHT_EDGE_TUNING_240M");
        template.setName("丹光试锋");
        template.setTaskType("ARTIFACT");
        template.setDurationMinutes(240);
        template.setCostJson("{\"spiritStone\":92}");
        template.setRewardJson("{\"exp\":345,\"spiritStone\":42,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1},{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setSlotType("ARTIFACT");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate corePatternTracingTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10017L);
        template.setCode("CORE_PATTERN_TRACING_210M");
        template.setName("丹纹复描");
        template.setTaskType("TALISMAN");
        template.setDurationMinutes(210);
        template.setCostJson("{\"spiritStone\":78}");
        template.setRewardJson("{\"exp\":320,\"spiritStone\":38,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1},{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setSlotType("TALISMAN");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate corePatternSettledCharmTemperingTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10020L);
        template.setCode("CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M");
        template.setName("定佩温养");
        template.setTaskType("TALISMAN");
        template.setDurationMinutes(300);
        template.setCostJson("{\"spiritStone\":116}");
        template.setRewardJson("{\"exp\":405,\"spiritStone\":54,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1},{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":2}]}");
        template.setSlotType("TALISMAN");
        template.setEnabled(1);
        return template;
    }

    private LongTaskTemplate corePatternSettledCharmPatrolTemplate() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10021L);
        template.setCode("CORE_PATTERN_SETTLED_CHARM_PATROL_360M");
        template.setName("定佩巡纹");
        template.setTaskType("TALISMAN");
        template.setDurationMinutes(360);
        template.setCostJson("{\"spiritStone\":128}");
        template.setRewardJson("{\"exp\":430,\"spiritStone\":58,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":2},{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setSlotType("TALISMAN");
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
