package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.npc.entity.NpcTemplate;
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
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SecretRealmServiceTest {
    private static final long PLAYER_ID = 1L;
    private static final long NODE_ID = 9001L;
    private static final long RUN_ID = 930101L;

    private SecretRealmTemplateMapper templateMapper;
    private PlayerSecretRunMapper runMapper;
    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private MapNodeMapper mapNodeMapper;
    private RewardRuleGrantService rewardRuleGrantService;
    private CostRuleConsumeService costRuleConsumeService;
    private GoalService goalService;
    private WorldService worldService;
    private WorldMapService worldMapService;
    private BattleService battleService;
    private PlayerExplorationStateMapper explorationStateMapper;
    private SecretRealmService service;

    @BeforeEach
    void setUp() {
        templateMapper = mock(SecretRealmTemplateMapper.class);
        runMapper = mock(PlayerSecretRunMapper.class);
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        PlayerPositionMapper positionMapper = mock(PlayerPositionMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        rewardRuleGrantService = mock(RewardRuleGrantService.class);
        costRuleConsumeService = mock(CostRuleConsumeService.class);
        goalService = mock(GoalService.class);
        worldService = mock(WorldService.class);
        worldMapService = mock(WorldMapService.class);
        battleService = mock(BattleService.class);
        explorationStateMapper = mock(PlayerExplorationStateMapper.class);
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
                worldMapService,
                battleService,
                new ExplorationAttemptService(explorationStateMapper, GameConfigStub.create()),
                objectMapper,
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class),
                new SecretRealmEntranceMatcher(objectMapper)
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(positionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(herbNode());
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(runMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(runMapper.insert(any(PlayerSecretRun.class))).thenReturn(1);
        when(runMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(explorationStateMapper.selectById(PLAYER_ID)).thenReturn(explorationState());
        when(explorationStateMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(rewardRuleGrantService.grantSecretRealmStep(any(), any(), anyInt())).thenReturn(emptyReward());
        when(rewardRuleGrantService.grantSecretRealmFirstClear(any(), any())).thenReturn(emptyReward());
        when(costRuleConsumeService.consumeSecretRealmEntry(any(), any())).thenReturn(new CostConsumeSummary(List.of()));
    }

    @Test
    void startMatchesCurrentNodeAndSpendsEntryCost() {
        when(costRuleConsumeService.consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class)))
                .thenReturn(new CostConsumeSummary(List.of("消耗灵石 12")));

        SecretRealmResponse response = service.start(PLAYER_ID, null);

        assertThat(response.realmCode()).isEqualTo("HERB_GARDEN_REALM");
        assertThat(response.nodeId()).isEqualTo(NODE_ID);
        assertThat(response.entranceText()).contains("灵草圃");
        assertThat(response.canContinue()).isTrue();
        assertThat(response.messages()).contains("消耗灵石 12");
        verify(costRuleConsumeService).consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class));
        verify(explorationStateMapper).update(isNull(), any(UpdateWrapper.class));
        verify(runMapper).insert(any(PlayerSecretRun.class));
    }

    @Test
    void startMatchesMineRealmAndUsesMineEntranceText() {
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(mineNode());
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template(), mineTemplate()));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineTemplate());
        when(costRuleConsumeService.consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class)))
                .thenReturn(new CostConsumeSummary(List.of("消耗灵石 20")));

        SecretRealmResponse response = service.start(PLAYER_ID, null);

        assertThat(response.realmCode()).isEqualTo("MINE_HEART_REALM");
        assertThat(response.entranceText()).contains("山岭", "灵矿脉");
        assertThat(response.messages()).contains("消耗灵石 20");
        verify(costRuleConsumeService).consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class));
    }

    @Test
    void startRejectsFoundationSecretRealmForQiRefiningPlayer() {
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(wastelandNode());
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(flameTemplate());
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);

        assertThatThrownBy(() -> service.start(PLAYER_ID, "FLAME_BONE_CRYPT"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("境界不足，暂不能进入该秘境");
    }

    @Test
    void startRejectsWhenReadyToClaimRunExists() {
        when(runMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        assertThatThrownBy(() -> service.start(PLAYER_ID, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已有进行中的秘境");
    }

    @Test
    void startMatchesAshVaultAtWastelandSecretEntrance() {
        Player foundationPlayer = player();
        foundationPlayer.setRealm("FOUNDATION");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(foundationPlayer);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(wastelandSecretNode());
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(ashVaultTemplate());
        when(costRuleConsumeService.consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class)))
                .thenReturn(new CostConsumeSummary(List.of("消耗灵石 42")));

        SecretRealmResponse response = service.start(PLAYER_ID, "ASH_REFINING_VAULT");

        assertThat(response.realmCode()).isEqualTo("ASH_REFINING_VAULT");
        assertThat(response.entranceText()).contains("炎荒地");
        assertThat(response.messages()).contains("消耗灵石 42");
        verify(costRuleConsumeService).consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class));
    }

    @Test
    void startMatchesCoreLightDaisForGoldenCoreAtRuins() {
        Player goldenCorePlayer = player();
        goldenCorePlayer.setRealm("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(goldenCorePlayer);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(ruinsNode());
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(coreLightTemplate());
        when(costRuleConsumeService.consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class)))
                .thenReturn(new CostConsumeSummary(List.of("消耗灵石 68")));

        SecretRealmResponse response = service.start(PLAYER_ID, "CORE_LIGHT_DAIS");

        assertThat(response.realmCode()).isEqualTo("CORE_LIGHT_DAIS");
        assertThat(response.realmName()).isEqualTo("金丹照影台");
        assertThat(response.entranceText()).contains("古遗迹", "遗迹");
        assertThat(response.messages()).contains("消耗灵石 68");
        verify(costRuleConsumeService).consumeSecretRealmEntry(eq(PLAYER_ID), any(SecretRealmTemplate.class));
    }

    @Test
    void startRejectsGenericLowRealmSecretRealmAtHighRiskNonSecretNode() {
        Player goldenCorePlayer = player();
        goldenCorePlayer.setRealm("GOLDEN_CORE");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(goldenCorePlayer);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(mapNodeMapper.selectById(NODE_ID)).thenReturn(stormlightGateNode());
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(qingxiWaterTemplate()));

        assertThatThrownBy(() -> service.start(PLAYER_ID, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("当前地标暂无可进入秘境");
    }

    @Test
    void advanceFinishesRunWhenFinalStepReached() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(nonBattleFinalTemplate());
        clearInvocations(explorationStateMapper);

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.status()).isEqualTo("READY_TO_CLAIM");
        assertThat(response.currentStep()).isEqualTo(3);
        assertThat(response.canClaim()).isTrue();
        assertThat(response.messages()).contains("秘境已贯通，可结算首通与最终奖励");
        verify(rewardRuleGrantService).grantSecretRealmStep(eq(PLAYER_ID), any(SecretRealmTemplate.class), eq(3));
        verify(explorationStateMapper, never()).update(isNull(), any(UpdateWrapper.class));
        verify(goalService).recordAction(eq(PLAYER_ID), eq("SECRET_REALM"), eq(1), any());
    }

    @Test
    void advanceBattleStepCreatesBattleRoomAndWaitsForResult() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        when(worldMapService.scaledNpcTemplate(anyLong(), any(MapNode.class))).thenReturn(scaledGuardian());
        when(battleService.startNpcBattle(eq(PLAYER_ID), any(NpcTemplate.class), eq("SECRET_REALM"), anyString(), anyString()))
                .thenReturn(battleRoom());
        clearInvocations(explorationStateMapper);

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.status()).isEqualTo("WAITING_BATTLE");
        assertThat(response.pendingStep()).isEqualTo(3);
        assertThat(response.battleRoomId()).isEqualTo("battle-room-1");
        assertThat(response.canContinue()).isFalse();
        assertThat(response.messages()).contains("已开启真实战斗房间，胜利后继续推进秘境。");
        verify(explorationStateMapper, never()).update(isNull(), any(UpdateWrapper.class));
        verify(battleService).startNpcBattle(eq(PLAYER_ID), any(NpcTemplate.class), eq("SECRET_REALM"), anyString(), anyString());
    }

    @Test
    void advanceBattleStepDiscardsBattleRoomWhenRunUpdateFails() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));
        when(worldMapService.scaledNpcTemplate(anyLong(), any(MapNode.class))).thenReturn(scaledGuardian());
        when(battleService.startNpcBattle(eq(PLAYER_ID), any(NpcTemplate.class), eq("SECRET_REALM"), anyString(), anyString()))
                .thenReturn(battleRoom());
        when(runMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(0);

        assertThatThrownBy(() -> service.advance(PLAYER_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("秘境状态已变化，请重试");

        verify(battleService).discardStartedBattle(PLAYER_ID, "battle-room-1");
    }

    @Test
    void claimGrantsFirstClearAndWritesChronicle() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(3, "READY_TO_CLAIM"));
        when(rewardRuleGrantService.grantSecretRealmFirstClear(eq(PLAYER_ID), any(SecretRealmTemplate.class)))
                .thenReturn(new RewardSummary(120, 0, List.of(), List.of("获得修为 120")));

        SecretRealmResponse response = service.claim(PLAYER_ID);

        assertThat(response.status()).isEqualTo("CLAIMED");
        assertThat(response.canClaim()).isFalse();
        assertThat(response.messages()).contains("获得修为 120", "秘境结算完成：灵圃小境");
        verify(rewardRuleGrantService).grantSecretRealmFirstClear(eq(PLAYER_ID), any(SecretRealmTemplate.class));
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("SECRET_REALM_CLEAR"), eq("通关灵圃小境"), any(), any());
    }

    private RewardSummary emptyReward() {
        return new RewardSummary(0L, 0L, List.of(), List.of());
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setCultivationStatus("IDLE");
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

    private MapNode herbNode() {
        return node("灵草圃", "HERB_FIELD");
    }

    private MapNode mineNode() {
        return node("山岭灵矿脉", "MINE");
    }

    private MapNode wastelandNode() {
        return node("炎荒地", "WASTELAND");
    }

    private MapNode wastelandSecretNode() {
        return node("炎荒地", "VOLCANO");
    }

    private MapNode ruinsNode() {
        return node("古遗迹", "RUINS");
    }

    private MapNode stormlightGateNode() {
        MapNode node = node("风雷天门", "FERRY");
        node.setDangerLevel(10);
        node.setCapabilities(2);
        return node;
    }

    private MapNode node(String name, String nodeType) {
        MapNode node = new MapNode();
        node.setId(NODE_ID);
        node.setName(name);
        node.setNodeType(nodeType);
        node.setDangerLevel(3);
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
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\",\"reward\":{\"exp\":35}},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\",\"reward\":{\"exp\":45}},{\"step\":3,\"type\":\"BOSS\",\"title\":\"药圃灵傀\",\"reward\":{\"exp\":80}}]");
        template.setEnabled(1);
        return template;
    }

    private SecretRealmTemplate nonBattleFinalTemplate() {
        SecretRealmTemplate template = template();
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\",\"reward\":{\"exp\":35}},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\",\"reward\":{\"exp\":45}},{\"step\":3,\"type\":\"GATHER\",\"title\":\"采尽灵圃\",\"reward\":{\"exp\":80}}]");
        return template;
    }

    private SecretRealmTemplate mineTemplate() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9303L);
        template.setCode("MINE_HEART_REALM");
        template.setName("灵矿心窟");
        template.setMinRealm("QI_REFINING");
        template.setEntranceRuleJson("{\"specialLocation\":\"MINE\",\"terrain\":\"mountain\"}");
        template.setStepCount(3);
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"听矿辨脉\",\"reward\":{\"exp\":50}}]");
        template.setEnabled(1);
        return template;
    }

    private SecretRealmTemplate flameTemplate() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9305L);
        template.setCode("FLAME_BONE_CRYPT");
        template.setName("炎骨窟");
        template.setMinRealm("FOUNDATION");
        template.setEntranceRuleJson("{\"terrain\":\"wasteland\"}");
        template.setStepCount(4);
        template.setDropTableJson("[{\"step\":1,\"type\":\"TRAP\",\"title\":\"踏入热砂\",\"reward\":{\"exp\":70}}]");
        template.setEnabled(1);
        return template;
    }

    private SecretRealmTemplate ashVaultTemplate() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9306L);
        template.setCode("ASH_REFINING_VAULT");
        template.setName("灰烬熔窟");
        template.setMinRealm("FOUNDATION");
        template.setEntranceRuleJson("{\"specialLocation\":\"SECRET_REALM\",\"terrain\":\"wasteland\"}");
        template.setStepCount(4);
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"拾灰辨脉\",\"reward\":{\"exp\":95}}]");
        template.setEnabled(1);
        return template;
    }

    private SecretRealmTemplate coreLightTemplate() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9307L);
        template.setCode("CORE_LIGHT_DAIS");
        template.setName("金丹照影台");
        template.setMinRealm("GOLDEN_CORE");
        template.setEntranceRuleJson("{\"specialLocation\":\"RUINS\",\"terrain\":\"ruins\"}");
        template.setStepCount(4);
        template.setDropTableJson("[{\"step\":1,\"type\":\"EVENT\",\"title\":\"照见丹影\",\"reward\":{\"exp\":150}}]");
        template.setEnabled(1);
        return template;
    }

    private SecretRealmTemplate qingxiWaterTemplate() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9304L);
        template.setCode("QINGXI_WATER_REALM");
        template.setName("清溪水府");
        template.setMinRealm("QI_REFINING");
        template.setEntranceRuleJson("{\"terrain\":\"water\"}");
        template.setStepCount(3);
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"听潮入府\",\"reward\":{\"exp\":42}},"
                + "{\"step\":2,\"type\":\"EVENT\",\"title\":\"避开暗流\",\"reward\":{\"exp\":58}},"
                + "{\"step\":3,\"type\":\"BOSS\",\"title\":\"礁壳水影\",\"reward\":{\"exp\":92}}]");
        template.setBossNpcTemplateId(3006L);
        template.setEnabled(1);
        return template;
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

    private NpcTemplate scaledGuardian() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3002L);
        npc.setName("守关将");
        npc.setNpcType("GUARDIAN");
        npc.setRealm("GOLDEN_CORE");
        npc.setRealmLevel(5);
        npc.setMaxHp(688);
        npc.setMaxMp(220);
        npc.setAttack(70);
        npc.setDefense(46);
        return npc;
    }

    private BattleRoom battleRoom() {
        return BattleRoom.singleUnit(
                "battle-room-1",
                0,
                PLAYER_ID,
                3002L,
                null,
                false,
                false,
                null,
                "",
                null,
                "",
                "SECRET_REALM",
                RUN_ID + ":3",
                "灵圃小境·药圃灵傀",
                "ACTIVE",
                1,
                Instant.now().plusSeconds(30),
                null,
                null,
                List.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                null,
                null,
                null,
                List.of()
        );
    }
}
