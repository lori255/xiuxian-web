package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.EventChainResponse;
import com.xiuxian.game.exploration.entity.EventChainTemplate;
import com.xiuxian.game.exploration.entity.EventStepTemplate;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.mapper.EventChainTemplateMapper;
import com.xiuxian.game.exploration.mapper.EventStepTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class EventChainServiceTest {
    private static final long PLAYER_ID = 1L;
    private static final long CHAIN_ID = 8001L;

    private EventChainTemplateMapper chainTemplateMapper;
    private EventStepTemplateMapper stepTemplateMapper;
    private PlayerEventChainMapper playerEventChainMapper;
    private com.xiuxian.game.world.mapper.MapNodeResourceTagMapper mapNodeResourceTagMapper;
    private DirectRewardGrantService directRewardGrantService;
    private GoalService goalService;
    private PlayerIntelService playerIntelService;
    private EventChainService service;

    @BeforeEach
    void setUp() {
        chainTemplateMapper = mock(EventChainTemplateMapper.class);
        stepTemplateMapper = mock(EventStepTemplateMapper.class);
        playerEventChainMapper = mock(PlayerEventChainMapper.class);
        PlayerPositionMapper playerPositionMapper = mock(PlayerPositionMapper.class);
        MapNodeMapper mapNodeMapper = mock(MapNodeMapper.class);
        mapNodeResourceTagMapper = mock(com.xiuxian.game.world.mapper.MapNodeResourceTagMapper.class);
        PlayerService playerService = mock(PlayerService.class);
        directRewardGrantService = mock(DirectRewardGrantService.class);
        goalService = mock(GoalService.class);
        playerIntelService = mock(PlayerIntelService.class);
        service = new EventChainService(
                chainTemplateMapper,
                stepTemplateMapper,
                playerEventChainMapper,
                playerPositionMapper,
                mapNodeMapper,
                mapNodeResourceTagMapper,
                mock(com.xiuxian.game.world.mapper.MapNodeEncounterTagMapper.class),
                playerService,
                directRewardGrantService,
                goalService,
                mock(WorldService.class),
                playerIntelService,
                new ObjectMapper()
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(15003L)).thenReturn(node());

        // Mock 节点资源标签（事件链匹配需要）- 修改为 selectTagsByMapNode
        when(mapNodeResourceTagMapper.selectTagsByMapNode(15003L)).thenReturn(List.of("灵草"));

        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(step(1));
        when(playerEventChainMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(playerEventChainMapper.insert(any(PlayerEventChain.class))).thenReturn(1);
        when(playerEventChainMapper.selectById(CHAIN_ID)).thenReturn(activeChain(1));
        when(playerEventChainMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(directRewardGrantService.grantRewardNode(any(), any(), any(), any(), any(JsonNode.class)))
                .thenReturn(new RewardSummary(40, 0, List.of("凝露草 x1"), List.of("获得修为 40")));
    }

    @Test
    void startMatchesCurrentNodeChain() {
        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("HERB_FIELD_CLUE");
        assertThat(response.nodeId()).isEqualTo(15003L);
        assertThat(response.currentStep()).isEqualTo(1);
        assertThat(response.choices()).extracting("code").contains("TRACE_SCENT");
        verify(playerEventChainMapper).insert(org.mockito.ArgumentMatchers.<PlayerEventChain>argThat(chain -> chain.getNodeId().equals(15003L)));
        verify(playerIntelService).record(any(), any(), any(), any(), any(), any(java.util.Map.class), any(), any());
    }

    @Test
    void chooseGrantsChoiceRewardAndRecordsNodeDetail() {
        when(playerEventChainMapper.selectById(CHAIN_ID)).thenReturn(activeChain(2));
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(step(2));

        EventChainResponse response = service.choose(PLAYER_ID, CHAIN_ID, "GATHER_BATCH");

        assertThat(response.nodeId()).isEqualTo(15003L);
        assertThat(response.messages()).contains("获得修为 40");
        verify(directRewardGrantService).grantRewardNode(
                eq(PLAYER_ID),
                eq("EVENT_CHAIN"),
                eq("HERB_FIELD_CLUE:2:GATHER_BATCH"),
                eq("Event chain choice reward"),
                any(JsonNode.class)
        );
        verify(goalService).recordAction(eq(PLAYER_ID), eq("EXPLORE"), eq(1), org.mockito.ArgumentMatchers.contains("\"nodeId\":15003"));
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        return player;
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
        return node;
    }

    private EventChainTemplate template() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9101L);
        template.setCode("HERB_FIELD_CLUE");
        template.setName("灵草圃线索");
        template.setTerrainTag("forest");
        template.setMinRealm("QI_REFINING");
        template.setMaxSteps(3);
        template.setTriggerJson("{\"specialLocation\":\"HERB_FIELD\",\"resourceTag\":\"灵草\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"crafting\",\"market\"]");
        template.setEnabled(1);
        return template;
    }

    private EventStepTemplate step(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9200L + index);
        step.setChainCode("HERB_FIELD_CLUE");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "草香伏线" : "灵草成批");
        step.setContent("灵草香气顺着地脉浮动。");
        step.setChoicesJson(index == 1
                ? "[{\"code\":\"TRACE_SCENT\",\"label\":\"循香追踪\",\"risk\":8,\"effect\":\"CLUE\",\"reward\":{\"exp\":5}}]"
                : "[{\"code\":\"GATHER_BATCH\",\"label\":\"成批采集\",\"risk\":10,\"effect\":\"REWARD\",\"reward\":{\"exp\":10}}]");
        return step;
    }

    private PlayerEventChain activeChain(int currentStep) {
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(CHAIN_ID);
        chain.setPlayerId(PLAYER_ID);
        chain.setNodeId(15003L);
        chain.setChainCode("HERB_FIELD_CLUE");
        chain.setCurrentStep(currentStep);
        chain.setStatus("ACTIVE");
        chain.setStateJson("{}");
        chain.setDiscoveredCluesJson("[]");
        chain.setExpiresAt(LocalDateTime.now().plusHours(1));
        return chain;
    }
}
