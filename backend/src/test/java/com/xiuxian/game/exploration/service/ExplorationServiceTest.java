package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.ExploreEventResponse;
import com.xiuxian.game.exploration.dto.ExploreStatusResponse;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.ExplorationSupplyTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class ExplorationServiceTest {
    private static final long PLAYER_ID = 1L;
    private static final long REGION_ID = 2002L;

    private ExplorationEventTemplateMapper eventTemplateMapper;
    private PlayerExplorationSessionMapper sessionMapper;
    private PlayerExplorationStateMapper stateMapper;
    private PlayerPositionMapper playerPositionMapper;
    private MapNodeMapper mapNodeMapper;
    private ExplorationService service;

    @BeforeEach
    void setUp() {
        eventTemplateMapper = mock(ExplorationEventTemplateMapper.class);
        sessionMapper = mock(PlayerExplorationSessionMapper.class);
        stateMapper = mock(PlayerExplorationStateMapper.class);
        MapRegionMapper mapRegionMapper = mock(MapRegionMapper.class);
        PlayerService playerService = mock(PlayerService.class);
        playerPositionMapper = mock(PlayerPositionMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        WorldService worldService = mock(WorldService.class);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(stateMapper.selectById(PLAYER_ID)).thenReturn(todayState());
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(15003L)).thenReturn(node());
        when(mapRegionMapper.selectById(REGION_ID)).thenReturn(region());
        when(eventTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event()));
        when(sessionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(sessionMapper.insert(any(PlayerExplorationSession.class))).thenReturn(1);
        when(stateMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(worldService.today()).thenReturn(new WorldStateResponse(null, "CLEAR", "晴明", "天色澄明", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, null));
        service = new ExplorationService(
                eventTemplateMapper,
                mock(ExplorationSupplyTemplateMapper.class),
                sessionMapper,
                new ExplorationAttemptService(stateMapper, GameConfigStub.create()),
                mapRegionMapper,
                playerService,
                mock(PlayerMapper.class),
                mock(RewardService.class),
                mock(PlayerItemMapper.class),
                mock(ItemTemplateMapper.class),
                mock(GoalService.class),
                mock(RankingService.class),
                worldService,
                playerPositionMapper,
                mapNodeMapper,
                new ExploreChoiceParser(new ObjectMapper()),
                new ObjectMapper(),
                mock(RealtimeEventService.class),
                GameConfigStub.create()
        );
    }

    @Test
    void statusUsesCurrentNodeContext() {
        ExploreStatusResponse response = service.status(PLAYER_ID);

        assertThat(response.currentNodeId()).isEqualTo(15003L);
        assertThat(response.currentNodeName()).isEqualTo("百草灵田");
        assertThat(response.currentRiskLevel()).isEqualTo(4);
        assertThat(response.currentSpiritDensity()).isEqualTo(72);
    }

    @Test
    void startCreatesSessionFromCurrentNode() {
        ExploreEventResponse response = service.start(PLAYER_ID, REGION_ID, List.of());

        assertThat(response.nodeId()).isEqualTo(15003L);
        assertThat(response.nodeName()).isEqualTo("百草灵田");
        verify(sessionMapper).insert(org.mockito.ArgumentMatchers.<PlayerExplorationSession>argThat(session ->
                session.getNodeId().equals(15003L)
                        && "HERB_FIELD".equals(session.getTerrainType())
                        && session.getNodeContextJson().contains("\"nodeId\"")
        ));
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setCurrentRegionId(REGION_ID);
        player.setSpiritRoot("WOOD");
        return player;
    }

    private PlayerExplorationState todayState() {
        PlayerExplorationState state = new PlayerExplorationState();
        state.setPlayerId(PLAYER_ID);
        state.setStateDate(LocalDate.now());
        state.setDailyLimit(5);
        state.setUsedCount(0);
        state.setIntelRiskReduction(0);
        return state;
    }

    private PlayerPosition position() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setCurrentNodeId(15003L);
        return position;
    }

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(15003L);
        node.setName("百草灵田");
        node.setNodeType("HERB_FIELD");
        node.setDangerLevel(4);
        node.setSpiritDensity(72);
        node.setContinentName("东荒");
        node.setZoneName("青云平原");
        node.setDescription("灵气温和的药田。");
        node.setResourceTagsJson("[\"灵草\"]");
        node.setEncounterTagsJson("[\"山林妖兽\"]");
        return node;
    }

    private MapRegion region() {
        MapRegion region = new MapRegion();
        region.setId(REGION_ID);
        region.setName("青云平原");
        region.setMinRealm("QI_REFINING");
        return region;
    }

    private ExplorationEventTemplate event() {
        ExplorationEventTemplate event = new ExplorationEventTemplate();
        event.setId(7001L);
        event.setCode("FIELD_DEW_POUCH");
        event.setRegionId(REGION_ID);
        event.setName("灵田露囊");
        event.setEventType("GATHER");
        event.setDescription("灵草叶尖凝着清露。");
        event.setChoicesJson("[{\"code\":\"PICK\",\"label\":\"采露\",\"risk\":10,\"reward\":{\"exp\":10}}]");
        event.setWeight(5);
        event.setEnabled(1);
        return event;
    }
}
