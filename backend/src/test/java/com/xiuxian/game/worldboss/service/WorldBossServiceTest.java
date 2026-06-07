package com.xiuxian.game.worldboss.service;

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
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.service.WorldService;
import com.xiuxian.game.worldboss.dto.WorldBossClaimResponse;
import com.xiuxian.game.worldboss.dto.WorldBossCurrentResponse;
import com.xiuxian.game.worldboss.entity.WorldBossAttackLog;
import com.xiuxian.game.worldboss.entity.WorldBossContribution;
import com.xiuxian.game.worldboss.entity.WorldBossSpawn;
import com.xiuxian.game.worldboss.entity.WorldBossTemplate;
import com.xiuxian.game.worldboss.mapper.WorldBossAttackLogMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossContributionMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossSpawnMapper;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.worldboss.mapper.WorldBossTemplateMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class WorldBossServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long SPAWN_ID = 99L;

    private WorldBossTemplateMapper templateMapper;
    private WorldBossSpawnMapper spawnMapper;
    private WorldBossContributionMapper contributionMapper;
    private WorldBossAttackLogMapper attackLogMapper;
    private PlayerService playerService;
    private RewardService rewardService;
    private WorldBossService worldBossService;

    @BeforeEach
    void setUp() {
        templateMapper = mock(WorldBossTemplateMapper.class);
        spawnMapper = mock(WorldBossSpawnMapper.class);
        contributionMapper = mock(WorldBossContributionMapper.class);
        attackLogMapper = mock(WorldBossAttackLogMapper.class);
        rewardService = mock(RewardService.class);
        playerService = mock(PlayerService.class);

        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("青衫客");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);

        worldBossService = new WorldBossService(
                templateMapper,
                spawnMapper,
                contributionMapper,
                attackLogMapper,
                mock(PlayerMapper.class),
                playerService,
                rewardService,
                mock(WorldService.class),
                mock(RealtimeEventService.class),
                mock(ChatService.class),
                new ObjectMapper(),
                GameConfigStub.create()
        );
    }

    @Test
    void claimGrantsHighestEligibleContributionTierByDamage() {
        when(spawnMapper.selectById(SPAWN_ID)).thenReturn(spawn());
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(contributionMapper.selectBySpawnAndPlayerForUpdate(SPAWN_ID, PLAYER_ID)).thenReturn(contribution(2500, 0));
        when(contributionMapper.markRewardClaimed(eq(SPAWN_ID), eq(PLAYER_ID), eq("MAIN_FORCE"), any(LocalDateTime.class))).thenReturn(1);
        when(contributionMapper.selectBySpawnAndPlayer(SPAWN_ID, PLAYER_ID)).thenReturn(claimedContribution(2500, "MAIN_FORCE"));
        when(contributionMapper.selectTop(SPAWN_ID, 10)).thenReturn(List.of());
        when(rewardService.grant(PLAYER_ID, "{\"exp\":300}", "WORLD_BOSS", SPAWN_ID + ":MAIN_FORCE"))
                .thenReturn(new RewardSummary(300, 0, List.of(), List.of("获得修为 300")));

        WorldBossClaimResponse response = worldBossService.claim(PLAYER_ID, SPAWN_ID);

        assertThat(response.tierCode()).isEqualTo("MAIN_FORCE");
        assertThat(response.reward().exp()).isEqualTo(300);
        verify(rewardService).grant(PLAYER_ID, "{\"exp\":300}", "WORLD_BOSS", SPAWN_ID + ":MAIN_FORCE");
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

        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("WORLD_BOSS"), any());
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
        verify(rewardService, never()).grant(eq(PLAYER_ID), any(), eq("WORLD_BOSS"), any());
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
    void recordBattleDamageAddsContributionBeforeBossIsDefeated() {
        WorldBossSpawn spawn = spawn();
        when(spawnMapper.selectByIdForUpdate(SPAWN_ID)).thenReturn(spawn);
        when(templateMapper.selectOne(any())).thenReturn(template());
        when(attackLogMapper.addBattleDamage("room-1", 1200, 78800)).thenReturn(1);
        when(spawnMapper.updateById(any(WorldBossSpawn.class))).thenReturn(1);

        WorldBossService.BattleContributionResult result = worldBossService.recordBattleDamage(PLAYER_ID, SPAWN_ID, "room-1", 1200);

        assertThat(result.damage()).isEqualTo(1200);
        assertThat(result.remainingHp()).isEqualTo(78800);
        verify(contributionMapper).addContribution(anyLong(), eq(SPAWN_ID), eq(PLAYER_ID), eq(1200L), any(LocalDateTime.class));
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
        verify(contributionMapper, never()).addContribution(anyLong(), anyLong(), anyLong(), anyLong(), any(LocalDateTime.class));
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
        template.setCode("TEST_BOSS");
        template.setName("试炼Boss");
        template.setRealm("QI_REFINING");
        template.setAttackCooldownSeconds(60);
        template.setNpcTemplateId(12001L);
        template.setContributionRewardJson("""
                [
                  {"code":"PARTICIPATE","label":"参与","minDamage":1,"reward":{"exp":100}},
                  {"code":"ASSIST","label":"协战","minPercent":1,"reward":{"exp":200}},
                  {"code":"MAIN_FORCE","label":"主力","minPercent":2,"reward":{"exp":300}}
                ]
                """);
        return template;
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
