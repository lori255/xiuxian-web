package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cost.model.CostConsumeSummary;
import com.xiuxian.game.cost.service.CostRuleConsumeService;
import com.xiuxian.game.exploration.dto.SecretRealmResponse;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.entity.PlayerSecretRun;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.exploration.mapper.PlayerSecretRunMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SecretRealmServiceCostRuleTest {

    private static final long PLAYER_ID = 1L;
    private static final long NODE_ID = 9001L;

    private PlayerMapper playerMapper;
    private PlayerExplorationStateMapper explorationStateMapper;
    private PlayerSecretRunMapper runMapper;
    private CostRuleConsumeService costRuleConsumeService;
    private SecretRealmService service;

    @BeforeEach
    void setUp() {
        SecretRealmTemplateMapper templateMapper = mock(SecretRealmTemplateMapper.class);
        runMapper = mock(PlayerSecretRunMapper.class);
        PlayerService playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        PlayerPositionMapper positionMapper = mock(PlayerPositionMapper.class);
        MapNodeMapper mapNodeMapper = mock(MapNodeMapper.class);
        explorationStateMapper = mock(PlayerExplorationStateMapper.class);
        costRuleConsumeService = mock(CostRuleConsumeService.class);
        ObjectMapper objectMapper = new ObjectMapper();
        service = new SecretRealmService(
                templateMapper,
                runMapper,
                playerService,
                playerMapper,
                positionMapper,
                mapNodeMapper,
                mock(RewardRuleGrantService.class),
                costRuleConsumeService,
                mock(GoalService.class),
                mock(WorldService.class),
                mock(WorldMapService.class),
                mock(com.xiuxian.game.battle.service.BattleService.class),
                new ExplorationAttemptService(explorationStateMapper, GameConfigStub.create()),
                objectMapper,
                mock(RealtimeEventService.class),
                new SecretRealmEntranceMatcher(objectMapper)
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(positionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(node());
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(runMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(runMapper.insert(any(PlayerSecretRun.class))).thenReturn(1);
        when(explorationStateMapper.selectById(PLAYER_ID)).thenReturn(explorationState());
        when(explorationStateMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
    }

    @Test
    void startConsumesEntryCostThroughCostRule() {
        when(costRuleConsumeService.consumeSecretRealmEntry(PLAYER_ID, template()))
                .thenReturn(new CostConsumeSummary(List.of("消耗灵石 12")));

        SecretRealmResponse response = service.start(PLAYER_ID, null);

        assertThat(response.messages()).contains("消耗灵石 12");
        verify(costRuleConsumeService).consumeSecretRealmEntry(PLAYER_ID, template());
        verify(playerMapper, never()).spendSpiritStone(eq(PLAYER_ID), anyLong());
        verify(explorationStateMapper).update(isNull(), any(UpdateWrapper.class));
        verify(runMapper).insert(any(PlayerSecretRun.class));
    }

    @Test
    void startWithoutCostRuleStartsAtZeroCost() {
        when(costRuleConsumeService.consumeSecretRealmEntry(PLAYER_ID, template()))
                .thenReturn(new CostConsumeSummary(List.of()));

        SecretRealmResponse response = service.start(PLAYER_ID, null);

        assertThat(response.messages()).noneMatch(message -> message.contains("消耗灵石"));
        assertThat(response.messages()).contains("从灵草圃进入秘境：灵圃小境");
        verify(costRuleConsumeService).consumeSecretRealmEntry(PLAYER_ID, template());
        verify(playerMapper, never()).spendSpiritStone(eq(PLAYER_ID), anyLong());
        verify(explorationStateMapper).update(isNull(), any(UpdateWrapper.class));
        verify(runMapper).insert(any(PlayerSecretRun.class));
    }

    @Test
    void startDoesNotConsumeAttemptOrCreateRunWhenCostRuleSpendFails() {
        when(costRuleConsumeService.consumeSecretRealmEntry(PLAYER_ID, template()))
                .thenThrow(new BusinessException("灵石不足，无法进入秘境"));

        assertThatThrownBy(() -> service.start(PLAYER_ID, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("灵石不足，无法进入秘境");

        verify(explorationStateMapper, never()).update(isNull(), any(UpdateWrapper.class));
        verify(runMapper, never()).insert(any(PlayerSecretRun.class));
        verify(playerMapper, never()).spendSpiritStone(eq(PLAYER_ID), anyLong());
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
        position.setCurrentNodeId(NODE_ID);
        return position;
    }

    private PlayerExplorationState explorationState() {
        PlayerExplorationState state = new PlayerExplorationState();
        state.setPlayerId(PLAYER_ID);
        state.setStateDate(LocalDate.now());
        state.setDailyLimit(5);
        state.setUsedCount(0);
        return state;
    }

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(NODE_ID);
        node.setName("灵草圃");
        node.setNodeType("HERB_FIELD");
        node.setCapabilities(7);
        return node;
    }

    private SecretRealmTemplate template() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9301L);
        template.setCode("HERB_GARDEN_REALM");
        template.setName("灵圃小境");
        template.setMinRealm("QI_REFINING");
        template.setEntranceRuleJson("{\"specialLocation\":\"HERB_FIELD\",\"terrain\":\"forest\"}");
        template.setStepCount(3);
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\",\"reward\":{\"exp\":35}}]");
        template.setEnabled(1);
        return template;
    }
}
