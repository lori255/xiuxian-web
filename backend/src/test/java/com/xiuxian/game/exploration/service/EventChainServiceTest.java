package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.EventChainResponse;
import com.xiuxian.game.exploration.entity.EventChainTemplate;
import com.xiuxian.game.exploration.entity.EventStepTemplate;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.mapper.EventChainTemplateMapper;
import com.xiuxian.game.exploration.mapper.EventStepTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class EventChainServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long TILE_ID = 9001L;
    private static final long CHAIN_ID = 8001L;

    private EventChainTemplateMapper chainTemplateMapper;
    private EventStepTemplateMapper stepTemplateMapper;
    private PlayerEventChainMapper playerEventChainMapper;
    private PlayerService playerService;
    private RewardService rewardService;
    private GoalService goalService;
    private PlayerIntelService playerIntelService;
    private MapNodeMapper mapNodeMapper;
    private WorldTileMapper worldTileMapper;
    private EventChainService service;

    @BeforeEach
    void setUp() {
        chainTemplateMapper = mock(EventChainTemplateMapper.class);
        stepTemplateMapper = mock(EventStepTemplateMapper.class);
        playerEventChainMapper = mock(PlayerEventChainMapper.class);
        PlayerPositionMapper playerPositionMapper = mock(PlayerPositionMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        worldTileMapper = mock(WorldTileMapper.class);
        playerService = mock(PlayerService.class);
        rewardService = mock(RewardService.class);
        goalService = mock(GoalService.class);
        playerIntelService = mock(PlayerIntelService.class);
        service = new EventChainService(
                chainTemplateMapper,
                stepTemplateMapper,
                playerEventChainMapper,
                playerPositionMapper,
                mapNodeMapper,
                worldTileMapper,
                playerService,
                rewardService,
                goalService,
                mock(WorldService.class),
                playerIntelService,
                new ObjectMapper()
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(15003L)).thenReturn(node());
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(tile());
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(step(1));
        when(playerEventChainMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(playerEventChainMapper.insert(any(PlayerEventChain.class))).thenReturn(1);
        when(playerEventChainMapper.selectById(CHAIN_ID)).thenReturn(activeChain());
        when(playerEventChainMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(rewardService.grant(any(), any(), any(), any())).thenReturn(new RewardSummary(40, 0, List.of("凝露草 x1"), List.of("获得修为 40")));
    }

    @Test
    void startMatchesCurrentHerbTileChain() {
        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("HERB_FIELD_CLUE");
        assertThat(response.tileId()).isEqualTo(TILE_ID);
        assertThat(response.currentStep()).isEqualTo(1);
        assertThat(response.choices()).extracting("code").contains("TRACE_SCENT");
        verify(playerEventChainMapper).insert(any(PlayerEventChain.class));
        verify(playerIntelService).record(any(), any(), any(), any(), any(), any(java.util.Map.class), any(), any());
    }

    @Test
    void startUsesCurrentNodeAnchorTileWhenNoTileRequested() {
        when(mapNodeMapper.selectById(15003L)).thenReturn(anchorNode(9104L));
        when(worldTileMapper.selectById(9104L)).thenReturn(ferryTile());
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(supplyTemplate(), template()));
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(supplyStep(1));

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.tileId()).isEqualTo(9104L);
        assertThat(response.chainCode()).isEqualTo("SUPPLY_LEDGER_ROUTE");
    }

    @Test
    void activeOnlyReturnsChainsOnCurrentNode() {
        when(mapNodeMapper.selectById(15003L)).thenReturn(marketNode(2101L));
        when(worldTileMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(saltMistMarketTile()));
        PlayerEventChain qingyun = chain(CHAIN_ID, TILE_ID, "MARKET_PATTERN_LEDGER");
        qingyun.setNodeId(15001L);
        PlayerEventChain saltMist = chain(8002L, 9104L, "SUPPLY_LEDGER_ROUTE");
        saltMist.setNodeId(15003L);
        when(playerEventChainMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(qingyun, saltMist));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(supplyTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(supplyStep(1));

        List<EventChainResponse> responses = service.active(PLAYER_ID);

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.tileId()).isEqualTo(9104L);
            assertThat(response.chainCode()).isEqualTo("SUPPLY_LEDGER_ROUTE");
        });
    }

    @Test
    void startCanUseCurrentSeaMarketNodeWithoutTile() {
        when(mapNodeMapper.selectById(15003L)).thenReturn(saltMistNode());
        when(worldTileMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(supplyTemplate(), marketPatternLedgerTemplate(), template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(supplyTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(supplyStep(1));

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.nodeId()).isEqualTo(15003L);
        assertThat(response.chainCode()).isEqualTo("SUPPLY_LEDGER_ROUTE");
        assertThat(response.tileId()).isNull();
    }

    @Test
    void chooseSecondStepAdvancesThreeStepChain() {
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(step(2));

        EventChainResponse response = service.choose(PLAYER_ID, CHAIN_ID, "GATHER_BATCH", 2);

        assertThat(response.status()).isEqualTo("ACTIVE");
        assertThat(response.currentStep()).isEqualTo(3);
        assertThat(response.messages()).contains("获得修为 40");
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"HERB_FIELD_CLUE\",\"chainName\":\"灵草圃线索\",\"nodeId\":15003,\"tileId\":9001,\"step\":2,\"choice\":\"GATHER_BATCH\",\"effect\":\"REWARD\",\"status\":\"ACTIVE\"}");
    }

    @Test
    void chooseRejectsStaleExpectedStep() {
        assertThatThrownBy(() -> service.choose(PLAYER_ID, CHAIN_ID, "GATHER_BATCH", 1))
                .isInstanceOf(com.xiuxian.game.common.web.BusinessException.class)
                .hasMessage("事件链步骤已变化，请刷新后重试");
    }

    @Test
    void chooseThirdStepCompletesChainAndRecordsAction() {
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(step(3));
        when(playerEventChainMapper.selectById(CHAIN_ID)).thenReturn(activeChainAtStep(3));

        EventChainResponse response = service.choose(PLAYER_ID, CHAIN_ID, "MARKET_NOTE", 3);

        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.currentStep()).isEqualTo(3);
        assertThat(response.messages()).contains("获得修为 40", "事件链完成：灵草圃线索");
    }

    @Test
    void startMatchesSupplyLedgerRouteOnFerryTile() {
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(supplyTemplate(), template()));
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(supplyStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(ferryTile());

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("SUPPLY_LEDGER_ROUTE");
        assertThat(response.choices()).extracting("code").contains("LIST_PRICE", "ASK_NEED");
    }

    @Test
    void startMatchesAshVaultClueOnWastelandSecretTile() {
        Player foundationPlayer = player();
        foundationPlayer.setRealm("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(foundationPlayer);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(ashVaultTemplate(), supplyTemplate(), template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(ashVaultTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(ashVaultStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(wastelandSecretTile());

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("ASH_VAULT_CLUE");
        assertThat(response.choices()).extracting("code").contains("READ_ASH_GRAIN", "COLLECT_WARM_DUST");
        assertThat(response.linkedSystems()).contains("secretRealm", "crafting");
    }

    @Test
    void startMatchesCoreLightClueOnGoldenCoreRuinTile() {
        Player goldenCorePlayer = player();
        goldenCorePlayer.setRealm("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(goldenCorePlayer);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(coreLightTemplate(), ashVaultTemplate(), supplyTemplate(), template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(coreLightTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(coreLightStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(coreLightRuinsTile());

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("CORE_LIGHT_CLUE");
        assertThat(response.choices()).extracting("code").contains("READ_CORE_PATTERN", "COLLECT_LIGHT_DUST");
        assertThat(response.linkedSystems()).contains("secretRealm", "crafting", "cave");
    }

    @Test
    void startMatchesCorePatternCorridorOnGoldenCorePatternRuinTile() {
        Player goldenCorePlayer = player();
        goldenCorePlayer.setRealm("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(goldenCorePlayer);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(coreLightTemplate(), corePatternCorridorTemplate(), ashVaultTemplate(), supplyTemplate(), template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternCorridorTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternCorridorStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(corePatternCorridorTile());

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("CORE_PATTERN_CORRIDOR");
        assertThat(response.choices()).extracting("code").contains("ALIGN_TALISMAN_PATTERN", "COLLECT_PATTERN_INK");
        assertThat(response.linkedSystems()).contains("crafting", "longTask", "battle");
    }

    @Test
    void startMatchesMarketPatternLedgerOnQingyunMarketTile() {
        when(chainTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(marketPatternLedgerTemplate(), supplyTemplate(), template()));
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(marketPatternLedgerTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(marketPatternLedgerStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(qingyunMarketTile());

        EventChainResponse response = service.start(PLAYER_ID, null);

        assertThat(response.chainCode()).isEqualTo("MARKET_PATTERN_LEDGER");
        assertThat(response.chainName()).isEqualTo("青云墨账");
        assertThat(response.title()).isEqualTo("墨铺听账");
        assertThat(response.choices()).extracting("code").contains("COPY_INK_PRICE", "ASK_PATTERN_DEMAND");
        assertThat(response.linkedSystems()).contains("market", "crafting", "achievement");
    }

    @Test
    void startCanRequestMineSwordTrialDossierDirectly() {
        Player foundationPlayer = player();
        foundationPlayer.setRealm("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(foundationPlayer);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialDossierTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialDossierStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(qingyunMarketTile());

        EventChainResponse response = service.start(PLAYER_ID, "MINE_SWORD_TRIAL_DOSSIER");

        assertThat(response.chainCode()).isEqualTo("MINE_SWORD_TRIAL_DOSSIER");
        assertThat(response.chainName()).isEqualTo("矿槽试剑卷宗");
        assertThat(response.title()).isEqualTo("卷宗核价");
        assertThat(response.choices()).extracting("code").contains("COMPARE_ORE_LEDGER", "SET_ASIDE_FRAGMENT_NOTE");
        assertThat(response.linkedSystems()).contains("market", "achievement");
    }

    @Test
    void startRejectsRequestedChainWhenTileDoesNotMatchTrigger() {
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(qingyunMarketTile());

        assertThatThrownBy(() -> service.start(PLAYER_ID, "HERB_FIELD_CLUE"))
                .isInstanceOf(com.xiuxian.game.common.web.BusinessException.class)
                .hasMessage("当前地标不满足该事件链触发条件");
    }

    @Test
    void chooseCompletesMarketPatternLedgerOnLedgerFiling() {
        PlayerEventChain marketChain = activeChainAtStep(3);
        marketChain.setChainCode("MARKET_PATTERN_LEDGER");
        when(playerEventChainMapper.selectById(CHAIN_ID)).thenReturn(marketChain);
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(marketPatternLedgerTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(marketPatternLedgerStep(3));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(qingyunMarketTile());

        EventChainResponse response = service.choose(PLAYER_ID, CHAIN_ID, "FILE_PATTERN_LEDGER", 3);

        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.currentStep()).isEqualTo(3);
        assertThat(response.messages()).contains("获得修为 40", "事件链完成：青云墨账");
        assertThat(response.resultCard().routeTarget()).isEqualTo("/market");
        assertThat(response.resultCard().effects()).containsEntry("routeTarget", "/market");
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MARKET_PATTERN_LEDGER\",\"chainName\":\"青云墨账\",\"nodeId\":15003,\"tileId\":9001,\"step\":3,\"choice\":\"FILE_PATTERN_LEDGER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}");
        verify(playerIntelService).record(
                eq(PLAYER_ID),
                eq("EVENT_CHAIN"),
                eq("EVENT_CHAIN"),
                eq(CHAIN_ID + ":completed"),
                eq("完成线索：青云墨账"),
                org.mockito.ArgumentMatchers.<java.util.Map<String, Object>>argThat(content ->
                        "青云墨账完成：归档丹纹墨账。行情已经入册，可前往坊市查看后续流通。".equals(content.get("summary"))),
                eq("/market"),
                any()
        );
    }

    @Test
    void chooseCompletesMineSwordTrialDossierOnFiling() {
        PlayerEventChain chain = activeChainAtStep(2);
        chain.setChainCode("MINE_SWORD_TRIAL_DOSSIER");
        when(playerEventChainMapper.selectById(CHAIN_ID)).thenReturn(chain);
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialDossierTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialDossierStep(2));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(qingyunMarketTile());

        EventChainResponse response = service.choose(PLAYER_ID, CHAIN_ID, "FILE_TRIAL_DOSSIER", 2);

        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.currentStep()).isEqualTo(2);
        assertThat(response.messages()).contains("获得修为 40", "事件链完成：矿槽试剑卷宗");
        assertThat(response.resultCard().routeTarget()).isEqualTo("/market");
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"MINE_SWORD_TRIAL_DOSSIER\",\"chainName\":\"矿槽试剑卷宗\",\"nodeId\":15003,\"tileId\":9001,\"step\":2,\"choice\":\"FILE_TRIAL_DOSSIER\",\"effect\":\"MARKET\",\"status\":\"COMPLETED\"}");
    }

    @Test
    void startCanRequestCorePatternCorridorDirectly() {
        Player goldenCorePlayer = player();
        goldenCorePlayer.setRealm("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(goldenCorePlayer);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(chainTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternCorridorTemplate());
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternCorridorStep(1));
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(corePatternCorridorTile());

        EventChainResponse response = service.start(PLAYER_ID, "CORE_PATTERN_CORRIDOR");

        assertThat(response.chainCode()).isEqualTo("CORE_PATTERN_CORRIDOR");
        assertThat(response.title()).isEqualTo("余纹回响");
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
        position.setTileId(TILE_ID);
        position.setCurrentNodeId(15003L);
        return position;
    }

    private MapNode node() {
        return anchorNode(TILE_ID);
    }

    private MapNode anchorNode(Long anchorTileId) {
        MapNode node = new MapNode();
        node.setId(15003L);
        node.setAnchorTileId(anchorTileId);
        return node;
    }

    private MapNode marketNode(Long regionId) {
        MapNode node = anchorNode(null);
        node.setRegionId(regionId);
        node.setNodeType("MARKET");
        return node;
    }

    private MapNode saltMistNode() {
        MapNode node = marketNode(2101L);
        node.setName("盐雾小市");
        node.setContinentName("沧澜海洲");
        node.setZoneName("潮音群岛");
        node.setResourceTagsJson("[\"海盐灵晶\",\"低阶阵盘\",\"补给\",\"行商线索\"]");
        node.setEncounterTagsJson("[\"走私海修\"]");
        return node;
    }

    private WorldTile tile() {
        WorldTile tile = new WorldTile();
        tile.setId(TILE_ID);
        tile.setTerrainType("forest");
        tile.setSpecialLocationType("HERB_FIELD");
        tile.setResourceTagsJson("[\"灵草\"]");
        tile.setEncounterTagsJson("[]");
        return tile;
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

    private EventChainTemplate supplyTemplate() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9106L);
        template.setCode("SUPPLY_LEDGER_ROUTE");
        template.setName("补给札记");
        template.setTerrainTag("water");
        template.setMinRealm("QI_REFINING");
        template.setMaxSteps(3);
        template.setTriggerJson("{\"specialLocation\":\"FERRY\",\"resourceTag\":\"行商线索\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"crafting\",\"market\",\"sect\"]");
        template.setEnabled(1);
        return template;
    }

    private EventChainTemplate ashVaultTemplate() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9100L);
        template.setCode("ASH_VAULT_CLUE");
        template.setName("灰烬熔窟线索");
        template.setTerrainTag("wasteland");
        template.setMinRealm("FOUNDATION");
        template.setMaxSteps(3);
        template.setTriggerJson("{\"specialLocation\":\"SECRET_REALM\",\"resourceTag\":\"火系材料\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"secretRealm\",\"crafting\"]");
        template.setEnabled(1);
        return template;
    }

    private EventChainTemplate coreLightTemplate() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9107L);
        template.setCode("CORE_LIGHT_CLUE");
        template.setName("丹光照影线索");
        template.setTerrainTag("ruins");
        template.setMinRealm("GOLDEN_CORE");
        template.setMaxSteps(3);
        template.setTriggerJson("{\"specialLocation\":\"RUINS\",\"resourceTag\":\"丹光碎片\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"secretRealm\",\"crafting\",\"cave\"]");
        template.setEnabled(1);
        return template;
    }

    private EventChainTemplate corePatternCorridorTemplate() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9108L);
        template.setCode("CORE_PATTERN_CORRIDOR");
        template.setName("丹纹回廊");
        template.setTerrainTag("ruins");
        template.setMinRealm("GOLDEN_CORE");
        template.setMaxSteps(3);
        template.setTriggerJson("{\"specialLocation\":\"RUINS\",\"resourceTag\":\"丹纹余痕\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"crafting\",\"longTask\",\"battle\"]");
        template.setEnabled(1);
        return template;
    }

    private EventChainTemplate marketPatternLedgerTemplate() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9109L);
        template.setCode("MARKET_PATTERN_LEDGER");
        template.setName("青云墨账");
        template.setTerrainTag("town");
        template.setMinRealm("QI_REFINING");
        template.setMaxSteps(3);
        template.setTriggerJson("{\"specialLocation\":\"TOWN\",\"resourceTag\":\"丹纹墨价\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"market\",\"crafting\",\"achievement\"]");
        template.setEnabled(1);
        return template;
    }

    private EventChainTemplate mineSwordTrialDossierTemplate() {
        EventChainTemplate template = new EventChainTemplate();
        template.setId(9122L);
        template.setCode("MINE_SWORD_TRIAL_DOSSIER");
        template.setName("矿槽试剑卷宗");
        template.setTerrainTag("town");
        template.setMinRealm("FOUNDATION");
        template.setMaxSteps(2);
        template.setTriggerJson("{\"specialLocation\":\"TOWN\",\"resourceTag\":\"交易\"}");
        template.setLinkedSystemsJson("[\"exploration\",\"market\",\"achievement\"]");
        template.setEnabled(1);
        return template;
    }

    private EventStepTemplate step(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9200L + index);
        step.setChainCode("HERB_FIELD_CLUE");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "辨认草脉" : index == 2 ? "采集分流" : "归档草价");
        step.setContent("测试步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"TRACE_SCENT\",\"label\":\"追踪\",\"risk\":8,\"effect\":\"CLUE\"}]";
            case 2 -> "[{\"code\":\"GATHER_BATCH\",\"label\":\"采集\",\"risk\":12,\"effect\":\"REWARD\",\"reward\":{\"exp\":40,\"items\":[{\"code\":\"SPIRIT_HERB\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"MARKET_NOTE\",\"label\":\"回坊市\",\"risk\":0,\"effect\":\"MARKET\",\"reward\":{\"spiritStone\":18}}]";
        });
        step.setOutcomeJson("{\"clue\":\"草木清气指向更深处\"}");
        return step;
    }

    private EventStepTemplate supplyStep(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9215L + index);
        step.setChainCode("SUPPLY_LEDGER_ROUTE");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "渡口听价" : index == 2 ? "匠铺试样" : "补给札记");
        step.setContent("测试补给链步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"LIST_PRICE\",\"label\":\"记录补给价格\",\"risk\":4,\"effect\":\"CLUE\"},{\"code\":\"ASK_NEED\",\"label\":\"问清当前最缺什么\",\"risk\":2,\"effect\":\"CLUE\"}]";
            case 2 -> "[{\"code\":\"SHOW_DEW\",\"label\":\"递上温玉露样本\",\"risk\":6,\"effect\":\"REWARD\",\"reward\":{\"exp\":55,\"items\":[{\"code\":\"WARM_JADE_DEW\",\"quantity\":1}]}},{\"code\":\"SHOW_SAND\",\"label\":\"递上脉纹石砂样本\",\"risk\":8,\"effect\":\"REWARD\",\"reward\":{\"exp\":60,\"items\":[{\"code\":\"STONE_VEIN_SAND\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"GO_SECT\",\"label\":\"交给宗门记档\",\"risk\":0,\"effect\":\"SECT\",\"routeTarget\":\"/sect\",\"reward\":{\"spiritStone\":22}},{\"code\":\"GO_MARKET\",\"label\":\"带回坊市出售\",\"risk\":0,\"effect\":\"MARKET\",\"routeTarget\":\"/market\",\"reward\":{\"exp\":65,\"spiritStone\":18}}]";
        });
        step.setOutcomeJson("{\"clue\":\"温玉露和水灵贝在坊市都很抢手\"}");
        return step;
    }

    private EventStepTemplate ashVaultStep(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9218L + index);
        step.setChainCode("ASH_VAULT_CLUE");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "灰纹入口" : index == 2 ? "残炉听息" : "熔窟开隙");
        step.setContent("测试灰烬熔窟线索步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"READ_ASH_GRAIN\",\"label\":\"辨认灰纹走向\",\"risk\":10,\"effect\":\"CLUE\"},{\"code\":\"COLLECT_WARM_DUST\",\"label\":\"收取温热灰粉\",\"risk\":16,\"effect\":\"REWARD\",\"reward\":{\"exp\":85,\"items\":[{\"code\":\"ASH_BONE_DUST\",\"quantity\":1}]}}]";
            case 2 -> "[{\"code\":\"STABILIZE_BREATH\",\"label\":\"稳住炉息节奏\",\"risk\":18,\"effect\":\"CLUE\",\"reward\":{\"exp\":100,\"spiritStone\":24}},{\"code\":\"PRY_BONE_PLATE\",\"label\":\"撬取焦骨板\",\"risk\":28,\"effect\":\"REWARD\",\"reward\":{\"exp\":130,\"items\":[{\"code\":\"SCORCHED_BONE_PLATE\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"ENTER_ASH_VAULT\",\"label\":\"前往秘境页\",\"risk\":0,\"effect\":\"SECRET_REALM\",\"routeTarget\":\"/secret-realm\",\"reward\":{\"exp\":120,\"spiritStone\":30}},{\"code\":\"MARK_VAULT_ROUTE\",\"label\":\"标记熔窟路线\",\"risk\":4,\"effect\":\"CLUE\",\"routeTarget\":\"/world\",\"reward\":{\"exp\":90,\"items\":[{\"code\":\"ASH_GUARD_POWDER\",\"quantity\":1}]}}]";
        });
        step.setOutcomeJson("{\"clue\":\"灰纹指向炎荒秘境深处\"}");
        return step;
    }

    private EventStepTemplate coreLightStep(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9221L + index);
        step.setChainCode("CORE_LIGHT_CLUE");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "丹纹初照" : index == 2 ? "试压石阶" : "照影台门");
        step.setContent("测试丹光照影线索步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"READ_CORE_PATTERN\",\"label\":\"辨认丹纹走向\",\"risk\":12,\"effect\":\"CLUE\"},{\"code\":\"COLLECT_LIGHT_DUST\",\"label\":\"收取丹光碎屑\",\"risk\":22,\"effect\":\"REWARD\",\"reward\":{\"exp\":120,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}}]";
            case 2 -> "[{\"code\":\"STEADY_CORE_LIGHT\",\"label\":\"以金丹稳住照影\",\"risk\":18,\"effect\":\"CLUE\",\"reward\":{\"exp\":150,\"spiritStone\":34}},{\"code\":\"PRY_LIGHT_FRAGMENT\",\"label\":\"撬取照影碎片\",\"risk\":34,\"effect\":\"REWARD\",\"reward\":{\"exp\":190,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"ENTER_CORE_LIGHT_DAIS\",\"label\":\"前往秘境页\",\"risk\":0,\"effect\":\"SECRET_REALM\",\"routeTarget\":\"/secret-realm\",\"reward\":{\"exp\":180,\"spiritStone\":42}},{\"code\":\"MARK_TEMPER_ROUTE\",\"label\":\"标记洞府试压路线\",\"risk\":6,\"effect\":\"CLUE\",\"routeTarget\":\"/cave\",\"reward\":{\"exp\":150,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}}]";
        });
        step.setOutcomeJson("{\"clue\":\"金丹照影台入口已可短暂稳定\"}");
        return step;
    }

    private EventStepTemplate corePatternCorridorStep(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9224L + index);
        step.setChainCode("CORE_PATTERN_CORRIDOR");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "余纹回响" : index == 2 ? "护纹石龛" : "残台定影");
        step.setContent("测试丹纹回廊步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"ALIGN_TALISMAN_PATTERN\",\"label\":\"以护符对齐余纹\",\"risk\":14,\"effect\":\"CLUE\",\"reward\":{\"exp\":150,\"spiritStone\":32}},{\"code\":\"COLLECT_PATTERN_INK\",\"label\":\"收取纹路墨息\",\"risk\":24,\"effect\":\"REWARD\",\"reward\":{\"exp\":165,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}}]";
            case 2 -> "[{\"code\":\"STEADY_WARD_SIGIL\",\"label\":\"稳住护纹石龛\",\"risk\":20,\"effect\":\"CLUE\",\"reward\":{\"exp\":175,\"spiritStone\":38}},{\"code\":\"PRY_CORE_LIGHT_DUST\",\"label\":\"撬取丹光残片\",\"risk\":36,\"effect\":\"REWARD\",\"reward\":{\"exp\":215,\"items\":[{\"code\":\"CORE_LIGHT_FRAGMENT\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"MARK_WARDING_ROUTE\",\"label\":\"标记定纹派遣路线\",\"risk\":4,\"effect\":\"CLUE\",\"routeTarget\":\"/long-tasks\",\"reward\":{\"exp\":190,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}},{\"code\":\"TEMPER_PATTERN_TALISMAN\",\"label\":\"温养丹纹护符\",\"risk\":18,\"effect\":\"REWARD\",\"routeTarget\":\"/professions\",\"reward\":{\"exp\":230,\"spiritStone\":58,\"items\":[{\"code\":\"CORE_PATTERN_TALISMAN\",\"quantity\":1}]}}]";
        });
        step.setOutcomeJson("{\"clue\":\"丹纹回廊已被重新标记\"}");
        return step;
    }

    private EventStepTemplate marketPatternLedgerStep(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9227L + index);
        step.setChainCode("MARKET_PATTERN_LEDGER");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "墨铺听账" : index == 2 ? "残拓核验" : "墨账交割");
        step.setContent("测试青云墨账步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"COPY_INK_PRICE\",\"label\":\"抄下潮墨价目\",\"risk\":0,\"effect\":\"CLUE\",\"reward\":{\"exp\":70,\"spiritStone\":12}},{\"code\":\"ASK_PATTERN_DEMAND\",\"label\":\"询问丹纹缺口\",\"risk\":0,\"effect\":\"CLUE\",\"reward\":{\"exp\":80}}]";
            case 2 -> "[{\"code\":\"VERIFY_RUBBING\",\"label\":\"核验丹纹残拓\",\"risk\":4,\"effect\":\"CLUE\",\"reward\":{\"exp\":90,\"spiritStone\":18}},{\"code\":\"SET_ASIDE_INK_SAMPLE\",\"label\":\"留下一份墨样\",\"risk\":6,\"effect\":\"REWARD\",\"reward\":{\"exp\":95,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"FILE_PATTERN_LEDGER\",\"label\":\"归档丹纹墨账\",\"risk\":0,\"effect\":\"MARKET\",\"routeTarget\":\"/market\",\"reward\":{\"exp\":115,\"spiritStone\":28,\"items\":[{\"code\":\"BRINE_SPIRIT_INK\",\"quantity\":1}]}},{\"code\":\"SEND_TO_TALISMAN_STALL\",\"label\":\"送去符摊试墨\",\"risk\":4,\"effect\":\"REWARD\",\"routeTarget\":\"/professions\",\"reward\":{\"exp\":125,\"spiritStone\":16}}]";
        });
        step.setOutcomeJson("{\"clue\":\"青云坊丹纹墨账已归档\"}");
        return step;
    }

    private EventStepTemplate mineSwordTrialDossierStep(int index) {
        EventStepTemplate step = new EventStepTemplate();
        step.setId(9230L + index);
        step.setChainCode("MINE_SWORD_TRIAL_DOSSIER");
        step.setStepIndex(index);
        step.setTitle(index == 1 ? "卷宗核价" : "试剑成卷");
        step.setContent("测试矿槽试剑卷宗步骤");
        step.setChoicesJson(switch (index) {
            case 1 -> "[{\"code\":\"COMPARE_ORE_LEDGER\",\"label\":\"核对黑铁矿账\",\"risk\":0,\"effect\":\"CLUE\",\"reward\":{\"exp\":95,\"spiritStone\":20}},{\"code\":\"SET_ASIDE_FRAGMENT_NOTE\",\"label\":\"留下剑片残注\",\"risk\":4,\"effect\":\"REWARD\",\"reward\":{\"exp\":110,\"items\":[{\"code\":\"RUIN_SWORD_FRAGMENT\",\"quantity\":1}]}}]";
            default -> "[{\"code\":\"FILE_TRIAL_DOSSIER\",\"label\":\"归档试剑卷宗\",\"risk\":0,\"effect\":\"MARKET\",\"routeTarget\":\"/market\",\"reward\":{\"exp\":125,\"spiritStone\":32,\"items\":[{\"code\":\"BLACK_IRON_ORE\",\"quantity\":1}]}},{\"code\":\"SEND_COPY_TO_SECT\",\"label\":\"送回宗门备份\",\"risk\":0,\"effect\":\"SECT\",\"routeTarget\":\"/sect\",\"reward\":{\"exp\":115,\"spiritStone\":24}}]";
        });
        step.setOutcomeJson("{\"clue\":\"矿槽试剑卷宗已归档\"}");
        return step;
    }

    private WorldTile ferryTile() {
        WorldTile tile = new WorldTile();
        tile.setId(9104L);
        tile.setTerrainType("water");
        tile.setSpecialLocationType("FERRY");
        tile.setResourceTagsJson("[\"水系材料\",\"灵贝\",\"行商线索\"]");
        tile.setEncounterTagsJson("[\"水泽精怪\"]");
        return tile;
    }

    private WorldTile qingyunMarketTile() {
        WorldTile tile = new WorldTile();
        tile.setId(TILE_ID);
        tile.setRiskLevel(1);
        tile.setTerrainType("town");
        tile.setSpecialLocationType("TOWN");
        tile.setResourceTagsJson("[\"交易\",\"丹纹墨价\",\"行商线索\"]");
        tile.setEncounterTagsJson("[]");
        return tile;
    }

    private WorldTile saltMistMarketTile() {
        WorldTile tile = new WorldTile();
        tile.setId(9104L);
        tile.setRiskLevel(3);
        tile.setTerrainType("plain");
        tile.setSpecialLocationType("");
        tile.setResourceTagsJson("[\"海盐灵晶\",\"低阶阵盘\",\"补给\"]");
        tile.setEncounterTagsJson("[\"走私海修\"]");
        return tile;
    }

    private WorldTile wastelandSecretTile() {
        WorldTile tile = new WorldTile();
        tile.setId(TILE_ID);
        tile.setTerrainType("wasteland");
        tile.setSpecialLocationType("SECRET_REALM");
        tile.setResourceTagsJson("[\"火系材料\",\"兽骨\"]");
        tile.setEncounterTagsJson("[\"荒原凶兽\",\"精英敌人\"]");
        return tile;
    }

    private WorldTile coreLightRuinsTile() {
        WorldTile tile = new WorldTile();
        tile.setId(TILE_ID);
        tile.setTerrainType("ruins");
        tile.setSpecialLocationType("RUINS");
        tile.setResourceTagsJson("[\"丹光碎片\",\"遗迹剑意\"]");
        tile.setEncounterTagsJson("[\"丹光照影\"]");
        return tile;
    }

    private WorldTile corePatternCorridorTile() {
        WorldTile tile = coreLightRuinsTile();
        tile.setResourceTagsJson("[\"丹纹余痕\",\"遗迹剑意\"]");
        tile.setEncounterTagsJson("[\"丹纹守影\"]");
        return tile;
    }

    private PlayerEventChain activeChain() {
        return activeChainAtStep(2);
    }

    private PlayerEventChain activeChainAtStep(int step) {
        PlayerEventChain chain = chain(CHAIN_ID, TILE_ID, "HERB_FIELD_CLUE");
        chain.setCurrentStep(step);
        return chain;
    }

    private PlayerEventChain chain(Long id, Long tileId, String chainCode) {
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(id);
        chain.setPlayerId(PLAYER_ID);
        chain.setNodeId(15003L);
        chain.setTileId(tileId);
        chain.setChainCode(chainCode);
        chain.setCurrentStep(1);
        chain.setStatus("ACTIVE");
        chain.setStateJson("{}");
        chain.setDiscoveredCluesJson("[]");
        chain.setExpiresAt(LocalDateTime.now().plusHours(1));
        return chain;
    }
}
