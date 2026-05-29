package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.ExploreEventResponse;
import com.xiuxian.game.exploration.dto.ExploreIntelResponse;
import com.xiuxian.game.exploration.dto.ExploreResolveResponse;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExplorationServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long SESSION_ID = 10L;
    private static final long EVENT_ID = 7001L;
    private static final long REGION_ID = 2002L;

    private ExplorationEventTemplateMapper eventTemplateMapper;
    private PlayerExplorationSessionMapper sessionMapper;
    private PlayerExplorationStateMapper stateMapper;
    private MapRegionMapper mapRegionMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private WorldService worldService;
    private ExplorationService explorationService;

    @BeforeEach
    void setUp() {
        eventTemplateMapper = mock(ExplorationEventTemplateMapper.class);
        sessionMapper = mock(PlayerExplorationSessionMapper.class);
        stateMapper = mock(PlayerExplorationStateMapper.class);
        mapRegionMapper = mock(MapRegionMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        worldService = mock(WorldService.class);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        explorationService = new ExplorationService(
                eventTemplateMapper,
                sessionMapper,
                stateMapper,
                mapRegionMapper,
                playerService,
                playerMapper,
                mock(RewardService.class),
                mock(GoalService.class),
                mock(RankingService.class),
                worldService,
                new ExploreChoiceParser(new ObjectMapper()),
                new ObjectMapper(),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class)
        );
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session());
        when(sessionMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1, 1);
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(todayState());
    }

    @Test
    void resolvePaidChoiceUsesConditionalSpiritStoneSpend() {
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"BUY","label":"购入物资","costSpiritStone":25,"risk":0}]
                """));
        when(playerMapper.spendSpiritStone(PLAYER_ID, 25L)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "BUY");

        assertThat(response.success()).isTrue();
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 25L);
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void resolveFailedChoiceDamagesHpWithFloorOneUpdate() {
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"RISK","label":"冒险追踪","risk":100}]
                """));
        when(playerMapper.damageHpFloorOne(PLAYER_ID, 50)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "RISK");

        assertThat(response.success()).isFalse();
        verify(playerMapper).damageHpFloorOne(PLAYER_ID, 50);
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void buyIntelSpendsSpiritStoneAndStoresRegionHint() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(playerMapper.spendSpiritStone(PLAYER_ID, 18L)).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(todayState(), intelState());
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"TRACE","label":"追踪","risk":20,"reward":{"exp":80,"items":[{"code":"SPIRIT_HERB","quantity":1}]}}]
                """)));

        ExploreIntelResponse response = explorationService.buyIntel(PLAYER_ID, REGION_ID);

        assertThat(response.costSpiritStone()).isEqualTo(18);
        assertThat(response.riskReduction()).isEqualTo(12);
        assertThat(response.rewardHint()).contains("修为", "物品");
        assertThat(response.status().intelRegionId()).isEqualTo(REGION_ID);
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 18L);
        verify(stateMapper).update(isNull(), any());
    }

    @Test
    void startAppliesIntelReductionToChoicePreviewRisk() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(intelState());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"RISK","label":"冒险追踪","risk":35}]
                """)));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID);

        assertThat(response.choices()).hasSize(1);
        assertThat(response.choices().get(0).risk()).isEqualTo(23);
    }

    private PlayerExplorationSession session() {
        PlayerExplorationSession session = new PlayerExplorationSession();
        session.setId(SESSION_ID);
        session.setPlayerId(PLAYER_ID);
        session.setRegionId(REGION_ID);
        session.setEventTemplateId(EVENT_ID);
        session.setStatus("ACTIVE");
        session.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        return session;
    }

    private ExplorationEventTemplate event(String choicesJson) {
        ExplorationEventTemplate event = new ExplorationEventTemplate();
        event.setId(EVENT_ID);
        event.setCode("TEST_EVENT");
        event.setRegionId(REGION_ID);
        event.setName("测试事件");
        event.setEventType("RISK");
        event.setDescription("测试描述");
        event.setChoicesJson(choicesJson);
        event.setEnabled(1);
        return event;
    }

    private PlayerExplorationState todayState() {
        PlayerExplorationState state = new PlayerExplorationState();
        state.setPlayerId(PLAYER_ID);
        state.setStateDate(LocalDate.now());
        state.setDailyLimit(5);
        state.setUsedCount(0);
        return state;
    }

    private PlayerExplorationState intelState() {
        PlayerExplorationState state = todayState();
        state.setIntelRegionId(REGION_ID);
        state.setIntelRiskReduction(12);
        state.setIntelRewardHint("修为 / 物品");
        state.setIntelExpiresAt(LocalDateTime.now().plusHours(2));
        return state;
    }

    private MapRegion region() {
        MapRegion region = new MapRegion();
        region.setId(REGION_ID);
        region.setCode("SPIRIT_FIELD");
        region.setName("灵田");
        region.setRegionType("RESOURCE");
        region.setMinRealm("QI_REFINING");
        region.setCultivationRate(BigDecimal.ONE);
        region.setRiskLevel(2);
        region.setDescription("测试区域");
        return region;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setSpiritRoot("WOOD");
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setSpiritStone(100L);
        player.setCurrentRegionId(REGION_ID);
        return player;
    }
}
