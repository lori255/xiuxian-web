package com.xiuxian.game.achievement.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.entity.AchievementTemplate;
import com.xiuxian.game.achievement.entity.PlayerAchievement;
import com.xiuxian.game.achievement.mapper.AchievementTemplateMapper;
import com.xiuxian.game.achievement.mapper.PlayerAchievementMapper;
import com.xiuxian.game.achievement.mapper.PlayerTitleMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.service.WorldService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AchievementServiceTest {

    private static final long PLAYER_ID = 1L;

    private AchievementTemplateMapper achievementTemplateMapper;
    private PlayerAchievementMapper playerAchievementMapper;
    private PlayerTitleMapper playerTitleMapper;
    private RewardService rewardService;
    private WorldService worldService;
    private AchievementService achievementService;

    @BeforeEach
    void setUp() {
        achievementTemplateMapper = mock(AchievementTemplateMapper.class);
        playerAchievementMapper = mock(PlayerAchievementMapper.class);
        playerTitleMapper = mock(PlayerTitleMapper.class);
        rewardService = mock(RewardService.class);
        worldService = mock(WorldService.class);
        PlayerService playerService = mock(PlayerService.class);
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("青云");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        achievementService = new AchievementService(
                achievementTemplateMapper,
                playerAchievementMapper,
                mock(TitleTemplateMapper.class),
                playerTitleMapper,
                playerService,
                rewardService,
                worldService,
                new ObjectMapper(),
                mock(RealtimeEventService.class)
        );
    }

    @Test
    void recordActionCompletesNpcSpecificBattleAchievement() {
        AchievementTemplate template = coreLightShadeAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));

        achievementService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"CORE_LIGHT_SHADE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_DUELIST"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_SHADE_WIN");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：照影定丹"), any(), any());
    }

    @Test
    void recordActionIgnoresNpcSpecificBattleAchievementWhenNpcDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightShadeAchievement()));

        achievementService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"ASH_BONE_HUNTER\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesLongTaskAchievementByTaskCode() {
        AchievementTemplate template = coreLightEdgeTunedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_EDGE_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_EDGE_TUNED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：试锋守光"), any(), any());
    }

    @Test
    void recordActionIgnoresLongTaskAchievementWhenTaskCodeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightEdgeTunedAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_TEMPERING_240M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesAshBellTunedAchievementByTaskCode() {
        AchievementTemplate template = ashBellTunedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_BELL_TUNING_180M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("ASH_BELL_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "ASH_BELL_TUNED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：灰响入炉"), any(), any());
    }

    @Test
    void recordActionIgnoresAshBellTunedAchievementWhenTaskCodeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(ashBellTunedAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_HEARTH_STILLNESS_180M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordBlankTemperedAchievementByTaskCode() {
        AchievementTemplate template = mineSwordBlankTemperedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_BLANK_TEMPERING_150M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_BLANK_TEMPERER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_BLANK_TEMPERED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：剑坯温炉"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordBlankTemperedAchievementWhenTaskCodeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordBlankTemperedAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_BELL_TUNING_180M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesAshHearthStilledAchievementByTaskCode() {
        AchievementTemplate template = ashHearthStilledAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_HEARTH_STILLNESS_180M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("ASH_HEARTH_STEWARD"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "ASH_HEARTH_STILLED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：熔息入定"), any(), any());
    }

    @Test
    void recordActionIgnoresAshHearthStilledAchievementWhenTaskCodeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(ashHearthStilledAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"ASH_BELL_TUNING_180M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCoreLightExploreAchievementWithTwoMatchingRewards() {
        AchievementTemplate template = coreLightRuinsRouteAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 2, "{\"regionId\":\"2005\",\"success\":\"true\",\"rewardItem\":\"CORE_LIGHT_FRAGMENT\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_PATHFINDER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_RUINS_ROUTE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：照影寻纹"), any(), any());
    }

    @Test
    void recordActionIgnoresCoreLightExploreAchievementWhenRewardDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightRuinsRouteAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"regionId\":\"2005\",\"success\":\"true\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCoreLightClueChainAchievementByChainCode() {
        AchievementTemplate template = coreLightClueChainAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 3, "{\"chainCode\":\"CORE_LIGHT_CLUE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_CLUE_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_CLUE_CHAIN");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹纹引路"), any(), any());
    }

    @Test
    void recordActionIgnoresCoreLightClueChainAchievementWhenChainDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightClueChainAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 3, "{\"chainCode\":\"ASH_VAULT_CLUE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternCorridorAchievementByChainCode() {
        AchievementTemplate template = corePatternCorridorAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 3, "{\"chainCode\":\"CORE_PATTERN_CORRIDOR\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_CORRIDOR_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_CORRIDOR_CHAIN");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：回廊定纹"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternCorridorAchievementWhenChainDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternCorridorAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 3, "{\"chainCode\":\"CORE_LIGHT_CLUE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMarketPatternInkTradeAchievementByEventChoiceAndReward() {
        AchievementTemplate template = marketPatternInkTradeAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_INK_QUOTE\",\"eventType\":\"MERCHANT\",\"regionId\":\"2001\",\"choice\":\"TRADE_FOR_PATTERN_INK\",\"success\":\"true\",\"rewardItem\":\"BRINE_SPIRIT_INK\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("PATTERN_INK_QUOTE_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MARKET_PATTERN_INK_TRADED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：墨价入册"), any(), any());
    }

    @Test
    void recordActionIgnoresMarketPatternInkTradeAchievementWhenChoiceDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(marketPatternInkTradeAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_INK_QUOTE\",\"eventType\":\"MERCHANT\",\"regionId\":\"2001\",\"choice\":\"CHECK_PATTERN_INK_QUOTE\",\"success\":\"true\",\"rewardItem\":\"\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMarketPatternLedgerAchievementWhenChainCompleted() {
        AchievementTemplate template = marketPatternLedgerAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"chainName\":\"青云墨账\",\"nodeId\":15001,\"step\":3,\"choice\":\"FILE_PATTERN_LEDGER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("PATTERN_LEDGER_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MARKET_PATTERN_LEDGER_DONE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：青云墨账"), any(), any());
    }

    @Test
    void recordActionIgnoresMarketPatternLedgerAchievementBeforeCompletion() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(marketPatternLedgerAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"chainName\":\"青云墨账\",\"nodeId\":15001,\"step\":2,\"choice\":\"VERIFY_RUBBING\",\"effect\":\"CLUE\",\"status\":\"ACTIVE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMarketPatternLedgerReviewAchievementWhenBuyingInkSample() {
        AchievementTemplate template = marketPatternLedgerReviewAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"eventType\":\"MERCHANT\",\"regionId\":\"2001\",\"choice\":\"BUY_LEDGER_INK_SAMPLE\",\"success\":\"true\",\"rewardItem\":\"BRINE_SPIRIT_INK\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("LEDGER_REVIEWER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MARKET_PATTERN_LEDGER_REVIEWED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：墨账复核"), any(), any());
    }

    @Test
    void recordActionCompletesFerryTidewardStockAchievementWhenBuyingPill() {
        AchievementTemplate template = ferryTidewardStockAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FERRY_TIDEWARD_STOCK\",\"eventType\":\"MERCHANT\",\"regionId\":\"2006\",\"choice\":\"BUY_TIDEWARD_PILL\",\"success\":\"true\",\"rewardItem\":\"TIDEWARD_PILL\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("TIDEWARD_STOCKER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "FERRY_TIDEWARD_STOCKED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：避潮备药"), any(), any());
    }

    @Test
    void recordActionCompletesCoreDaisPatrolAchievementWhenSectTaskMatches() {
        AchievementTemplate template = coreDaisPatrolAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 70, "{\"taskCode\":\"SECT_CORE_DAIS_PATROL\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_DAIS_PATROL_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "SECT_CORE_DAIS_PATROL_DONE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：台痕归宗"), any(), any());
    }

    @Test
    void recordActionIgnoresCoreDaisPatrolAchievementWhenSectTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreDaisPatrolAchievement()));

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 70, "{\"taskCode\":\"SECT_CORE_PATTERN_TIDE_LOG\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordBlankSectAchievementWhenTaskMatches() {
        AchievementTemplate template = mineSwordBlankSectAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 54, "{\"taskCode\":\"SECT_MINE_SWORD_BLANK\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_MINE_SWORD_BLANK_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "SECT_MINE_SWORD_BLANK_DONE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：矿槽归宗"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordBlankSectAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordBlankSectAchievement()));

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 54, "{\"taskCode\":\"SECT_CORE_DAIS_PATROL\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordTrialReviewSectAchievementWhenTaskMatches() {
        AchievementTemplate template = mineSwordTrialReviewSectAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 58, "{\"taskCode\":\"SECT_MINE_SWORD_TRIAL_REVIEW\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_MINE_SWORD_TRIAL_REVIEWER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "SECT_MINE_SWORD_TRIAL_REVIEW_DONE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：试剑归宗"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordTrialReviewSectAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordTrialReviewSectAchievement()));

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 58, "{\"taskCode\":\"SECT_MINE_SWORD_BLANK\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordDossierSectCopyAchievementWhenTaskMatches() {
        AchievementTemplate template = mineSwordDossierSectCopyAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 60, "{\"taskCode\":\"SECT_MINE_SWORD_DOSSIER_COPY\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_MINE_SWORD_DOSSIER_SCRIBE"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "SECT_MINE_SWORD_DOSSIER_COPIED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：卷宗抄录"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordDossierSectCopyAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordDossierSectCopyAchievement()));

        achievementService.recordAction(PLAYER_ID, "SECT_CONTRIBUTION", 60, "{\"taskCode\":\"SECT_MINE_SWORD_TRIAL_REVIEW\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordDossierProofingAchievementWhenTaskMatches() {
        AchievementTemplate template = mineSwordDossierProofingAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_DOSSIER_PROOFING_180M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_DOSSIER_PROOFREADER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_DOSSIER_PROOFED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：卷宗校样"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordDossierProofingAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordDossierProofingAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_TRIAL_REFORGE_120M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordDossierSigilReviewAchievementWhenTaskMatches() {
        AchievementTemplate template = mineSwordDossierSigilReviewAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_DOSSIER_SIGIL_REVIEWER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_DOSSIER_SIGIL_REVIEWED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：剑印复校"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordDossierSigilReviewAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordDossierSigilReviewAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_DOSSIER_PROOFING_180M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordTrialDossierAchievementWhenChainFilingMatches() {
        AchievementTemplate template = mineSwordTrialDossierAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"choice\":\"FILE_TRIAL_DOSSIER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_TRIAL_DOSSIER_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_TRIAL_DOSSIER_FILED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：试剑成卷"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordTrialDossierAchievementWhenChoiceDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordTrialDossierAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"choice\":\"SEND_COPY_TO_SECT\",\"effect\":\"SECT\",\"status\":\"COMPLETED\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordTrialDossierSectArchiveAchievementWhenCopySent() {
        AchievementTemplate template = mineSwordTrialDossierSectArchiveAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"choice\":\"SEND_COPY_TO_SECT\",\"effect\":\"SECT\",\"status\":\"COMPLETED\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_TRIAL_DOSSIER_ARCHIVED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：试剑留档"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordTrialDossierSectArchiveAchievementWhenChoiceDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordTrialDossierSectArchiveAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"choice\":\"FILE_TRIAL_DOSSIER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternTalismanShopAchievementWhenItemMatches() {
        AchievementTemplate template = corePatternTalismanShopAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_SHOP_PURCHASE", 1, "{\"shopItemId\":\"703\",\"itemCode\":\"CORE_PATTERN_TALISMAN\",\"costContribution\":\"240\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_PATTERN_TALISMAN_BUYER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "SECT_CORE_PATTERN_TALISMAN_BOUGHT");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：宗坊入符"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternTalismanShopAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternTalismanShopAchievement()));

        achievementService.recordAction(PLAYER_ID, "SECT_SHOP_PURCHASE", 1, "{\"shopItemId\":\"702\",\"itemCode\":\"CORE_LIGHT_FRAGMENT\",\"costContribution\":\"220\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesFirstSectShopPurchaseAchievementForAnyShopItem() {
        AchievementTemplate template = firstSectShopPurchaseAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_SHOP_PURCHASE", 1, "{\"shopItemId\":\"702\",\"itemCode\":\"CORE_LIGHT_FRAGMENT\",\"costContribution\":\"220\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_SHOP_BUYER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "FIRST_SECT_SHOP_PURCHASE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：宗坊初兑"), any(), any());
    }

    @Test
    void recordActionCompletesGenericAndCorePatternShopAchievementsTogether() {
        AchievementTemplate first = firstSectShopPurchaseAchievement();
        AchievementTemplate corePattern = corePatternTalismanShopAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(first, corePattern));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "SECT_SHOP_PURCHASE", 1, "{\"shopItemId\":\"703\",\"itemCode\":\"CORE_PATTERN_TALISMAN\",\"costContribution\":\"240\"}");

        verify(playerAchievementMapper, org.mockito.Mockito.times(2)).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_SHOP_BUYER"), eq(0), any());
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("SECT_PATTERN_TALISMAN_BUYER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, first.getRewardJson(), "ACHIEVEMENT", "FIRST_SECT_SHOP_PURCHASE");
        verify(rewardService).grant(PLAYER_ID, corePattern.getRewardJson(), "ACHIEVEMENT", "SECT_CORE_PATTERN_TALISMAN_BOUGHT");
    }

    @Test
    void recordActionCompletesCorePatternTalismanEquipAchievementWhenItemMatches() {
        AchievementTemplate template = corePatternTalismanEquippedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_PATTERN_TALISMAN\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_TALISMAN_WEARER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_TALISMAN_EQUIPPED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：佩纹稳息"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternTalismanEquipAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternTalismanEquippedAchievement()));

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_PATTERN_SETTLED_CHARM\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternSettledCharmEquipAchievementWhenItemMatches() {
        AchievementTemplate template = corePatternSettledCharmEquippedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_PATTERN_SETTLED_CHARM\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_SETTLED_CHARM_WEARER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_SETTLED_CHARM_EQUIPPED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：定佩合息"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternSettledCharmEquipAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternSettledCharmEquippedAchievement()));

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_PATTERN_TALISMAN\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCoreLightCharmEquipAchievementWhenItemMatches() {
        AchievementTemplate template = coreLightCharmEquippedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_LIGHT_CHARM\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_CHARM_WEARER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_CHARM_EQUIPPED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹光护坠"), any(), any());
    }

    @Test
    void recordActionIgnoresCoreLightCharmEquipAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightCharmEquippedAchievement()));

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_PATTERN_TALISMAN\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCoreLightSwordEquipAchievementWhenItemMatches() {
        AchievementTemplate template = coreLightSwordEquippedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_LIGHT_SWORD\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_SWORD_WIELDER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_SWORD_EQUIPPED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹光执锋"), any(), any());
    }

    @Test
    void recordActionCompletesMineSwordBlankEdgeEquipAchievementWhenItemMatches() {
        AchievementTemplate template = mineSwordBlankEdgeEquippedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"MINE_SWORD_BLANK_EDGE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_BLANK_EDGE_WIELDER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_BLANK_EDGE_EQUIPPED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：温锋执剑"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordBlankEdgeEquipAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordBlankEdgeEquippedAchievement()));

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_LIGHT_SWORD\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordDossierSigilEquipAchievementWhenItemMatches() {
        AchievementTemplate template = mineSwordDossierSigilEquippedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"MINE_SWORD_DOSSIER_SIGIL\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_DOSSIER_SIGIL_WEARER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：佩印稳卷"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordDossierSigilEquipAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordDossierSigilEquippedAchievement()));

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"MINE_SWORD_BLANK_EDGE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresCoreLightSwordEquipAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightSwordEquippedAchievement()));

        achievementService.recordAction(PLAYER_ID, "EQUIP_ITEM", 1, "{\"itemCode\":\"CORE_LIGHT_CHARM\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCoreLightSwordUpgradeAchievementWhenItemMatches() {
        AchievementTemplate template = coreLightSwordUpgradedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "UPGRADE_EQUIPMENT", 1, "{\"itemCode\":\"CORE_LIGHT_SWORD\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_LIGHT_SWORD_FORGED_HAND"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_LIGHT_SWORD_UPGRADED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹光淬锋"), any(), any());
    }

    @Test
    void recordActionCompletesMineSwordBlankEdgeUpgradeAchievementWhenItemMatches() {
        AchievementTemplate template = mineSwordBlankEdgeUpgradedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "UPGRADE_EQUIPMENT", 1, "{\"itemCode\":\"MINE_SWORD_BLANK_EDGE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_BLANK_EDGE_FORGED_HAND"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_BLANK_EDGE_UPGRADED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：温锋初淬"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordBlankEdgeUpgradeAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordBlankEdgeUpgradedAchievement()));

        achievementService.recordAction(PLAYER_ID, "UPGRADE_EQUIPMENT", 1, "{\"itemCode\":\"CORE_LIGHT_SWORD\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresCoreLightSwordUpgradeAchievementWhenItemDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(coreLightSwordUpgradedAchievement()));

        achievementService.recordAction(PLAYER_ID, "UPGRADE_EQUIPMENT", 1, "{\"itemCode\":\"CORE_LIGHT_CHARM\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesFieldDewPouchAchievementWhenStabilizingPill() {
        AchievementTemplate template = fieldDewPouchAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FIELD_DEW_POUCH\",\"eventType\":\"GATHER\",\"regionId\":\"2002\",\"choice\":\"STABILIZE_CLEAR_PILL\",\"success\":\"true\",\"rewardItem\":\"CLEAR_TOXIN_PILL\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("FIELD_DEW_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "FIELD_DEW_POUCH_STABILIZED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：清露成丹"), any(), any());
    }

    @Test
    void recordActionIgnoresFieldDewPouchAchievementWhenOnlyFilteringDew() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(fieldDewPouchAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FIELD_DEW_POUCH\",\"eventType\":\"GATHER\",\"regionId\":\"2002\",\"choice\":\"FILTER_WARM_DEW\",\"success\":\"true\",\"rewardItem\":\"WARM_JADE_DEW\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineBracerCacheAchievementWhenPryingVeinCore() {
        AchievementTemplate template = mineBracerCacheAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_BRACER_CACHE\",\"eventType\":\"GATHER\",\"regionId\":\"2007\",\"choice\":\"PRY_VEIN_CORE\",\"success\":\"true\",\"rewardItem\":\"IRON_VEIN_CORE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("BRACER_CACHE_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_BRACER_CACHE_OPENED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：铁心入匣"), any(), any());
    }

    @Test
    void recordActionIgnoresMineBracerCacheAchievementWhenOnlyRefittingLining() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineBracerCacheAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_BRACER_CACHE\",\"eventType\":\"GATHER\",\"regionId\":\"2007\",\"choice\":\"REFIT_BRACER_LINING\",\"success\":\"true\",\"rewardItem\":\"STONE_VEIN_SAND\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordBlankAchievementWhenPryingSharpFragment() {
        AchievementTemplate template = mineSwordBlankAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_SWORD_BLANK_SLOT\",\"eventType\":\"GATHER\",\"regionId\":\"2007\",\"choice\":\"PRY_SHARP_FRAGMENT\",\"success\":\"true\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_BLANK_TRACER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_BLANK_FRAGMENT_PRIED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：矿槽引锋"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordBlankAchievementWhenOnlySortingBlanks() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordBlankAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_SWORD_BLANK_SLOT\",\"eventType\":\"GATHER\",\"regionId\":\"2007\",\"choice\":\"SORT_SWORD_BLANKS\",\"success\":\"true\",\"rewardItem\":\"BLACK_IRON_ORE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesWasteBoneCacheAchievementWhenOpeningCache() {
        AchievementTemplate template = wasteBoneCacheAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"WASTE_BONE_CACHE\",\"eventType\":\"GATHER\",\"regionId\":\"2008\",\"choice\":\"OPEN_CACHE\",\"success\":\"true\",\"rewardItem\":\"SCORCHED_BONE_PLATE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("BONE_CACHE_BREAKER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "WASTE_BONE_CACHE_OPENED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：焦板入匣"), any(), any());
    }

    @Test
    void recordActionIgnoresWasteBoneCacheAchievementWhenOnlyTakingDust() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(wasteBoneCacheAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"WASTE_BONE_CACHE\",\"eventType\":\"GATHER\",\"regionId\":\"2008\",\"choice\":\"TAKE_ONLY_DUST\",\"success\":\"true\",\"rewardItem\":\"ASH_BONE_DUST\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresMarketPatternLedgerReviewAchievementWhenOnlyRecheckingLines() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(marketPatternLedgerReviewAchievement()));

        achievementService.recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"eventType\":\"MERCHANT\",\"regionId\":\"2001\",\"choice\":\"RECHECK_LEDGER_LINES\",\"success\":\"true\",\"rewardItem\":\"\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternCorridorTunedAchievementByTaskCode() {
        AchievementTemplate template = corePatternCorridorTunedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_CORRIDOR_TUNING_240M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_TUNER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_CORRIDOR_TUNED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：回廊调纹"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternCorridorTunedAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternCorridorTunedAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_WARDING_240M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternCharmTemperedAchievementByTaskCode() {
        AchievementTemplate template = corePatternCharmTemperedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_CHARM_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_CHARM_TEMPERED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：定佩温养"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternCharmTemperedAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternCharmTemperedAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_CORRIDOR_TUNING_240M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternTalismanAchievementByRecipeCode() {
        AchievementTemplate template = corePatternTalismanAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_INSCRIBER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_TALISMAN_CRAFT");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹纹入符"), any(), any());
    }

    @Test
    void recordActionCompletesTidewardPillCraftedAchievementByRecipeCode() {
        AchievementTemplate template = tidewardPillCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"TIDEWARD_PILL_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("TIDEWARD_BREWER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "TIDEWARD_PILL_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：潮丹入炉"), any(), any());
    }

    @Test
    void recordActionCompletesStreamJadeCharmCraftedAchievementByRecipeCode() {
        AchievementTemplate template = streamJadeCharmCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"STREAM_JADE_CHARM_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("STREAM_JADE_CHARMER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "STREAM_JADE_CHARM_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：溪玉成坠"), any(), any());
    }

    @Test
    void recordActionCompletesVeinGuardBracerCraftedAchievementByRecipeCode() {
        AchievementTemplate template = veinGuardBracerCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"VEIN_GUARD_BRACER_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("VEIN_GUARD_BRACER_SMITH"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "VEIN_GUARD_BRACER_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：护脉成甲"), any(), any());
    }

    @Test
    void recordActionCompletesAshGuardPowderCraftedAchievementByRecipeCode() {
        AchievementTemplate template = ashGuardPowderCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"ASH_GUARD_POWDER_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("ASH_GUARD_APOTHECARY"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "ASH_GUARD_POWDER_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：灰散护脉"), any(), any());
    }

    @Test
    void recordActionCompletesAshResonanceBellCraftedAchievementByRecipeCode() {
        AchievementTemplate template = ashResonanceBellCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"ASH_RESONANCE_BELL_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("ASH_BELL_FORGER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "ASH_RESONANCE_BELL_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：灰铃定响"), any(), any());
    }

    @Test
    void recordActionIgnoresAshResonanceBellCraftedAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(ashResonanceBellCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"VAULT_STILLNESS_PILL_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresAshGuardPowderCraftedAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(ashGuardPowderCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CHARRED_BONE_ARMGUARD_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresVeinGuardBracerCraftedAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(veinGuardBracerCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"STREAM_JADE_CHARM_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresStreamJadeCharmCraftedAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(streamJadeCharmCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"TIDEWARD_PILL_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresTidewardPillCraftedAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(tidewardPillCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"VEIN_STABILIZING_PILL_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternSettledCharmAchievementByRecipeCode() {
        AchievementTemplate template = corePatternSettledCharmAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PATTERN_SETTLED_CHARM_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_SETTLER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_SETTLED_CHARM_CRAFT");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹纹定佩"), any(), any());
    }

    @Test
    void recordActionCompletesMineSwordBlankEdgeAchievementByRecipeCode() {
        AchievementTemplate template = mineSwordBlankEdgeCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_BLANK_EDGE_SMITH"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_BLANK_EDGE_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：矿槽温锋"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordBlankEdgeAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordBlankEdgeCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordDossierSigilAchievementByRecipeCode() {
        AchievementTemplate template = mineSwordDossierSigilCraftedAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"MINE_SWORD_DOSSIER_SIGIL_RECIPE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_DOSSIER_SIGIL_SMITH"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_DOSSIER_SIGIL_CRAFTED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：校样成印"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordDossierSigilAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordDossierSigilCraftedAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresCorePatternSettledCharmAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternSettledCharmAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionIgnoresCorePatternTalismanAchievementWhenRecipeDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternTalismanAchievement()));

        achievementService.recordAction(PLAYER_ID, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternTracingAchievementByTaskCode() {
        AchievementTemplate template = corePatternTracingAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_TRACER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_TRACING_DONE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹纹复描"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternTracingAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternTracingAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternWardingAchievementByTaskCode() {
        AchievementTemplate template = corePatternWardingAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_WARDING_240M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_WARDER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_WARDING_DONE");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：守影定纹"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternWardingAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternWardingAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternWardenAchievementByNpcCode() {
        AchievementTemplate template = corePatternWardenAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"CORE_PATTERN_WARDEN\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_BREAKER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_WARDEN_WIN");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：破纹定影"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternWardenAchievementWhenNpcDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternWardenAchievement()));

        achievementService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"CORE_LIGHT_SHADE\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordTrialShadeAchievementByNpcCode() {
        AchievementTemplate template = mineSwordTrialShadeAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"MINE_SWORD_TRIAL_SHADE\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_TRIAL_BREAKER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_TRIAL_SHADE_WIN");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：矿槽试剑"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordTrialShadeAchievementWhenNpcDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordTrialShadeAchievement()));

        achievementService.recordAction(PLAYER_ID, "BATTLE", 1, "{\"npc\":\"CORE_PATTERN_WARDEN\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesMineSwordTrialReforgeAchievementByTaskCode() {
        AchievementTemplate template = mineSwordTrialReforgeAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_TRIAL_REFORGE_120M\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("MINE_SWORD_TRIAL_REFORGER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "MINE_SWORD_TRIAL_REFORGED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：试剑回炉"), any(), any());
    }

    @Test
    void recordActionIgnoresMineSwordTrialReforgeAchievementWhenTaskDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(mineSwordTrialReforgeAchievement()));

        achievementService.recordAction(PLAYER_ID, "LONG_TASK", 1, "{\"taskCode\":\"MINE_SWORD_BLANK_TEMPERING_150M\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    @Test
    void recordActionCompletesCorePatternReflowAchievementBySkillCode() {
        AchievementTemplate template = corePatternReflowAchievement();
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(template));
        when(playerAchievementMapper.selectOne(any())).thenReturn(null);

        achievementService.recordAction(PLAYER_ID, "LEARN_SKILL", 1, "{\"skillCode\":\"CORE_PATTERN_REFLOW\"}");

        verify(playerAchievementMapper).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper).grantTitle(any(), eq(PLAYER_ID), eq("CORE_PATTERN_REFLOW_KEEPER"), eq(0), any());
        verify(rewardService).grant(PLAYER_ID, template.getRewardJson(), "ACHIEVEMENT", "CORE_PATTERN_REFLOW_LEARNED");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("ACHIEVEMENT"), eq("青云达成成就：丹纹回息"), any(), any());
    }

    @Test
    void recordActionIgnoresCorePatternReflowAchievementWhenSkillDiffers() {
        when(achievementTemplateMapper.selectList(any())).thenReturn(List.of(corePatternReflowAchievement()));

        achievementService.recordAction(PLAYER_ID, "LEARN_SKILL", 1, "{\"skillCode\":\"CORE_PATTERN_GUARD\"}");

        verify(playerAchievementMapper, never()).insert(any(PlayerAchievement.class));
        verify(playerTitleMapper, never()).grantTitle(any(), eq(PLAYER_ID), any(), eq(0), any());
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("ACHIEVEMENT"), any());
    }

    private AchievementTemplate coreLightShadeAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8132L);
        template.setCode("CORE_LIGHT_SHADE_WIN");
        template.setName("照影定丹");
        template.setAchievementType("BATTLE");
        template.setConditionJson("{\"actionType\":\"BATTLE\",\"targetCount\":1,\"detail\":{\"npc\":\"CORE_LIGHT_SHADE\"}}");
        template.setRewardJson("{\"exp\":390,\"spiritStone\":108,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_LIGHT_DUELIST");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreLightEdgeTunedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8134L);
        template.setCode("CORE_LIGHT_EDGE_TUNED");
        template.setName("试锋守光");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"CORE_LIGHT_EDGE_TUNING_240M\"}}");
        template.setRewardJson("{\"exp\":360,\"spiritStone\":96,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_LIGHT_EDGE_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate ashBellTunedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8160L);
        template.setCode("ASH_BELL_TUNED");
        template.setName("灰响入炉");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"ASH_BELL_TUNING_180M\"}}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":62,\"items\":[{\"code\":\"ASH_HEART_CINDER\",\"quantity\":1}]}");
        template.setTitleCode("ASH_BELL_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordBlankTemperedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8176L);
        template.setCode("MINE_SWORD_BLANK_TEMPERED");
        template.setName("剑坯温炉");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"MINE_SWORD_BLANK_TEMPERING_150M\"}}");
        template.setRewardJson("{\"exp\":220,\"spiritStone\":58,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_BLANK_TEMPERER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate ashHearthStilledAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8161L);
        template.setCode("ASH_HEARTH_STILLED");
        template.setName("熔息入定");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"ASH_HEARTH_STILLNESS_180M\"}}");
        template.setRewardJson("{\"exp\":230,\"spiritStone\":60,\"items\":[{\"code\":\"ASH_GUARD_POWDER\",\"quantity\":1}]}");
        template.setTitleCode("ASH_HEARTH_STEWARD");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreLightRuinsRouteAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8135L);
        template.setCode("CORE_LIGHT_RUINS_ROUTE");
        template.setName("照影寻纹");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":2,\"detail\":{\"regionId\":\"2005\",\"success\":\"true\",\"rewardItem\":\"CORE_LIGHT_FRAGMENT\"}}");
        template.setRewardJson("{\"exp\":340,\"spiritStone\":92,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("CORE_LIGHT_PATHFINDER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreLightClueChainAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8136L);
        template.setCode("CORE_LIGHT_CLUE_CHAIN");
        template.setName("丹纹引路");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":3,\"detail\":{\"chainCode\":\"CORE_LIGHT_CLUE\"}}");
        template.setRewardJson("{\"exp\":380,\"spiritStone\":102,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_LIGHT_CLUE_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternCorridorAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8142L);
        template.setCode("CORE_PATTERN_CORRIDOR_CHAIN");
        template.setName("回廊定纹");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":3,\"detail\":{\"chainCode\":\"CORE_PATTERN_CORRIDOR\"}}");
        template.setRewardJson("{\"exp\":410,\"spiritStone\":116,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1},{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_CORRIDOR_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreDaisPatrolAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8166L);
        template.setCode("SECT_CORE_DAIS_PATROL_DONE");
        template.setName("台痕归宗");
        template.setAchievementType("SECT_CONTRIBUTION");
        template.setConditionJson("{\"actionType\":\"SECT_CONTRIBUTION\",\"targetCount\":70,\"detail\":{\"taskCode\":\"SECT_CORE_DAIS_PATROL\"}}");
        template.setRewardJson("{\"exp\":260,\"spiritStone\":70,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("CORE_DAIS_PATROL_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordBlankSectAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8175L);
        template.setCode("SECT_MINE_SWORD_BLANK_DONE");
        template.setName("矿槽归宗");
        template.setAchievementType("SECT_CONTRIBUTION");
        template.setConditionJson("{\"actionType\":\"SECT_CONTRIBUTION\",\"targetCount\":54,\"detail\":{\"taskCode\":\"SECT_MINE_SWORD_BLANK\"}}");
        template.setRewardJson("{\"exp\":205,\"spiritStone\":54,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("SECT_MINE_SWORD_BLANK_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordTrialReviewSectAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8182L);
        template.setCode("SECT_MINE_SWORD_TRIAL_REVIEW_DONE");
        template.setName("试剑归宗");
        template.setAchievementType("SECT_CONTRIBUTION");
        template.setConditionJson("{\"actionType\":\"SECT_CONTRIBUTION\",\"targetCount\":58,\"detail\":{\"taskCode\":\"SECT_MINE_SWORD_TRIAL_REVIEW\"}}");
        template.setRewardJson("{\"exp\":220,\"spiritStone\":58,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setTitleCode("SECT_MINE_SWORD_TRIAL_REVIEWER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordDossierSectCopyAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8185L);
        template.setCode("SECT_MINE_SWORD_DOSSIER_COPIED");
        template.setName("卷宗抄录");
        template.setAchievementType("SECT_CONTRIBUTION");
        template.setConditionJson("{\"actionType\":\"SECT_CONTRIBUTION\",\"targetCount\":60,\"detail\":{\"taskCode\":\"SECT_MINE_SWORD_DOSSIER_COPY\"}}");
        template.setRewardJson("{\"exp\":205,\"spiritStone\":52,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("SECT_MINE_SWORD_DOSSIER_SCRIBE");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordDossierProofingAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8186L);
        template.setCode("MINE_SWORD_DOSSIER_PROOFED");
        template.setName("卷宗校样");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"MINE_SWORD_DOSSIER_PROOFING_180M\"}}");
        template.setRewardJson("{\"exp\":225,\"spiritStone\":58,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_DOSSIER_PROOFREADER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordDossierSigilReviewAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8189L);
        template.setCode("MINE_SWORD_DOSSIER_SIGIL_REVIEWED");
        template.setName("剑印复校");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M\"}}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":62,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_DOSSIER_SIGIL_REVIEWER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordTrialDossierAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8183L);
        template.setCode("MINE_SWORD_TRIAL_DOSSIER_FILED");
        template.setName("试剑成卷");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"choice\":\"FILE_TRIAL_DOSSIER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}}");
        template.setRewardJson("{\"exp\":210,\"spiritStone\":54,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_TRIAL_DOSSIER_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordTrialDossierSectArchiveAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8184L);
        template.setCode("MINE_SWORD_TRIAL_DOSSIER_ARCHIVED");
        template.setName("试剑留档");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"choice\":\"SEND_COPY_TO_SECT\",\"effect\":\"SECT\",\"status\":\"COMPLETED\"}}");
        template.setRewardJson("{\"exp\":185,\"spiritStone\":46,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternTalismanShopAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8167L);
        template.setCode("SECT_CORE_PATTERN_TALISMAN_BOUGHT");
        template.setName("宗坊入符");
        template.setAchievementType("SECT_SHOP_PURCHASE");
        template.setConditionJson("{\"actionType\":\"SECT_SHOP_PURCHASE\",\"targetCount\":1,\"detail\":{\"itemCode\":\"CORE_PATTERN_TALISMAN\"}}");
        template.setRewardJson("{\"exp\":240,\"spiritStone\":64,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("SECT_PATTERN_TALISMAN_BUYER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate firstSectShopPurchaseAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8168L);
        template.setCode("FIRST_SECT_SHOP_PURCHASE");
        template.setName("宗坊初兑");
        template.setAchievementType("SECT_SHOP_PURCHASE");
        template.setConditionJson("{\"actionType\":\"SECT_SHOP_PURCHASE\",\"targetCount\":1}");
        template.setRewardJson("{\"exp\":85,\"spiritStone\":18,\"items\":[{\"code\":\"SPIRIT_HERB\",\"quantity\":1}]}");
        template.setTitleCode("SECT_SHOP_BUYER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternTalismanEquippedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8169L);
        template.setCode("CORE_PATTERN_TALISMAN_EQUIPPED");
        template.setName("佩纹稳息");
        template.setAchievementType("EQUIP_ITEM");
        template.setConditionJson("{\"actionType\":\"EQUIP_ITEM\",\"targetCount\":1,\"detail\":{\"itemCode\":\"CORE_PATTERN_TALISMAN\"}}");
        template.setRewardJson("{\"exp\":260,\"spiritStone\":68}");
        template.setTitleCode("CORE_PATTERN_TALISMAN_WEARER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreLightCharmEquippedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8171L);
        template.setCode("CORE_LIGHT_CHARM_EQUIPPED");
        template.setName("丹光护坠");
        template.setAchievementType("EQUIP_ITEM");
        template.setConditionJson("{\"actionType\":\"EQUIP_ITEM\",\"targetCount\":1,\"detail\":{\"itemCode\":\"CORE_LIGHT_CHARM\"}}");
        template.setRewardJson("{\"exp\":160,\"spiritStone\":38}");
        template.setTitleCode("CORE_LIGHT_CHARM_WEARER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreLightSwordEquippedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8172L);
        template.setCode("CORE_LIGHT_SWORD_EQUIPPED");
        template.setName("丹光执锋");
        template.setAchievementType("EQUIP_ITEM");
        template.setConditionJson("{\"actionType\":\"EQUIP_ITEM\",\"targetCount\":1,\"detail\":{\"itemCode\":\"CORE_LIGHT_SWORD\"}}");
        template.setRewardJson("{\"exp\":210,\"spiritStone\":52}");
        template.setTitleCode("CORE_LIGHT_SWORD_WIELDER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordBlankEdgeEquippedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8178L);
        template.setCode("MINE_SWORD_BLANK_EDGE_EQUIPPED");
        template.setName("温锋执剑");
        template.setAchievementType("EQUIP_ITEM");
        template.setConditionJson("{\"actionType\":\"EQUIP_ITEM\",\"targetCount\":1,\"detail\":{\"itemCode\":\"MINE_SWORD_BLANK_EDGE\"}}");
        template.setRewardJson("{\"exp\":180,\"spiritStone\":46}");
        template.setTitleCode("MINE_SWORD_BLANK_EDGE_WIELDER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordDossierSigilEquippedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8188L);
        template.setCode("MINE_SWORD_DOSSIER_SIGIL_EQUIPPED");
        template.setName("佩印稳卷");
        template.setAchievementType("EQUIP_ITEM");
        template.setConditionJson("{\"actionType\":\"EQUIP_ITEM\",\"targetCount\":1,\"detail\":{\"itemCode\":\"MINE_SWORD_DOSSIER_SIGIL\"}}");
        template.setRewardJson("{\"exp\":190,\"spiritStone\":48}");
        template.setTitleCode("MINE_SWORD_DOSSIER_SIGIL_WEARER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate coreLightSwordUpgradedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8173L);
        template.setCode("CORE_LIGHT_SWORD_UPGRADED");
        template.setName("丹光淬锋");
        template.setAchievementType("UPGRADE_EQUIPMENT");
        template.setConditionJson("{\"actionType\":\"UPGRADE_EQUIPMENT\",\"targetCount\":1,\"detail\":{\"itemCode\":\"CORE_LIGHT_SWORD\"}}");
        template.setRewardJson("{\"exp\":250,\"spiritStone\":64}");
        template.setTitleCode("CORE_LIGHT_SWORD_FORGED_HAND");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordBlankEdgeUpgradedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8179L);
        template.setCode("MINE_SWORD_BLANK_EDGE_UPGRADED");
        template.setName("温锋初淬");
        template.setAchievementType("UPGRADE_EQUIPMENT");
        template.setConditionJson("{\"actionType\":\"UPGRADE_EQUIPMENT\",\"targetCount\":1,\"detail\":{\"itemCode\":\"MINE_SWORD_BLANK_EDGE\"}}");
        template.setRewardJson("{\"exp\":205,\"spiritStone\":52}");
        template.setTitleCode("MINE_SWORD_BLANK_EDGE_FORGED_HAND");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternSettledCharmEquippedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8170L);
        template.setCode("CORE_PATTERN_SETTLED_CHARM_EQUIPPED");
        template.setName("定佩合息");
        template.setAchievementType("EQUIP_ITEM");
        template.setConditionJson("{\"actionType\":\"EQUIP_ITEM\",\"targetCount\":1,\"detail\":{\"itemCode\":\"CORE_PATTERN_SETTLED_CHARM\"}}");
        template.setRewardJson("{\"exp\":320,\"spiritStone\":86}");
        template.setTitleCode("CORE_PATTERN_SETTLED_CHARM_WEARER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate marketPatternInkTradeAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8148L);
        template.setCode("MARKET_PATTERN_INK_TRADED");
        template.setName("墨价入册");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"MARKET_PATTERN_INK_QUOTE\",\"choice\":\"TRADE_FOR_PATTERN_INK\",\"rewardItem\":\"BRINE_SPIRIT_INK\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":210,\"spiritStone\":54,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("PATTERN_INK_QUOTE_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate marketPatternLedgerAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8149L);
        template.setCode("MARKET_PATTERN_LEDGER_DONE");
        template.setName("青云墨账");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}}");
        template.setRewardJson("{\"exp\":260,\"spiritStone\":72,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("PATTERN_LEDGER_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate marketPatternLedgerReviewAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8150L);
        template.setCode("MARKET_PATTERN_LEDGER_REVIEWED");
        template.setName("墨账复核");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"choice\":\"BUY_LEDGER_INK_SAMPLE\",\"rewardItem\":\"BRINE_SPIRIT_INK\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":230,\"spiritStone\":60,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("LEDGER_REVIEWER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate ferryTidewardStockAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8151L);
        template.setCode("FERRY_TIDEWARD_STOCKED");
        template.setName("避潮备药");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"FERRY_TIDEWARD_STOCK\",\"choice\":\"BUY_TIDEWARD_PILL\",\"rewardItem\":\"TIDEWARD_PILL\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":170,\"spiritStone\":42,\"items\":[{\"code\":\"WATER_SPIRIT_SHELL\",\"quantity\":1}]}");
        template.setTitleCode("TIDEWARD_STOCKER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate fieldDewPouchAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8154L);
        template.setCode("FIELD_DEW_POUCH_STABILIZED");
        template.setName("清露成丹");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"FIELD_DEW_POUCH\",\"choice\":\"STABILIZE_CLEAR_PILL\",\"rewardItem\":\"CLEAR_TOXIN_PILL\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":150,\"spiritStone\":36,\"items\":[{\"code\":\"WARM_JADE_DEW\",\"quantity\":1}]}");
        template.setTitleCode("FIELD_DEW_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineBracerCacheAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8152L);
        template.setCode("MINE_BRACER_CACHE_OPENED");
        template.setName("铁心入匣");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"MINE_BRACER_CACHE\",\"choice\":\"PRY_VEIN_CORE\",\"rewardItem\":\"IRON_VEIN_CORE\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":180,\"spiritStone\":48,\"items\":[{\"code\":\"STONE_VEIN_SAND\",\"quantity\":1}]}");
        template.setTitleCode("BRACER_CACHE_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordBlankAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8174L);
        template.setCode("MINE_SWORD_BLANK_FRAGMENT_PRIED");
        template.setName("矿槽引锋");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"MINE_SWORD_BLANK_SLOT\",\"choice\":\"PRY_SHARP_FRAGMENT\",\"rewardItem\":\"RUIN_SWORD_FRAGMENT\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":205,\"spiritStone\":54,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_BLANK_TRACER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate wasteBoneCacheAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8153L);
        template.setCode("WASTE_BONE_CACHE_OPENED");
        template.setName("焦板入匣");
        template.setAchievementType("EXPLORE");
        template.setConditionJson("{\"actionType\":\"EXPLORE\",\"targetCount\":1,\"detail\":{\"event\":\"WASTE_BONE_CACHE\",\"choice\":\"OPEN_CACHE\",\"rewardItem\":\"SCORCHED_BONE_PLATE\",\"success\":\"true\"}}");
        template.setRewardJson("{\"exp\":200,\"spiritStone\":52,\"items\":[{\"code\":\"ASH_BONE_DUST\",\"quantity\":1}]}");
        template.setTitleCode("BONE_CACHE_BREAKER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternCorridorTunedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8143L);
        template.setCode("CORE_PATTERN_CORRIDOR_TUNED");
        template.setName("回廊调纹");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"CORE_PATTERN_CORRIDOR_TUNING_240M\"}}");
        template.setRewardJson("{\"exp\":400,\"spiritStone\":112,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_TUNER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternTalismanAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8137L);
        template.setCode("CORE_PATTERN_TALISMAN_CRAFT");
        template.setName("丹纹入符");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}}");
        template.setRewardJson("{\"exp\":395,\"spiritStone\":106,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_INSCRIBER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate tidewardPillCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8155L);
        template.setCode("TIDEWARD_PILL_CRAFTED");
        template.setName("潮丹入炉");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"TIDEWARD_PILL_RECIPE\"}}");
        template.setRewardJson("{\"exp\":145,\"spiritStone\":34,\"items\":[{\"code\":\"WATER_SPIRIT_SHELL\",\"quantity\":1}]}");
        template.setTitleCode("TIDEWARD_BREWER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate streamJadeCharmCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8156L);
        template.setCode("STREAM_JADE_CHARM_CRAFTED");
        template.setName("溪玉成坠");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"STREAM_JADE_CHARM_RECIPE\"}}");
        template.setRewardJson("{\"exp\":148,\"spiritStone\":35,\"items\":[{\"code\":\"STONE_VEIN_SAND\",\"quantity\":1}]}");
        template.setTitleCode("STREAM_JADE_CHARMER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate veinGuardBracerCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8157L);
        template.setCode("VEIN_GUARD_BRACER_CRAFTED");
        template.setName("护脉成甲");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"VEIN_GUARD_BRACER_RECIPE\"}}");
        template.setRewardJson("{\"exp\":160,\"spiritStone\":38,\"items\":[{\"code\":\"IRON_VEIN_CORE\",\"quantity\":1}]}");
        template.setTitleCode("VEIN_GUARD_BRACER_SMITH");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate ashGuardPowderCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8158L);
        template.setCode("ASH_GUARD_POWDER_CRAFTED");
        template.setName("灰散护脉");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"ASH_GUARD_POWDER_RECIPE\"}}");
        template.setRewardJson("{\"exp\":185,\"spiritStone\":44,\"items\":[{\"code\":\"ASH_BONE_DUST\",\"quantity\":1}]}");
        template.setTitleCode("ASH_GUARD_APOTHECARY");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate ashResonanceBellCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8159L);
        template.setCode("ASH_RESONANCE_BELL_CRAFTED");
        template.setName("灰铃定响");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"ASH_RESONANCE_BELL_RECIPE\"}}");
        template.setRewardJson("{\"exp\":225,\"spiritStone\":58,\"items\":[{\"code\":\"SCORCHED_BONE_PLATE\",\"quantity\":1}]}");
        template.setTitleCode("ASH_BELL_FORGER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternSettledCharmAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8144L);
        template.setCode("CORE_PATTERN_SETTLED_CHARM_CRAFT");
        template.setName("丹纹定佩");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"CORE_PATTERN_SETTLED_CHARM_RECIPE\"}}");
        template.setRewardJson("{\"exp\":430,\"spiritStone\":118,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_SETTLER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordBlankEdgeCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8177L);
        template.setCode("MINE_SWORD_BLANK_EDGE_CRAFTED");
        template.setName("矿槽温锋");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":62,\"items\":[{\"code\":\"IRON_VEIN_CORE\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_BLANK_EDGE_SMITH");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordDossierSigilCraftedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8187L);
        template.setCode("MINE_SWORD_DOSSIER_SIGIL_CRAFTED");
        template.setName("校样成印");
        template.setAchievementType("PROFESSION");
        template.setConditionJson("{\"actionType\":\"PROFESSION_CRAFT\",\"targetCount\":1,\"detail\":{\"recipeCode\":\"MINE_SWORD_DOSSIER_SIGIL_RECIPE\"}}");
        template.setRewardJson("{\"exp\":230,\"spiritStone\":60,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_DOSSIER_SIGIL_SMITH");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternCharmTemperedAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8145L);
        template.setCode("CORE_PATTERN_CHARM_TEMPERED");
        template.setName("定佩温养");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M\"}}");
        template.setRewardJson("{\"exp\":450,\"spiritStone\":126,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_CHARM_KEEPER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternTracingAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8138L);
        template.setCode("CORE_PATTERN_TRACING_DONE");
        template.setName("丹纹复描");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"CORE_PATTERN_TRACING_210M\"}}");
        template.setRewardJson("{\"exp\":335,\"spiritStone\":88,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_TRACER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternWardingAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8141L);
        template.setCode("CORE_PATTERN_WARDING_DONE");
        template.setName("守影定纹");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"CORE_PATTERN_WARDING_240M\"}}");
        template.setRewardJson("{\"exp\":380,\"spiritStone\":104,\"items\":[{\"code\":\"CORE_PATTERN_TALISMAN\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_WARDER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternWardenAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8140L);
        template.setCode("CORE_PATTERN_WARDEN_WIN");
        template.setName("破纹定影");
        template.setAchievementType("BATTLE");
        template.setConditionJson("{\"actionType\":\"BATTLE\",\"targetCount\":1,\"detail\":{\"npc\":\"CORE_PATTERN_WARDEN\"}}");
        template.setRewardJson("{\"exp\":420,\"spiritStone\":112,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1},{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_BREAKER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordTrialShadeAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8180L);
        template.setCode("MINE_SWORD_TRIAL_SHADE_WIN");
        template.setName("矿槽试剑");
        template.setAchievementType("BATTLE");
        template.setConditionJson("{\"actionType\":\"BATTLE\",\"targetCount\":1,\"detail\":{\"npc\":\"MINE_SWORD_TRIAL_SHADE\"}}");
        template.setRewardJson("{\"exp\":235,\"spiritStone\":64,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_TRIAL_BREAKER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate mineSwordTrialReforgeAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8181L);
        template.setCode("MINE_SWORD_TRIAL_REFORGED");
        template.setName("试剑回炉");
        template.setAchievementType("LONG_TASK");
        template.setConditionJson("{\"actionType\":\"LONG_TASK\",\"targetCount\":1,\"detail\":{\"taskCode\":\"MINE_SWORD_TRIAL_REFORGE_120M\"}}");
        template.setRewardJson("{\"exp\":215,\"spiritStone\":56,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        template.setTitleCode("MINE_SWORD_TRIAL_REFORGER");
        template.setEnabled(1);
        return template;
    }

    private AchievementTemplate corePatternReflowAchievement() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(8147L);
        template.setCode("CORE_PATTERN_REFLOW_LEARNED");
        template.setName("丹纹回息");
        template.setAchievementType("LEARN_SKILL");
        template.setConditionJson("{\"actionType\":\"LEARN_SKILL\",\"targetCount\":1,\"detail\":{\"skillCode\":\"CORE_PATTERN_REFLOW\"}}");
        template.setRewardJson("{\"exp\":390,\"spiritStone\":104,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        template.setTitleCode("CORE_PATTERN_REFLOW_KEEPER");
        template.setEnabled(1);
        return template;
    }
}
