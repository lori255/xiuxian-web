package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.xiuxian.game.exploration.dto.ExploreStatusResponse;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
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
    private PlayerPositionMapper playerPositionMapper;
    private MapNodeMapper mapNodeMapper;
    private WorldTileMapper worldTileMapper;
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private RewardService rewardService;
    private GoalService goalService;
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
        playerPositionMapper = mock(PlayerPositionMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        worldTileMapper = mock(WorldTileMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        rewardService = mock(RewardService.class);
        goalService = mock(GoalService.class);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        explorationService = new ExplorationService(
                eventTemplateMapper,
                sessionMapper,
                stateMapper,
                mapRegionMapper,
                playerService,
                playerMapper,
                rewardService,
                playerItemMapper,
                itemTemplateMapper,
                goalService,
                mock(RankingService.class),
                worldService,
                playerPositionMapper,
                mapNodeMapper,
                worldTileMapper,
                new ExploreChoiceParser(new ObjectMapper()),
                new ObjectMapper(),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class)
        );
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session());
        when(sessionMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1, 1);
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(todayState());
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(15003L)).thenReturn(anchorNode(9001L));
        when(worldTileMapper.selectById(9001L)).thenReturn(tile());
        when(worldService.today()).thenReturn(worldState());
        when(rewardService.grant(any(), any(), any(), any(), any())).thenReturn(new RewardSummary(45, 0, List.of("凝露草 x2"), List.of("获得修为 45", "获得物品 凝露草 x2")));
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
        when(playerMapper.damageHpFloorOne(PLAYER_ID, 48)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "RISK");

        assertThat(response.success()).isFalse();
        verify(playerMapper).damageHpFloorOne(PLAYER_ID, 48);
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
        assertThat(response.status().currentNodeName()).isEqualTo("百草灵田");
        assertThat(response.status().currentZoneName()).isEqualTo("青云平原");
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
        assertThat(response.choices().get(0).risk()).isEqualTo(20);
    }

    @Test
    void startWithoutRegionUsesPlayerCurrentRegion() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(todayState(), usedState(1));
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"TRACE","label":"追踪","risk":20}]
                """)));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, null);

        assertThat(response.regionId()).isEqualTo(REGION_ID);
        assertThat(response.tileId()).isEqualTo(9001L);
        assertThat(response.terrainName()).isEqualTo("青木林");
        verify(stateMapper).update(isNull(), any(UpdateWrapper.class));
    }

    @Test
    void statusReflectsConsumedExploreCount() {
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(usedState(1));
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        ExploreStatusResponse response = explorationService.status(PLAYER_ID);

        assertThat(response.usedCount()).isEqualTo(1);
        assertThat(response.remainingCount()).isEqualTo(4);
    }

    @Test
    void startStoresCurrentTileContextOnSession() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"TRACE","label":"追踪","risk":20}]
                """)));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID);

        assertThat(response.tileId()).isEqualTo(9001L);
        assertThat(response.terrainType()).isEqualTo("forest");
        assertThat(response.tileRiskLevel()).isEqualTo(4);
        verify(sessionMapper).insert(any(PlayerExplorationSession.class));
    }

    @Test
    void startUsesCurrentNodeAnchorTileContext() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(mapNodeMapper.selectById(15003L)).thenReturn(anchorNode(9104L));
        when(worldTileMapper.selectById(9104L)).thenReturn(anchorTile());
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"TRACE","label":"追踪","risk":20}]
                """)));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID);

        assertThat(response.tileId()).isEqualTo(9104L);
        assertThat(response.terrainType()).isEqualTo("water");
    }

    @Test
    void startUsesCurrentNodeMatchedTileWhenAnchorMissing() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(mapNodeMapper.selectById(15003L)).thenReturn(marketNode(REGION_ID));
        when(worldTileMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(marketTile()));
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"TRACE","label":"追踪","risk":20}]
                """)));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID);

        assertThat(response.tileId()).isEqualTo(9104L);
        assertThat(response.terrainType()).isEqualTo("plain");
    }

    @Test
    void startWithClearToxinPillConsumesSupplyAndReducesPreviewRisk() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"MIST","label":"穿过瘴雾","risk":30}]
                """)));
        when(itemTemplateMapper.selectOne(any())).thenReturn(clearToxinPill());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(6006L, 2));
        when(playerItemMapper.decrementQuantity(77L, PLAYER_ID, 1)).thenReturn(1);

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID, List.of("CLEAR_TOXIN_PILL"));

        assertThat(response.supplies()).hasSize(1);
        assertThat(response.supplies().get(0).name()).isEqualTo("清灵丹");
        assertThat(response.choices().get(0).risk()).isEqualTo(19);
        verify(playerItemMapper).decrementQuantity(77L, PLAYER_ID, 1);
    }

    @Test
    void resolveUsesSupplySnapshotRiskReduction() {
        PlayerExplorationSession session = session();
        session.setSupplySnapshotJson("[{\"itemTemplateId\":6006,\"code\":\"CLEAR_TOXIN_PILL\",\"name\":\"清灵丹\",\"supplyType\":\"CLARITY_GUARD\",\"quantity\":1,\"riskReduction\":8,\"effectText\":\"探索风险 -8%\"}]");
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session);
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"MIST","label":"穿过瘴雾","risk":100}]
                """));
        when(worldService.today()).thenReturn(highRiskWorldState());
        when(playerMapper.damageHpFloorOne(PLAYER_ID, 50)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "MIST");

        assertThat(response.success()).isFalse();
        assertThat(response.messages()).anyMatch(message -> message.contains("探索补给生效"));
        verify(playerMapper).damageHpFloorOne(PLAYER_ID, 50);
    }

    @Test
    void forestTileWeightsGatherEventAboveRiskEvent() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        ExplorationEventTemplate gather = event("""
                [{"code":"PICK","label":"采摘","risk":5}]
                """);
        gather.setCode("FIELD_HERB_PATCH");
        gather.setEventType("GATHER");
        gather.setWeight(1);
        ExplorationEventTemplate risk = event("""
                [{"code":"CHASE","label":"追踪","risk":25}]
                """);
        risk.setId(EVENT_ID + 1);
        risk.setCode("FIELD_BOAR_TRAIL");
        risk.setEventType("RISK");
        risk.setWeight(1);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(gather, risk));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID);

        assertThat(response.code()).isEqualTo("FIELD_HERB_PATCH");
    }

    @Test
    void startCanRequestSpecificEventCode() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        ExplorationEventTemplate generic = event("""
                [{"code":"PICK","label":"采摘","risk":5}]
                """);
        generic.setCode("FIELD_HERB_PATCH");
        generic.setWeight(50);
        ExplorationEventTemplate requested = event("""
                [{"code":"BUY_LEDGER_INK_SAMPLE","label":"按账价取一份墨样","risk":0}]
                """);
        requested.setId(7049L);
        requested.setCode("MARKET_PATTERN_LEDGER_REVIEW");
        requested.setName("墨账复核");
        requested.setRegionId(REGION_ID);
        requested.setWeight(1);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(generic, requested));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, REGION_ID, null, "MARKET_PATTERN_LEDGER_REVIEW");

        assertThat(response.code()).isEqualTo("MARKET_PATTERN_LEDGER_REVIEW");
        assertThat(response.name()).isEqualTo("墨账复核");
    }

    @Test
    void startRejectsSpecificEventCodeOutsideCurrentRegion() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"PICK","label":"采摘","risk":5}]
                """)));

        assertThatThrownBy(() -> explorationService.start(PLAYER_ID, REGION_ID, null, "MARKET_PATTERN_LEDGER_REVIEW"))
                .isInstanceOf(com.xiuxian.game.common.web.BusinessException.class)
                .hasMessage("指定探索事件不在当前区域");
    }

    @Test
    void ruinsTileWeightsCoreLightRuinEventAboveGenericEvent() {
        Player goldenCorePlayer = player();
        goldenCorePlayer.setRealm("GOLDEN_CORE");
        goldenCorePlayer.setCurrentRegionId(2005L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(goldenCorePlayer);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(mapRegionMapper.selectById(2005L)).thenReturn(ancientRuinsRegion());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(coreDaisPosition());
        when(mapNodeMapper.selectById(15010L)).thenReturn(coreDaisNode());
        when(worldTileMapper.selectById(9105L)).thenReturn(ruinsTile());
        ExplorationEventTemplate coreLight = event("""
                [{"code":"COLLECT_FILAMENT","label":"收拢丹光细缕","risk":26,"reward":{"exp":190,"items":[{"code":"CORE_LIGHT_FRAGMENT","quantity":1}]}}]
                """);
        coreLight.setId(7043L);
        coreLight.setCode("RUINS_CORE_LIGHT_FILAMENT");
        coreLight.setRegionId(2005L);
        coreLight.setEventType("GATHER");
        coreLight.setWeight(2);
        ExplorationEventTemplate generic = event("""
                [{"code":"READ","label":"读碑","risk":8}]
                """);
        generic.setId(7015L);
        generic.setCode("OLD_STELE_NOTE");
        generic.setRegionId(2005L);
        generic.setEventType("CHANCE");
        generic.setWeight(2);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(generic, coreLight));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, 2005L);

        assertThat(response.code()).isEqualTo("RUINS_CORE_LIGHT_FILAMENT");
        assertThat(response.tileSpecialLocationName()).isEqualTo("古修遗迹");
        assertThat(response.choices()).extracting("code").contains("COLLECT_FILAMENT");
    }

    @Test
    void resolveActionDetailIncludesTileContext() {
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"PICK_CAREFULLY","label":"谨慎采摘","risk":0,"reward":{"exp":45,"items":[{"code":"SPIRIT_HERB","quantity":2}]}}]
                """));

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "PICK_CAREFULLY");

        assertThat(response.success()).isTrue();
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"TEST_EVENT\",\"eventType\":\"RISK\",\"regionId\":\"2002\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"PICK_CAREFULLY\",\"success\":\"true\",\"rewardItem\":\"SPIRIT_HERB\"}");
    }

    @Test
    void resolveMarketPatternInkTradeSpendsStonesAndRecordsInkReward() {
        PlayerExplorationSession marketSession = session();
        marketSession.setRegionId(2001L);
        marketSession.setEventTemplateId(7048L);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(marketSession);
        ExplorationEventTemplate marketEvent = event("""
                [{"code":"CHECK_PATTERN_INK_QUOTE","label":"核对潮墨行情","risk":0,"reward":{"exp":95,"spiritStone":22}},
                {"code":"TRADE_FOR_PATTERN_INK","label":"换取一份潮墨","costSpiritStone":32,"risk":0,"reward":{"exp":105,"items":[{"code":"BRINE_SPIRIT_INK","quantity":1}]}}]
                """);
        marketEvent.setId(7048L);
        marketEvent.setCode("MARKET_PATTERN_INK_QUOTE");
        marketEvent.setRegionId(2001L);
        marketEvent.setName("丹纹墨价");
        marketEvent.setEventType("MERCHANT");
        when(eventTemplateMapper.selectById(7048L)).thenReturn(marketEvent);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 32L)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "TRADE_FOR_PATTERN_INK");

        assertThat(response.success()).isTrue();
        assertThat(response.messages()).contains("消耗灵石 32");
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 32L);
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_INK_QUOTE\",\"eventType\":\"MERCHANT\",\"regionId\":\"2001\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"TRADE_FOR_PATTERN_INK\",\"success\":\"true\",\"rewardItem\":\"BRINE_SPIRIT_INK\"}");
    }

    @Test
    void resolveMarketPatternLedgerReviewSpendsStonesAndRecordsInkReward() {
        PlayerExplorationSession marketSession = session();
        marketSession.setRegionId(2001L);
        marketSession.setEventTemplateId(7049L);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(marketSession);
        ExplorationEventTemplate marketEvent = event("""
                [{"code":"RECHECK_LEDGER_LINES","label":"复核墨账小票","risk":0,"reward":{"exp":110,"spiritStone":30}},
                {"code":"BUY_LEDGER_INK_SAMPLE","label":"按账价取一份墨样","costSpiritStone":38,"risk":0,"reward":{"exp":118,"items":[{"code":"BRINE_SPIRIT_INK","quantity":1}]}}]
                """);
        marketEvent.setId(7049L);
        marketEvent.setCode("MARKET_PATTERN_LEDGER_REVIEW");
        marketEvent.setRegionId(2001L);
        marketEvent.setName("墨账复核");
        marketEvent.setEventType("MERCHANT");
        when(eventTemplateMapper.selectById(7049L)).thenReturn(marketEvent);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 38L)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "BUY_LEDGER_INK_SAMPLE");

        assertThat(response.success()).isTrue();
        assertThat(response.messages()).contains("消耗灵石 38");
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 38L);
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MARKET_PATTERN_LEDGER_REVIEW\",\"eventType\":\"MERCHANT\",\"regionId\":\"2001\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"BUY_LEDGER_INK_SAMPLE\",\"success\":\"true\",\"rewardItem\":\"BRINE_SPIRIT_INK\"}");
    }

    @Test
    void resolveFerryTidewardStockSpendsStonesAndRecordsPillReward() {
        PlayerExplorationSession ferrySession = session();
        ferrySession.setRegionId(2006L);
        ferrySession.setEventTemplateId(7051L);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(ferrySession);
        ExplorationEventTemplate ferryEvent = event("""
                [{"code":"CHECK_TIDEWARD_STOCK","label":"核对避潮药数","risk":0,"reward":{"exp":82,"spiritStone":20}},
                {"code":"BUY_TIDEWARD_PILL","label":"购入一枚避潮丹","costSpiritStone":46,"risk":0,"reward":{"exp":96,"items":[{"code":"TIDEWARD_PILL","quantity":1}]}}]
                """);
        ferryEvent.setId(7051L);
        ferryEvent.setCode("FERRY_TIDEWARD_STOCK");
        ferryEvent.setRegionId(2006L);
        ferryEvent.setName("避潮药篓");
        ferryEvent.setEventType("MERCHANT");
        when(eventTemplateMapper.selectById(7051L)).thenReturn(ferryEvent);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 46L)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "BUY_TIDEWARD_PILL");

        assertThat(response.success()).isTrue();
        assertThat(response.messages()).contains("消耗灵石 46");
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 46L);
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FERRY_TIDEWARD_STOCK\",\"eventType\":\"MERCHANT\",\"regionId\":\"2006\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"BUY_TIDEWARD_PILL\",\"success\":\"true\",\"rewardItem\":\"TIDEWARD_PILL\"}");
    }

    @Test
    void resolveMineBracerCacheRecordsVeinCoreReward() {
        PlayerExplorationSession mineSession = session();
        mineSession.setRegionId(2007L);
        mineSession.setEventTemplateId(7050L);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(mineSession);
        ExplorationEventTemplate mineEvent = event("""
                [{"code":"REFIT_BRACER_LINING","label":"重整护腕内衬","risk":0,"reward":{"exp":105,"spiritStone":24,"items":[{"code":"STONE_VEIN_SAND","quantity":1}]}},
                {"code":"PRY_VEIN_CORE","label":"撬取铁脉心","risk":0,"reward":{"exp":135,"items":[{"code":"IRON_VEIN_CORE","quantity":1}]}}]
                """);
        mineEvent.setId(7050L);
        mineEvent.setCode("MINE_BRACER_CACHE");
        mineEvent.setRegionId(2007L);
        mineEvent.setName("护脉残匣");
        mineEvent.setEventType("GATHER");
        when(eventTemplateMapper.selectById(7050L)).thenReturn(mineEvent);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "PRY_VEIN_CORE");

        assertThat(response.success()).isTrue();
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"MINE_BRACER_CACHE\",\"eventType\":\"GATHER\",\"regionId\":\"2007\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"PRY_VEIN_CORE\",\"success\":\"true\",\"rewardItem\":\"IRON_VEIN_CORE\"}");
    }

    @Test
    void resolveFieldDewPouchRecordsClearToxinReward() {
        PlayerExplorationSession fieldSession = session();
        fieldSession.setRegionId(2002L);
        fieldSession.setEventTemplateId(7052L);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(fieldSession);
        ExplorationEventTemplate fieldEvent = event("""
                [{"code":"FILTER_WARM_DEW","label":"滤出温玉露","risk":0,"reward":{"exp":55,"items":[{"code":"WARM_JADE_DEW","quantity":1}]}},
                {"code":"STABILIZE_CLEAR_PILL","label":"稳火调清灵丹","risk":0,"reward":{"exp":85,"spiritStone":12,"items":[{"code":"CLEAR_TOXIN_PILL","quantity":1}]}}]
                """);
        fieldEvent.setId(7052L);
        fieldEvent.setCode("FIELD_DEW_POUCH");
        fieldEvent.setRegionId(2002L);
        fieldEvent.setName("清露药囊");
        fieldEvent.setEventType("GATHER");
        when(eventTemplateMapper.selectById(7052L)).thenReturn(fieldEvent);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "STABILIZE_CLEAR_PILL");

        assertThat(response.success()).isTrue();
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"FIELD_DEW_POUCH\",\"eventType\":\"GATHER\",\"regionId\":\"2002\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"STABILIZE_CLEAR_PILL\",\"success\":\"true\",\"rewardItem\":\"CLEAR_TOXIN_PILL\"}");
    }

    private PlayerExplorationSession session() {
        PlayerExplorationSession session = new PlayerExplorationSession();
        session.setId(SESSION_ID);
        session.setPlayerId(PLAYER_ID);
        session.setRegionId(REGION_ID);
        session.setTileId(9001L);
        session.setTerrainType("forest");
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

    private PlayerExplorationState usedState(int usedCount) {
        PlayerExplorationState state = todayState();
        state.setUsedCount(usedCount);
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

    private MapRegion ancientRuinsRegion() {
        MapRegion region = new MapRegion();
        region.setId(2005L);
        region.setCode("ANCIENT_RUINS");
        region.setName("落日山脉");
        region.setRegionType("DUNGEON");
        region.setMinRealm("FOUNDATION");
        region.setCultivationRate(BigDecimal.valueOf(2.2));
        region.setRiskLevel(7);
        region.setDescription("断碑遗迹所在山脉。");
        return region;
    }

    private PlayerPosition position() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setTileId(9001L);
        position.setCurrentNodeId(15003L);
        return position;
    }

    private PlayerPosition coreDaisPosition() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setTileId(9105L);
        position.setCurrentNodeId(15010L);
        return position;
    }

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(15003L);
        node.setName("百草灵田");
        node.setNodeType("HERB_FIELD");
        node.setContinentName("东荒");
        node.setZoneName("青云平原");
        node.setDescription("灵气温和的药田。");
        return node;
    }

    private MapNode anchorNode(Long anchorTileId) {
        MapNode node = node();
        node.setAnchorTileId(anchorTileId);
        return node;
    }

    private MapNode marketNode(Long regionId) {
        MapNode node = node();
        node.setRegionId(regionId);
        node.setNodeType("MARKET");
        return node;
    }

    private MapNode coreDaisNode() {
        MapNode node = new MapNode();
        node.setId(15010L);
        node.setAnchorTileId(9105L);
        node.setName("金丹照影台");
        node.setNodeType("RUINS");
        node.setContinentName("东荒");
        node.setZoneName("落日山脉");
        node.setDescription("断碑遗迹深处的金丹照影台。");
        return node;
    }

    private WorldTile tile() {
        WorldTile tile = new WorldTile();
        tile.setId(9001L);
        tile.setX(8);
        tile.setY(9);
        tile.setRegionId(REGION_ID);
        tile.setTerrainType("forest");
        tile.setRiskLevel(4);
        tile.setSpiritDensity(72);
        tile.setSpecialLocationType("HERB_FIELD");
        tile.setResourceTagsJson("[\"灵草\"]");
        tile.setEncounterTagsJson("[\"山林妖兽\"]");
        return tile;
    }

    private WorldTile anchorTile() {
        WorldTile tile = new WorldTile();
        tile.setId(9104L);
        tile.setX(11);
        tile.setY(12);
        tile.setRegionId(REGION_ID);
        tile.setTerrainType("water");
        tile.setRiskLevel(5);
        tile.setSpiritDensity(68);
        tile.setSpecialLocationType("FERRY");
        tile.setResourceTagsJson("[\"水系材料\"]");
        tile.setEncounterTagsJson("[]");
        return tile;
    }

    private WorldTile marketTile() {
        WorldTile tile = new WorldTile();
        tile.setId(9104L);
        tile.setX(11);
        tile.setY(12);
        tile.setRegionId(REGION_ID);
        tile.setTerrainType("plain");
        tile.setRiskLevel(3);
        tile.setSpiritDensity(62);
        tile.setSpecialLocationType("");
        tile.setResourceTagsJson("[\"海盐灵晶\",\"低阶阵盘\",\"补给\"]");
        tile.setEncounterTagsJson("[\"走私海修\"]");
        return tile;
    }

    private WorldTile ruinsTile() {
        WorldTile tile = new WorldTile();
        tile.setId(9105L);
        tile.setX(18);
        tile.setY(16);
        tile.setRegionId(2005L);
        tile.setTerrainType("ruins");
        tile.setRiskLevel(8);
        tile.setSpiritDensity(82);
        tile.setSpecialLocationType("RUINS");
        tile.setResourceTagsJson("[\"丹光碎片\",\"遗迹剑意\"]");
        tile.setEncounterTagsJson("[\"丹光照影\"]");
        return tile;
    }

    private ItemTemplate clearToxinPill() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6006L);
        item.setCode("CLEAR_TOXIN_PILL");
        item.setName("清灵丹");
        item.setItemType("PILL");
        item.setEnabled(1);
        return item;
    }

    private PlayerItem playerItem(Long itemTemplateId, int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(77L);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(itemTemplateId);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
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

    private WorldStateResponse worldState() {
        return new WorldStateResponse(
                LocalDate.now(),
                "CALM_SKY",
                "天象平稳",
                "今日天地气机平顺。",
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                LocalDateTime.now()
        );
    }

    private WorldStateResponse highRiskWorldState() {
        return new WorldStateResponse(
                LocalDate.now(),
                "VEIN_RESONANCE",
                "地脉震鸣",
                "矿脉深处灵机震动。",
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.valueOf(1.20),
                BigDecimal.ONE,
                LocalDateTime.now()
        );
    }
}
