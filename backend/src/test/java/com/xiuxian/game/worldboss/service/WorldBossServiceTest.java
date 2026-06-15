package com.xiuxian.game.worldboss.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.world.service.WorldService;
import com.xiuxian.game.worldboss.dto.WorldBossClaimResponse;
import com.xiuxian.game.worldboss.dto.WorldBossCurrentResponse;
import com.xiuxian.game.worldboss.entity.WorldBossAttackLog;
import com.xiuxian.game.worldboss.entity.WorldBossContribution;
import com.xiuxian.game.worldboss.entity.WorldBossRewardTier;
import com.xiuxian.game.worldboss.entity.WorldBossSpawn;
import com.xiuxian.game.worldboss.entity.WorldBossTemplate;
import com.xiuxian.game.worldboss.mapper.WorldBossAttackLogMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossContributionMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossRewardTierMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossSpawnMapper;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.worldboss.mapper.WorldBossTemplateMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class WorldBossServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long SPAWN_ID = 99L;
    private static final long BOSS_TEMPLATE_ID = 5001L;

    private WorldBossTemplateMapper templateMapper;
    private WorldBossSpawnMapper spawnMapper;
    private WorldBossContributionMapper contributionMapper;
    private WorldBossAttackLogMapper attackLogMapper;
    private WorldBossRewardTierMapper rewardTierMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private RewardRuleGrantService rewardRuleGrantService;
    private RewardCostRulePreviewService rulePreviewService;
    private WorldService worldService;
    private RealtimeEventService realtimeEventService;
    private ChatService chatService;
    private com.xiuxian.game.natal.service.NatalArtifactService natalArtifactService;
    private com.xiuxian.game.realm.service.RealmService realmService;
    private WorldBossService worldBossService;

    @BeforeEach
    void setUp() {
        templateMapper = mock(WorldBossTemplateMapper.class);
        spawnMapper = mock(WorldBossSpawnMapper.class);
        contributionMapper = mock(WorldBossContributionMapper.class);
        attackLogMapper = mock(WorldBossAttackLogMapper.class);
        rewardTierMapper = mock(WorldBossRewardTierMapper.class);
        playerMapper = mock(PlayerMapper.class);
        rewardRuleGrantService = mock(RewardRuleGrantService.class);
        rulePreviewService = mock(RewardCostRulePreviewService.class);
        worldService = mock(WorldService.class);
        realtimeEventService = mock(RealtimeEventService.class);
        chatService = mock(ChatService.class);
        playerService = mock(PlayerService.class);
        natalArtifactService = mock(com.xiuxian.game.natal.service.NatalArtifactService.class);
        realmService = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realmService.getRealmName("NASCHANT_SOUL")).thenReturn("元婴");

        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("青衫客");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);

        worldBossService = new WorldBossService(
                templateMapper,
                spawnMapper,
                contributionMapper,
                attackLogMapper,
                playerMapper,
                playerService,
                rewardRuleGrantService,
                rulePreviewService,
                rewardTierMapper,
                worldService,
                realtimeEventService,
                chatService,
                GameConfigStub.create(),
                natalArtifactService,
                realmService
        );
        when(rewardRuleGrantService.grantWorldBossTier(any(), any(), any(), any()))
                .thenReturn(new RewardSummary(0, 0, List.of(), List.of()));
        when(rewardTierMapper.selectList(any())).thenReturn(rewardTierRows());
        when(rulePreviewService.rewardPreviewByRuleId(any())).thenReturn(List.of());
    }

    @Test
    void claimGrantsHighestEligibleContributionTierByDamage() {
        RewardSummary ruleSummary = new RewardSummary(300, 88, List.of("玄铁矿 x2"), List.of("获得修为 300"));
        when(spawnMapper.selectById(SPAWN_ID)).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayerForUpdate(SPAWN_ID, PLAYER_ID)).thenReturn(contribution(2500, 0));
        when(contributionMapper.markRewardClaimed(eq(SPAWN_ID), eq(PLAYER_ID), eq("MAIN_FORCE"), any(LocalDateTime.class))).thenReturn(1);
        when(contributionMapper.selectBySpawnAndPlayer(SPAWN_ID, PLAYER_ID)).thenReturn(claimedContribution(2500, "MAIN_FORCE"));
        when(contributionMapper.selectTop(SPAWN_ID, 10)).thenReturn(List.of());
        when(rewardRuleGrantService.grantWorldBossTier(PLAYER_ID, template(), "MAIN_FORCE", SPAWN_ID)).thenReturn(ruleSummary);

        WorldBossClaimResponse response = worldBossService.claim(PLAYER_ID, SPAWN_ID);

        assertThat(response.tierCode()).isEqualTo("MAIN_FORCE");
        assertThat(response.tierLabel()).isEqualTo("主力");
        assertThat(response.reward()).isSameAs(ruleSummary);
        verify(rewardRuleGrantService).grantWorldBossTier(PLAYER_ID, template(), "MAIN_FORCE", SPAWN_ID);
    }

    @Test
    void claimRejectsWhenRewardTiersNotConfigured() {
        when(spawnMapper.selectById(SPAWN_ID)).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayerForUpdate(SPAWN_ID, PLAYER_ID)).thenReturn(contribution(2500, 0));
        when(rewardTierMapper.selectList(any())).thenReturn(List.of());

        assertThatThrownBy(() -> worldBossService.claim(PLAYER_ID, SPAWN_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界 Boss 贡献奖励未配置");

        verify(contributionMapper, never()).markRewardClaimed(anyLong(), anyLong(), any(), any());
        verify(rewardRuleGrantService, never()).grantWorldBossTier(any(), any(), any(), any());
    }

    @Test
    void claimDoesNotGrantRewardWhenConditionalUpdateLosesRace() {
        when(spawnMapper.selectById(SPAWN_ID)).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayerForUpdate(SPAWN_ID, PLAYER_ID)).thenReturn(contribution(2500, 0));
        when(contributionMapper.markRewardClaimed(eq(SPAWN_ID), eq(PLAYER_ID), eq("MAIN_FORCE"), any(LocalDateTime.class))).thenReturn(0);

        assertThatThrownBy(() -> worldBossService.claim(PLAYER_ID, SPAWN_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界 Boss 奖励已领取");

        verify(rewardRuleGrantService, never()).grantWorldBossTier(any(), any(), any(), any());
    }

    @Test
    void claimRejectsAlreadyClaimedContributionBeforeGrantingReward() {
        when(spawnMapper.selectById(SPAWN_ID)).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayerForUpdate(SPAWN_ID, PLAYER_ID)).thenReturn(claimedContribution(2500, "MAIN_FORCE"));

        assertThatThrownBy(() -> worldBossService.claim(PLAYER_ID, SPAWN_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界 Boss 奖励已领取");

        verify(contributionMapper, never()).markRewardClaimed(anyLong(), anyLong(), any(), any());
        verify(rewardRuleGrantService, never()).grantWorldBossTier(any(), any(), any(), any());
    }

    @Test
    void prepareBattleStartRejectsWhenDailyLimitReached() {
        when(spawnMapper.expireOldActive(any(LocalDateTime.class))).thenReturn(0);
        when(spawnMapper.selectActiveForUpdate(any(LocalDateTime.class))).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.countPlayerAttacksBetween(eq(PLAYER_ID), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(10);

        assertThatThrownBy(() -> worldBossService.prepareBattleStart(PLAYER_ID, SPAWN_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("今日世界 Boss 挑战次数已用尽");

        verify(attackLogMapper, never()).insert(any(WorldBossAttackLog.class));
    }

    @Test
    void recordBattleAttemptConsumesDailyCountWithRoomId() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayer(SPAWN_ID, PLAYER_ID)).thenReturn(contribution(300, 0));
        when(contributionMapper.selectTop(SPAWN_ID, 10)).thenReturn(List.of());
        when(attackLogMapper.insert(any(WorldBossAttackLog.class))).thenReturn(1);
        when(contributionMapper.addAttackCount(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), any(LocalDateTime.class))).thenReturn(1);
        when(attackLogMapper.countPlayerAttacksBetween(eq(PLAYER_ID), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(4, 5);

        WorldBossCurrentResponse response = worldBossService.recordBattleAttempt(PLAYER_ID, startSpec(), "room-1");

        assertThat(response.dailyAttackCount()).isEqualTo(5);
        assertThat(response.dailyAttackLimit()).isEqualTo(10);
        ArgumentCaptor<WorldBossAttackLog> captor = ArgumentCaptor.forClass(WorldBossAttackLog.class);
        verify(attackLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getBattleRoomId()).isEqualTo("room-1");
        assertThat(captor.getValue().getDamage()).isZero();
        assertThat(captor.getValue().getSettled()).isZero();
    }

    @Test
    void recordBattleAttemptIncrementsContributionAttackCountOnce() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayer(SPAWN_ID, PLAYER_ID)).thenReturn(contribution(300, 1));
        when(contributionMapper.selectTop(SPAWN_ID, 10)).thenReturn(List.of());
        when(attackLogMapper.insert(any(WorldBossAttackLog.class))).thenReturn(1);
        when(contributionMapper.addAttackCount(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), any(LocalDateTime.class))).thenReturn(1);
        when(attackLogMapper.countPlayerAttacksBetween(eq(PLAYER_ID), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(4, 5);

        worldBossService.recordBattleAttempt(PLAYER_ID, startSpec(), "room-1");

        verify(contributionMapper).addAttackCount(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), any(LocalDateTime.class));
    }

    @Test
    void recordBattleAttemptRejectsWhenAttackLogSaveFails() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.countPlayerAttacksBetween(eq(PLAYER_ID), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(4);
        when(attackLogMapper.insert(any(WorldBossAttackLog.class))).thenReturn(0);

        assertThatThrownBy(() -> worldBossService.recordBattleAttempt(PLAYER_ID, startSpec(), "room-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界 Boss 挑战记录保存失败");

        verify(contributionMapper, never()).addAttackCount(anyLong(), anyLong(), anyLong(), any(LocalDateTime.class));
    }

    @Test
    void recordBattleAttemptRejectsWhenContributionAttackCountSaveFails() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.countPlayerAttacksBetween(eq(PLAYER_ID), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(4);
        when(attackLogMapper.insert(any(WorldBossAttackLog.class))).thenReturn(1);
        when(contributionMapper.addAttackCount(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), any(LocalDateTime.class))).thenReturn(0);

        assertThatThrownBy(() -> worldBossService.recordBattleAttempt(PLAYER_ID, startSpec(), "room-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界 Boss 贡献记录保存失败");
    }

    @Test
    void recordBattleDamageAddsContributionBeforeBossIsDefeated() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.addBattleDamage("room-1", 1200, 78800)).thenReturn(1);
        when(spawnMapper.updateById(any(WorldBossSpawn.class))).thenReturn(1);
        when(contributionMapper.addContributionDamage(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), eq(1200L), any(LocalDateTime.class))).thenReturn(1);

        WorldBossService.BattleContributionResult result = worldBossService.recordBattleDamage(PLAYER_ID, SPAWN_ID, "room-1", 1200);

        assertThat(result.damage()).isEqualTo(1200);
        assertThat(result.remainingHp()).isEqualTo(78800);
        verify(contributionMapper).addContributionDamage(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), eq(1200L), any(LocalDateTime.class));
    }

    @Test
    void recordBattleDamageAddsDamageWithoutIncreasingAttackCount() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.addBattleDamage("room-1", 1200, 78800)).thenReturn(1);
        when(spawnMapper.updateById(any(WorldBossSpawn.class))).thenReturn(1);
        when(contributionMapper.addContributionDamage(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), eq(1200L), any(LocalDateTime.class))).thenReturn(1);

        worldBossService.recordBattleDamage(PLAYER_ID, SPAWN_ID, "room-1", 1200);

        verify(contributionMapper).addContributionDamage(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), eq(1200L), any(LocalDateTime.class));
        verify(contributionMapper, never()).addAttackCount(anyLong(), anyLong(), anyLong(), any(LocalDateTime.class));
    }

    @Test
    void recordBattleDamageRejectsWhenContributionDamageSaveFails() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.addBattleDamage("room-1", 1200, 78800)).thenReturn(1);
        when(spawnMapper.updateById(any(WorldBossSpawn.class))).thenReturn(1);
        when(contributionMapper.addContributionDamage(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), eq(1200L), any(LocalDateTime.class))).thenReturn(0);

        assertThatThrownBy(() -> worldBossService.recordBattleDamage(PLAYER_ID, SPAWN_ID, "room-1", 1200))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界 Boss 贡献记录保存失败");

        verify(realtimeEventService, never()).broadcast(any(), any(), any());
    }

    @Test
    void recordBattleDamageStopsWhenBossAlreadyDefeated() {
        WorldBossSpawn spawn = spawn();
        spawn.setStatus("DEFEATED");
        spawn.setRemainingHp(0L);
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());

        WorldBossService.BattleContributionResult result = worldBossService.recordBattleDamage(PLAYER_ID, SPAWN_ID, "room-1", 1200);

        assertThat(result.damage()).isZero();
        assertThat(result.message()).contains("Boss 已被击退");
        verify(attackLogMapper, never()).addBattleDamage(any(), anyLong(), anyLong());
        verify(contributionMapper, never()).addContributionDamage(anyLong(), anyLong(), anyLong(), anyLong(), any(LocalDateTime.class));
    }

    @Test
    void currentDoesNotShowZeroDamageRowsOnContributionRank() {
        WorldBossContribution zero = contribution(0, 1);
        zero.setPlayerId(2L);
        WorldBossContribution positive = contribution(200, 1);
        positive.setPlayerId(3L);
        Player ranked = new Player();
        ranked.setId(3L);
        ranked.setNickname("破阵客");
        when(spawnMapper.selectActiveForUpdate(any(LocalDateTime.class))).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayer(SPAWN_ID, PLAYER_ID)).thenReturn(null);
        when(contributionMapper.selectTop(SPAWN_ID, 10)).thenReturn(List.of(zero, positive));
        when(playerMapper.selectById(3L)).thenReturn(ranked);

        WorldBossCurrentResponse response = worldBossService.current(PLAYER_ID);

        assertThat(response.topContributions())
                .extracting(contribution -> contribution.playerId())
                .containsExactly(3L);
    }

    @Test
    void currentBroadcastsNaschantSoulBossAsNascentRealmWhenSpawning() {
        WorldBossTemplate template = naschantSoulTemplate();
        when(spawnMapper.selectActiveForUpdate(any(LocalDateTime.class))).thenReturn(null);
        when(templateMapper.selectList(any())).thenReturn(List.of(template));
        when(spawnMapper.selectList(any())).thenReturn(List.of());
        when(spawnMapper.insert(any(WorldBossSpawn.class))).thenReturn(1);
        when(templateMapper.selectOne(any())).thenReturn(template);
        when(contributionMapper.selectTop(anyLong(), eq(10))).thenReturn(List.of());

        worldBossService.current(PLAYER_ID);

        verify(chatService).broadcastSystem(contains("（元婴）"));
    }

    private WorldBossSpawn spawn() {
        WorldBossSpawn spawn = new WorldBossSpawn();
        spawn.setId(SPAWN_ID);
        spawn.setBossCode("TEST_BOSS");
        spawn.setStatus("ACTIVE");
        spawn.setMaxHp(100000L);
        spawn.setRemainingHp(80000L);
        spawn.setStartedAt(LocalDateTime.now().minusHours(1));
        spawn.setEndsAt(LocalDateTime.now().plusHours(1));
        return spawn;
    }

    private WorldBossTemplate template() {
        WorldBossTemplate template = new WorldBossTemplate();
        template.setId(BOSS_TEMPLATE_ID);
        template.setCode("TEST_BOSS");
        template.setName("试炼Boss");
        template.setRealm("QI_REFINING");
        template.setAttackCooldownSeconds(60);
        template.setNpcTemplateId(12001L);
        return template;
    }

    private WorldBossTemplate naschantSoulTemplate() {
        WorldBossTemplate template = template();
        template.setCode("NETHER_ABYSS_KING");
        template.setName("冥渊鬼皇");
        template.setRealm("NASCHANT_SOUL");
        template.setMaxHp(1_080_000L);
        template.setDurationHours(72);
        template.setNpcTemplateId(12003L);
        return template;
    }

    private List<WorldBossRewardTier> rewardTierRows() {
        return List.of(
                tierRow(1L, "PARTICIPATE", "参与", 1L, null, 901L, 1),
                tierRow(2L, "ASSIST", "协战", null, new BigDecimal("1"), 902L, 2),
                tierRow(3L, "MAIN_FORCE", "主力", null, new BigDecimal("2"), 903L, 3)
        );
    }

    private WorldBossRewardTier tierRow(Long id, String tierCode, String label, Long minDamage, BigDecimal minPercent, Long rewardRuleId, int priority) {
        WorldBossRewardTier tier = new WorldBossRewardTier();
        tier.setId(id);
        tier.setBossTemplateId(BOSS_TEMPLATE_ID);
        tier.setBossCode("TEST_BOSS");
        tier.setTierCode(tierCode);
        tier.setLabel(label);
        tier.setMinDamage(minDamage);
        tier.setMinPercent(minPercent);
        tier.setRewardRuleId(rewardRuleId);
        tier.setPriority(priority);
        tier.setEnabled(1);
        return tier;
    }

    private WorldBossService.BattleStartSpec startSpec() {
        return new WorldBossService.BattleStartSpec(SPAWN_ID, "TEST_BOSS", 12001L, "试炼Boss");
    }

    private WorldBossContribution contribution(long damage, int claimed) {
        WorldBossContribution contribution = new WorldBossContribution();
        contribution.setSpawnId(SPAWN_ID);
        contribution.setPlayerId(PLAYER_ID);
        contribution.setDamage(damage);
        contribution.setAttackCount(3);
        contribution.setRewardClaimed(claimed);
        return contribution;
    }

    private WorldBossContribution claimedContribution(long damage, String tier) {
        WorldBossContribution contribution = contribution(damage, 1);
        contribution.setClaimedTier(tier);
        return contribution;
    }
}
