package com.xiuxian.game.sect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sect.entity.PlayerSectShopPurchase;
import com.xiuxian.game.sect.entity.PlayerSectTask;
import com.xiuxian.game.sect.entity.Sect;
import com.xiuxian.game.sect.entity.SectMember;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.PlayerSectShopPurchaseMapper;
import com.xiuxian.game.sect.mapper.PlayerSectTaskMapper;
import com.xiuxian.game.sect.mapper.SectMapper;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class SectServiceTest {

    private SectMapper sectMapper;
    private SectMemberMapper sectMemberMapper;
    private SectTaskTemplateMapper taskTemplateMapper;
    private PlayerSectTaskMapper playerSectTaskMapper;
    private PlayerSectShopPurchaseMapper shopPurchaseMapper;
    private SectShopItemMapper shopItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private ItemCatalogSourceService itemCatalogSourceService;
    private ItemPresentationService itemPresentationService;
    private RewardService rewardService;
    private GoalService goalService;
    private RarityService rarityService;
    private PlayerMapper playerMapper;
    private SkillMapper skillMapper;
    private PlayerService playerService;
    private GameConfigService gameConfigService;
    private SectService sectService;

    @BeforeEach
    void setUp() {
        sectMapper = mock(SectMapper.class);
        sectMemberMapper = mock(SectMemberMapper.class);
        taskTemplateMapper = mock(SectTaskTemplateMapper.class);
        playerSectTaskMapper = mock(PlayerSectTaskMapper.class);
        shopPurchaseMapper = mock(PlayerSectShopPurchaseMapper.class);
        shopItemMapper = mock(SectShopItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        itemCatalogSourceService = mock(ItemCatalogSourceService.class);
        itemPresentationService = mock(ItemPresentationService.class);
        rewardService = mock(RewardService.class);
        goalService = mock(GoalService.class);
        rarityService = mock(RarityService.class);
        playerMapper = mock(PlayerMapper.class);
        skillMapper = mock(SkillMapper.class);
        playerService = mock(PlayerService.class);
        gameConfigService = mock(GameConfigService.class);

        sectService = new SectService(
                sectMapper,
                sectMemberMapper,
                taskTemplateMapper,
                playerSectTaskMapper,
                shopPurchaseMapper,
                shopItemMapper,
                itemTemplateMapper,
                itemCatalogSourceService,
                itemPresentationService,
                playerMapper,
                skillMapper,
                playerService,
                rewardService,
                goalService,
                mock(RankingService.class),
                rarityService,
                new ObjectMapper(),
                mock(RealtimeEventService.class),
                gameConfigService
        );

        when(sectMemberMapper.selectOne(any())).thenReturn(member(500L));
        when(sectMapper.selectById(500L)).thenReturn(sect());
        when(shopItemMapper.selectById(700L)).thenReturn(shopItem());
        when(itemTemplateMapper.selectById(900L)).thenReturn(itemTemplate());
        when(playerMapper.selectById(1L)).thenReturn(player());
        when(playerService.requirePlayer(1L)).thenReturn(player());
        when(rarityService.getDropWeight(any())).thenReturn(100);
        when(gameConfigService.requiredPositiveInt("sect.daily_task_limit")).thenReturn(5);
        when(gameConfigService.requiredPositiveInt("sect.max_notice_length")).thenReturn(80);
        when(gameConfigService.requiredPositiveInt("sect.max_level")).thenReturn(10);
        when(gameConfigService.requiredIntList("sect.upgrade_costs")).thenReturn(Arrays.asList(2400, 7200, 15000, 30000, 54000, 90000, 140000, 210000, 300000));
    }

    @Test
    void completeGoldenCoreSectTaskGrantsRewardAndContribution() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(162L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(coreLightNotesTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 36L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_CORE_LIGHT_NOTES")))
                .thenReturn(new RewardSummary(220, 44, java.util.List.of("丹光碎片 x1"), java.util.List.of("获得丹光碎片 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_CORE_LIGHT_NOTES");

        assertThat(response.task().code()).isEqualTo("SECT_CORE_LIGHT_NOTES");
        assertThat(response.task().completedToday()).isTrue();
        assertThat(response.member().contribution()).isEqualTo(162L);
        verify(playerMapper).spendSpiritStone(1L, 36L);
        verify(rewardService).grant(eq(1L), eq(coreLightNotesTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_CORE_LIGHT_NOTES"));
        verify(sectMemberMapper).addContribution(100L, 62);
        verify(sectMapper).addFund(500L, 62);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(62), eq("{\"taskCode\":\"SECT_CORE_LIGHT_NOTES\"}"));
    }

    @Test
    void completeCorePatternCopyTaskFeedsTalismanMaterials() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(166L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(corePatternCopyTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 42L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_CORE_PATTERN_COPY")))
                .thenReturn(new RewardSummary(235, 48, java.util.List.of("咸灵墨 x1", "丹光碎片 x1"), java.util.List.of("获得咸灵墨 x1", "获得丹光碎片 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_CORE_PATTERN_COPY");

        assertThat(response.task().code()).isEqualTo("SECT_CORE_PATTERN_COPY");
        assertThat(response.reward().items()).containsExactly("咸灵墨 x1", "丹光碎片 x1");
        assertThat(response.member().contribution()).isEqualTo(166L);
        verify(playerMapper).spendSpiritStone(1L, 42L);
        verify(rewardService).grant(eq(1L), eq(corePatternCopyTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_CORE_PATTERN_COPY"));
        verify(sectMemberMapper).addContribution(100L, 66);
        verify(sectMapper).addFund(500L, 66);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(66), eq("{\"taskCode\":\"SECT_CORE_PATTERN_COPY\"}"));
    }

    @Test
    void completeCorePatternTideLogTaskFeedsInkForReflowLoop() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(168L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(corePatternTideLogTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 38L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_CORE_PATTERN_TIDE_LOG")))
                .thenReturn(new RewardSummary(245, 46, java.util.List.of("咸灵墨 x2"), java.util.List.of("获得咸灵墨 x2")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_CORE_PATTERN_TIDE_LOG");

        assertThat(response.task().code()).isEqualTo("SECT_CORE_PATTERN_TIDE_LOG");
        assertThat(response.reward().items()).containsExactly("咸灵墨 x2");
        assertThat(response.member().contribution()).isEqualTo(168L);
        verify(playerMapper).spendSpiritStone(1L, 38L);
        verify(rewardService).grant(eq(1L), eq(corePatternTideLogTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_CORE_PATTERN_TIDE_LOG"));
        verify(sectMemberMapper).addContribution(100L, 68);
        verify(sectMapper).addFund(500L, 68);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(68), eq("{\"taskCode\":\"SECT_CORE_PATTERN_TIDE_LOG\"}"));
    }

    @Test
    void completeCoreDaisPatrolTaskFeedsInkWithoutCoreLightFragment() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(170L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(coreDaisPatrolTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 40L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_CORE_DAIS_PATROL")))
                .thenReturn(new RewardSummary(250, 48, java.util.List.of("咸灵墨 x1"), java.util.List.of("获得咸灵墨 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_CORE_DAIS_PATROL");

        assertThat(response.task().code()).isEqualTo("SECT_CORE_DAIS_PATROL");
        assertThat(response.reward().items()).containsExactly("咸灵墨 x1");
        assertThat(response.member().contribution()).isEqualTo(170L);
        verify(playerMapper).spendSpiritStone(1L, 40L);
        verify(rewardService).grant(eq(1L), eq(coreDaisPatrolTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_CORE_DAIS_PATROL"));
        verify(sectMemberMapper).addContribution(100L, 70);
        verify(sectMapper).addFund(500L, 70);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(70), eq("{\"taskCode\":\"SECT_CORE_DAIS_PATROL\"}"));
    }

    @Test
    void completeMineSwordBlankTaskFeedsSwordFragmentBridge() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(154L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(mineSwordBlankTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 28L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_MINE_SWORD_BLANK")))
                .thenReturn(new RewardSummary(175, 34, java.util.List.of("遗迹剑片 x1"), java.util.List.of("获得遗迹剑片 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_MINE_SWORD_BLANK");

        assertThat(response.task().code()).isEqualTo("SECT_MINE_SWORD_BLANK");
        assertThat(response.reward().items()).containsExactly("遗迹剑片 x1");
        assertThat(response.member().contribution()).isEqualTo(154L);
        verify(playerMapper).spendSpiritStone(1L, 28L);
        verify(rewardService).grant(eq(1L), eq(mineSwordBlankTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_MINE_SWORD_BLANK"));
        verify(sectMemberMapper).addContribution(100L, 54);
        verify(sectMapper).addFund(500L, 54);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(54), eq("{\"taskCode\":\"SECT_MINE_SWORD_BLANK\"}"));
    }

    @Test
    void completeMineSwordTrialReviewTaskFeedsReforgeReviewRoute() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(158L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(mineSwordTrialReviewTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 30L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_MINE_SWORD_TRIAL_REVIEW")))
                .thenReturn(new RewardSummary(185, 36, java.util.List.of("黑铁矿 x1"), java.util.List.of("获得黑铁矿 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_MINE_SWORD_TRIAL_REVIEW");

        assertThat(response.task().code()).isEqualTo("SECT_MINE_SWORD_TRIAL_REVIEW");
        assertThat(response.reward().items()).containsExactly("黑铁矿 x1");
        assertThat(response.member().contribution()).isEqualTo(158L);
        verify(playerMapper).spendSpiritStone(1L, 30L);
        verify(rewardService).grant(eq(1L), eq(mineSwordTrialReviewTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_MINE_SWORD_TRIAL_REVIEW"));
        verify(sectMemberMapper).addContribution(100L, 58);
        verify(sectMapper).addFund(500L, 58);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(58), eq("{\"taskCode\":\"SECT_MINE_SWORD_TRIAL_REVIEW\"}"));
    }

    @Test
    void completeMineSwordDossierCopyTaskFeedsSectLedgerRoute() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(160L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(mineSwordDossierCopyTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(1L, 24L)).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_MINE_SWORD_DOSSIER_COPY")))
                .thenReturn(new RewardSummary(190, 38, java.util.List.of("黑铁矿 x1", "遗迹剑片 x1"), java.util.List.of("获得黑铁矿 x1", "获得遗迹剑片 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_MINE_SWORD_DOSSIER_COPY");

        assertThat(response.task().code()).isEqualTo("SECT_MINE_SWORD_DOSSIER_COPY");
        assertThat(response.reward().items()).containsExactly("黑铁矿 x1", "遗迹剑片 x1");
        assertThat(response.member().contribution()).isEqualTo(160L);
        verify(playerMapper).spendSpiritStone(1L, 24L);
        verify(rewardService).grant(eq(1L), eq(mineSwordDossierCopyTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_MINE_SWORD_DOSSIER_COPY"));
        verify(sectMemberMapper).addContribution(100L, 60);
        verify(sectMapper).addFund(500L, 60);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(60), eq("{\"taskCode\":\"SECT_MINE_SWORD_DOSSIER_COPY\"}"));
    }

    @Test
    void completeFieldDewPouchTaskFeedsClearToxinSupply() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(126L);
        when(taskTemplateMapper.selectOne(any())).thenReturn(fieldDewPouchTask());
        when(playerSectTaskMapper.insert(any(PlayerSectTask.class))).thenReturn(1);
        when(rewardService.grant(eq(1L), any(), eq("SECT_TASK"), eq("SECT_FIELD_DEW_POUCH")))
                .thenReturn(new RewardSummary(95, 18, java.util.List.of("清灵丹 x1"), java.util.List.of("获得清灵丹 x1")));
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);

        var response = sectService.completeTask(1L, "SECT_FIELD_DEW_POUCH");

        assertThat(response.task().code()).isEqualTo("SECT_FIELD_DEW_POUCH");
        assertThat(response.reward().items()).containsExactly("清灵丹 x1");
        assertThat(response.member().contribution()).isEqualTo(126L);
        verify(playerMapper, never()).spendSpiritStone(any(), any(Long.class));
        verify(rewardService).grant(eq(1L), eq(fieldDewPouchTask().getRewardJson()), eq("SECT_TASK"), eq("SECT_FIELD_DEW_POUCH"));
        verify(sectMemberMapper).addContribution(100L, 26);
        verify(sectMapper).addFund(500L, 26);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(26), eq("{\"taskCode\":\"SECT_FIELD_DEW_POUCH\"}"));
    }

    @Test
    void upgradeConsumesSectFundAndIncreasesLevelForOwner() {
        SectMember owner = member(500L);
        owner.setRole("OWNER");
        Sect sect = sect();
        sect.setFund(2500L);
        Sect upgradedSect = sect();
        upgradedSect.setLevel(2);
        upgradedSect.setFund(100L);
        when(sectMemberMapper.selectOne(any())).thenReturn(owner);
        when(sectMapper.selectById(500L)).thenReturn(sect, upgradedSect);
        when(sectMapper.upgrade(500L, 1, 10, 2400L)).thenReturn(1);
        when(sectMemberMapper.selectById(100L)).thenReturn(owner);

        var response = sectService.upgrade(1L);

        assertThat(response.sect().level()).isEqualTo(2);
        assertThat(response.sect().fund()).isEqualTo(100L);
        assertThat(response.sect().nextLevelCost()).isEqualTo(7200L);
        verify(sectMapper).upgrade(500L, 1, 10, 2400L);
    }

    @Test
    void upgradeRejectsWhenSectFundIsInsufficient() {
        SectMember owner = member(500L);
        owner.setRole("OWNER");
        Sect sect = sect();
        sect.setFund(2399L);
        when(sectMemberMapper.selectOne(any())).thenReturn(owner);
        when(sectMapper.selectById(500L)).thenReturn(sect);

        assertThatThrownBy(() -> sectService.upgrade(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("宗门资金不足，还差 1");

        verify(sectMapper, never()).upgrade(anyLong(), any(Integer.class), any(Integer.class), anyLong());
    }

    @Test
    void upgradeRejectsNonOwner() {
        SectMember member = member(500L);
        member.setRole("MEMBER");
        when(sectMemberMapper.selectOne(any())).thenReturn(member);

        assertThatThrownBy(() -> sectService.upgrade(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有宗主可以升级宗门");

        verify(sectMapper, never()).upgrade(anyLong(), any(Integer.class), any(Integer.class), anyLong());
    }

    @Test
    void upgradeRejectsAtMaxLevel() {
        SectMember owner = member(500L);
        owner.setRole("OWNER");
        Sect sect = sect();
        sect.setLevel(10);
        sect.setFund(999999L);
        when(sectMemberMapper.selectOne(any())).thenReturn(owner);
        when(sectMapper.selectById(500L)).thenReturn(sect);

        assertThatThrownBy(() -> sectService.upgrade(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("宗门已达最高等级");

        verify(sectMapper, never()).upgrade(anyLong(), any(Integer.class), any(Integer.class), anyLong());
    }

    @Test
    void completeSectTaskRejectsWhenDailyFiveTaskLimitReached() {
        when(taskTemplateMapper.selectOne(any())).thenReturn(fieldDewPouchTask());
        when(playerSectTaskMapper.selectList(any())).thenReturn(java.util.List.of(
                sectTaskRecord("SECT_CORE_LIGHT_NOTES"),
                sectTaskRecord("SECT_CORE_PATTERN_COPY"),
                sectTaskRecord("SECT_CORE_PATTERN_TIDE_LOG"),
                sectTaskRecord("SECT_CORE_DAIS_PATROL"),
                sectTaskRecord("SECT_MINE_SWORD_BLANK")
        ));

        assertThatThrownBy(() -> sectService.completeTask(1L, "SECT_FIELD_DEW_POUCH"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("今日宗门任务已完成 5 项");

        verify(playerSectTaskMapper, never()).insert(any(PlayerSectTask.class));
        verify(playerMapper, never()).spendSpiritStone(any(), any(Long.class));
        verify(rewardService, never()).grant(any(), any(), any(), any());
        verify(sectMemberMapper, never()).addContribution(any(), anyLong());
    }

    @Test
    void buyShopItemRejectsWhenWeeklyLimitReachedBeforeSpendingContribution() {
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(700L), any(), eq(1), eq(1)))
                .thenReturn(0);
        when(shopPurchaseMapper.insert(any(PlayerSectShopPurchase.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> sectService.buyShopItem(1L, 700L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("本周兑换次数已用完");

        verify(sectMemberMapper, never()).spendContribution(any(), any(Long.class));
        verify(rewardService, never()).addItem(any(), any(), any(Integer.class));
    }

    @Test
    void buyShopItemConsumesQuotaAndReturnsRemainingLimit() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(40L);
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(700L), any(), eq(1), eq(1)))
                .thenReturn(1);
        when(sectMemberMapper.spendContribution(100L, 60L)).thenReturn(1);
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);
        when(shopPurchaseMapper.selectList(any())).thenReturn(java.util.List.of(purchase(700L, 1)));

        var response = sectService.buyShopItem(1L, 700L);

        assertThat(response.item().purchasedThisWeek()).isEqualTo(1);
        assertThat(response.item().remainingThisWeek()).isZero();
        assertThat(response.item().available()).isFalse();
        verify(rewardService).addItem(eq(1L), eq(itemTemplate()), eq(1));
    }

    @Test
    void buyGoldenCoreShopItemRequiresLevelFourAndConsumesContribution() {
        Sect sect = sect();
        sect.setLevel(4);
        SectMember member = member(500L);
        member.setContribution(320L);
        SectMember refreshed = member(500L);
        refreshed.setContribution(60L);
        when(sectMemberMapper.selectOne(any())).thenReturn(member);
        when(sectMapper.selectById(500L)).thenReturn(sect);
        when(shopItemMapper.selectById(701L)).thenReturn(corePressureShopItem());
        when(itemTemplateMapper.selectById(6029L)).thenReturn(corePressurePill());
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(701L), any(), eq(1), eq(1)))
                .thenReturn(1);
        when(sectMemberMapper.spendContribution(100L, 260L)).thenReturn(1);
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);
        when(shopPurchaseMapper.selectList(any())).thenReturn(java.util.List.of(purchase(701L, 1)));

        var response = sectService.buyShopItem(1L, 701L);

        assertThat(response.item().name()).isEqualTo("丹压丸");
        assertThat(response.item().code()).isEqualTo("CORE_PRESSURE_PILL");
        assertThat(response.item().costContribution()).isEqualTo(260L);
        assertThat(response.item().remainingThisWeek()).isZero();
        assertThat(response.member().contribution()).isEqualTo(60L);
        verify(sectMemberMapper).spendContribution(100L, 260L);
        verify(rewardService).addItem(eq(1L), eq(corePressurePill()), eq(1));
    }

    @Test
    void buyCoreLightFragmentShopItemHasWeeklyMaterialLimit() {
        Sect sect = sect();
        sect.setLevel(4);
        SectMember member = member(500L);
        member.setContribution(460L);
        SectMember refreshed = member(500L);
        refreshed.setContribution(240L);
        when(sectMemberMapper.selectOne(any())).thenReturn(member);
        when(sectMapper.selectById(500L)).thenReturn(sect);
        when(shopItemMapper.selectById(702L)).thenReturn(coreLightFragmentShopItem());
        when(itemTemplateMapper.selectById(6028L)).thenReturn(coreLightFragment());
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(702L), any(), eq(1), eq(2)))
                .thenReturn(1);
        when(sectMemberMapper.spendContribution(100L, 220L)).thenReturn(1);
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);
        when(shopPurchaseMapper.selectList(any())).thenReturn(java.util.List.of(purchase(702L, 1)));

        var response = sectService.buyShopItem(1L, 702L);

        assertThat(response.item().name()).isEqualTo("丹光碎片");
        assertThat(response.item().code()).isEqualTo("CORE_LIGHT_FRAGMENT");
        assertThat(response.item().costContribution()).isEqualTo(220L);
        assertThat(response.item().remainingThisWeek()).isEqualTo(1);
        assertThat(response.item().available()).isTrue();
        assertThat(response.member().contribution()).isEqualTo(240L);
        verify(sectMemberMapper).spendContribution(100L, 220L);
        verify(rewardService).addItem(eq(1L), eq(coreLightFragment()), eq(1));
    }

    @Test
    void buyCorePatternTalismanShopItemHasWeeklyEquipmentLimit() {
        Sect sect = sect();
        sect.setLevel(4);
        SectMember member = member(500L);
        member.setContribution(300L);
        SectMember refreshed = member(500L);
        refreshed.setContribution(60L);
        when(sectMemberMapper.selectOne(any())).thenReturn(member);
        when(sectMapper.selectById(500L)).thenReturn(sect);
        when(shopItemMapper.selectById(703L)).thenReturn(corePatternTalismanShopItem());
        when(itemTemplateMapper.selectById(6116L)).thenReturn(corePatternTalisman());
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(703L), any(), eq(1), eq(1)))
                .thenReturn(1);
        when(sectMemberMapper.spendContribution(100L, 240L)).thenReturn(1);
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);
        when(shopPurchaseMapper.selectList(any())).thenReturn(java.util.List.of(purchase(703L, 1)));

        var response = sectService.buyShopItem(1L, 703L);

        assertThat(response.item().name()).isEqualTo("丹纹护符");
        assertThat(response.item().code()).isEqualTo("CORE_PATTERN_TALISMAN");
        assertThat(response.item().costContribution()).isEqualTo(240L);
        assertThat(response.item().remainingThisWeek()).isZero();
        assertThat(response.item().available()).isFalse();
        assertThat(response.member().contribution()).isEqualTo(60L);
        verify(sectMemberMapper).spendContribution(100L, 240L);
        verify(rewardService).addItem(eq(1L), eq(corePatternTalisman()), eq(1));
        verify(goalService).recordAction(eq(1L), eq("SECT_SHOP_PURCHASE"), eq(1), eq("{\"shopItemId\":\"703\",\"itemCode\":\"CORE_PATTERN_TALISMAN\",\"costContribution\":\"240\"}"));
    }

    @Test
    void shopReturnsLightweightListWithoutLoadingSourcesPerItem() {
        Sect sect = sect();
        sect.setLevel(4);
        when(sectMapper.selectById(500L)).thenReturn(sect);
        when(shopItemMapper.selectList(any())).thenReturn(List.of(shopItem(), coreLightFragmentShopItem()));
        when(itemTemplateMapper.selectList(any())).thenReturn(List.of(itemTemplate(), coreLightFragment()));
        when(shopPurchaseMapper.selectList(any())).thenReturn(List.of(purchase(700L, 1)));

        var response = sectService.shop(1L);

        assertThat(response).hasSize(2);
        assertThat(response).extracting(item -> item.name()).containsExactly("凝露草", "丹光碎片");
        assertThat(response.get(0).sources()).isEmpty();
        assertThat(response.get(0).description()).isEmpty();
        assertThat(response.get(0).effectJson()).isEmpty();
        assertThat(response.get(0).pillToxinPerUse()).isZero();
        assertThat(response.get(0).remainingThisWeek()).isZero();
        verify(itemTemplateMapper).selectList(any());
        verify(itemTemplateMapper, never()).selectById(any());
        verify(itemCatalogSourceService, never()).sourcesForCode(any());
        verify(itemPresentationService, never()).pillToxinPerUse(any());
    }

    @Test
    void shopItemLoadsFullDetailOnDemand() {
        when(itemCatalogSourceService.sourcesForCode("SPIRIT_HERB")).thenReturn(List.of(
                new ItemCatalogSourceResponse("SECT_SHOP", "宗门商店", "宗门 1 级，贡献 60", "/sect")
        ));
        when(itemPresentationService.pillToxinPerUse(itemTemplate())).thenReturn(3);

        var response = sectService.shopItem(1L, 700L);

        assertThat(response.name()).isEqualTo("凝露草");
        assertThat(response.sources()).hasSize(1);
        assertThat(response.description()).isEqualTo("恢复少量灵力");
        assertThat(response.effectJson()).isEqualTo("{\"mp\":12}");
        assertThat(response.pillToxinPerUse()).isEqualTo(3);
        verify(itemTemplateMapper).selectById(900L);
        verify(itemCatalogSourceService).sourcesForCode("SPIRIT_HERB");
        verify(itemPresentationService).pillToxinPerUse(itemTemplate());
    }

    @Test
    void shopShowsOneDailySkillManualForEachElementAndUnlockedSectLevel() {
        Sect sect = sect();
        sect.setLevel(2);
        when(sectMapper.selectById(500L)).thenReturn(sect);
        List<SectShopItem> shopItems = new java.util.ArrayList<>();
        List<ItemTemplate> templates = new java.util.ArrayList<>();
        shopItems.add(shopItem());
        templates.add(itemTemplate());
        List<Skill> skills = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            shopItems.add(skillManualShopItem(800L + i, 1800L + i, 1));
            templates.add(skillManualTemplate(1800L + i, "QI_METAL_" + i, "COMMON"));
            skills.add(skill("QI_METAL_" + i, "METAL"));
        }
        for (int i = 0; i < 3; i++) {
            shopItems.add(skillManualShopItem(830L + i, 1830L + i, 1));
            templates.add(skillManualTemplate(1830L + i, "QI_WOOD_" + i, "COMMON"));
            skills.add(skill("QI_WOOD_" + i, "WOOD"));
        }
        for (int i = 0; i < 3; i++) {
            shopItems.add(skillManualShopItem(900L + i, 1900L + i, 2));
            templates.add(skillManualTemplate(1900L + i, "FD_METAL_" + i, "RARE"));
            skills.add(skill("FD_METAL_" + i, "METAL"));
        }
        for (int i = 0; i < 3; i++) {
            shopItems.add(skillManualShopItem(930L + i, 1930L + i, 2));
            templates.add(skillManualTemplate(1930L + i, "FD_WOOD_" + i, "RARE"));
            skills.add(skill("FD_WOOD_" + i, "WOOD"));
        }
        when(shopItemMapper.selectList(any())).thenReturn(shopItems);
        when(itemTemplateMapper.selectList(any())).thenReturn(templates);
        when(skillMapper.selectList(any())).thenReturn(skills);

        var response = sectService.shop(1L);

        assertThat(response).filteredOn(item -> "SKILL_MANUAL".equals(item.itemType())).hasSize(4);
        assertThat(response).filteredOn(item -> "SKILL_MANUAL".equals(item.itemType()) && item.sectLevelRequired() == 1).hasSize(2);
        assertThat(response).filteredOn(item -> "SKILL_MANUAL".equals(item.itemType()) && item.sectLevelRequired() == 2).hasSize(2);
        assertThat(response).anyMatch(item -> item.id().equals(700L));
    }

    @Test
    void shopRotatesDailyNonManualItemsByTypeAndSectLevel() {
        List<SectShopItem> shopItems = new java.util.ArrayList<>();
        List<ItemTemplate> templates = new java.util.ArrayList<>();
        addShopItems(shopItems, templates, "EQUIPMENT", "EQ", 4, 1000L);
        addShopItems(shopItems, templates, "PILL", "PILL", 5, 1100L);
        addShopItems(shopItems, templates, "MATERIAL", "MAT", 4, 1200L);
        addShopItems(shopItems, templates, "TALISMAN", "TAL", 3, 1300L);
        when(shopItemMapper.selectList(any())).thenReturn(shopItems);
        when(itemTemplateMapper.selectList(any())).thenReturn(templates);

        var response = sectService.shop(1L);

        assertThat(response).filteredOn(item -> "EQUIPMENT".equals(item.itemType())).hasSize(2);
        assertThat(response).filteredOn(item -> "PILL".equals(item.itemType())).hasSize(3);
        assertThat(response).filteredOn(item -> "MATERIAL".equals(item.itemType())).hasSize(2);
        assertThat(response).filteredOn(item -> "TALISMAN".equals(item.itemType())).hasSize(1);
    }

    @Test
    void shopHidesSkillManualsAboveSectLevel() {
        Sect sect = sect();
        sect.setLevel(1);
        when(sectMapper.selectById(500L)).thenReturn(sect);
        List<SectShopItem> shopItems = List.of(
                skillManualShopItem(800L, 1800L, 1),
                skillManualShopItem(900L, 1900L, 2)
        );
        List<ItemTemplate> templates = List.of(
                skillManualTemplate(1800L, "QI_MANUAL", "COMMON"),
                skillManualTemplate(1900L, "FD_MANUAL", "RARE")
        );
        when(shopItemMapper.selectList(any())).thenReturn(shopItems);
        when(itemTemplateMapper.selectList(any())).thenReturn(templates);
        when(skillMapper.selectList(any())).thenReturn(List.of(skill("QI_MANUAL", "METAL"), skill("FD_MANUAL", "METAL")));

        var response = sectService.shop(1L);

        assertThat(response).extracting(item -> item.id()).containsExactly(800L);
    }

    @Test
    void createRejectsOverlongNoticeBeforeDatabaseWrite() {
        when(sectMemberMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> sectService.create(1L, new com.xiuxian.game.sect.dto.CreateSectRequest("青云宗", "长".repeat(81))))
                .isInstanceOf(BusinessException.class)
                .hasMessage("宗门通告不能超过 80 字");

        verify(sectMapper, never()).insert(any(Sect.class));
    }

    private SectMember member(Long sectId) {
        SectMember member = new SectMember();
        member.setId(100L);
        member.setPlayerId(1L);
        member.setSectId(sectId);
        member.setRole("MEMBER");
        member.setContribution(100L);
        return member;
    }

    private Sect sect() {
        Sect sect = new Sect();
        sect.setId(500L);
        sect.setName("烟测宗");
        sect.setLevel(1);
        sect.setFund(0L);
        sect.setOwnerPlayerId(1L);
        return sect;
    }

    private SectShopItem shopItem() {
        SectShopItem item = new SectShopItem();
        item.setId(700L);
        item.setSectLevelRequired(1);
        item.setItemTemplateId(900L);
        item.setCostContribution(60L);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private SectShopItem corePressureShopItem() {
        SectShopItem item = new SectShopItem();
        item.setId(701L);
        item.setSectLevelRequired(4);
        item.setItemTemplateId(6029L);
        item.setCostContribution(260L);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private SectShopItem coreLightFragmentShopItem() {
        SectShopItem item = new SectShopItem();
        item.setId(702L);
        item.setSectLevelRequired(4);
        item.setItemTemplateId(6028L);
        item.setCostContribution(220L);
        item.setWeeklyLimit(2);
        item.setEnabled(1);
        return item;
    }

    private SectShopItem corePatternTalismanShopItem() {
        SectShopItem item = new SectShopItem();
        item.setId(703L);
        item.setSectLevelRequired(4);
        item.setItemTemplateId(6116L);
        item.setCostContribution(240L);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private SectShopItem skillManualShopItem(Long id, Long itemTemplateId, int sectLevelRequired) {
        SectShopItem item = new SectShopItem();
        item.setId(id);
        item.setSectLevelRequired(sectLevelRequired);
        item.setItemTemplateId(itemTemplateId);
        item.setCostContribution(120L * sectLevelRequired);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private SectTaskTemplate coreLightNotesTask() {
        var task = new SectTaskTemplate();
        task.setId(9013L);
        task.setCode("SECT_CORE_LIGHT_NOTES");
        task.setName("护送丹光札记");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":36}");
        task.setRewardJson("{\"exp\":220,\"spiritStone\":44,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        task.setContribution(62);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate corePatternCopyTask() {
        var task = new SectTaskTemplate();
        task.setId(9014L);
        task.setCode("SECT_CORE_PATTERN_COPY");
        task.setName("校录照影丹纹");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":42}");
        task.setRewardJson("{\"exp\":235,\"spiritStone\":48,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1},{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}");
        task.setContribution(66);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate corePatternTideLogTask() {
        var task = new SectTaskTemplate();
        task.setId(9015L);
        task.setCode("SECT_CORE_PATTERN_TIDE_LOG");
        task.setName("巡记丹纹回潮");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":38}");
        task.setRewardJson("{\"exp\":245,\"spiritStone\":46,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":2}]}");
        task.setContribution(68);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate coreDaisPatrolTask() {
        var task = new SectTaskTemplate();
        task.setId(9017L);
        task.setCode("SECT_CORE_DAIS_PATROL");
        task.setName("巡照台边痕路");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":40}");
        task.setRewardJson("{\"exp\":250,\"spiritStone\":48,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}");
        task.setContribution(70);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate mineSwordBlankTask() {
        var task = new SectTaskTemplate();
        task.setId(9018L);
        task.setCode("SECT_MINE_SWORD_BLANK");
        task.setName("校验矿槽剑坯");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":28}");
        task.setRewardJson("{\"exp\":175,\"spiritStone\":34,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        task.setContribution(54);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate mineSwordTrialReviewTask() {
        var task = new SectTaskTemplate();
        task.setId(9019L);
        task.setCode("SECT_MINE_SWORD_TRIAL_REVIEW");
        task.setName("复核矿槽试剑");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":30}");
        task.setRewardJson("{\"exp\":185,\"spiritStone\":36,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}");
        task.setContribution(58);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate mineSwordDossierCopyTask() {
        var task = new SectTaskTemplate();
        task.setId(9020L);
        task.setCode("SECT_MINE_SWORD_DOSSIER_COPY");
        task.setName("抄录试剑卷宗");
        task.setTaskType("SUPPORT");
        task.setCostJson("{\"spiritStone\":24}");
        task.setRewardJson("{\"exp\":190,\"spiritStone\":38,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1},{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}");
        task.setContribution(60);
        task.setEnabled(1);
        return task;
    }

    private SectTaskTemplate fieldDewPouchTask() {
        var task = new SectTaskTemplate();
        task.setId(9016L);
        task.setCode("SECT_FIELD_DEW_POUCH");
        task.setName("整理清露药囊");
        task.setTaskType("SUPPORT");
        task.setCostJson("{}");
        task.setRewardJson("{\"exp\":95,\"spiritStone\":18,\"items\":[{\"code\":\"CLEAR_TOXIN_PILL\",\"quantity\":1}]}");
        task.setContribution(26);
        task.setEnabled(1);
        return task;
    }

    private PlayerSectTask sectTaskRecord(String taskCode) {
        PlayerSectTask task = new PlayerSectTask();
        task.setId(Math.abs((long) taskCode.hashCode()));
        task.setPlayerId(1L);
        task.setSectId(500L);
        task.setTaskCode(taskCode);
        task.setTaskDate(LocalDate.now());
        return task;
    }

    private ItemTemplate itemTemplate() {
        ItemTemplate template = new ItemTemplate();
        template.setId(900L);
        template.setCode("SPIRIT_HERB");
        template.setName("凝露草");
        template.setItemType("PILL");
        template.setRarity("COMMON");
        template.setRealmRequired("QI_REFINING");
        template.setDescription("恢复少量灵力");
        template.setEffectJson("{\"mp\":12}");
        template.setEnabled(1);
        return template;
    }

    private ItemTemplate corePressurePill() {
        ItemTemplate template = new ItemTemplate();
        template.setId(6029L);
        template.setCode("CORE_PRESSURE_PILL");
        template.setName("丹压丸");
        template.setItemType("PILL");
        template.setRarity("EPIC");
        template.setRealmRequired("GOLDEN_CORE");
        template.setEnabled(1);
        return template;
    }

    private ItemTemplate coreLightFragment() {
        ItemTemplate template = new ItemTemplate();
        template.setId(6028L);
        template.setCode("CORE_LIGHT_FRAGMENT");
        template.setName("丹光碎片");
        template.setItemType("MATERIAL");
        template.setRarity("RARE");
        template.setRealmRequired("GOLDEN_CORE");
        template.setEnabled(1);
        return template;
    }

    private ItemTemplate corePatternTalisman() {
        ItemTemplate template = new ItemTemplate();
        template.setId(6116L);
        template.setCode("CORE_PATTERN_TALISMAN");
        template.setName("丹纹护符");
        template.setItemType("EQUIPMENT");
        template.setRarity("EPIC");
        template.setRealmRequired("GOLDEN_CORE");
        template.setEnabled(1);
        return template;
    }

    private ItemTemplate skillManualTemplate(Long id, String code, String rarity) {
        ItemTemplate template = new ItemTemplate();
        template.setId(id);
        template.setCode("SKILL_MANUAL_" + code);
        template.setName(code + "玉简");
        template.setItemType("SKILL_MANUAL");
        template.setRarity(rarity);
        template.setRealmRequired("QI_REFINING");
        template.setEnabled(1);
        return template;
    }

    private Skill skill(String code, String element) {
        Skill skill = new Skill();
        skill.setCode(code);
        skill.setElement(element);
        skill.setEnabled(1);
        return skill;
    }

    private void addShopItems(List<SectShopItem> shopItems, List<ItemTemplate> templates, String itemType, String codePrefix, int count, long idBase) {
        for (int i = 0; i < count; i++) {
            long id = idBase + i;
            shopItems.add(typedShopItem(id, id + 10000, itemType, codePrefix + "_" + i));
            templates.add(typedTemplate(id + 10000, itemType, codePrefix + "_" + i));
        }
    }

    private SectShopItem typedShopItem(Long id, Long itemTemplateId, String itemType, String code) {
        SectShopItem item = new SectShopItem();
        item.setId(id);
        item.setSectLevelRequired(1);
        item.setItemTemplateId(itemTemplateId);
        item.setCostContribution(100L);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate typedTemplate(Long id, String itemType, String code) {
        ItemTemplate template = new ItemTemplate();
        template.setId(id);
        template.setCode(code);
        template.setName(code);
        template.setItemType(itemType);
        template.setRarity("COMMON");
        template.setRealmRequired("QI_REFINING");
        template.setEnabled(1);
        return template;
    }

    private Player player() {
        Player player = new Player();
        player.setId(1L);
        player.setNickname("道友");
        return player;
    }

    private PlayerSectShopPurchase purchase(Long shopItemId, int quantity) {
        var purchase = new PlayerSectShopPurchase();
        purchase.setShopItemId(shopItemId);
        purchase.setQuantity(quantity);
        return purchase;
    }
}
