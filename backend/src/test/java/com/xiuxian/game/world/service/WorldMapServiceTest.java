package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.exploration.service.ExplorationAttemptService;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.sect.service.SectResourcePointService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.entity.DelveEventTemplate;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapNodeNpcEncounter;
import com.xiuxian.game.world.entity.MapRoute;
import com.xiuxian.game.world.entity.PlayerNodeDelve;
import com.xiuxian.game.world.entity.PlayerDelveMilestone;
import com.xiuxian.game.world.entity.PlayerNodeDiscovery;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.PlayerTeleportLog;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapNodeNpcEncounterMapper;
import com.xiuxian.game.world.mapper.MapRouteMapper;
import com.xiuxian.game.world.mapper.DelveEventTemplateMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDelveMapper;
import com.xiuxian.game.world.mapper.PlayerDelveMilestoneMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.PlayerTeleportLogMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings("unchecked")
class WorldMapServiceTest {
    private static final long PLAYER_ID = 1L;

    private MapNodeMapper mapNodeMapper;
    private MapNodeGatherDropProvider mapNodeGatherDropProvider;
    private MapRouteMapper mapRouteMapper;
    private PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper;
    private PlayerNodeDelveMapper playerNodeDelveMapper;
    private PlayerPositionMapper playerPositionMapper;
    private PlayerTeleportLogMapper playerTeleportLogMapper;
    private PlayerMapper playerMapper;
    private MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper;
    private DelveEventTemplateMapper delveEventTemplateMapper;
    private DirectRewardGrantService directRewardGrantService;
    private MapNodeDropRewardService mapNodeDropRewardService;
    private GoalService goalService;
    private PlayerActionLogMapper playerActionLogMapper;
    private PlayerExplorationStateMapper playerExplorationStateMapper;
    private SectResourcePointService sectResourcePointService;
    private GameConfigService gameConfigService;
    private MaterialCapService materialCapService;
    private AuxiliaryMaterialRewardService auxiliaryMaterialRewardService;
    private PlayerDelveMilestoneMapper playerDelveMilestoneMapper;
    private NpcTemplateMapper npcTemplateMapper;
    private com.xiuxian.game.drop.mapper.DropRuleMapper dropRuleMapper;
    private com.xiuxian.game.drop.mapper.DropRuleItemMapper dropRuleItemMapper;
    private com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper secretRealmTemplateMapper;
    private com.xiuxian.game.realm.service.RealmService realmService;
    private WorldMapService service;

