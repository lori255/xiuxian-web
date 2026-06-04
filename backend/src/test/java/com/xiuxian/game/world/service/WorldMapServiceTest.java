package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.CultivationPathService;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.sect.service.SectResourcePointService;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapRoute;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapRouteMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class WorldMapServiceTest {
    private static final long PLAYER_ID = 1L;

    private MapNodeMapper mapNodeMapper;
    private MapRouteMapper mapRouteMapper;
    private PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper;
    private PlayerPositionMapper playerPositionMapper;
    private PlayerMapper playerMapper;
    private RewardService rewardService;
    private GoalService goalService;
    private PlayerActionLogMapper playerActionLogMapper;
    private SectResourcePointService sectResourcePointService;
    private WorldMapService service;

    @BeforeEach
    void setUp() {
        mapNodeMapper = mock(MapNodeMapper.class);
        mapRouteMapper = mock(MapRouteMapper.class);
        playerNodeDiscoveryMapper = mock(PlayerNodeDiscoveryMapper.class);
        playerPositionMapper = mock(PlayerPositionMapper.class);
        playerMapper = mock(PlayerMapper.class);
        rewardService = mock(RewardService.class);
        goalService = mock(GoalService.class);
        playerActionLogMapper = mock(PlayerActionLogMapper.class);
        sectResourcePointService = mock(SectResourcePointService.class);
        service = new WorldMapService(
                mapNodeMapper,
                mapRouteMapper,
                playerNodeDiscoveryMapper,
                playerPositionMapper,
                playerMapper,
                mock(WorldService.class),
                goalService,
                rewardService,
                playerActionLogMapper,
                mock(PlayerIntelService.class),
                sectResourcePointService,
                mock(CultivationPathService.class),
                new ObjectMapper()
        );
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position(15001L));
        when(mapNodeMapper.selectById(15001L)).thenReturn(herbNode());
        when(mapNodeMapper.selectById(15002L)).thenReturn(marketNode());
        when(mapNodeMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(herbNode(), marketNode()));
        when(mapRouteMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(route()));
        when(playerNodeDiscoveryMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player());
        when(playerActionLogMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(playerActionLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(rewardService.grant(any(), any(), any(), any())).thenReturn(new RewardSummary(14, 0, List.of("凝露草 x2"), List.of("获得修为 14", "获得物品 凝露草 x2")));
        when(sectResourcePointService.registerFromWorldAction(any(), any(), any(), any())).thenReturn(List.of());
    }

    @Test
    void nodeMapReturnsCurrentNodeActionsAndReachableRoute() {
        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.currentNode().id()).isEqualTo(15001L);
        assertThat(response.currentNode().actions()).extracting("code").contains("SCOUT", "GATHER", "SEARCH", "REGISTER");
        assertThat(response.nodes()).extracting("id").contains(15001L, 15002L);
        assertThat(response.nodes().stream().filter(node -> node.id().equals(15002L)).findFirst()).get().extracting("reachable").isEqualTo(true);
    }

    @Test
    void gatherActionRecordsNodeDetailAndReturnsNodeMap() {
        NodeWorldMapResponse response = service.act(PLAYER_ID, "GATHER");

        assertThat(response.resultCard()).isNotNull();
        assertThat(response.resultCard().sourceType()).isEqualTo("WORLD_NODE");
        verify(rewardService).grant(eq(PLAYER_ID), any(), eq("WORLD_NODE_ACTION"), eq("15001:GATHER"));
        verify(goalService).recordAction(eq(PLAYER_ID), eq("EXPLORE"), eq(1), org.mockito.ArgumentMatchers.contains("\"nodeId\":\"15001\""));
    }

    @Test
    void travelStartsNodeRouteWithoutLegacyState() {
        PlayerPosition position = position(15001L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(mapRouteMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(route());

        NodeWorldMapResponse response = service.travel(PLAYER_ID, 15002L);

        assertThat(response.traveling()).isTrue();
        assertThat(response.destinationNodeId()).isEqualTo(15002L);
        assertThat(position.getDestinationNodeId()).isEqualTo(15002L);
        assertThat(position.getTravelArriveAt()).isAfter(LocalDateTime.now());
    }

    private PlayerPosition position(long nodeId) {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setCurrentNodeId(nodeId);
        return position;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        return player;
    }

    private MapNode herbNode() {
        MapNode node = new MapNode();
        node.setId(15001L);
        node.setCode("HERB_FIELD");
        node.setRegionId(2002L);
        node.setName("百草灵田");
        node.setNodeType("HERB_FIELD");
        node.setContinentName("东荒");
        node.setZoneName("青云平原");
        node.setDangerLevel(3);
        node.setSpiritDensity(72);
        node.setResourceTagsJson("[\"灵草\",\"木系材料\"]");
        node.setEncounterTagsJson("[\"山林妖兽\"]");
        node.setDescription("灵气温和的药田。");
        node.setEnabled(1);
        node.setSortOrder(1);
        return node;
    }

    private MapNode marketNode() {
        MapNode node = new MapNode();
        node.setId(15002L);
        node.setCode("MARKET");
        node.setRegionId(2001L);
        node.setName("青云坊市");
        node.setNodeType("MARKET");
        node.setContinentName("东荒");
        node.setZoneName("青云平原");
        node.setDangerLevel(1);
        node.setSpiritDensity(50);
        node.setResourceTagsJson("[\"补给\"]");
        node.setEncounterTagsJson("[]");
        node.setDescription("修士往来的坊市。");
        node.setEnabled(1);
        node.setSortOrder(2);
        return node;
    }

    private MapRoute route() {
        MapRoute route = new MapRoute();
        route.setId(1L);
        route.setFromNodeId(15001L);
        route.setToNodeId(15002L);
        route.setTravelSeconds(30);
        route.setSpiritStoneCost(0);
        route.setMinRealm("QI_REFINING");
        route.setEnabled(1);
        return route;
    }
}
