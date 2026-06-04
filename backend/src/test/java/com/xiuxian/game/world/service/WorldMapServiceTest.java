package com.xiuxian.game.world.service;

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
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.CultivationPathService;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.sect.service.SectResourcePointService;
import com.xiuxian.game.world.dto.WorldMapResponse;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.MapRoute;
import com.xiuxian.game.world.entity.PlayerNodeDiscovery;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.PlayerWorldTile;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.MapRouteMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.PlayerWorldTileMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorldMapServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long CURRENT_TILE_ID = 100L;
    private static final long EAST_TILE_ID = 101L;
    private static final long REGION_ID = 2002L;

    private WorldTileMapper worldTileMapper;
    private MapNodeMapper mapNodeMapper;
    private MapRouteMapper mapRouteMapper;
    private PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper;
    private PlayerWorldTileMapper playerWorldTileMapper;
    private PlayerPositionMapper playerPositionMapper;
    private MapRegionMapper mapRegionMapper;
    private PlayerMapper playerMapper;
    private GoalService goalService;
    private RewardService rewardService;
    private PlayerActionLogMapper playerActionLogMapper;
    private PlayerIntelService playerIntelService;
    private SectResourcePointService sectResourcePointService;
    private CultivationPathService cultivationPathService;
    private WorldMapService service;

    @BeforeEach
    void setUp() {
        worldTileMapper = mock(WorldTileMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        mapRouteMapper = mock(MapRouteMapper.class);
        playerNodeDiscoveryMapper = mock(PlayerNodeDiscoveryMapper.class);
        playerWorldTileMapper = mock(PlayerWorldTileMapper.class);
        playerPositionMapper = mock(PlayerPositionMapper.class);
        mapRegionMapper = mock(MapRegionMapper.class);
        playerMapper = mock(PlayerMapper.class);
        goalService = mock(GoalService.class);
        rewardService = mock(RewardService.class);
        playerActionLogMapper = mock(PlayerActionLogMapper.class);
        playerIntelService = mock(PlayerIntelService.class);
        sectResourcePointService = mock(SectResourcePointService.class);
        cultivationPathService = mock(CultivationPathService.class);
        service = new WorldMapService(
                worldTileMapper,
                mapNodeMapper,
                mapRouteMapper,
                playerNodeDiscoveryMapper,
                playerWorldTileMapper,
                playerPositionMapper,
                mapRegionMapper,
                playerMapper,
                mock(WorldService.class),
                goalService,
                rewardService,
                playerActionLogMapper,
                playerIntelService,
                sectResourcePointService,
                cultivationPathService,
                new ObjectMapper()
        );

        when(worldTileMapper.selectCount(null)).thenReturn(2L);
        when(worldTileMapper.selectById(CURRENT_TILE_ID)).thenReturn(currentTile());
        when(worldTileMapper.selectById(EAST_TILE_ID)).thenReturn(eastTile());
        when(worldTileMapper.selectList(null)).thenReturn(List.of(currentTile(), eastTile()));
        when(worldTileMapper.selectList(any())).thenReturn(List.of(currentTile(), eastTile()));
        when(mapNodeMapper.selectById(15001L)).thenReturn(marketNode());
        when(mapNodeMapper.selectById(15002L)).thenReturn(fieldNode());
        when(mapNodeMapper.selectList(any())).thenReturn(List.of(marketNode(), fieldNode()));
        when(mapRouteMapper.selectList(any())).thenReturn(List.of(routeToField()));
        when(mapRouteMapper.selectOne(any())).thenReturn(routeToField());
        when(playerNodeDiscoveryMapper.selectList(any())).thenReturn(List.of(nodeDiscovery(15001L)));
        when(mapRegionMapper.selectList(null)).thenReturn(List.of(region()));
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position(CURRENT_TILE_ID));
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player());
        when(playerActionLogMapper.selectCount(any())).thenReturn(0L);
        when(rewardService.grant(any(), any(), any(), any())).thenReturn(new RewardSummary(14, 0, List.of("凝露草 x2"), List.of("获得修为 14", "获得物品 凝露草 x2")));
        when(sectResourcePointService.registerFromWorldAction(any(), any(), any(), any())).thenReturn(List.of());
        when(cultivationPathService.current(PLAYER_ID)).thenReturn(Optional.empty());
        when(cultivationPathService.worldActionHints(any(), any())).thenReturn(List.of());
    }

    @Test
    void mapReturnsCurrentTileActionsAndKnownFog() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));

        WorldMapResponse response = service.map(PLAYER_ID);

        assertThat(response.currentTile().id()).isEqualTo(CURRENT_TILE_ID);
        assertThat(response.currentTile().fogLevel()).isEqualTo("EXPLORED");
        assertThat(response.currentTile().actions()).extracting("code")
                .contains("SCOUT", "GATHER", "SEARCH", "TRACK", "BREAK_ARRAY", "IDENTIFY_HERB", "CHALLENGE", "CAMP", "REGISTER");
        assertThat(response.currentTile().actions())
                .filteredOn(action -> "CHALLENGE".equals(action.code()))
                .first()
                .satisfies(action -> {
                    assertThat(action.preparationHints()).contains("检查气血、灵力、丹药和装备耐久");
                    assertThat(action.linkedSystems()).contains("斗法", "战利品", "记录");
                    assertThat(action.failureRisks()).contains("失败可能产生伤势和耐久损耗");
                    assertThat(action.followUpRoutes()).contains("/inventory", "/battle?npc=3001");
                });
        assertThat(response.currentTile().resourceTags()).contains("灵草");
        assertThat(response.tiles()).hasSize(2);
    }

    @Test
    void moveUpdatesPositionPlayerRegionAndReturnsMessage() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "EXPLORED")));
        when(worldTileMapper.selectOne(any())).thenReturn(eastTile());

        WorldMapResponse response = service.move(PLAYER_ID, "EAST");

        assertThat(response.messages()).hasSize(1);
        assertThat(response.messages().get(0)).contains("抵达");
        verify(playerPositionMapper).updateById(any(PlayerPosition.class));
        verify(playerMapper).updateById(any(Player.class));
    }

    @Test
    void moveRejectsGridStepWhenNodeMapIsConfigured() {
        when(mapNodeMapper.selectCount(any())).thenReturn(2L);

        assertThatThrownBy(() -> service.move(PLAYER_ID, "EAST"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("世界移动已切换为地标路线，请通过世界地图选择地标前往");
    }

    @Test
    void actGatherGrantsRewardAndRecordsExploreProgress() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));

        WorldMapResponse response = service.act(PLAYER_ID, "GATHER");

        assertThat(response.messages()).anySatisfy(message -> assertThat(message).contains("采得"));
        assertThat(response.messages()).contains("获得修为 14", "获得物品 凝露草 x2");
        verify(rewardService).grant(PLAYER_ID, "{\"exp\":14,\"items\":[{\"code\":\"SPIRIT_HERB\",\"quantity\":2}]}", "WORLD_TILE_ACTION", CURRENT_TILE_ID + ":GATHER");
        verify(playerIntelService).record(any(), any(), any(), any(), any(), any(java.util.Map.class), any(), any());
        verify(sectResourcePointService).registerFromWorldAction(eq(PLAYER_ID), any(WorldTile.class), eq("GATHER"), eq(List.of("灵草", "木系材料")));
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"tileId\":\"100\",\"x\":10,\"y\":10,\"terrain\":\"forest\",\"action\":\"GATHER\",\"actionName\":\"采集\",\"riskLevel\":3,\"specialLocation\":\"HERB_FIELD\",\"routeTarget\":\"\",\"messages\":[\"你在青木林采得凝露草 x2，已收入背包，可用于炼制、交易或宗门登记。\",\"获得修为 14\",\"获得物品 凝露草 x2\"]}");
    }

    @Test
    void actIntentResourceChoosesGatherAtResourceTile() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));

        WorldMapResponse response = service.actIntent(PLAYER_ID, "RESOURCE");

        assertThat(response.messages()).anySatisfy(message -> assertThat(message).contains("采得"));
        assertThat(response.resultCard().nextRoutes()).contains("/professions", "/market");
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"tileId\":\"100\",\"x\":10,\"y\":10,\"terrain\":\"forest\",\"action\":\"GATHER\",\"actionName\":\"采集\",\"riskLevel\":3,\"specialLocation\":\"HERB_FIELD\",\"routeTarget\":\"\",\"messages\":[\"你在青木林采得凝露草 x2，已收入背包，可用于炼制、交易或宗门登记。\",\"获得修为 14\",\"获得物品 凝露草 x2\"]}");
    }

    @Test
    void actIntentEncounterChoosesTrackWhenEnemyTrailExists() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));

        WorldMapResponse response = service.actIntent(PLAYER_ID, "ENCOUNTER");

        assertThat(response.resultCard()).isNotNull();
        assertThat(response.resultCard().effects()).containsEntry("actionCode", "TRACK");
        verify(goalService).recordAction(PLAYER_ID, "BATTLE", 1, "{\"tileId\":\"100\",\"x\":10,\"y\":10,\"terrain\":\"forest\",\"action\":\"TRACK\",\"actionName\":\"追踪\",\"riskLevel\":3,\"specialLocation\":\"HERB_FIELD\",\"routeTarget\":\"/battle?npc=3001\",\"messages\":[\"你沿着山林妖兽留下的痕迹追踪，确认了可备战的遭遇位置。\",\"敌踪已转成斗法准备入口，建议先检查补给和撤退代价。\"]}");
    }

    @Test
    void actIntentReturnsIntentCompletedWhenAllCandidatesAlreadyActed() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));
        when(playerActionLogMapper.selectCount(any())).thenReturn(1L);

        WorldMapResponse response = service.actIntent(PLAYER_ID, "ENCOUNTER");

        assertThat(response.messages()).containsExactly("今日此类地点行动已处理完毕，地点日志保留结果，明日可再次获取收益。");
        assertThat(response.resultCard()).isNull();
        verify(rewardService, never()).grant(any(), any(), any(), any());
        verify(goalService, never()).recordAction(any(), any(), any(Integer.class), any());
    }

    @Test
    void repeatedActionDoesNotGrantRewardAgain() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));
        when(playerActionLogMapper.selectCount(any())).thenReturn(1L);

        WorldMapResponse response = service.act(PLAYER_ID, "GATHER");

        assertThat(response.messages()).containsExactly("今日已在此地执行过采集，地点日志保留结果，明日可再次获取收益。");
        verify(rewardService, never()).grant(any(), any(), any(), any());
        verify(goalService, never()).recordAction(any(), any(), any(Integer.class), any());
    }

    @Test
    void mapDisablesActionsAlreadyCompletedTodayAtCurrentTile() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));
        when(playerActionLogMapper.selectList(any())).thenReturn(List.of(actionLog("{\"tileId\":\"100\",\"action\":\"GATHER\"}")));

        WorldMapResponse response = service.map(PLAYER_ID);

        assertThat(response.currentTile().actions())
                .filteredOn(action -> "GATHER".equals(action.code()))
                .first()
                .satisfies(action -> {
                    assertThat(action.enabled()).isFalse();
                    assertThat(action.disabledReason()).isEqualTo("今日已在此地执行过采集，地点日志保留结果，明日可再次获取收益。");
                });
        assertThat(response.currentTile().actions())
                .filteredOn(action -> "SCOUT".equals(action.code()))
                .first()
                .satisfies(action -> assertThat(action.enabled()).isTrue());
    }

    @Test
    void challengeActionRoutesToNpcBattleWithoutGrantingWorldReward() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));

        WorldMapResponse response = service.act(PLAYER_ID, "CHALLENGE");

        assertThat(response.messages()).contains("你锁定了山林妖兽的活动范围。", "已为你标记战斗目标，进入斗法页后会直接遭遇对应敌人。");
        assertThat(response.currentTile().actions())
                .filteredOn(action -> "CHALLENGE".equals(action.code()))
                .extracting("routeTarget")
                .containsExactly("/battle?npc=3001");
        verify(rewardService, never()).grant(any(), any(), any(), any());
        verify(goalService).recordAction(PLAYER_ID, "BATTLE", 1, "{\"tileId\":\"100\",\"x\":10,\"y\":10,\"terrain\":\"forest\",\"action\":\"CHALLENGE\",\"actionName\":\"挑战\",\"riskLevel\":3,\"specialLocation\":\"HERB_FIELD\",\"routeTarget\":\"/battle?npc=3001\",\"messages\":[\"你锁定了山林妖兽的活动范围。\",\"已为你标记战斗目标，进入斗法页后会直接遭遇对应敌人。\"]}");
    }

    @Test
    void trackActionCreatesBattlePreparationResultWithoutWorldReward() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));

        WorldMapResponse response = service.act(PLAYER_ID, "TRACK");

        assertThat(response.messages()).contains("你沿着山林妖兽留下的痕迹追踪，确认了可备战的遭遇位置。");
        assertThat(response.resultCard()).isNotNull();
        assertThat(response.resultCard().resultType()).isEqualTo("ENCOUNTER");
        assertThat(response.resultCard().nextActions()).extracting("routeTarget").contains("/battle?npc=3001");
        assertThat(response.resultCard().effects()).containsEntry("actionCode", "TRACK");
        verify(rewardService, never()).grant(any(), any(), any(), any());
        verify(playerIntelService).record(any(), eq("ENCOUNTER"), eq("WORLD_TILE"), eq(CURRENT_TILE_ID + ":TRACK"), eq("发现敌踪：山林妖兽"), any(java.util.Map.class), eq("/battle?npc=3001"), any());
    }

    @Test
    void registerActionFeedsSectAndSocialFollowUpLoop() {
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(CURRENT_TILE_ID, "EXPLORED"), fog(EAST_TILE_ID, "OBSERVED")));
        when(sectResourcePointService.registerFromWorldAction(eq(PLAYER_ID), any(WorldTile.class), eq("REGISTER"), eq(List.of("灵草", "木系材料"))))
                .thenReturn(List.of("宗门资源点：灵草已登记，贡献 +3"));

        WorldMapResponse response = service.act(PLAYER_ID, "REGISTER");

        assertThat(response.messages()).contains("宗门资源点：灵草已登记，贡献 +3");
        assertThat(response.resultCard()).isNotNull();
        assertThat(response.resultCard().resultType()).isEqualTo("SECT_PROGRESS");
        assertThat(response.resultCard().nextActions()).extracting("routeTarget").contains("/sect", "/social");
        verify(sectResourcePointService).registerFromWorldAction(eq(PLAYER_ID), any(WorldTile.class), eq("REGISTER"), eq(List.of("灵草", "木系材料")));
        verify(playerIntelService).record(any(), eq("RESOURCE"), eq("WORLD_TILE"), eq(CURRENT_TILE_ID + ":REGISTER"), eq("发现资源：灵草"), any(java.util.Map.class), eq("/world"), any());
    }

    @Test
    void nodeMapReturnsCurrentNodeAndReachableLandmarks() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(playerWorldTileMapper.selectOne(any())).thenReturn(fog(CURRENT_TILE_ID, "EXPLORED"));
        when(mapNodeMapper.selectList(any())).thenReturn(List.of(marketNode(), fieldNode(), hiddenRuinsNode()));

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.currentNode().code()).isEqualTo("QINGYUN_MARKET");
        assertThat(response.nodes()).extracting("name").contains("青云坊", "百草灵田").doesNotContain("断碑遗迹");
        assertThat(response.nodes()).filteredOn(node -> node.id().equals(15002L)).first().satisfies(node -> {
            assertThat(node.reachable()).isTrue();
            assertThat(node.travelSeconds()).isEqualTo(15);
        });
        verify(playerNodeDiscoveryMapper).upsertDiscovery(PLAYER_ID, 15001L, "EXPLORED", 1, "POSITION");
    }

    @Test
    void nodeMapHidesUndiscoveredLandmarksWithoutCurrentRoute() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(playerWorldTileMapper.selectOne(any())).thenReturn(fog(CURRENT_TILE_ID, "EXPLORED"));
        when(mapNodeMapper.selectList(any())).thenReturn(List.of(marketNode(), fieldNode(), hiddenRuinsNode()));
        when(playerNodeDiscoveryMapper.selectList(any())).thenReturn(List.of(nodeDiscovery(15001L)));

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.nodes()).extracting("code")
                .contains("QINGYUN_MARKET", "SPIRIT_FIELD_NODE")
                .doesNotContain("ANCIENT_RUINS_NODE");
    }

    @Test
    void nodeMapMarksRealmLockedRoutesUnreachable() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(playerWorldTileMapper.selectOne(any())).thenReturn(fog(CURRENT_TILE_ID, "EXPLORED"));
        when(mapNodeMapper.selectList(any())).thenReturn(List.of(marketNode(), flameWasteNode()));
        when(mapRouteMapper.selectList(any())).thenReturn(List.of(routeToFlameWaste()));
        Player player = player();
        player.setRealm("QI_REFINING");
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.nodes()).filteredOn(node -> "FLAME_WASTE_EDGE_NODE".equals(node.code()))
                .first()
                .satisfies(node -> {
                    assertThat(node.reachable()).isFalse();
                    assertThat(node.disabledReason()).isEqualTo("境界不足，需要筑基后通行");
                });
    }

    @Test
    void nodeMapRevealsCoreLightDaisBehindGoldenCoreRoute() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15005L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(playerWorldTileMapper.selectOne(any())).thenReturn(fog(CURRENT_TILE_ID, "EXPLORED"));
        when(mapNodeMapper.selectById(15005L)).thenReturn(ancientRuinsNode());
        when(mapNodeMapper.selectList(any())).thenReturn(List.of(ancientRuinsNode(), coreLightDaisNode()));
        when(mapRouteMapper.selectList(any())).thenReturn(List.of(routeToCoreLightDais()));
        Player player = player();
        player.setRealm("FOUNDATION");
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.currentNode().code()).isEqualTo("ANCIENT_RUINS_NODE");
        assertThat(response.nodes()).filteredOn(node -> "CORE_LIGHT_DAIS_NODE".equals(node.code()))
                .first()
                .satisfies(node -> {
                    assertThat(node.name()).isEqualTo("金丹照影台");
                    assertThat(node.reachable()).isFalse();
                    assertThat(node.disabledReason()).isEqualTo("境界不足，需要金丹后通行");
                    assertThat(node.travelSeconds()).isEqualTo(35);
                    assertThat(node.spiritStoneCost()).isEqualTo(12);
                    assertThat(node.resourceTags()).contains("丹光碎片", "金丹材料");
                    assertThat(node.encounterTags()).contains("丹光照影", "金影试压");
                });
    }

    @Test
    void travelToNodeStartsTravelWithoutUpdatingCurrentPosition() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(playerWorldTileMapper.selectOne(any())).thenReturn(fog(EAST_TILE_ID, "EXPLORED"));

        NodeWorldMapResponse response = service.travel(PLAYER_ID, 15002L);

        assertThat(response.currentNode().code()).isEqualTo("QINGYUN_MARKET");
        assertThat(response.traveling()).isTrue();
        assertThat(response.destinationNodeId()).isEqualTo(15002L);
        assertThat(response.destinationName()).isEqualTo("百草灵田");
        assertThat(response.remainingTravelSeconds()).isPositive();
        assertThat(response.messages()).anySatisfy(message -> assertThat(message).contains("启程前往百草灵田"));
        assertThat(position.getCurrentNodeId()).isEqualTo(15001L);
        assertThat(position.getTileId()).isEqualTo(CURRENT_TILE_ID);
        assertThat(position.getDestinationNodeId()).isEqualTo(15002L);
        assertThat(position.getDestinationTileId()).isEqualTo(EAST_TILE_ID);
        verify(playerPositionMapper).updateById(any(PlayerPosition.class));
        verify(playerMapper, never()).updateById(any(Player.class));
        verify(playerNodeDiscoveryMapper, never()).upsertDiscovery(PLAYER_ID, 15002L, "EXPLORED", 1, "TRAVEL");
    }

    @Test
    void nodeMapSettlesArrivedTravel() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        position.setDestinationNodeId(15002L);
        position.setDestinationTileId(EAST_TILE_ID);
        position.setTravelStartedAt(LocalDateTime.now().minusSeconds(20));
        position.setTravelArriveAt(LocalDateTime.now().minusSeconds(1));
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(playerWorldTileMapper.selectOne(any())).thenReturn(fog(EAST_TILE_ID, "EXPLORED"));

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.currentNode().code()).isEqualTo("SPIRIT_FIELD_NODE");
        assertThat(response.traveling()).isFalse();
        assertThat(response.messages()).anySatisfy(message -> assertThat(message).contains("抵达百草灵田"));
        assertThat(position.getCurrentNodeId()).isEqualTo(15002L);
        assertThat(position.getTileId()).isEqualTo(EAST_TILE_ID);
        assertThat(position.getDestinationNodeId()).isNull();
        assertThat(position.getTravelArriveAt()).isNull();
        verify(playerPositionMapper).updateById(any(PlayerPosition.class));
        verify(playerMapper).updateById(any(Player.class));
        verify(playerNodeDiscoveryMapper).upsertDiscovery(PLAYER_ID, 15002L, "EXPLORED", 1, "TRAVEL");
    }

    @Test
    void travelRejectsAnotherDestinationWhileTraveling() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        position.setDestinationNodeId(15002L);
        position.setDestinationTileId(EAST_TILE_ID);
        position.setTravelStartedAt(LocalDateTime.now());
        position.setTravelArriveAt(LocalDateTime.now().plusSeconds(15));
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);

        assertThatThrownBy(() -> service.travel(PLAYER_ID, 15002L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("正在赶往百草灵田");
    }

    @Test
    void travelRejectsRealmLockedRouteBeforeSpendingStones() {
        PlayerPosition position = position(CURRENT_TILE_ID);
        position.setCurrentNodeId(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(mapNodeMapper.selectById(15009L)).thenReturn(flameWasteNode());
        when(mapRouteMapper.selectOne(any())).thenReturn(routeToFlameWaste());
        Player player = player();
        player.setRealm("QI_REFINING");
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);

        assertThatThrownBy(() -> service.travel(PLAYER_ID, 15009L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("境界不足，需要筑基后通行");

        verify(playerMapper, never()).spendSpiritStone(eq(PLAYER_ID), anyLong());
    }

    @Test
    void waterFerrySpecialLocationRoutesToMarket() {
        PlayerPosition position = position(102L);
        position.setCurrentNodeId(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);

        WorldTile ferryTile = new WorldTile();
        ferryTile.setId(102L);
        ferryTile.setX(12);
        ferryTile.setY(11);
        ferryTile.setRegionId(REGION_ID);
        ferryTile.setTerrainType("water");
        ferryTile.setSpiritDensity(62);
        ferryTile.setRiskLevel(3);
        ferryTile.setResourceTagsJson("[\"水系材料\",\"灵贝\",\"行商线索\"]");
        ferryTile.setEncounterTagsJson("[\"水泽精怪\"]");
        ferryTile.setSpecialLocationType("FERRY");
        ferryTile.setSpecialLocationCode("FERRY_12_11");
        when(worldTileMapper.selectList(any())).thenReturn(List.of(ferryTile));
        when(playerWorldTileMapper.selectList(any())).thenReturn(List.of(fog(102L, "EXPLORED")));
        when(worldTileMapper.selectById(102L)).thenReturn(ferryTile);
        when(mapNodeMapper.selectList(any())).thenReturn(List.of(marketNode()));
        when(mapNodeMapper.selectOne(any())).thenReturn(marketNode());

        WorldMapResponse response = service.map(PLAYER_ID);

        assertThat(response.currentTile().id()).isEqualTo(102L);
        assertThat(response.currentTile().specialLocationType()).isEqualTo("FERRY");
        assertThat(response.currentTile().actions())
                .filteredOn(action -> "ENTER_LOCATION".equals(action.code()))
                .first()
                .satisfies(action -> assertThat(action.routeTarget()).isEqualTo("/market"));
    }

    private WorldTile currentTile() {
        WorldTile tile = new WorldTile();
        tile.setId(CURRENT_TILE_ID);
        tile.setX(10);
        tile.setY(10);
        tile.setRegionId(REGION_ID);
        tile.setTerrainType("forest");
        tile.setSpiritDensity(68);
        tile.setRiskLevel(3);
        tile.setResourceTagsJson("[\"灵草\",\"木系材料\"]");
        tile.setEncounterTagsJson("[\"山林妖兽\"]");
        tile.setSpecialLocationType("HERB_FIELD");
        tile.setSpecialLocationCode("HERB_FIELD_10_10");
        return tile;
    }

    private WorldTile eastTile() {
        WorldTile tile = new WorldTile();
        tile.setId(EAST_TILE_ID);
        tile.setX(11);
        tile.setY(10);
        tile.setRegionId(REGION_ID);
        tile.setTerrainType("plain");
        tile.setSpiritDensity(50);
        tile.setRiskLevel(1);
        tile.setResourceTagsJson("[\"杂项材料\"]");
        tile.setEncounterTagsJson("[]");
        tile.setSpecialLocationType("");
        tile.setSpecialLocationCode("");
        return tile;
    }

    private PlayerPosition position(long tileId) {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setTileId(tileId);
        return position;
    }

    private PlayerActionLog actionLog(String detailJson) {
        PlayerActionLog log = new PlayerActionLog();
        log.setPlayerId(PLAYER_ID);
        log.setDetailJson(detailJson);
        log.setCreatedAt(LocalDateTime.now());
        return log;
    }

    private MapNode marketNode() {
        MapNode node = new MapNode();
        node.setId(15001L);
        node.setCode("QINGYUN_MARKET");
        node.setRegionId(REGION_ID);
        node.setAnchorTileId(CURRENT_TILE_ID);
        node.setName("青云坊");
        node.setNodeType("MARKET");
        node.setContinentName("东荒");
        node.setZoneName("青云平原");
        node.setDangerLevel(1);
        node.setSpiritDensity(45);
        node.setResourceTagsJson("[\"交易\"]");
        node.setEncounterTagsJson("[]");
        node.setDescription("测试坊市");
        node.setSortOrder(10);
        node.setEnabled(1);
        return node;
    }

    private MapNode fieldNode() {
        MapNode node = new MapNode();
        node.setId(15002L);
        node.setCode("SPIRIT_FIELD_NODE");
        node.setRegionId(REGION_ID);
        node.setAnchorTileId(EAST_TILE_ID);
        node.setName("百草灵田");
        node.setNodeType("HERB_FIELD");
        node.setContinentName("东荒");
        node.setZoneName("青云平原");
        node.setDangerLevel(2);
        node.setSpiritDensity(72);
        node.setResourceTagsJson("[\"灵草\"]");
        node.setEncounterTagsJson("[\"灵田守卫\"]");
        node.setDescription("测试灵田");
        node.setSortOrder(20);
        node.setEnabled(1);
        return node;
    }

    private MapNode hiddenRuinsNode() {
        MapNode node = new MapNode();
        node.setId(15003L);
        node.setCode("ANCIENT_RUINS_NODE");
        node.setRegionId(REGION_ID);
        node.setAnchorTileId(EAST_TILE_ID);
        node.setName("断碑遗迹");
        node.setNodeType("RUINS");
        node.setContinentName("东荒");
        node.setZoneName("落日山脉");
        node.setDangerLevel(5);
        node.setSpiritDensity(58);
        node.setResourceTagsJson("[\"遗迹残片\"]");
        node.setEncounterTagsJson("[\"遗迹剑影\"]");
        node.setDescription("测试遗迹");
        node.setSortOrder(30);
        node.setEnabled(1);
        return node;
    }

    private MapNode ancientRuinsNode() {
        MapNode node = new MapNode();
        node.setId(15005L);
        node.setCode("ANCIENT_RUINS_NODE");
        node.setRegionId(2005L);
        node.setAnchorTileId(CURRENT_TILE_ID);
        node.setName("断碑遗迹");
        node.setNodeType("RUINS");
        node.setContinentName("东荒");
        node.setZoneName("落日山脉");
        node.setDangerLevel(5);
        node.setSpiritDensity(58);
        node.setResourceTagsJson("[\"遗迹残片\"]");
        node.setEncounterTagsJson("[\"遗迹剑影\"]");
        node.setDescription("残碑下仍有剑鸣回荡。");
        node.setSortOrder(50);
        node.setEnabled(1);
        return node;
    }

    private MapNode coreLightDaisNode() {
        MapNode node = new MapNode();
        node.setId(15010L);
        node.setCode("CORE_LIGHT_DAIS_NODE");
        node.setRegionId(2005L);
        node.setName("金丹照影台");
        node.setNodeType("RUINS");
        node.setParentCode("ANCIENT_RUINS_NODE");
        node.setContinentName("东荒");
        node.setZoneName("落日山脉");
        node.setDangerLevel(8);
        node.setSpiritDensity(82);
        node.setResourceTagsJson("[\"丹光碎片\",\"金丹材料\",\"遗迹剑意\"]");
        node.setEncounterTagsJson("[\"丹光照影\",\"金影试压\"]");
        node.setUnlockRuleJson("{\"minRealm\":\"GOLDEN_CORE\",\"realmStage\":\"earlyCore\"}");
        node.setDescription("断碑遗迹深处的金丹照影台。");
        node.setSortOrder(70);
        node.setEnabled(1);
        return node;
    }

    private MapNode flameWasteNode() {
        MapNode node = new MapNode();
        node.setId(15009L);
        node.setCode("FLAME_WASTE_EDGE_NODE");
        node.setRegionId(2008L);
        node.setAnchorTileId(EAST_TILE_ID);
        node.setName("炎荒外缘");
        node.setNodeType("WASTELAND");
        node.setContinentName("东荒");
        node.setZoneName("落日山脉");
        node.setDangerLevel(6);
        node.setSpiritDensity(66);
        node.setResourceTagsJson("[\"炎骨片\"]");
        node.setEncounterTagsJson("[\"荒原凶兽\"]");
        node.setDescription("测试炎荒");
        node.setSortOrder(65);
        node.setEnabled(1);
        return node;
    }

    private MapRoute routeToField() {
        MapRoute route = new MapRoute();
        route.setId(15101L);
        route.setFromNodeId(15001L);
        route.setToNodeId(15002L);
        route.setRouteType("FLYING");
        route.setTravelSeconds(15);
        route.setSpiritStoneCost(0);
        route.setEnabled(1);
        return route;
    }

    private MapRoute routeToFlameWaste() {
        MapRoute route = new MapRoute();
        route.setId(15121L);
        route.setFromNodeId(15001L);
        route.setToNodeId(15009L);
        route.setRouteType("FLYING");
        route.setTravelSeconds(55);
        route.setSpiritStoneCost(8);
        route.setMinRealm("FOUNDATION");
        route.setEnabled(1);
        return route;
    }

    private MapRoute routeToCoreLightDais() {
        MapRoute route = new MapRoute();
        route.setId(15125L);
        route.setFromNodeId(15005L);
        route.setToNodeId(15010L);
        route.setRouteType("FLYING");
        route.setTravelSeconds(35);
        route.setSpiritStoneCost(12);
        route.setMinRealm("GOLDEN_CORE");
        route.setEnabled(1);
        return route;
    }

    private PlayerNodeDiscovery nodeDiscovery(long nodeId) {
        PlayerNodeDiscovery discovery = new PlayerNodeDiscovery();
        discovery.setPlayerId(PLAYER_ID);
        discovery.setNodeId(nodeId);
        discovery.setDiscoveryLevel("EXPLORED");
        discovery.setExploreDepth(1);
        return discovery;
    }

    private PlayerWorldTile fog(long tileId, String fogLevel) {
        PlayerWorldTile fog = new PlayerWorldTile();
        fog.setPlayerId(PLAYER_ID);
        fog.setTileId(tileId);
        fog.setFogLevel(fogLevel);
        return fog;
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
        player.setCurrentRegionId(REGION_ID);
        player.setRealm("QI_REFINING");
        return player;
    }
}