    @BeforeEach
    void setUp() {
        mapNodeMapper = mock(MapNodeMapper.class);
        mapNodeGatherDropProvider = mock(MapNodeGatherDropProvider.class);
        mapRouteMapper = mock(MapRouteMapper.class);
        playerNodeDiscoveryMapper = mock(PlayerNodeDiscoveryMapper.class);
        playerNodeDelveMapper = mock(PlayerNodeDelveMapper.class);
        playerPositionMapper = mock(PlayerPositionMapper.class);
        playerTeleportLogMapper = mock(PlayerTeleportLogMapper.class);
        playerMapper = mock(PlayerMapper.class);
        mapNodeNpcEncounterMapper = mock(MapNodeNpcEncounterMapper.class);
        delveEventTemplateMapper = mock(DelveEventTemplateMapper.class);
        directRewardGrantService = mock(DirectRewardGrantService.class);
        mapNodeDropRewardService = mock(MapNodeDropRewardService.class);
        goalService = mock(GoalService.class);
        playerActionLogMapper = mock(PlayerActionLogMapper.class);
        playerExplorationStateMapper = mock(PlayerExplorationStateMapper.class);
        sectResourcePointService = mock(SectResourcePointService.class);
        materialCapService = mock(MaterialCapService.class);
        auxiliaryMaterialRewardService = mock(AuxiliaryMaterialRewardService.class);
        playerDelveMilestoneMapper = mock(PlayerDelveMilestoneMapper.class);
        npcTemplateMapper = mock(NpcTemplateMapper.class);
        dropRuleMapper = mock(com.xiuxian.game.drop.mapper.DropRuleMapper.class);
        dropRuleItemMapper = mock(com.xiuxian.game.drop.mapper.DropRuleItemMapper.class);
        secretRealmTemplateMapper = mock(com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper.class);
        when(dropRuleMapper.selectEnabledRulesByOwnerAndChannel(any(), any(), any())).thenReturn(List.of());
        when(dropRuleItemMapper.selectEnabledItemsByRuleId(anyLong())).thenReturn(List.of());
        when(secretRealmTemplateMapper.selectList(any())).thenReturn(List.of());
        realmService = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(realmService.getRealmOrder("FOUNDATION")).thenReturn(1);
        when(realmService.getRealmOrder("GOLDEN_CORE")).thenReturn(2);
        when(realmService.getRealmOrder("NASCENT_SOUL")).thenReturn(3);
        when(realmService.axis()).thenReturn(com.xiuxian.game.realm.model.RealmAxis.legacyFourRealm());
        gameConfigService = GameConfigStub.create();
        service = new WorldMapService(
                mapNodeMapper,
                mock(com.xiuxian.game.world.mapper.MapNodeResourceTagMapper.class),
                mock(com.xiuxian.game.world.mapper.MapNodeEncounterTagMapper.class),
                mapNodeGatherDropProvider,
                mapRouteMapper,
                playerNodeDiscoveryMapper,
                playerNodeDelveMapper,
                delveEventTemplateMapper,
                new com.xiuxian.game.world.service.DelveChoiceParser(new com.fasterxml.jackson.databind.ObjectMapper()),
                mock(com.xiuxian.game.inventory.mapper.ItemTemplateMapper.class),
                playerPositionMapper,
                playerTeleportLogMapper,
                playerMapper,
                mapNodeNpcEncounterMapper,
                mock(WorldService.class),
                goalService,
                directRewardGrantService,
                playerActionLogMapper,
                new ExplorationAttemptService(playerExplorationStateMapper, GameConfigStub.create()),
                mock(PlayerIntelService.class),
                sectResourcePointService,
                new ObjectMapper(),
                gameConfigService,
                mock(PlayerService.class),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class),
                mapNodeDropRewardService,
                realmService,
                dropRuleMapper,
                null,
                materialCapService,
                auxiliaryMaterialRewardService,
                playerDelveMilestoneMapper,
                npcTemplateMapper,
                dropRuleItemMapper,
                secretRealmTemplateMapper,
                new com.xiuxian.game.exploration.service.SecretRealmEntranceMatcher(new ObjectMapper()),
                mock(com.xiuxian.game.reward.service.SecretRealmStepRewardRuleProvider.class),
                mock(com.xiuxian.game.reward.service.SecretRealmFirstClearRewardRuleProvider.class)
        );
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position(15001L));
        when(mapNodeMapper.selectById(15001L)).thenReturn(herbNode());
        when(mapNodeMapper.selectById(15002L)).thenReturn(marketNode());
        when(mapNodeMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(herbNode(), marketNode()));
        when(mapNodeGatherDropProvider.enabledGatherDrops(15001L))
                .thenReturn(List.of(new MapNodeGatherDropProvider.GatherDrop("SPIRIT_HERB", "凝露草", 2, 100)));
        when(mapNodeGatherDropProvider.enabledGatherDrops(15002L)).thenReturn(List.of());
        when(mapRouteMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(route()));
        when(playerNodeDiscoveryMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player());
        when(playerActionLogMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(playerActionLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerExplorationStateMapper.selectById(PLAYER_ID)).thenReturn(explorationState());
        when(playerExplorationStateMapper.update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(directRewardGrantService.grant(any(), any(), any(), any(), anyLong(), anyLong(), any()))
                .thenReturn(new RewardSummary(20, 10, List.of(), List.of("获得修为 20", "获得灵石 10")));
        when(mapNodeDropRewardService.grantWithDropRules(any(), any(MapNode.class), any(), any(), anyInt()))
                .thenReturn(new MapNodeDropRewardResult(new RewardSummary(14, 0, List.of("凝露草 x2"), List.of("获得修为 14", "获得物品 凝露草 x2"))));
        when(sectResourcePointService.registerFromWorldAction(any(), any(), any(), any())).thenReturn(List.of());
        when(materialCapService.tryGrantAuxiliary(anyLong(), anyInt()))
                .thenReturn(new MaterialCapResult("2026-W24", 1, 0, 0, List.of("获得灵纹辅料 x1")));
    }

    @Test
    void nodeMapReturnsCurrentNodeAndReachableRoute() {
        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.currentNode().id()).isEqualTo(15001L);
        assertThat(response.nodes()).extracting("id").contains(15001L, 15002L);
        assertThat(response.nodes().stream().filter(node -> node.id().equals(15002L)).findFirst()).get().extracting("reachable").isEqualTo(true);
        // 产出原型暴露:registry 缺失时回退 STEADY=稳产
        assertThat(response.currentNode().archetype()).isEqualTo("STEADY");
        assertThat(response.currentNode().archetypeLabel()).isEqualTo("稳产");
    }

    @Test
    void nodeMapHighlightsAreDerivedFromRealNodeContent() {
        // 仅给当前节点(15001)挂功法玉简掉落规则,其它节点 count 默认 0
        when(dropRuleMapper.countEnabledRulesByOwnerAndChannel(eq("MAP_NODE"), eq(15001L), eq("SKILL_MANUAL")))
                .thenReturn(1);

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        // 当前节点挂了玉简规则 + capabilities=7(秘境+破阵) → 真实看点齐全,且「功法玉简」与 SEARCH 同源
        assertThat(response.currentNode().highlights()).containsExactly("功法玉简", "秘境", "阵纹机关");
        // 坊市(15002)没挂玉简规则 → 不会误标「功法玉简」,只反映其真实能力(可入地点)
        var market = response.nodes().stream().filter(node -> node.id().equals(15002L)).findFirst().orElseThrow();
        assertThat(market.highlights()).contains("可入地点").doesNotContain("功法玉简");
    }

    @Test
    void nodeMapRestoresActiveDelveAfterRefresh() {
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeDelveFixture(15001L, 2, 5));

        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        assertThat(response.delve()).isNotNull();
        assertThat(response.delve().currentDepth()).isEqualTo(2);
        assertThat(response.delve().status()).isEqualTo("ACTIVE");
    }

    @Test
    void nodeMapExposesDepthProgressAndCoreEntry() {
        NodeWorldMapResponse response = service.nodeMap(PLAYER_ID);

        // herbNode: danger 3, secret node -> maxDepth = min(6, max(3, 3 + 3/3 + 1)) = 5
        assertThat(response.currentNode().maxDepth()).isEqualTo(5);
        assertThat(response.currentNode().fullyExplored()).isFalse();
        assertThat(response.currentNode().coreEntryLabel()).isEqualTo("深入秘境核心");
        assertThat(response.currentNode().coreEntryRoute()).isEqualTo("/secret-realm");
        assertThat(response.currentNode().depthHint()).contains("深入秘境核心");
    }

    @Test
    void coreBattleVictoryConquersNode() {
        List<String> messages = service.applyNodeBattleOutcome(PLAYER_ID, 15001L, true, true);

        verify(playerNodeDiscoveryMapper).markConquered(eq(PLAYER_ID), eq(15001L), eq(5));
        assertThat(messages).anyMatch(message -> message.contains("已征服"));
    }

    @Test
    void nodeBattleVictoryAdvancesDepthWithoutConquering() {
        service.applyNodeBattleOutcome(PLAYER_ID, 15001L, true, false);

        verify(playerNodeDiscoveryMapper).advanceDepth(eq(PLAYER_ID), eq(15001L), eq(5));
        verify(playerNodeDiscoveryMapper, never()).markConquered(any(), any(), any());
    }

    @Test
    void nodeBattleDefeatLeavesNodeUnchanged() {
        List<String> messages = service.applyNodeBattleOutcome(PLAYER_ID, 15001L, false, true);

        assertThat(messages).isEmpty();
        verify(playerNodeDiscoveryMapper, never()).markConquered(any(), any(), any());
        verify(playerNodeDiscoveryMapper, never()).advanceDepth(any(), any(), any());
    }

    @Test
    void secretClearedOnFullyExploredNodeConquers() {
        com.xiuxian.game.world.entity.PlayerNodeDiscovery discovery = new com.xiuxian.game.world.entity.PlayerNodeDiscovery();
        discovery.setExploreDepth(5);
        when(playerNodeDiscoveryMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(discovery);

        List<String> messages = service.applyNodeSecretCleared(PLAYER_ID, 15001L);

        verify(playerNodeDiscoveryMapper).markConquered(eq(PLAYER_ID), eq(15001L), eq(5));
        assertThat(messages).anyMatch(message -> message.contains("已征服"));
    }

    @Test
    void startDelveOpensActiveRunWithSafeFirstStep() {
        ArgumentCaptor<PlayerNodeDelve> captor = ArgumentCaptor.forClass(PlayerNodeDelve.class);

        service.startDelve(PLAYER_ID);

        verify(playerNodeDelveMapper).insert(captor.capture());
        PlayerNodeDelve delve = captor.getValue();
        assertThat(delve.getStatus()).isEqualTo("ACTIVE");
        assertThat(delve.getCurrentDepth()).isEqualTo(1);
        assertThat(delve.getMaxDepth()).isEqualTo(5);
        assertThat(delve.getRiskPercent()).isGreaterThan(0);
        assertThat(delve.getYieldPercent()).isEqualTo(100);
        assertThat(delve.getPendingHaulJson()).isNotBlank();
        verify(playerExplorationStateMapper).update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class));
        verify(playerNodeDiscoveryMapper).upsertDiscovery(eq(PLAYER_ID), eq(15001L), eq("EXPLORED"), eq(1), eq("DELVE"));
    }

    @Test
    void startDelveKeepsSameRealmHighDangerNodeAroundThirtyRisk() {
        MapNode node = battleNode(16210L, "STORMLIGHT_GATE_NODE", 2303L, "风雷天门", "FERRY", 10,
                "[\"风雷守门人\",\"天门雷禽\"]");
        Player player = player();
        // danger=10 → 怪物战斗等级 g23（金丹5层）；玩家同级 → 风险≈基线 30%
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(5);
        player.setCurrentRegionId(16210L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position(16210L));
        when(mapNodeMapper.selectById(16210L)).thenReturn(node);
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        ArgumentCaptor<PlayerNodeDelve> captor = ArgumentCaptor.forClass(PlayerNodeDelve.class);

        service.startDelve(PLAYER_ID);

        verify(playerNodeDelveMapper).insert(captor.capture());
        assertThat(captor.getValue().getRiskPercent()).isBetween(25, 35);
    }

    @Test
    void startDelveRiskFallsWhenPlayerRealmIsAboveNodeThreatAndRisesWhenBelow() {
        MapNode node = battleNode(16210L, "STORMLIGHT_GATE_NODE", 2303L, "风雷天门", "FERRY", 10,
                "[\"风雷守门人\",\"天门雷禽\"]");
        Player nascentSoul = player();
        nascentSoul.setRealm("NASCENT_SOUL");
        nascentSoul.setRealmLevel(1);
        nascentSoul.setCurrentRegionId(16210L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position(16210L));
        when(mapNodeMapper.selectById(16210L)).thenReturn(node);
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(nascentSoul);
        ArgumentCaptor<PlayerNodeDelve> highRealmCaptor = ArgumentCaptor.forClass(PlayerNodeDelve.class);

        service.startDelve(PLAYER_ID);

        verify(playerNodeDelveMapper).insert(highRealmCaptor.capture());
        assertThat(highRealmCaptor.getValue().getRiskPercent()).isLessThan(30);

        reset(playerNodeDelveMapper, playerExplorationStateMapper, playerNodeDiscoveryMapper, playerMapper);
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(playerExplorationStateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(explorationState());
        when(playerExplorationStateMapper.update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class))).thenReturn(1);
        Player foundation = player();
        foundation.setRealm("FOUNDATION");
        foundation.setRealmLevel(9);
        foundation.setCurrentRegionId(16210L);
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(foundation);
        ArgumentCaptor<PlayerNodeDelve> lowRealmCaptor = ArgumentCaptor.forClass(PlayerNodeDelve.class);

        service.startDelve(PLAYER_ID);

        verify(playerNodeDelveMapper).insert(lowRealmCaptor.capture());
        assertThat(lowRealmCaptor.getValue().getRiskPercent()).isGreaterThan(30);
    }

    @Test
    void delveDeeperRejectsStaleStep() {
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeDelveFixture(15001L, 2, 5));

        assertThatThrownBy(() -> service.delveDeeper(PLAYER_ID, 1)).isInstanceOf(BusinessException.class);
    }

    @Test
    void delveDeeperPersistsIntermediateProgressForRefresh() {
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeDelveFixture(15001L, 2, 5));

        service.delveDeeper(PLAYER_ID, 2);

        verify(playerExplorationStateMapper, never()).update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class));
        verify(playerNodeDiscoveryMapper).upsertDiscovery(eq(PLAYER_ID), eq(15001L), eq("EXPLORED"), eq(3), eq("DELVE"));
    }

    @Test
    void delveDepthThreeMilestoneGrantsOnce() {
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeDelveFixture(15001L, 2, 5));
        when(playerDelveMilestoneMapper.insert(any(PlayerDelveMilestone.class))).thenReturn(1);
        when(directRewardGrantService.grant(eq(PLAYER_ID), eq("DELVE_MILESTONE"), any(), any(), eq(0L), eq(45L), any()))
                .thenReturn(new RewardSummary(0, 45, List.of(), List.of("获得灵石 45")));
        when(auxiliaryMaterialRewardService.grantAuxiliaryMaterials(eq(PLAYER_ID), eq("DELVE_MILESTONE"), any(), any(), eq(1)))
                .thenReturn(new RewardSummary(0, 0, List.of("金纹石 x1"), List.of("获得物品 金纹石 x1")));

        NodeWorldMapResponse response = service.delveDeeper(PLAYER_ID, 2);

        assertThat(response.messages()).anyMatch(message -> message.contains("探幽里程碑"));
        verify(playerDelveMilestoneMapper).insert(any(PlayerDelveMilestone.class));
        verify(materialCapService).tryGrantAuxiliary(eq(PLAYER_ID), eq(1));
        verify(auxiliaryMaterialRewardService).grantAuxiliaryMaterials(eq(PLAYER_ID), eq("DELVE_MILESTONE"), any(), any(), eq(1));
    }

    @Test
    void bankDelveSettlesHaulAndAdvancesExploreDepth() {
        PlayerNodeDelve delve = activeDelveFixture(15001L, 2, 5);
        delve.setPendingHaulJson("{\"exp\":20,\"spiritStone\":10,\"items\":[]}");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);

        ArgumentCaptor<PlayerNodeDelve> savedCaptor = ArgumentCaptor.forClass(PlayerNodeDelve.class);

        service.bankDelve(PLAYER_ID);

        verify(directRewardGrantService).grant(
                eq(PLAYER_ID),
                eq("WORLD_NODE_DELVE"),
                eq("15001:" + delve.getId()),
                eq("World node delve haul"),
                eq(20L),
                eq(10L),
                any()
        );
        verify(playerNodeDiscoveryMapper).upsertDiscovery(eq(PLAYER_ID), eq(15001L), eq("EXPLORED"), eq(2), eq("DELVE"));
        verify(playerNodeDelveMapper).updateById(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getStatus()).isEqualTo("BANKED");
    }

    @Test
    void expiredDelveFailsWithoutGrantingPendingHaul() {
        PlayerNodeDelve expired = activeDelveFixture(15001L, 2, 5);
        expired.setPendingHaulJson("{\"exp\":20,\"spiritStone\":10,\"items\":[]}");
        expired.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(playerNodeDelveMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(expired));
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        ArgumentCaptor<PlayerNodeDelve> savedCaptor = ArgumentCaptor.forClass(PlayerNodeDelve.class);

        service.nodeMap(PLAYER_ID);

        verify(directRewardGrantService, never()).grant(any(), any(), any(), any(), anyLong(), anyLong(), any());
        verify(playerNodeDelveMapper).updateById(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getStatus()).isEqualTo("FAILED");
        assertThat(savedCaptor.getValue().getPendingHaulJson()).contains("\"exp\":0");
    }

    @Test
    void delveDeeperSkipsComplexEventsAlreadyUsedInThisRun() {
        PlayerNodeDelve delve = activeDelveFixture(15001L, 2, 5);
        delve.setRiskPercent(0);
        delve.setStateJson("{\"usedEventIds\":[90001],\"lastEventTitle\":\"旧事件\",\"lastEventDetail\":\"已处理\"}");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);
        when(gameConfigService.intValue(eq("world.delve.complex_event_chance"), eq(30))).thenReturn(100);
        when(delveEventTemplateMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(delveEvent(90001L, "USED_EVENT", "ANY", 100)));

        service.delveDeeper(PLAYER_ID, 2);

        assertThat(delve.getPendingEventId()).isNull();
        assertThat(delve.getCurrentDepth()).isEqualTo(3);
    }

    @Test
    void delveDeeperTriggersActionEventWhenWeightConfigured() {
        PlayerNodeDelve delve = activeDelveFixture(15001L, 2, 5, 0);
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);
        when(gameConfigService.intValue(eq("world.delve.complex_event_chance"), eq(30))).thenReturn(100);
        when(gameConfigService.intValue(eq("world.delve.action_event_weight"), eq(0))).thenReturn(100);

        NodeWorldMapResponse response = service.delveDeeper(PLAYER_ID, 2);

        // 命中行动事件:挂起会话等待抉择,不推进层数,卡片含「接受/按兵不动」。
        assertThat(response.delve().awaitingChoice()).isTrue();
        assertThat(response.delve().currentDepth()).isEqualTo(2);
        assertThat(response.delve().pendingEvent()).isNotNull();
        assertThat(response.delve().pendingEvent().choices()).extracting("code").contains("ACCEPT", "IGNORE");
    }

    @Test
    void resolveGatherActionEventAcceptMergesDropsIntoHaul() {
        PlayerNodeDelve delve = actionEventDelveFixture(15001L, 2, 5, "GATHER", "");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);
        when(mapNodeDropRewardService.previewDropRewards(eq(PLAYER_ID), any(MapNode.class), eq("GATHER"), anyInt()))
                .thenReturn("{\"exp\":14,\"items\":[{\"code\":\"SPIRIT_HERB\",\"quantity\":2}]}");

        service.resolveDelveEvent(PLAYER_ID, 2, "ACCEPT");

        // 接受产出型:掉落并入暂存收获(不立即落库),层数推进,挂起清除。
        assertThat(delve.getCurrentDepth()).isEqualTo(3);
        assertThat(delve.getPendingEventChoicesJson()).isNull();
        assertThat(delve.getPendingHaulJson()).contains("SPIRIT_HERB").contains("\"exp\":14");
    }

    @Test
    void resolveNavigationActionEventAcceptSurfacesRoute() {
        PlayerNodeDelve delve = actionEventDelveFixture(15001L, 2, 5, "ENTER_LOCATION", "/secret-realm");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);

        NodeWorldMapResponse response = service.resolveDelveEvent(PLAYER_ID, 2, "ACCEPT");

        // 接受导航型:产出入口路由,会话保留,层数推进(可返回继续)。
        assertThat(response.delve().lastEventRoute()).isEqualTo("/secret-realm");
        assertThat(delve.getCurrentDepth()).isEqualTo(3);
    }

    @Test
    void resolveActionEventIgnoreAdvancesWithoutReward() {
        PlayerNodeDelve delve = actionEventDelveFixture(15001L, 2, 5, "GATHER", "");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);

        service.resolveDelveEvent(PLAYER_ID, 2, "IGNORE");

        assertThat(delve.getCurrentDepth()).isEqualTo(3);
        assertThat(delve.getPendingHaulJson()).contains("\"exp\":0");
        verify(mapNodeDropRewardService, never()).previewDropRewards(any(), any(), any(), anyInt());
    }

    @Test
    void delveDeeperAvoidsRepeatingTheImmediatelyPreviousEvent() {
        PlayerNodeDelve delve = activeDelveFixture(15001L, 2, 5, 0);
        // 上一次事件是 90001（即便它权重极高），本次也应避开它，改抽池中另一个。
        delve.setStateJson("{\"lastEventKey\":\"SIG:90001\",\"lastEventTitle\":\"x\",\"lastEventDetail\":\"y\"}");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);
        when(gameConfigService.intValue(eq("world.delve.complex_event_chance"), eq(30))).thenReturn(100);
        when(delveEventTemplateMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(delveEvent(90001L, "EVT_A", "ANY", 999), delveEvent(90002L, "EVT_B", "ANY", 1)));

        service.delveDeeper(PLAYER_ID, 2);

        assertThat(delve.getPendingEventId()).isEqualTo(90002L);
    }

    @Test
    void consumeDelveEventRouteClearsPendingEntranceSoItIsOneTime() {
        PlayerNodeDelve delve = activeDelveFixture(15001L, 3, 5, 0);
        delve.setStateJson("{\"lastEventRoute\":\"/secret-realm\",\"lastEventRouteLabel\":\"进入秘境/遗迹\","
                + "\"lastEventTitle\":\"百草灵田·破阵之机\",\"lastEventDetail\":\"x\"}");
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(delve);

        NodeWorldMapResponse response = service.consumeDelveEventRoute(PLAYER_ID);

        // 入口被消费:返回的 delve 不再带 route，会话仍在(可继续深入)，避免返回后重复进入刷怪。
        assertThat(response.delve()).isNotNull();
        assertThat(response.delve().lastEventRoute()).isEmpty();
        assertThat(delve.getStateJson()).doesNotContain("/secret-realm");
    }

    @Test
    void delveDeeperAtSecretRealmCoreOnlyRevealsEntrance() {
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeDelveFixture(15001L, 4, 5));

        NodeWorldMapResponse response = service.delveDeeper(PLAYER_ID, 4);

        verify(playerNodeDiscoveryMapper).upsertDiscovery(eq(PLAYER_ID), eq(15001L), eq("EXPLORED"), eq(5), eq("DELVE"));
        verify(playerNodeDiscoveryMapper, never()).markConquered(any(), any(), any());
        assertThat(response.messages()).anyMatch(message -> message.contains("击破最终守关后才会征服"));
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

    @Test
    void teleportRequiresSourceTeleportArray() {
        PlayerNodeDiscovery discovery = new PlayerNodeDiscovery();
        discovery.setPlayerId(PLAYER_ID);
        discovery.setNodeId(15002L);
        when(playerNodeDiscoveryMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(discovery);
        MapNode target = marketNode();
        target.setHasTeleport(1);
        when(mapNodeMapper.selectById(15002L)).thenReturn(target);

        assertThatThrownBy(() -> service.teleport(PLAYER_ID, 15002L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo("TELEPORT_SOURCE_NO_ARRAY");
    }

    @Test
    void teleportMovesBetweenTeleportArraysAndRecordsCost() {
        MapNode source = herbNode();
        source.setHasTeleport(1);
        MapNode target = marketNode();
        target.setHasTeleport(1);
        PlayerPosition position = position(15001L);
        PlayerNodeDiscovery discovery = new PlayerNodeDiscovery();
        discovery.setPlayerId(PLAYER_ID);
        discovery.setNodeId(15002L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position);
        when(mapNodeMapper.selectById(15001L)).thenReturn(source);
        when(mapNodeMapper.selectById(15002L)).thenReturn(target);
        when(mapNodeMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(source, target));
        when(playerNodeDiscoveryMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(discovery);
        when(playerMapper.spendSpiritStone(eq(PLAYER_ID), eq(55L))).thenReturn(1);
        when(mapRouteMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(route()));

        NodeWorldMapResponse response = service.teleport(PLAYER_ID, 15002L);

        assertThat(response.currentNode().id()).isEqualTo(15002L);
        assertThat(position.getCurrentNodeId()).isEqualTo(15002L);
        ArgumentCaptor<PlayerTeleportLog> logCaptor = ArgumentCaptor.forClass(PlayerTeleportLog.class);
        verify(playerTeleportLogMapper).insert(logCaptor.capture());
        assertThat(logCaptor.getValue().getSpiritStoneCost()).isEqualTo(55);
        verify(playerMapper).spendSpiritStone(eq(PLAYER_ID), eq(55L));
    }

    @Test
    void battleSourceUsesConfiguredCoreEncounter() {
        MapNode node = battleNode(15010L, "CORE_LIGHT_DAIS_NODE", 2005L, "金丹照影台", "RUINS", 8,
                "[\"丹光照影\",\"金影试压\",\"丹纹守影\"]");
        when(mapNodeMapper.selectById(15010L)).thenReturn(node);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(encounter(15010L, 3014L, "WORLD_NODE_CORE", 200, 100)));

        Long npcTemplateId = service.battleNpcTemplateIdForSource("WORLD_NODE_CORE", "15010");

        assertThat(npcTemplateId).isEqualTo(3014L);
    }

    @Test
    void expandedNodeUsesConfiguredEncounterInsteadOfWolfFallback() {
        MapNode node = battleNode(16001L, "TIDE_SOUND_PORT_NODE", 2101L, "潮音外港", "PORT", 3,
                "[\"海盗散修\",\"潮汐小妖\"]");
        when(mapNodeMapper.selectById(16001L)).thenReturn(node);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(encounter(16001L, 3009L, "WORLD_NODE", 120, 100)));

        Long npcTemplateId = service.battleNpcTemplateIdForSource("WORLD_NODE", "16001");

        assertThat(npcTemplateId).isEqualTo(3009L);
    }

    @Test
    void expandedHighRealmNodeUsesMonsterLadderTemplate() {
        MapNode node = battleNode(16205L, "THUNDER_EDGE_STEPPE_NODE", 2302L, "雷缘草原", "THUNDER", 8,
                "[\"雷角犀\",\"电纹狼\"]");
        when(mapNodeMapper.selectById(16205L)).thenReturn(node);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(encounter(16205L, 3016L, "WORLD_NODE", 120, 100)));

        Long npcTemplateId = service.battleNpcTemplateIdForSource("WORLD_NODE", "16205");

        assertThat(npcTemplateId).isEqualTo(3016L);
    }

    @Test
    void coreBattleFallsBackToNormalEncounterWhenCoreIsNotConfigured() {
        MapNode node = battleNode(15008L, "BLACKSTONE_MINE_NODE", 2007L, "黑石矿脉", "MINE", 5,
                "[\"矿脉守卫\"]");
        when(mapNodeMapper.selectById(15008L)).thenReturn(node);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of())
                .thenReturn(List.of(encounter(15008L, 3007L, "WORLD_NODE", 100, 100)));

        Long npcTemplateId = service.battleNpcTemplateIdForSource("WORLD_NODE_CORE", "15008");

        assertThat(npcTemplateId).isEqualTo(3007L);
    }

    @Test
    void coreBattleWithPlayerContextUsesConfiguredMapThreatEncounter() {
        MapNode node = battleNode(16210L, "STORMLIGHT_GATE_NODE", 2303L, "风雷天门", "FERRY", 10,
                "[\"风雷守门人\",\"天门雷禽\"]");
        Player player = player();
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(7);
        when(mapNodeMapper.selectById(16210L)).thenReturn(node);
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        when(playerNodeDelveMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeDelveFixture(16210L, 5, 6, 95));
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(16210L, 3027L, "WORLD_NODE_CORE", 150, 100)))
                .thenReturn(List.of(encounter(16210L, 3016L, "WORLD_NODE", 100, 100)));

        Long npcTemplateId = service.battleNpcTemplateIdForSource(PLAYER_ID, "WORLD_NODE_CORE", "16210");

        assertThat(npcTemplateId).isEqualTo(3027L);
    }

    @Test
    void battleNpcTemplateForSourceScalesLowBaseTemplateUpByThreat() {
        MapNode lowThreat = battleNode(17001L, "LOW_THREAT_NODE", 2303L, "浅滩雷巢", "FERRY", 1, "[\"野怪\"]");
        MapNode highThreat = battleNode(16210L, "STORMLIGHT_GATE_NODE", 2303L, "风雷天门", "FERRY", 10, "[\"野怪\"]");
        NpcTemplate base = npcTemplate(3101L, "WILD_BEAST", "野怪", "QI_REFINING", 1);
        base.setMaxHp(95);
        base.setMaxMp(30);
        base.setAttack(16);
        base.setDefense(5);
        when(mapNodeMapper.selectById(17001L)).thenReturn(lowThreat);
        when(mapNodeMapper.selectById(16210L)).thenReturn(highThreat);
        when(npcTemplateMapper.selectById(3101L)).thenReturn(base);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(17001L, 3101L, "WORLD_NODE", 100, 100)));

        NpcTemplate low = service.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE", "17001");

        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(16210L, 3101L, "WORLD_NODE", 100, 100)));
        NpcTemplate high = service.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE", "16210");

        assertThat(low.getRealm()).isEqualTo("QI_REFINING");
        assertThat(low.getRealmLevel()).isEqualTo(2);          // danger1 → g2
        assertThat(high.getRealm()).isEqualTo("GOLDEN_CORE");
        assertThat(high.getRealmLevel()).isEqualTo(5);         // danger10 → g23
        assertThat(high.getMaxHp()).isGreaterThan(low.getMaxHp());
        assertThat(high.getAttack()).isGreaterThan(low.getAttack());
    }

    @Test
    void battleNpcTemplateForSourceKeepsTemplateFloorWhenThreatLower() {
        MapNode lowThreat = battleNode(17002L, "WEAK_NODE", 2303L, "浅滩", "FERRY", 1, "[\"金丹守将\"]");
        NpcTemplate coreGuard = npcTemplate(3016L, "THUNDER_ROC", "雷羽鹏", "GOLDEN_CORE", 2); // hp540/atk60
        when(mapNodeMapper.selectById(17002L)).thenReturn(lowThreat);
        when(npcTemplateMapper.selectById(3016L)).thenReturn(coreGuard);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(17002L, 3016L, "WORLD_NODE", 100, 100)));

        NpcTemplate scaled = service.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE", "17002");

        assertThat(scaled.getRealm()).isEqualTo("GOLDEN_CORE"); // 威胁只抬不降，保持模板
        assertThat(scaled.getRealmLevel()).isEqualTo(2);
        assertThat(scaled.getMaxHp()).isEqualTo(540);
    }

    @Test
    void battleSourceSkipsZeroWeightEncounterTargets() {
        MapNode node = battleNode(15008L, "BLACKSTONE_MINE_NODE", 2007L, "黑石矿脉", "MINE", 5,
                "[\"矿脉守卫\"]");
        when(mapNodeMapper.selectById(15008L)).thenReturn(node);
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                encounter(15008L, 3007L, "WORLD_NODE", 100, 0),
                encounter(15008L, 3010L, "WORLD_NODE", 80, 100)
        ));

        Long npcTemplateId = service.battleNpcTemplateIdForSource("WORLD_NODE", "15008");

        assertThat(npcTemplateId).isEqualTo(3010L);
    }

    private PlayerNodeDelve activeDelveFixture(long nodeId, int depth, int maxDepth) {
        return activeDelveFixture(nodeId, depth, maxDepth, 30);
    }

    private PlayerNodeDelve activeDelveFixture(long nodeId, int depth, int maxDepth, int riskPercent) {
        PlayerNodeDelve delve = new PlayerNodeDelve();
        delve.setId(999L);
        delve.setPlayerId(PLAYER_ID);
        delve.setNodeId(nodeId);
        delve.setCurrentDepth(depth);
        delve.setMaxDepth(maxDepth);
        delve.setStatus("ACTIVE");
        delve.setRiskPercent(riskPercent);
        delve.setYieldPercent(100);
        delve.setPendingHaulJson("{\"exp\":0,\"spiritStone\":0,\"items\":[]}");
        delve.setStateJson("{}");
        delve.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        return delve;
    }

    /** 构造一个已挂起「行动事件」的探幽会话:state 内含 pendingActionCode/pendingRoute,choices 为接受/按兵不动。 */
    private PlayerNodeDelve actionEventDelveFixture(long nodeId, int depth, int maxDepth, String actionCode, String route) {
        PlayerNodeDelve delve = activeDelveFixture(nodeId, depth, maxDepth, 0);
        delve.setPendingEventId(null);
        delve.setPendingEventChoicesJson("[{\"code\":\"ACCEPT\",\"label\":\"" + actionCode
                + "\",\"risk\":0},{\"code\":\"IGNORE\",\"label\":\"按兵不动\",\"risk\":0}]");
        delve.setStateJson("{\"pendingKind\":\"ACTION\",\"pendingActionCode\":\"" + actionCode
                + "\",\"pendingRoute\":\"" + route + "\",\"lastEventTitle\":\"" + actionCode
                + "之机\",\"lastEventDetail\":\"测试事件\"}");
        return delve;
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

    private PlayerExplorationState explorationState() {
        PlayerExplorationState state = new PlayerExplorationState();
        state.setPlayerId(PLAYER_ID);
        state.setStateDate(LocalDate.now());
        state.setDailyLimit(5);
        state.setUsedCount(0);
        return state;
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
        node.setDescription("灵气温和的药田。");
        node.setEnabled(1);
        node.setHasTeleport(0);
        node.setSortOrder(1);
        node.setCapabilities(7);  // 可破阵(1) + 可进入(2) + 秘境(4)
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
        node.setDescription("修士往来的坊市。");
        node.setEnabled(1);
        node.setHasTeleport(0);
        node.setSortOrder(2);
        node.setCapabilities(2);  // 可进入(2)
        return node;
    }

    private MapNode battleNode(long id, String code, long regionId, String name, String nodeType, int dangerLevel, String encounterTagsJson) {
        MapNode node = new MapNode();
        node.setId(id);
        node.setCode(code);
        node.setRegionId(regionId);
        node.setName(name);
        node.setNodeType(nodeType);
        node.setContinentName("测试大洲");
        node.setZoneName("测试地界");
        node.setDangerLevel(dangerLevel);
        node.setSpiritDensity(80);
        node.setDescription(name + "测试节点。");
        node.setEnabled(1);
        node.setSortOrder(1);
        // 根据节点类型设置能力
        if ("RUINS".equals(nodeType) || "MINE".equals(nodeType) || "CAVE".equals(nodeType)) {
            node.setCapabilities(7);  // 秘境节点
        } else if ("PORT".equals(nodeType)) {
            node.setCapabilities(2);  // 可进入
        } else {
            node.setCapabilities(0);  // 无特殊能力
        }
        return node;
    }

    private MapNodeNpcEncounter encounter(long nodeId, long npcTemplateId, String sourceType, int priority, int weight) {
        MapNodeNpcEncounter encounter = new MapNodeNpcEncounter();
        encounter.setId(nodeId * 100 + npcTemplateId);
        encounter.setMapNodeId(nodeId);
        encounter.setNpcTemplateId(npcTemplateId);
        encounter.setSourceType(sourceType);
        encounter.setPriority(priority);
        encounter.setWeight(weight);
        encounter.setEnabled(1);
        return encounter;
    }

    private NpcTemplate npcTemplate(long id, String code, String name, String realm, int realmLevel) {
        NpcTemplate template = new NpcTemplate();
        template.setId(id);
        template.setCode(code);
        template.setName(name);
        template.setNpcType("ELITE");
        template.setRealm(realm);
        template.setRealmLevel(realmLevel);
        template.setMaxHp(540);
        template.setMaxMp(200);
        template.setAttack(60);
        template.setDefense(34);
        return template;
    }

    private DelveEventTemplate delveEvent(long id, String code, String depthBand, int weight) {
        DelveEventTemplate event = new DelveEventTemplate();
        event.setId(id);
        event.setCode(code);
        event.setNodeId(15001L);
        event.setName("旧洞回响");
        event.setEventType("CHOICE");
        event.setDescription("重复事件");
        event.setChoicesJson("[{\"code\":\"TAKE\",\"label\":\"收取\",\"risk\":0,\"reward\":{\"exp\":10}}]");
        event.setDepthBand(depthBand);
        event.setWeight(weight);
        event.setEnabled(1);
        return event;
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

    @Test
    void nodeDropsComputesChancePercentFromWeights() {
        when(mapNodeMapper.selectById(15001L)).thenReturn(battleNode(15001L, "TEST_NODE", 2001L, "测试地标", "MINE", 2, "[]"));
        when(mapNodeGatherDropProvider.enabledGatherDrops(15001L)).thenReturn(List.of(
                new MapNodeGatherDropProvider.GatherDrop("BLACK_IRON", "黑铁矿", 1, 70),
                new MapNodeGatherDropProvider.GatherDrop("SCRAP", "炼器残料", 1, 30)));

        var channels = service.nodeDrops(15001L);

        var gather = channels.stream().filter(c -> c.channel().equals("GATHER")).findFirst().orElseThrow();
        assertThat(gather.items()).extracting("itemName").containsExactly("黑铁矿", "炼器残料");
        assertThat(gather.items().get(0).chancePercent()).isEqualTo(70);
        assertThat(gather.items().get(1).chancePercent()).isEqualTo(30);
    }

    @Test
    void nodeDropsReturnsEmptyWhenNoGatherDrops() {
        when(mapNodeMapper.selectById(15002L)).thenReturn(battleNode(15002L, "EMPTY_NODE", 2001L, "空地标", "FOREST", 1, "[]"));

        assertThat(service.nodeDrops(15002L)).isEmpty();
    }

    @Test
    void nodeDropsFoldsNpcCoreDropsByProbabilityAndWeight() {
        // 只让 CORE 渠道有数据：节点无采集/搜寻/秘境产出，CORE 守关 NPC=7001，ENCOUNTER 为空。
        when(mapNodeMapper.selectById(15001L)).thenReturn(battleNode(15001L, "CORE_DROP_NODE", 2001L, "守关节点", "MINE", 4, "[]"));
        when(mapNodeGatherDropProvider.enabledGatherDrops(15001L)).thenReturn(List.of());
        // selectList 第一次为 WORLD_NODE_CORE（返回 7001），第二次为 WORLD_NODE（空），避免敌踪重复同一 NPC。
        when(mapNodeNpcEncounterMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(encounter(15001L, 7001L, "WORLD_NODE_CORE", 100, 100)))
                .thenReturn(List.of());
        when(dropRuleMapper.selectEnabledRulesByOwnerAndChannel(eq("NPC"), eq(7001L), eq("BATTLE")))
                .thenReturn(List.of(dropRule(1L, "NPC", 7001L, "BATTLE")));
        when(dropRuleItemMapper.selectEnabledItemsByRuleId(1L)).thenReturn(List.of(
                dropRuleItem("A", new java.math.BigDecimal("0.25"), null), // 独立概率 25%
                dropRuleItem("B", null, 10)));                              // 权重制，唯一 -> 100%

        var channels = service.nodeDrops(15001L);

        var core = channels.stream().filter(c -> c.channel().equals("CORE")).findFirst().orElseThrow();
        // itemName 回退为 code（ItemTemplateMapper 未 stub，selectOne 返回 null）
        var byCode = core.items().stream()
                .collect(java.util.stream.Collectors.toMap(i -> i.itemName(), i -> i.chancePercent()));
        assertThat(byCode).containsEntry("A", 25).containsEntry("B", 100);
    }

    private com.xiuxian.game.drop.entity.DropRule dropRule(long id, String ownerType, long ownerId, String channel) {
        com.xiuxian.game.drop.entity.DropRule rule = new com.xiuxian.game.drop.entity.DropRule();
        rule.setId(id);
        rule.setOwnerType(ownerType);
        rule.setOwnerId(ownerId);
        rule.setDropChannel(channel);
        rule.setEnabled(1);
        return rule;
    }

    private com.xiuxian.game.drop.entity.DropRuleItem dropRuleItem(String targetCode, java.math.BigDecimal probability, Integer weight) {
        com.xiuxian.game.drop.entity.DropRuleItem item = new com.xiuxian.game.drop.entity.DropRuleItem();
        item.setTargetType("ITEM");
        item.setTargetCode(targetCode);
        item.setProbability(probability);
        item.setWeight(weight);
        item.setEnabled(1);
        return item;
    }
}
