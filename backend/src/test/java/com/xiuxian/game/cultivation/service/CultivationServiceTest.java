package com.xiuxian.game.cultivation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.longThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cultivation.dto.CultivationStatusResponse;
import com.xiuxian.game.facility.service.FacilityService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.EquipmentEffect;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CultivationServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long REGION_ID = 2001L;

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private PlayerSkillMapper playerSkillMapper;
    private PlayerStatusEffectMapper statusEffectMapper;
    private WorldService worldService;
    private GoalService goalService;
    private FacilityService facilityService;
    private BreakthroughRequirementService breakthroughRequirementService;
    private CultivationService cultivationService;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        playerSkillMapper = mock(PlayerSkillMapper.class);
        statusEffectMapper = mock(PlayerStatusEffectMapper.class);
        worldService = mock(WorldService.class);
        goalService = mock(GoalService.class);
        facilityService = mock(FacilityService.class);
        breakthroughRequirementService = mock(BreakthroughRequirementService.class);
        cultivationService = new CultivationService(
                playerService,
                playerMapper,
                playerSkillMapper,
                statusEffectMapper,
                worldService,
                goalService,
                mock(RankingService.class),
                facilityService,
                breakthroughRequirementService,
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class),
                GameConfigStub.create(),
                mock(com.xiuxian.game.realm.service.RealmService.class)
        );
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(worldService.cultivationRate(REGION_ID)).thenReturn(BigDecimal.ONE);
        when(facilityService.cultivationBonusPercent(PLAYER_ID)).thenReturn(0);
        when(breakthroughRequirementService.materialStatus(eq(PLAYER_ID), any(Player.class))).thenReturn(List.of());
        when(playerSkillMapper.selectList(any())).thenReturn(List.of());
        when(playerService.effectiveStats(any(Player.class))).thenAnswer(invocation -> {
            Player player = invocation.getArgument(0);
            return EffectivePlayerStats.from(player, EquipmentEffect.empty(""), 0);
        });
    }

    @Test
    void settleUsesConditionalAtomicUpdate() {
        LocalDateTime startedAt = LocalDateTime.now().minusHours(2).withNano(0);
        Player player = player(startedAt);
        player.setCultivationStatus("CULTIVATING");
        player.setCultivationStartedAt(startedAt);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player, player);
        when(playerService.isInCultivation(player)).thenReturn(true);
        when(playerMapper.settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(0),
                eq(56),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        )).thenReturn(1);

        CultivationStatusResponse response = cultivationService.settle(PLAYER_ID);

        assertThat(response.settled()).isTrue();
        assertThat(response.gainedExp()).isPositive();
        verify(playerMapper).settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(0),
                eq(56),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        );
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void settleRecoversHpByCultivationDuration() {
        LocalDateTime startedAt = LocalDateTime.now().minusHours(2).withNano(0);
        Player player = player(startedAt);
        player.setHp(60);
        player.setCultivationStatus("CULTIVATING");
        player.setCultivationStartedAt(startedAt);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player, player);
        when(playerService.isInCultivation(player)).thenReturn(true);
        when(playerMapper.settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(60),
                eq(56),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        )).thenReturn(1);

        CultivationStatusResponse response = cultivationService.settle(PLAYER_ID);

        assertThat(response.settled()).isTrue();
        assertThat(player.getHp()).isEqualTo(120);
        assertThat(player.getMp()).isEqualTo(66);
        assertThat(response.narrative()).anySatisfy(line -> assertThat(line).contains("恢复气血 60 点"));
        assertThat(response.narrative()).anySatisfy(line -> assertThat(line).contains("恢复灵力 56 点"));
        verify(playerMapper).settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(60),
                eq(56),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        );
    }

    @Test
    void settleRecoversAgainstEffectiveVitalsFromEquipmentAndPassives() {
        LocalDateTime startedAt = LocalDateTime.now().minusHours(2).withNano(0);
        Player player = player(startedAt);
        player.setHp(120);
        player.setMp(80);
        player.setCultivationStatus("CULTIVATING");
        player.setCultivationStartedAt(startedAt);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player, player);
        when(playerService.isInCultivation(player)).thenReturn(true);
        when(playerService.effectiveStats(player)).thenReturn(new EffectivePlayerStats(120, 180, 80, 120, 18, 8, 0));
        when(playerMapper.settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(60),
                eq(40),
                eq(180),
                eq(120),
                eq(startedAt),
                any(LocalDateTime.class)
        )).thenReturn(1);

        CultivationStatusResponse response = cultivationService.settle(PLAYER_ID);

        assertThat(response.recoveredHp()).isEqualTo(60);
        assertThat(response.recoveredMp()).isEqualTo(40);
        assertThat(player.getHp()).isEqualTo(180);
        assertThat(player.getMp()).isEqualTo(120);
        verify(playerMapper).settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(60),
                eq(40),
                eq(180),
                eq(120),
                eq(startedAt),
                any(LocalDateTime.class)
        );
    }

    @Test
    void startRestUsesConditionalAtomicUpdate() {
        Player player = player(LocalDateTime.now().minusHours(1).withNano(0));
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.isResting(player)).thenReturn(false, true, true);
        when(playerService.isInCultivation(player)).thenReturn(false);
        when(playerMapper.startResting(eq(PLAYER_ID), any(LocalDateTime.class))).thenReturn(1);

        CultivationStatusResponse response = cultivationService.startRest(PLAYER_ID);

        assertThat(response.resting()).isTrue();
        assertThat(response.gainedExp()).isZero();
        assertThat(player.getCultivationStatus()).isEqualTo("RESTING");
        verify(playerMapper).startResting(eq(PLAYER_ID), any(LocalDateTime.class));
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void settleRestRecoversVitalsWithoutExpGain() {
        LocalDateTime startedAt = LocalDateTime.now().minusMinutes(30).withNano(0);
        Player player = player(startedAt);
        player.setHp(60);
        player.setCultivationStatus("RESTING");
        player.setCultivationStartedAt(startedAt);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.isResting(player)).thenReturn(true, true, false, false);
        when(playerMapper.settleResting(
                eq(PLAYER_ID),
                eq(60),
                eq(60),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        )).thenReturn(1);

        CultivationStatusResponse response = cultivationService.settleRest(PLAYER_ID);

        assertThat(response.settled()).isTrue();
        assertThat(response.resting()).isFalse();
        assertThat(response.gainedExp()).isZero();
        assertThat(response.recoveredHp()).isEqualTo(60);
        assertThat(response.recoveredMp()).isEqualTo(60);
        assertThat(player.getHp()).isEqualTo(120);
        assertThat(player.getMp()).isEqualTo(70);
        assertThat(player.getCultivationStatus()).isEqualTo("IDLE");
        verify(playerMapper).settleResting(
                eq(PLAYER_ID),
                eq(60),
                eq(60),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        );
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void settleFailsWhenConditionalUpdateLosesRace() {
        LocalDateTime startedAt = LocalDateTime.now().minusHours(2).withNano(0);
        Player player = player(startedAt);
        player.setCultivationStatus("CULTIVATING");
        player.setCultivationStartedAt(startedAt);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.isInCultivation(player)).thenReturn(true);
        when(playerMapper.settleCultivation(
                eq(PLAYER_ID),
                longThat(gain -> gain > 0),
                eq(0),
                anyInt(),
                eq(120),
                eq(80),
                eq(startedAt),
                any(LocalDateTime.class)
        )).thenReturn(0);

        assertThatThrownBy(() -> cultivationService.settle(PLAYER_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("修炼状态已变化，请重试");

        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void breakthroughUsesConditionalAtomicUpdate() {
        LocalDateTime lastOnlineAt = LocalDateTime.now().minusHours(1).withNano(0);
        Player player = player(lastOnlineAt);
        player.setExp(1300L);
        player.setSpiritStone(500L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1200L);
        when(playerMapper.applyBreakthroughResult(
                eq(PLAYER_ID),
                eq(1200L),
                eq(50L),
                eq("QI_REFINING"),
                eq(1),
                eq(lastOnlineAt),
                any(LocalDateTime.class),
                anyString(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt()
        )).thenReturn(1);

        cultivationService.breakthrough(PLAYER_ID);

        verify(playerMapper).applyBreakthroughResult(
                eq(PLAYER_ID),
                eq(1200L),
                eq(50L),
                eq("QI_REFINING"),
                eq(1),
                eq(lastOnlineAt),
                any(LocalDateTime.class),
                anyString(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt()
        );
        verify(goalService).recordAction(eq(PLAYER_ID), eq("BREAKTHROUGH"), eq(1), anyString());
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void breakthroughNarrativeReflectsPillToxinPenalty() {
        LocalDateTime lastOnlineAt = LocalDateTime.now().minusHours(1).withNano(0);
        Player player = player(lastOnlineAt);
        player.setExp(1300L);
        player.setSpiritStone(500L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1200L);
        when(playerMapper.applyBreakthroughResult(
                eq(PLAYER_ID), anyLong(), anyLong(), anyString(), anyInt(),
                eq(lastOnlineAt), any(LocalDateTime.class), anyString(),
                anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt()
        )).thenReturn(1);
        // 玩家身上有 10 层丹毒 -> 突破成功率应被压制 min(30, 10*2)=20%（配置由 GameConfigStub 提供）
        com.xiuxian.game.player.entity.PlayerStatusEffect toxin = new com.xiuxian.game.player.entity.PlayerStatusEffect();
        toxin.setStackCount(10);
        when(statusEffectMapper.selectOne(any())).thenReturn(toxin);

        var response = cultivationService.breakthrough(PLAYER_ID);

        assertThat(response.narrative()).anyMatch(line -> line.contains("丹毒") && line.contains("压制"));
    }

    @Test
    void breakthroughFailsWhenConditionalUpdateLosesRace() {
        LocalDateTime lastOnlineAt = LocalDateTime.now().minusHours(1).withNano(0);
        Player player = player(lastOnlineAt);
        player.setExp(1300L);
        player.setSpiritStone(500L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1200L);
        when(playerMapper.applyBreakthroughResult(
                eq(PLAYER_ID),
                eq(1200L),
                eq(50L),
                eq("QI_REFINING"),
                eq(1),
                eq(lastOnlineAt),
                any(LocalDateTime.class),
                anyString(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt(),
                anyInt()
        )).thenReturn(0);

        assertThatThrownBy(() -> cultivationService.breakthrough(PLAYER_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("突破状态已变化，请重试");

        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("BREAKTHROUGH"), eq(1), anyString());
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    private Player player(LocalDateTime lastOnlineAt) {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setSpiritRoot("WOOD");
        player.setExp(0L);
        player.setSpiritStone(100L);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(10);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        player.setCurrentRegionId(REGION_ID);
        player.setLastOnlineAt(lastOnlineAt);
        return player;
    }
}
