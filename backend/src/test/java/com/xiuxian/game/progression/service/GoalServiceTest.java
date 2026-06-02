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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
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
import org.mockito.ArgumentCaptor;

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
                mock(PlayerItemMapper.class),
                mock(ItemTemplateMapper.class),
                worldService,
                mock(AchievementService.class),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class),
                new ObjectMapper()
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
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player("QI_REFINING"));
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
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
    void recordActionRequiresDailyTaskDetailConditionWhenPresent() {
        DailyTaskTemplate template = corePatternTracingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TRACING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void recordActionIncrementsDailyTaskWhenDetailConditionMatches() {
        DailyTaskTemplate template = corePatternTracingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TRACING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_TRACING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineSwordTrialShadeDailyTaskOnlyForMatchingNpc() {
        DailyTaskTemplate template = mineSwordTrialShadeDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_TRIAL_SHADE");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"CORE_PATTERN_WARDEN\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"MINE_SWORD_TRIAL_SHADE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_SWORD_TRIAL_SHADE",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCorePatternWardingDailyTaskOnlyForWardingTask() {
        DailyTaskTemplate template = corePatternWardingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_WARDING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_WARDING_240M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_WARDING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCoreLightEdgeTuningDailyTaskOnlyForEdgeTuningTask() {
        DailyTaskTemplate template = coreLightEdgeTuningDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_EDGE_TUNING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_LIGHT_EDGE_TUNING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCoreLightTemperingDailyTaskOnlyForCoreLightTemperingTask() {
        DailyTaskTemplate template = coreLightTemperingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_TEMPERING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_TEMPERING_240M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_LIGHT_TEMPERING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineSwordBlankTemperingDailyTaskOnlyForTemperingTask() {
        DailyTaskTemplate template = mineSwordBlankTemperingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_BLANK_TEMPERING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_BELL_TUNING_180M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_BLANK_TEMPERING_150M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_SWORD_BLANK_TEMPERING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCorePatternCorridorDailyTaskOnlyForCorridorChain() {
        DailyTaskTemplate template = corePatternCorridorDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_CORRIDOR");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"CORE_LIGHT_CLUE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"CORE_PATTERN_CORRIDOR\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_CORRIDOR",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCoreLightClueDailyTaskOnlyForCoreLightClueChain() {
        DailyTaskTemplate template = coreLightClueDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_CLUE");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"CORE_PATTERN_CORRIDOR\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"CORE_LIGHT_CLUE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_LIGHT_CLUE",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMarketPatternLedgerDailyTaskOnlyWhenChainCompleted() {
        DailyTaskTemplate template = marketPatternLedgerDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MARKET_PATTERN_LEDGER");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"effect\":\"CLUE\",\"status\":\"ACTIVE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MARKET_PATTERN_LEDGER",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMarketPatternLedgerReviewDailyTaskOnlyWhenBuyingInkSample() {
        DailyTaskTemplate template = marketPatternLedgerReviewDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MARKET_PATTERN_LEDGER_REVIEW");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"choice\":\"RECHECK_LEDGER_LINES\",\"success\":\"true\",\"rewardItem\":\"\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"choice\":\"BUY_LEDGER_INK_SAMPLE\",\"success\":\"true\",\"rewardItem\":\"BRINE_SPIRIT_INK\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MARKET_PATTERN_LEDGER_REVIEW",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsFerryTidewardStockDailyTaskOnlyWhenBuyingPill() {
        DailyTaskTemplate template = ferryTidewardStockDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_FERRY_TIDEWARD_STOCK");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FERRY_TIDEWARD_STOCK\",\"choice\":\"CHECK_TIDEWARD_STOCK\",\"success\":\"true\",\"rewardItem\":\"\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FERRY_TIDEWARD_STOCK\",\"choice\":\"BUY_TIDEWARD_PILL\",\"success\":\"true\",\"rewardItem\":\"TIDEWARD_PILL\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_FERRY_TIDEWARD_STOCK",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineBracerCacheDailyTaskOnlyWhenPryingVeinCore() {
        DailyTaskTemplate template = mineBracerCacheDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_BRACER_CACHE");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_BRACER_CACHE\",\"choice\":\"REFIT_BRACER_LINING\",\"success\":\"true\",\"rewardItem\":\"STONE_VEIN_SAND\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_BRACER_CACHE\",\"choice\":\"PRY_VEIN_CORE\",\"success\":\"true\",\"rewardItem\":\"IRON_VEIN_CORE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_BRACER_CACHE",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineSwordBlankDailyTaskOnlyWhenPryingSharpFragment() {
        DailyTaskTemplate template = mineSwordBlankDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_BLANK");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_SWORD_BLANK_SLOT\",\"choice\":\"SORT_SWORD_BLANKS\",\"success\":\"true\",\"rewardItem\":\"BLACK_IRON_ORE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_SWORD_BLANK_SLOT\",\"choice\":\"PRY_SHARP_FRAGMENT\",\"success\":\"true\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_SWORD_BLANK",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsSectMineSwordBlankDailyTaskOnlyForMatchingSectTask() {
        DailyTaskTemplate template = sectMineSwordBlankDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_SECT_MINE_SWORD_BLANK");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 54, "{\"taskCode\":\"SECT_CORE_DAIS_PATROL\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 54, "{\"taskCode\":\"SECT_MINE_SWORD_BLANK\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_SECT_MINE_SWORD_BLANK",
                LocalDate.now(),
                54,
                54
        );
    }

    @Test
    void recordActionIncrementsWasteBoneCacheDailyTaskOnlyWhenOpeningCache() {
        DailyTaskTemplate template = wasteBoneCacheDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_WASTE_BONE_CACHE");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"WASTE_BONE_CACHE\",\"choice\":\"TAKE_ONLY_DUST\",\"success\":\"true\",\"rewardItem\":\"ASH_BONE_DUST\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"WASTE_BONE_CACHE\",\"choice\":\"OPEN_CACHE\",\"success\":\"true\",\"rewardItem\":\"SCORCHED_BONE_PLATE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_WASTE_BONE_CACHE",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCorePatternTuningDailyTaskOnlyForTuningTask() {
        DailyTaskTemplate template = corePatternTuningDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TUNING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_WARDING_240M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_CORRIDOR_TUNING_240M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_TUNING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsAshBellTuningDailyTaskOnlyForAshBellTask() {
        DailyTaskTemplate template = ashBellTuningDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_ASH_BELL_TUNING");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_HEARTH_STILLNESS_180M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_BELL_TUNING_180M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_ASH_BELL_TUNING",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineSwordDossierSigilReviewDailyTaskOnlyForReviewTask() {
        DailyTaskTemplate template = mineSwordDossierSigilReviewDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_DOSSIER_PROOFING_180M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsAshHearthStillnessDailyTaskOnlyForHearthTask() {
        DailyTaskTemplate template = ashHearthStillnessDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_ASH_HEARTH_STILLNESS");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_BELL_TUNING_180M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_HEARTH_STILLNESS_180M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_ASH_HEARTH_STILLNESS",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCorePatternSettledCharmDailyTaskOnlyForSettledCharmRecipe() {
        DailyTaskTemplate template = corePatternSettledCharmDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_SETTLED_CHARM");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PATTERN_SETTLED_CHARM_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_SETTLED_CHARM",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCoreSeedPillDailyTaskOnlyForCoreSeedRecipe() {
        DailyTaskTemplate template = coreSeedPillDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_SEED_PILL");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"VAULT_STILLNESS_PILL_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_SEED_PILL_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_SEED_PILL",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCorePressurePillDailyTaskOnlyForCorePressureRecipe() {
        DailyTaskTemplate template = corePressurePillDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PRESSURE_PILL");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_SEED_PILL_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PRESSURE_PILL_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PRESSURE_PILL",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCoreLightSwordDailyTaskOnlyForCoreLightSwordRecipe() {
        DailyTaskTemplate template = coreLightSwordDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_SWORD");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PRESSURE_PILL_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_LIGHT_SWORD",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineSwordBlankEdgeDailyTaskOnlyForEdgeRecipe() {
        DailyTaskTemplate template = mineSwordBlankEdgeDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_BLANK_EDGE");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_SWORD_BLANK_EDGE",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsMineSwordDossierSigilDailyTaskOnlyForSigilRecipe() {
        DailyTaskTemplate template = mineSwordDossierSigilDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_DOSSIER_SIGIL");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"MINE_SWORD_DOSSIER_SIGIL_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_MINE_SWORD_DOSSIER_SIGIL",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCorePatternTalismanDailyTaskOnlyForCorePatternTalismanRecipe() {
        DailyTaskTemplate template = corePatternTalismanDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TALISMAN");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_TALISMAN",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsCoreLightFilamentDailyTaskOnlyWhenCollectingFilament() {
        DailyTaskTemplate template = coreLightFilamentDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_RUINS_CORE_LIGHT_FILAMENT");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"RUINS_CORE_LIGHT_FILAMENT\",\"choice\":\"STEADY_BREATH\",\"success\":\"true\",\"rewardItem\":\"\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"RUINS_CORE_LIGHT_FILAMENT\",\"choice\":\"COLLECT_FILAMENT\",\"success\":\"true\",\"rewardItem\":\"CORE_LIGHT_FRAGMENT\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_RUINS_CORE_LIGHT_FILAMENT",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recordActionIncrementsDaisSwordMarkDailyTaskOnlyWhenTracingSwordMark() {
        DailyTaskTemplate template = daisSwordMarkDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_RUINS_DAIS_SWORD_MARK");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"RUINS_DAIS_SWORD_MARK\",\"choice\":\"COPY_DAIS_MARK\",\"success\":\"true\",\"rewardItem\":\"BRINE_SPIRIT_INK\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"RUINS_DAIS_SWORD_MARK\",\"choice\":\"TRACE_SWORD_MARK\",\"success\":\"true\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_RUINS_DAIS_SWORD_MARK",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void todaySkipsGoldenCoreDailyTaskBeforeRealm() {
        DailyTaskTemplate early = template();
        DailyTaskTemplate core = coreLightDailyTemplate();
        PlayerDailyTask earlyTask = task(0, 0);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(early, core));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(null, earlyTask);

        var response = goalService.today(PLAYER_ID);

        assertThat(response.tasks()).extracting("code").containsExactly("DAILY_EXPLORE_1");
        ArgumentCaptor<List<PlayerDailyTask>> taskCaptor = ArgumentCaptor.forClass(List.class);
        verify(playerDailyTaskMapper).insertIgnoreBatch(taskCaptor.capture());
        assertThat(taskCaptor.getValue()).extracting(PlayerDailyTask::getTaskCode).containsExactly("DAILY_EXPLORE_1");
    }

    @Test
    void todayIncludesGoldenCoreDailyTaskForGoldenCorePlayer() {
        DailyTaskTemplate early = template();
        DailyTaskTemplate core = coreLightDailyTemplate();
        PlayerDailyTask earlyTask = task(0, 0);
        PlayerDailyTask coreTask = task(0, 0);
        coreTask.setTaskCode("DAILY_CORE_LIGHT_PRACTICE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player("GOLDEN_CORE"));
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(early, core));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(null, null, earlyTask, coreTask);

        var response = goalService.today(PLAYER_ID);

        assertThat(response.tasks()).extracting("code").containsExactly("DAILY_EXPLORE_1", "DAILY_CORE_LIGHT_PRACTICE");
        ArgumentCaptor<List<PlayerDailyTask>> taskCaptor = ArgumentCaptor.forClass(List.class);
        verify(playerDailyTaskMapper).insertIgnoreBatch(taskCaptor.capture());
        assertThat(taskCaptor.getValue()).extracting(PlayerDailyTask::getTaskCode)
                .containsExactly("DAILY_EXPLORE_1", "DAILY_CORE_LIGHT_PRACTICE");
    }

    @Test
    void exploreRecommendationPointsToWorldMap() {
        DailyTaskTemplate template = template();
        PlayerDailyTask task = task(0, 0);
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setExp(0L);
        player.setRealm("QI_REFINING");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(100L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.route()).isEqualTo("/world");
        assertThat(response.title()).isEqualTo("前往当前地块");
    }

    @Test
    void recommendationNamesMarketPatternLedgerDailyTask() {
        DailyTaskTemplate template = marketPatternLedgerDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MARKET_PATTERN_LEDGER");
        Player player = player("QI_REFINING");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("追踪青云墨账");
        assertThat(response.description()).contains("青云坊", "丹纹墨价", "潮墨");
        assertThat(response.route()).isEqualTo("/explore?chainCode=MARKET_PATTERN_LEDGER");
    }

    @Test
    void recommendationNamesCoreLightClueDailyTask() {
        DailyTaskTemplate template = coreLightClueDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_CLUE");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("追索丹光线索");
        assertThat(response.description()).contains("丹光照影线索", "断碑遗迹", "照影台门");
        assertThat(response.route()).isEqualTo("/explore?chainCode=CORE_LIGHT_CLUE");
    }

    @Test
    void recommendationNamesCoreLightFilamentDailyTask() {
        DailyTaskTemplate template = coreLightFilamentDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_RUINS_CORE_LIGHT_FILAMENT");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("收拢丹光细缕");
        assertThat(response.description()).contains("断碑遗迹", "金丹气机", "丹光碎片");
        assertThat(response.route()).isEqualTo("/explore?event=RUINS_CORE_LIGHT_FILAMENT");
    }

    @Test
    void recommendationNamesDaisSwordMarkDailyTask() {
        DailyTaskTemplate template = daisSwordMarkDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_RUINS_DAIS_SWORD_MARK");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("追摹台边剑痕");
        assertThat(response.description()).contains("断碑遗迹", "遗迹剑片", "丹光小剑");
        assertThat(response.route()).isEqualTo("/explore?event=RUINS_DAIS_SWORD_MARK");
    }

    @Test
    void recommendationNamesMarketPatternLedgerReviewDailyTask() {
        DailyTaskTemplate template = marketPatternLedgerReviewDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MARKET_PATTERN_LEDGER_REVIEW");
        Player player = player("QI_REFINING");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("复核青云墨账");
        assertThat(response.description()).contains("墨账复核", "青云坊", "潮墨样本");
        assertThat(response.route()).isEqualTo("/explore?event=MARKET_PATTERN_LEDGER_REVIEW");
    }

    @Test
    void recommendationNamesFerryTidewardStockDailyTask() {
        DailyTaskTemplate template = ferryTidewardStockDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_FERRY_TIDEWARD_STOCK");
        Player player = player("QI_REFINING");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("备好避潮丹");
        assertThat(response.description()).contains("避潮备药", "清溪渡口", "避潮丹");
        assertThat(response.route()).isEqualTo("/explore?event=FERRY_TIDEWARD_STOCK");
    }

    @Test
    void recommendationNamesMineBracerCacheDailyTask() {
        DailyTaskTemplate template = mineBracerCacheDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_BRACER_CACHE");
        Player player = player("QI_REFINING");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("整理护脉残匣");
        assertThat(response.description()).contains("黑石矿脉", "铁脉心", "护脉腕甲");
        assertThat(response.route()).isEqualTo("/explore?event=MINE_BRACER_CACHE");
    }

    @Test
    void recommendationNamesMineSwordBlankDailyTask() {
        DailyTaskTemplate template = mineSwordBlankDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_BLANK");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("撬取剑坯锋意");
        assertThat(response.description()).contains("黑石矿脉", "锋意碎片", "丹光小剑");
        assertThat(response.route()).isEqualTo("/explore?event=MINE_SWORD_BLANK_SLOT");
    }

    @Test
    void recommendationNamesSectMineSwordBlankDailyTask() {
        DailyTaskTemplate template = sectMineSwordBlankDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_SECT_MINE_SWORD_BLANK");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("SECT_CONTRIBUTION");
        assertThat(response.title()).isEqualTo("校验矿槽剑坯");
        assertThat(response.description()).contains("宗门", "剑坯样本", "丹光小剑");
        assertThat(response.route()).isEqualTo("/sect");
    }

    @Test
    void recommendationNamesSectMineSwordTrialReviewDailyTask() {
        DailyTaskTemplate template = sectMineSwordTrialReviewDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_SECT_MINE_SWORD_TRIAL_REVIEW");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("SECT_CONTRIBUTION");
        assertThat(response.title()).isEqualTo("复核矿槽试剑");
        assertThat(response.description()).contains("矿槽试剑", "试剑回炉记录", "筑基试剑");
        assertThat(response.route()).isEqualTo("/sect");
    }

    @Test
    void recommendationNamesSectMineSwordDossierCopyDailyTask() {
        DailyTaskTemplate template = sectMineSwordDossierCopyDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_SECT_MINE_SWORD_DOSSIER_COPY");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("SECT_CONTRIBUTION");
        assertThat(response.title()).isEqualTo("抄录试剑卷宗");
        assertThat(response.description()).contains("试剑卷宗抄录", "黑铁矿", "遗迹剑片");
        assertThat(response.route()).isEqualTo("/sect");
    }

    @Test
    void recommendationNamesWasteBoneCacheDailyTask() {
        DailyTaskTemplate template = wasteBoneCacheDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_WASTE_BONE_CACHE");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("EXPLORE");
        assertThat(response.title()).isEqualTo("破开焦骨藏匣");
        assertThat(response.description()).contains("炎荒外缘", "焦骨板", "灰骨粉");
        assertThat(response.route()).isEqualTo("/explore?event=WASTE_BONE_CACHE");
    }


    @Test
    void longTaskRecommendationPointsToLongTaskPageWhenDailyTaskIsPending() {
        DailyTaskTemplate template = corePatternTracingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TRACING");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排长期派遣");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesAshBellTuningDailyTask() {
        DailyTaskTemplate template = ashBellTuningDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_ASH_BELL_TUNING");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排灰响调炉");
        assertThat(response.description()).contains("灰响铃", "炉心灰晶", "焦骨板");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesAshHearthStillnessDailyTask() {
        DailyTaskTemplate template = ashHearthStillnessDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_ASH_HEARTH_STILLNESS");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排熔窟定息");
        assertThat(response.description()).contains("炉心灰晶", "火息", "洞府调息");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesMineSwordBlankTemperingDailyTask() {
        DailyTaskTemplate template = mineSwordBlankTemperingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_BLANK_TEMPERING");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排剑坯温养");
        assertThat(response.description()).contains("炼器台", "剑坯锋意", "遗迹剑片");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesMineSwordDossierProofingDailyTask() {
        DailyTaskTemplate template = mineSwordDossierProofingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_DOSSIER_PROOFING");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排卷宗校样");
        assertThat(response.description()).contains("试剑卷宗校样", "黑铁矿账", "遗迹剑片残注");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesMineSwordDossierSigilReviewDailyTask() {
        DailyTaskTemplate template = mineSwordDossierSigilReviewDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排剑印复校");
        assertThat(response.description()).contains("黑铁矿账", "咸灵墨痕", "剑印余意");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesMineSwordDossierSigilDailyTask() {
        DailyTaskTemplate template = mineSwordDossierSigilDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_DOSSIER_SIGIL");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("锻造试剑校样剑印");
        assertThat(response.description()).contains("黑铁矿", "遗迹剑片", "咸灵墨", "筑基护符");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesCorePatternTuningDailyTask() {
        DailyTaskTemplate template = corePatternTuningDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TUNING");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排回廊调纹");
        assertThat(response.description()).contains("丹纹回廊", "炼器台");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesCoreLightEdgeTuningDailyTask() {
        DailyTaskTemplate template = coreLightEdgeTuningDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_EDGE_TUNING");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排丹光试锋");
        assertThat(response.description()).contains("丹光小剑", "遗迹剑片", "丹光碎片");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesCoreLightTemperingDailyTask() {
        DailyTaskTemplate template = coreLightTemperingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_TEMPERING");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排照影温养");
        assertThat(response.description()).contains("初成金丹", "熔窟定息丹", "丹光碎片");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesCorePatternSettledCharmDailyTask() {
        DailyTaskTemplate template = corePatternSettledCharmDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_SETTLED_CHARM");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("重调丹纹定佩");
        assertThat(response.description()).contains("丹纹护符", "丹光碎片", "潮灵墨");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesCoreSeedPillDailyTask() {
        DailyTaskTemplate template = coreSeedPillDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_SEED_PILL");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("炼制凝丹引");
        assertThat(response.description()).contains("炉心灰晶", "熔窟定息丹", "遗迹剑片");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesCorePressurePillDailyTask() {
        DailyTaskTemplate template = corePressurePillDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PRESSURE_PILL");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("炼制丹压丸");
        assertThat(response.description()).contains("丹光碎片", "熔窟定息丹", "咸灵墨");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesCoreLightSwordDailyTask() {
        DailyTaskTemplate template = coreLightSwordDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_LIGHT_SWORD");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("锻造丹光小剑");
        assertThat(response.description()).contains("丹光碎片", "遗迹剑片", "炉心灰晶");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesMineSwordBlankEdgeDailyTask() {
        DailyTaskTemplate template = mineSwordBlankEdgeDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_BLANK_EDGE");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("锻造矿槽温锋剑");
        assertThat(response.description()).contains("遗迹剑片", "黑铁矿", "铁脉心", "筑基过渡武器");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesMineSwordTrialShadeDailyTask() {
        DailyTaskTemplate template = mineSwordTrialShadeDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_TRIAL_SHADE");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("BATTLE");
        assertThat(response.title()).isEqualTo("试剑矿槽残影");
        assertThat(response.description()).contains("矿槽试剑影", "温锋初淬", "筑基战力");
        assertThat(response.route()).isEqualTo("/battle?npc=3015&sourceType=DAILY_TASK&sourceName=%E7%9F%BF%E6%A7%BD%E8%AF%95%E5%89%91");
    }

    @Test
    void recommendationNamesMineSwordTrialReforgeDailyTask() {
        DailyTaskTemplate template = mineSwordTrialReforgeDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_MINE_SWORD_TRIAL_REFORGE");
        Player player = player("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排试剑回炉");
        assertThat(response.description()).contains("矿槽试剑影", "黑铁矿气", "遗迹剑片");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recommendationNamesCorePatternTalismanDailyTask() {
        DailyTaskTemplate template = corePatternTalismanDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_TALISMAN");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("PROFESSION_CRAFT");
        assertThat(response.title()).isEqualTo("绘制丹纹护符");
        assertThat(response.description()).contains("丹光碎片", "咸灵墨", "灰响铃");
        assertThat(response.route()).isEqualTo("/professions");
    }

    @Test
    void recommendationNamesCorePatternCharmTemperingDailyTask() {
        DailyTaskTemplate template = corePatternCharmTemperingDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_CHARM_TEMPERING");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排定佩温养");
        assertThat(response.description()).contains("丹纹定佩", "潮灵墨", "丹光碎片");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    @Test
    void recordActionIncrementsCorePatternCharmPatrolDailyTaskOnlyForPatrolTask() {
        DailyTaskTemplate template = corePatternCharmPatrolDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_CHARM_PATROL");
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);
        when(playerDailyTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(taskTemplateMapper.selectOne(any())).thenReturn(template);

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M\"}");

        verify(playerDailyTaskMapper, never()).incrementProgress(any(), any(), any(), any(), anyInt(), anyInt());

        goalService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_SETTLED_CHARM_PATROL_360M\"}");

        verify(playerDailyTaskMapper).incrementProgress(
                task.getId(),
                PLAYER_ID,
                "DAILY_CORE_PATTERN_CHARM_PATROL",
                LocalDate.now(),
                1,
                1
        );
    }

    @Test
    void recommendationNamesCorePatternCharmPatrolDailyTask() {
        DailyTaskTemplate template = corePatternCharmPatrolDailyTemplate();
        PlayerDailyTask task = task(0, 0);
        task.setTaskCode("DAILY_CORE_PATTERN_CHARM_PATROL");
        Player player = player("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(taskTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerDailyTaskMapper.selectOne(any())).thenReturn(task);

        RecommendationResponse response = goalService.recommendations(PLAYER_ID);

        assertThat(response.type()).isEqualTo("LONG_TASK");
        assertThat(response.title()).isEqualTo("安排定佩巡纹");
        assertThat(response.description()).contains("丹纹定佩", "潮灵墨", "丹光碎片");
        assertThat(response.route()).isEqualTo("/long-tasks");
    }

    private DailyTaskTemplate template() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5001L);
        template.setCode(TASK_CODE);
        template.setName("完成一次区域探索");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("QI_REFINING");
        template.setRewardJson("{\"exp\":80,\"spiritStone\":20}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreLightDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5010L);
        template.setCode("DAILY_CORE_LIGHT_PRACTICE");
        template.setName("完成两次金丹照影修行");
        template.setTaskType("EXPLORE");
        template.setTargetCount(2);
        template.setRealmRequired("GOLDEN_CORE");
        template.setRewardJson("{\"exp\":260,\"spiritStone\":68,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternTracingDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5011L);
        template.setCode("DAILY_CORE_PATTERN_TRACING");
        template.setName("完成一次丹纹复描");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}}");
        template.setRewardJson("{\"exp\":220,\"spiritStone\":54,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternWardingDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5012L);
        template.setCode("DAILY_CORE_PATTERN_WARDING");
        template.setName("完成一次守影定纹");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_PATTERN_WARDING_240M\"}}");
        template.setRewardJson("{\"exp\":240,\"spiritStone\":62,\"items\":[{\"code\":\"CORE_PATTERN_TALISMAN\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternCorridorDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5013L);
        template.setCode("DAILY_CORE_PATTERN_CORRIDOR");
        template.setName("追踪一次丹纹回廊");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"chainCode\":\"CORE_PATTERN_CORRIDOR\"}}");
        template.setRewardJson("{\"exp\":250,\"spiritStone\":66,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreLightClueDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5031L);
        template.setCode("DAILY_CORE_LIGHT_CLUE");
        template.setName("完成一次丹光照影线索");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"chainCode\":\"CORE_LIGHT_CLUE\"}}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":62,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreLightFilamentDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5032L);
        template.setCode("DAILY_RUINS_CORE_LIGHT_FILAMENT");
        template.setName("完成一次丹光细缕收拢");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"event\":\"RUINS_CORE_LIGHT_FILAMENT\",\"choice\":\"COLLECT_FILAMENT\",\"rewardItem\":\"CORE_LIGHT_FRAGMENT\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":230,\"spiritStone\":60,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate daisSwordMarkDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5033L);
        template.setCode("DAILY_RUINS_DAIS_SWORD_MARK");
        template.setName("完成一次台边剑痕引光");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"event\":\"RUINS_DAIS_SWORD_MARK\",\"choice\":\"TRACE_SWORD_MARK\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":225,\"spiritStone\":58,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate marketPatternLedgerDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5018L);
        template.setCode("DAILY_MARKET_PATTERN_LEDGER");
        template.setName("完成一次青云墨账");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("QI_REFINING");
        template.setConditionJson("{\"detail\":{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"status\":\"COMPLETED\"}}");
        template.setRewardJson("{\"exp\":130,\"spiritStone\":34,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate marketPatternLedgerReviewDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5019L);
        template.setCode("DAILY_MARKET_PATTERN_LEDGER_REVIEW");
        template.setName("完成一次墨账复核");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("QI_REFINING");
        template.setConditionJson("{\"detail\":{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"choice\":\"BUY_LEDGER_INK_SAMPLE\",\"rewardItem\":\"BRINE_SPIRIT_INK\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":120,\"spiritStone\":32,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate ferryTidewardStockDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5020L);
        template.setCode("DAILY_FERRY_TIDEWARD_STOCK");
        template.setName("完成一次避潮备药");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("QI_REFINING");
        template.setConditionJson("{\"detail\":{\"event\":\"FERRY_TIDEWARD_STOCK\",\"choice\":\"BUY_TIDEWARD_PILL\",\"rewardItem\":\"TIDEWARD_PILL\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":115,\"spiritStone\":30,\"items\":[{\"code\":\"WATER_SPIRIT_SHELL\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineBracerCacheDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5021L);
        template.setCode("DAILY_MINE_BRACER_CACHE");
        template.setName("完成一次护脉残匣");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("QI_REFINING");
        template.setConditionJson("{\"detail\":{\"event\":\"MINE_BRACER_CACHE\",\"choice\":\"PRY_VEIN_CORE\",\"rewardItem\":\"IRON_VEIN_CORE\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":125,\"spiritStone\":34,\"items\":[{\"code\":\"STONE_VEIN_SAND\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordBlankDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5034L);
        template.setCode("DAILY_MINE_SWORD_BLANK");
        template.setName("完成一次剑坯矿槽引锋");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"event\":\"MINE_SWORD_BLANK_SLOT\",\"choice\":\"PRY_SHARP_FRAGMENT\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":140,\"spiritStone\":36,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate sectMineSwordBlankDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5035L);
        template.setCode("DAILY_SECT_MINE_SWORD_BLANK");
        template.setName("完成一次矿槽剑坯宗门校验");
        template.setTaskType("SECT_CONTRIBUTION");
        template.setTargetCount(54);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"SECT_MINE_SWORD_BLANK\"}}");
        template.setRewardJson("{\"exp\":160,\"spiritStone\":42,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate sectMineSwordTrialReviewDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5040L);
        template.setCode("DAILY_SECT_MINE_SWORD_TRIAL_REVIEW");
        template.setName("完成一次矿槽试剑宗门复核");
        template.setTaskType("SECT_CONTRIBUTION");
        template.setTargetCount(58);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"SECT_MINE_SWORD_TRIAL_REVIEW\"}}");
        template.setRewardJson("{\"exp\":170,\"spiritStone\":44,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate sectMineSwordDossierCopyDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5042L);
        template.setCode("DAILY_SECT_MINE_SWORD_DOSSIER_COPY");
        template.setName("完成一次试剑卷宗抄录");
        template.setTaskType("SECT_CONTRIBUTION");
        template.setTargetCount(60);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"SECT_MINE_SWORD_DOSSIER_COPY\"}}");
        template.setRewardJson("{\"exp\":175,\"spiritStone\":46,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate wasteBoneCacheDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5022L);
        template.setCode("DAILY_WASTE_BONE_CACHE");
        template.setName("完成一次焦骨藏匣");
        template.setTaskType("EXPLORE");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"event\":\"WASTE_BONE_CACHE\",\"choice\":\"OPEN_CACHE\",\"rewardItem\":\"SCORCHED_BONE_PLATE\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":145,\"spiritStone\":38,\"items\":[{\"code\":\"ASH_BONE_DUST\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternTuningDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5014L);
        template.setCode("DAILY_CORE_PATTERN_TUNING");
        template.setName("完成一次回廊调纹");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_PATTERN_CORRIDOR_TUNING_240M\"}}");
        template.setRewardJson("{\"exp\":255,\"spiritStone\":68,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreLightEdgeTuningDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5029L);
        template.setCode("DAILY_CORE_LIGHT_EDGE_TUNING");
        template.setName("完成一次丹光试锋");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}}");
        template.setRewardJson("{\"exp\":250,\"spiritStone\":66,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreLightTemperingDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5030L);
        template.setCode("DAILY_CORE_LIGHT_TEMPERING");
        template.setName("完成一次金丹照影温养");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_LIGHT_TEMPERING_240M\"}}");
        template.setRewardJson("{\"exp\":245,\"spiritStone\":64,\"items\":[{\"code\":\"VAULT_STILLNESS_PILL\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate ashBellTuningDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5023L);
        template.setCode("DAILY_ASH_BELL_TUNING");
        template.setName("完成一次灰响调炉");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"ASH_BELL_TUNING_180M\"}}");
        template.setRewardJson("{\"exp\":175,\"spiritStone\":46,\"items\":[{\"code\":\"SCORCHED_BONE_PLATE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordBlankTemperingDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5036L);
        template.setCode("DAILY_MINE_SWORD_BLANK_TEMPERING");
        template.setName("完成一次剑坯温养");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"MINE_SWORD_BLANK_TEMPERING_150M\"}}");
        template.setRewardJson("{\"exp\":165,\"spiritStone\":44,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordDossierProofingDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5043L);
        template.setCode("DAILY_MINE_SWORD_DOSSIER_PROOFING");
        template.setName("完成一次试剑卷宗校样");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"MINE_SWORD_DOSSIER_PROOFING_180M\"}}");
        template.setRewardJson("{\"exp\":180,\"spiritStone\":48,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordDossierSigilReviewDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5045L);
        template.setCode("DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW");
        template.setName("完成一次试剑剑印复校");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M\"}}");
        template.setRewardJson("{\"exp\":190,\"spiritStone\":52,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate ashHearthStillnessDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5024L);
        template.setCode("DAILY_ASH_HEARTH_STILLNESS");
        template.setName("完成一次熔窟定息");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"ASH_HEARTH_STILLNESS_180M\"}}");
        template.setRewardJson("{\"exp\":185,\"spiritStone\":48,\"items\":[{\"code\":\"ASH_GUARD_POWDER\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreSeedPillDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5025L);
        template.setCode("DAILY_CORE_SEED_PILL");
        template.setName("完成一次凝丹引炼制");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"CORE_SEED_PILL_RECIPE\"}}");
        template.setRewardJson("{\"exp\":205,\"spiritStone\":54,\"items\":[{\"code\":\"VAULT_STILLNESS_PILL\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePressurePillDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5026L);
        template.setCode("DAILY_CORE_PRESSURE_PILL");
        template.setName("完成一次丹压丸炼制");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"CORE_PRESSURE_PILL_RECIPE\"}}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":62,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate coreLightSwordDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5027L);
        template.setCode("DAILY_CORE_LIGHT_SWORD");
        template.setName("完成一次丹光小剑锻造");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}}");
        template.setRewardJson("{\"exp\":255,\"spiritStone\":68,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordBlankEdgeDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5037L);
        template.setCode("DAILY_MINE_SWORD_BLANK_EDGE");
        template.setName("完成一次矿槽温锋剑锻造");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}}");
        template.setRewardJson("{\"exp\":175,\"spiritStone\":46,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordDossierSigilDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5044L);
        template.setCode("DAILY_MINE_SWORD_DOSSIER_SIGIL");
        template.setName("完成一次试剑校样剑印锻造");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"MINE_SWORD_DOSSIER_SIGIL_RECIPE\"}}");
        template.setRewardJson("{\"exp\":185,\"spiritStone\":50,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordTrialShadeDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5038L);
        template.setCode("DAILY_MINE_SWORD_TRIAL_SHADE");
        template.setName("击破一次矿槽试剑影");
        template.setTaskType("BATTLE");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"npc\":\"MINE_SWORD_TRIAL_SHADE\"}}");
        template.setRewardJson("{\"exp\":185,\"spiritStone\":50,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate mineSwordTrialReforgeDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5039L);
        template.setCode("DAILY_MINE_SWORD_TRIAL_REFORGE");
        template.setName("完成一次试剑回炉");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("FOUNDATION");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"MINE_SWORD_TRIAL_REFORGE_120M\"}}");
        template.setRewardJson("{\"exp\":170,\"spiritStone\":46,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternTalismanDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5028L);
        template.setCode("DAILY_CORE_PATTERN_TALISMAN");
        template.setName("完成一次丹纹护符绘制");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}}");
        template.setRewardJson("{\"exp\":245,\"spiritStone\":66,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternSettledCharmDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5015L);
        template.setCode("DAILY_CORE_PATTERN_SETTLED_CHARM");
        template.setName("重调一次丹纹定佩");
        template.setTaskType("PROFESSION_CRAFT");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"recipeCode\":\"CORE_PATTERN_SETTLED_CHARM_RECIPE\"}}");
        template.setRewardJson("{\"exp\":265,\"spiritStone\":72,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternCharmTemperingDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5016L);
        template.setCode("DAILY_CORE_PATTERN_CHARM_TEMPERING");
        template.setName("完成一次定佩温养");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M\"}}");
        template.setRewardJson("{\"exp\":280,\"spiritStone\":76,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private DailyTaskTemplate corePatternCharmPatrolDailyTemplate() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5017L);
        template.setCode("DAILY_CORE_PATTERN_CHARM_PATROL");
        template.setName("完成一次定佩巡纹");
        template.setTaskType("LONG_TASK");
        template.setTargetCount(1);
        template.setRealmRequired("GOLDEN_CORE");
        template.setConditionJson("{\"detail\":{\"taskCode\":\"CORE_PATTERN_SETTLED_CHARM_PATROL_360M\"}}");
        template.setRewardJson("{\"exp\":295,\"spiritStone\":82,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setEnabled(1);
        applyRecommendationFields(template);
        return template;
    }

    private void applyRecommendationFields(DailyTaskTemplate template) {
        template.setRecommendationTitle(switch (template.getCode()) {
            case "DAILY_MARKET_PATTERN_LEDGER" -> "追踪青云墨账";
            case "DAILY_MARKET_PATTERN_LEDGER_REVIEW" -> "复核青云墨账";
            case "DAILY_FERRY_TIDEWARD_STOCK" -> "备好避潮丹";
            case "DAILY_MINE_BRACER_CACHE" -> "整理护脉残匣";
            case "DAILY_MINE_SWORD_BLANK" -> "撬取剑坯锋意";
            case "DAILY_WASTE_BONE_CACHE" -> "破开焦骨藏匣";
            case "DAILY_CORE_LIGHT_CLUE" -> "追索丹光线索";
            case "DAILY_RUINS_CORE_LIGHT_FILAMENT" -> "收拢丹光细缕";
            case "DAILY_RUINS_DAIS_SWORD_MARK" -> "追摹台边剑痕";
            case "DAILY_ASH_BELL_TUNING" -> "安排灰响调炉";
            case "DAILY_ASH_HEARTH_STILLNESS" -> "安排熔窟定息";
            case "DAILY_MINE_SWORD_BLANK_TEMPERING" -> "安排剑坯温养";
            case "DAILY_MINE_SWORD_TRIAL_REFORGE" -> "安排试剑回炉";
            case "DAILY_MINE_SWORD_DOSSIER_PROOFING" -> "安排卷宗校样";
            case "DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW" -> "安排剑印复校";
            case "DAILY_CORE_LIGHT_TEMPERING" -> "安排照影温养";
            case "DAILY_CORE_LIGHT_EDGE_TUNING" -> "安排丹光试锋";
            case "DAILY_CORE_PATTERN_TUNING" -> "安排回廊调纹";
            case "DAILY_CORE_PATTERN_CHARM_TEMPERING" -> "安排定佩温养";
            case "DAILY_CORE_PATTERN_CHARM_PATROL" -> "安排定佩巡纹";
            case "DAILY_SECT_MINE_SWORD_BLANK" -> "校验矿槽剑坯";
            case "DAILY_SECT_MINE_SWORD_TRIAL_REVIEW" -> "复核矿槽试剑";
            case "DAILY_SECT_MINE_SWORD_DOSSIER_COPY" -> "抄录试剑卷宗";
            case "DAILY_MINE_SWORD_TRIAL_SHADE" -> "试剑矿槽残影";
            case "DAILY_CORE_SEED_PILL" -> "炼制凝丹引";
            case "DAILY_CORE_PRESSURE_PILL" -> "炼制丹压丸";
            case "DAILY_CORE_LIGHT_SWORD" -> "锻造丹光小剑";
            case "DAILY_MINE_SWORD_BLANK_EDGE" -> "锻造矿槽温锋剑";
            case "DAILY_MINE_SWORD_DOSSIER_SIGIL" -> "锻造试剑校样剑印";
            case "DAILY_CORE_PATTERN_TALISMAN" -> "绘制丹纹护符";
            case "DAILY_CORE_PATTERN_SETTLED_CHARM" -> "重调丹纹定佩";
            default -> "";
        });
        template.setRouteTarget(switch (template.getCode()) {
            case "DAILY_MARKET_PATTERN_LEDGER" -> "/explore?chainCode=MARKET_PATTERN_LEDGER";
            case "DAILY_MARKET_PATTERN_LEDGER_REVIEW" -> "/explore?event=MARKET_PATTERN_LEDGER_REVIEW";
            case "DAILY_FERRY_TIDEWARD_STOCK" -> "/explore?event=FERRY_TIDEWARD_STOCK";
            case "DAILY_MINE_BRACER_CACHE" -> "/explore?event=MINE_BRACER_CACHE";
            case "DAILY_MINE_SWORD_BLANK" -> "/explore?event=MINE_SWORD_BLANK_SLOT";
            case "DAILY_WASTE_BONE_CACHE" -> "/explore?event=WASTE_BONE_CACHE";
            case "DAILY_CORE_LIGHT_CLUE" -> "/explore?chainCode=CORE_LIGHT_CLUE";
            case "DAILY_RUINS_CORE_LIGHT_FILAMENT" -> "/explore?event=RUINS_CORE_LIGHT_FILAMENT";
            case "DAILY_RUINS_DAIS_SWORD_MARK" -> "/explore?event=RUINS_DAIS_SWORD_MARK";
            case "DAILY_ASH_BELL_TUNING", "DAILY_ASH_HEARTH_STILLNESS", "DAILY_MINE_SWORD_BLANK_TEMPERING",
                    "DAILY_MINE_SWORD_TRIAL_REFORGE", "DAILY_MINE_SWORD_DOSSIER_PROOFING",
                    "DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW", "DAILY_CORE_LIGHT_TEMPERING",
                    "DAILY_CORE_LIGHT_EDGE_TUNING", "DAILY_CORE_PATTERN_TUNING",
                    "DAILY_CORE_PATTERN_CHARM_TEMPERING", "DAILY_CORE_PATTERN_CHARM_PATROL" -> "/long-tasks";
            case "DAILY_SECT_MINE_SWORD_BLANK", "DAILY_SECT_MINE_SWORD_TRIAL_REVIEW",
                    "DAILY_SECT_MINE_SWORD_DOSSIER_COPY" -> "/sect";
            case "DAILY_MINE_SWORD_TRIAL_SHADE" -> "/battle?npc=3015&sourceType=DAILY_TASK&sourceName=%E7%9F%BF%E6%A7%BD%E8%AF%95%E5%89%91";
            case "DAILY_CORE_SEED_PILL", "DAILY_CORE_PRESSURE_PILL", "DAILY_CORE_LIGHT_SWORD",
                    "DAILY_MINE_SWORD_BLANK_EDGE", "DAILY_MINE_SWORD_DOSSIER_SIGIL",
                    "DAILY_CORE_PATTERN_TALISMAN", "DAILY_CORE_PATTERN_SETTLED_CHARM" -> "/professions";
            default -> "";
        });
        template.setShortDesc(switch (template.getCode()) {
            case "DAILY_MARKET_PATTERN_LEDGER" -> "今日目标需要完成青云墨账，去青云坊核对丹纹墨价，把潮墨价目、残拓和墨样归入坊市小册。";
            case "DAILY_MARKET_PATTERN_LEDGER_REVIEW" -> "今日目标需要完成墨账复核，去青云坊按新归档的丹纹墨账取一份潮墨样本，接回坊市与制符循环。";
            case "DAILY_FERRY_TIDEWARD_STOCK" -> "今日目标需要完成避潮备药，去清溪渡口按潮位价购入一枚避潮丹，把水路补给接回炼丹和探索循环。";
            case "DAILY_MINE_BRACER_CACHE" -> "今日目标需要处理护脉残匣，去黑石矿脉撬取铁脉心，补上护脉腕甲与矿脉炼器材料循环。";
            case "DAILY_MINE_SWORD_BLANK" -> "今日目标需要处理剑坯矿槽，去黑石矿脉撬出锋意碎片，把黑铁矿气与遗迹剑片接回丹光小剑前置循环。";
            case "DAILY_WASTE_BONE_CACHE" -> "今日目标需要处理焦骨藏匣，去炎荒外缘破开旧匣取焦骨板，再把灰骨粉接回筑基火行炼制循环。";
            case "DAILY_CORE_LIGHT_CLUE" -> "今日目标需要完成丹光照影线索，去断碑遗迹追索丹纹初照、试压石阶和照影台门的金丹线索。";
            case "DAILY_RUINS_CORE_LIGHT_FILAMENT" -> "今日目标需要在断碑遗迹收拢丹光细缕，稳住金丹气机后带回丹光碎片，接上照影台材料循环。";
            case "DAILY_RUINS_DAIS_SWORD_MARK" -> "今日目标需要循剑痕引光，去断碑遗迹追摹台边剑痕，把遗迹剑片与丹光炼器路线接回丹光小剑。";
            case "DAILY_ASH_BELL_TUNING" -> "今日目标需要完成灰响调炉，去炼器台温养灰响铃余韵，把炉心灰晶与焦骨板接回筑基符器循环。";
            case "DAILY_ASH_HEARTH_STILLNESS" -> "今日目标需要完成熔窟定息，去洞府稳住炉心灰晶与火息，把补给炼制和洞府调息接回筑基中段循环。";
            case "DAILY_MINE_SWORD_BLANK_TEMPERING" -> "今日目标需要完成剑坯温养，去炼器台把黑石矿脉带回的剑坯锋意温稳，为后续丹光小剑准备遗迹剑片。";
            case "DAILY_MINE_SWORD_TRIAL_REFORGE" -> "今日目标需要完成试剑回炉，去炼器台复核矿槽试剑影留下的剑痕，把黑铁矿气和遗迹剑片循环接稳。";
            case "DAILY_MINE_SWORD_DOSSIER_PROOFING" -> "今日目标需要完成试剑卷宗校样，去炼器台复核宗门抄录的黑铁矿账和遗迹剑片残注，把卷宗样本整理成可重复校验的筑基材料循环。";
            case "DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW" -> "今日目标需要完成试剑剑印复校，去炼器台把佩印后的黑铁矿账、咸灵墨痕和剑印余意重新对齐。";
            case "DAILY_CORE_LIGHT_TEMPERING" -> "今日目标需要完成金丹照影温养，去洞府收束初成金丹的外放灵压，把熔窟定息丹和丹光碎片循环接稳。";
            case "DAILY_CORE_LIGHT_EDGE_TUNING" -> "今日目标需要完成丹光试锋，去炼器台温养丹光小剑，把遗迹剑片与丹光碎片接回金丹初期炼器循环。";
            case "DAILY_CORE_PATTERN_TUNING" -> "今日目标需要完成回廊调纹，先去炼器台把丹纹回廊余痕调成可重复派遣的稳纹路线。";
            case "DAILY_CORE_PATTERN_CHARM_TEMPERING" -> "今日目标需要完成定佩温养，去炼器台把丹纹定佩、潮灵墨和丹光碎片接成稳定的金丹期护身循环。";
            case "DAILY_CORE_PATTERN_CHARM_PATROL" -> "今日目标需要完成定佩巡纹，去炼器台复核丹纹定佩的回压痕路，维持潮灵墨与丹光碎片的后续循环。";
            case "DAILY_SECT_MINE_SWORD_BLANK" -> "今日目标需要完成矿槽剑坯宗门校验，去宗门领取校验差事，把剑坯样本接回宗门贡献与丹光小剑前置循环。";
            case "DAILY_SECT_MINE_SWORD_TRIAL_REVIEW" -> "今日目标需要完成矿槽试剑宗门复核，去宗门提交试剑回炉记录，把温锋剑的筑基试剑结果归档。";
            case "DAILY_SECT_MINE_SWORD_DOSSIER_COPY" -> "今日目标需要完成试剑卷宗抄录，去宗门把矿槽试剑卷宗备份成册，接稳黑铁矿和遗迹剑片的后续材料循环。";
            case "DAILY_MINE_SWORD_TRIAL_SHADE" -> "今日目标需要击破矿槽试剑影，去斗法页挑战黑石矿脉旧剑槽残影，把温锋初淬后的筑基战力校验完。";
            case "DAILY_CORE_SEED_PILL" -> "今日目标需要炼制凝丹引，先确认炉心灰晶、熔窟定息丹和遗迹剑片是否齐备。";
            case "DAILY_CORE_PRESSURE_PILL" -> "今日目标需要炼制丹压丸，先确认丹光碎片、熔窟定息丹和咸灵墨是否齐备。";
            case "DAILY_CORE_LIGHT_SWORD" -> "今日目标需要锻造丹光小剑，先确认丹光碎片、遗迹剑片和炉心灰晶是否齐备。";
            case "DAILY_MINE_SWORD_BLANK_EDGE" -> "今日目标需要锻造矿槽温锋剑，先确认遗迹剑片、黑铁矿和铁脉心是否齐备，把剑坯温养接成筑基过渡武器。";
            case "DAILY_MINE_SWORD_DOSSIER_SIGIL" -> "今日目标需要锻造试剑校样剑印，先确认黑铁矿、遗迹剑片和咸灵墨是否齐备，把卷宗校样接成筑基护符循环。";
            case "DAILY_CORE_PATTERN_TALISMAN" -> "今日目标需要绘制丹纹护符，先确认丹光碎片、咸灵墨和灰响铃是否齐备。";
            case "DAILY_CORE_PATTERN_SETTLED_CHARM" -> "今日目标需要重调丹纹定佩，先确认丹纹护符、丹光碎片和潮灵墨是否齐备。";
            default -> "";
        });
    }

    private Player player(String realm) {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm(realm);
        player.setExp(0L);
        return player;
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
