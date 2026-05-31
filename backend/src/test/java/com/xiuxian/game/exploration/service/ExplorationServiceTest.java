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
        when(mapNodeMapper.selectById(15003L)).thenReturn(node());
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
        assertThat(response.choices().get(0).risk()).isEqualTo(23);
    }

    @Test
    void startWithoutRegionUsesPlayerCurrentRegion() {
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any())).thenReturn(1);
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event("""
                [{"code":"TRACE","label":"追踪","risk":20}]
                """)));

        ExploreEventResponse response = explorationService.start(PLAYER_ID, null);

        assertThat(response.regionId()).isEqualTo(REGION_ID);
        assertThat(response.tileId()).isEqualTo(9001L);
        assertThat(response.terrainName()).isEqualTo("青木林");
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
        assertThat(response.choices().get(0).risk()).isEqualTo(22);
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
        when(playerMapper.damageHpFloorOne(PLAYER_ID, 46)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "MIST");

        assertThat(response.success()).isFalse();
        assertThat(response.messages()).anyMatch(message -> message.contains("探索补给生效"));
        verify(playerMapper).damageHpFloorOne(PLAYER_ID, 46);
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
    void resolveActionDetailIncludesTileContext() {
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"PICK_CAREFULLY","label":"谨慎采摘","risk":0,"reward":{"exp":45,"items":[{"code":"SPIRIT_HERB","quantity":2}]}}]
                """));

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "PICK_CAREFULLY");

        assertThat(response.success()).isTrue();
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"event\":\"TEST_EVENT\",\"eventType\":\"RISK\",\"regionId\":\"2002\",\"tileId\":\"9001\",\"terrainType\":\"forest\",\"choice\":\"PICK_CAREFULLY\",\"success\":\"true\",\"rewardItem\":\"SPIRIT_HERB\"}");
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

    private PlayerPosition position() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setTileId(9001L);
        position.setCurrentNodeId(15003L);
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
}
