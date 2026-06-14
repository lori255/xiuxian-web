package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.event.SecretRealmBattleFinishedEvent;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.cost.service.CostRuleConsumeService;
import com.xiuxian.game.exploration.dto.SecretRealmResponse;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.entity.PlayerSecretRun;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.exploration.mapper.PlayerSecretRunMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SecretRealmServiceRewardRuleTest {

    private static final long PLAYER_ID = 1L;
    private static final long RUN_ID = 930101L;
    private static final long NODE_ID = 9001L;

    private SecretRealmTemplateMapper templateMapper;
    private PlayerSecretRunMapper runMapper;
    private MapNodeMapper mapNodeMapper;
    private RewardRuleGrantService rewardRuleGrantService;
    private SecretRealmService service;

    @BeforeEach
    void setUp() {
        templateMapper = mock(SecretRealmTemplateMapper.class);
        runMapper = mock(PlayerSecretRunMapper.class);
        PlayerService playerService = mock(PlayerService.class);
        PlayerMapper playerMapper = mock(PlayerMapper.class);
        PlayerPositionMapper positionMapper = mock(PlayerPositionMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        GoalService goalService = mock(GoalService.class);
        WorldService worldService = mock(WorldService.class);
        BattleService battleService = mock(BattleService.class);
        PlayerExplorationStateMapper explorationStateMapper = mock(PlayerExplorationStateMapper.class);
        rewardRuleGrantService = mock(RewardRuleGrantService.class);
        CostRuleConsumeService costRuleConsumeService = mock(CostRuleConsumeService.class);
        ObjectMapper objectMapper = new ObjectMapper();
        service = new SecretRealmService(
                templateMapper,
                runMapper,
                playerService,
                playerMapper,
                positionMapper,
                mapNodeMapper,
                rewardRuleGrantService,
                costRuleConsumeService,
                goalService,
                worldService,
                mock(WorldMapService.class),
                battleService,
                new ExplorationAttemptService(explorationStateMapper, GameConfigStub.create()),
                objectMapper,
                mock(RealtimeEventService.class),
                new SecretRealmEntranceMatcher(objectMapper)
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(node());
        when(runMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(runMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(explorationStateMapper.selectById(PLAYER_ID)).thenReturn(explorationState());
        when(rewardRuleGrantService.grantSecretRealmStep(any(), any(), anyInt())).thenReturn(emptyReward());
        when(rewardRuleGrantService.grantSecretRealmFirstClear(any(), any())).thenReturn(emptyReward());
    }

    @Test
    void advanceGrantsStepRewardThroughRewardRule() {
        RewardSummary ruleSummary = new RewardSummary(80, 12, List.of("灵草 x1"), List.of("新链路奖励"));
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(nonBattleFinalTemplate());
        when(rewardRuleGrantService.grantSecretRealmStep(PLAYER_ID, nonBattleFinalTemplate(), 3)).thenReturn(ruleSummary);

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.status()).isEqualTo("READY_TO_CLAIM");
        assertThat(response.messages()).contains("新链路奖励");
        verify(rewardRuleGrantService).grantSecretRealmStep(PLAYER_ID, nonBattleFinalTemplate(), 3);
    }

    @Test
    void advanceWithoutStepRewardRuleAddsNoRewardMessages() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(nonBattleFinalTemplate());
        when(rewardRuleGrantService.grantSecretRealmStep(PLAYER_ID, nonBattleFinalTemplate(), 3)).thenReturn(emptyReward());

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.status()).isEqualTo("READY_TO_CLAIM");
        assertThat(response.messages()).containsExactly("秘境已贯通，可结算首通与最终奖励");
        verify(rewardRuleGrantService).grantSecretRealmStep(PLAYER_ID, nonBattleFinalTemplate(), 3);
    }

    @Test
    void advanceGrantsStepRewardWhenStepStructureHasNoLegacyRewardJson() {
        RewardSummary ruleSummary = new RewardSummary(80, 12, List.of("灵草 x1"), List.of("结构化步骤奖励"));
        SecretRealmTemplate template = nonBattleStructureOnlyTemplate();
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template);
        when(rewardRuleGrantService.grantSecretRealmStep(PLAYER_ID, template, 3)).thenReturn(ruleSummary);

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.messages()).contains("结构化步骤奖励");
        verify(rewardRuleGrantService).grantSecretRealmStep(PLAYER_ID, template, 3);
    }

    @Test
    void battleCompletionGrantsStepRewardThroughRewardRule() {
        PlayerSecretRun run = activeRun(2, "WAITING_BATTLE");
        run.setPendingStep(3);
        run.setBattleRoomId("battle-room-1");
        RewardSummary ruleSummary = new RewardSummary(80, 0, List.of(), List.of("战斗新链路奖励"));
        when(runMapper.selectById(RUN_ID)).thenReturn(run);
        when(rewardRuleGrantService.grantSecretRealmStep(PLAYER_ID, template(), 3)).thenReturn(ruleSummary);

        service.onSecretRealmBattleFinished(new SecretRealmBattleFinishedEvent(PLAYER_ID, RUN_ID + ":3", "battle-room-1", true));

        verify(rewardRuleGrantService).grantSecretRealmStep(PLAYER_ID, template(), 3);
    }

    @Test
    void bossBattleCompletionGrantsStepRewardWhenStepStructureHasNoLegacyRewardJson() {
        PlayerSecretRun run = activeRun(2, "WAITING_BATTLE");
        SecretRealmTemplate template = bossStructureOnlyTemplate();
        run.setPendingStep(3);
        run.setBattleRoomId("battle-room-1");
        RewardSummary ruleSummary = new RewardSummary(80, 0, List.of(), List.of("Boss结构化步骤奖励"));
        when(runMapper.selectById(RUN_ID)).thenReturn(run);
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template);
        when(rewardRuleGrantService.grantSecretRealmStep(PLAYER_ID, template, 3)).thenReturn(ruleSummary);

        service.onSecretRealmBattleFinished(new SecretRealmBattleFinishedEvent(PLAYER_ID, RUN_ID + ":3", "battle-room-1", true));

        verify(rewardRuleGrantService).grantSecretRealmStep(PLAYER_ID, template, 3);
    }

    @Test
    void claimGrantsFirstClearRewardThroughRewardRule() {
        RewardSummary ruleSummary = new RewardSummary(120, 0, List.of(), List.of("首通新链路奖励"));
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(3, "READY_TO_CLAIM"));
        when(rewardRuleGrantService.grantSecretRealmFirstClear(PLAYER_ID, template())).thenReturn(ruleSummary);

        SecretRealmResponse response = service.claim(PLAYER_ID);

        assertThat(response.status()).isEqualTo("CLAIMED");
        assertThat(response.messages()).contains("首通新链路奖励");
        verify(rewardRuleGrantService).grantSecretRealmFirstClear(PLAYER_ID, template());
        verify(rewardRuleGrantService, never()).grantSecretRealmStep(any(), any(), anyInt());
    }

    @Test
    void claimWithoutFirstClearRewardRuleStillCompletes() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(3, "READY_TO_CLAIM"));
        when(rewardRuleGrantService.grantSecretRealmFirstClear(PLAYER_ID, template())).thenReturn(emptyReward());

        SecretRealmResponse response = service.claim(PLAYER_ID);

        assertThat(response.status()).isEqualTo("CLAIMED");
        assertThat(response.messages()).contains("秘境结算完成：灵圃小境");
        assertThat(response.messages()).noneMatch(message -> message.contains("奖励"));
        verify(rewardRuleGrantService).grantSecretRealmFirstClear(PLAYER_ID, template());
        verify(rewardRuleGrantService, never()).grantSecretRealmStep(any(), any(), anyInt());
    }

    @Test
    void nonFirstClearClaimDoesNotGrantFirstClearReward() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(3, "READY_TO_CLAIM"));
        when(runMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        SecretRealmResponse response = service.claim(PLAYER_ID);

        assertThat(response.status()).isEqualTo("CLAIMED");
        verify(rewardRuleGrantService, never()).grantSecretRealmFirstClear(any(), any());
        verify(rewardRuleGrantService, never()).grantSecretRealmStep(any(), any(), anyInt());
    }

    private RewardSummary emptyReward() {
        return new RewardSummary(0L, 0L, List.of(), List.of());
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

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(NODE_ID);
        node.setName("灵草圃");
        node.setNodeType("HERB_FIELD");
        return node;
    }

    private PlayerSecretRun activeRun(int step, String status) {
        PlayerSecretRun run = new PlayerSecretRun();
        run.setId(RUN_ID);
        run.setPlayerId(PLAYER_ID);
        run.setRealmCode("HERB_GARDEN_REALM");
        run.setNodeId(NODE_ID);
        run.setCurrentStep(step);
        run.setStatus(status);
        run.setRewardsJson("[]");
        run.setExpiresAt(LocalDateTime.now().plusHours(1));
        return run;
    }

    private SecretRealmTemplate template() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9301L);
        template.setCode("HERB_GARDEN_REALM");
        template.setName("灵圃小境");
        template.setMinRealm("QI_REFINING");
        template.setStepCount(3);
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\",\"reward\":{\"exp\":35}},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\",\"reward\":{\"exp\":45}},{\"step\":3,\"type\":\"BOSS\",\"title\":\"药圃灵傀\",\"reward\":{\"exp\":80}}]");
        template.setEnabled(1);
        return template;
    }

    private SecretRealmTemplate nonBattleFinalTemplate() {
        SecretRealmTemplate template = template();
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\",\"reward\":{\"exp\":35}},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\",\"reward\":{\"exp\":45}},{\"step\":3,\"type\":\"GATHER\",\"title\":\"采尽灵圃\",\"reward\":{\"exp\":80,\"spiritStone\":12}}]");
        return template;
    }

    private SecretRealmTemplate nonBattleStructureOnlyTemplate() {
        SecretRealmTemplate template = template();
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\"},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\"},{\"step\":3,\"type\":\"GATHER\",\"title\":\"采尽灵圃\"}]");
        return template;
    }

    private SecretRealmTemplate bossStructureOnlyTemplate() {
        SecretRealmTemplate template = template();
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\"},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\"},{\"step\":3,\"type\":\"BOSS\",\"title\":\"药圃灵傀\"}]");
        return template;
    }
}
