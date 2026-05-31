package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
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
    private EventChainService service;

    @BeforeEach
    void setUp() {
        chainTemplateMapper = mock(EventChainTemplateMapper.class);
        stepTemplateMapper = mock(EventStepTemplateMapper.class);
        playerEventChainMapper = mock(PlayerEventChainMapper.class);
        PlayerPositionMapper playerPositionMapper = mock(PlayerPositionMapper.class);
        WorldTileMapper worldTileMapper = mock(WorldTileMapper.class);
        playerService = mock(PlayerService.class);
        rewardService = mock(RewardService.class);
        goalService = mock(GoalService.class);
        playerIntelService = mock(PlayerIntelService.class);
        service = new EventChainService(
                chainTemplateMapper,
                stepTemplateMapper,
                playerEventChainMapper,
                playerPositionMapper,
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
        EventChainResponse response = service.start(PLAYER_ID, null, null);

        assertThat(response.chainCode()).isEqualTo("HERB_FIELD_CLUE");
        assertThat(response.tileId()).isEqualTo(TILE_ID);
        assertThat(response.currentStep()).isEqualTo(1);
        assertThat(response.choices()).extracting("code").contains("TRACE_SCENT");
        verify(playerEventChainMapper).insert(any(PlayerEventChain.class));
        verify(playerIntelService).record(any(), any(), any(), any(), any(), any(java.util.Map.class), any(), any());
    }

    @Test
    void chooseSecondStepAdvancesThreeStepChain() {
        when(stepTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(step(2));

        EventChainResponse response = service.choose(PLAYER_ID, CHAIN_ID, "GATHER_BATCH", 2);

        assertThat(response.status()).isEqualTo("ACTIVE");
        assertThat(response.currentStep()).isEqualTo(3);
        assertThat(response.messages()).contains("获得修为 40");
        verify(goalService).recordAction(PLAYER_ID, "EXPLORE", 1, "{\"chainCode\":\"HERB_FIELD_CLUE\",\"chainName\":\"灵草圃线索\",\"tileId\":9001,\"step\":2,\"choice\":\"GATHER_BATCH\",\"effect\":\"REWARD\",\"status\":\"ACTIVE\"}");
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
        return position;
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

    private PlayerEventChain activeChain() {
        return activeChainAtStep(2);
    }

    private PlayerEventChain activeChainAtStep(int step) {
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(CHAIN_ID);
        chain.setPlayerId(PLAYER_ID);
        chain.setTileId(TILE_ID);
        chain.setChainCode("HERB_FIELD_CLUE");
        chain.setCurrentStep(step);
        chain.setStatus("ACTIVE");
        chain.setStateJson("{}");
        chain.setDiscoveredCluesJson("[]");
        chain.setExpiresAt(LocalDateTime.now().plusHours(1));
        return chain;
    }
}
