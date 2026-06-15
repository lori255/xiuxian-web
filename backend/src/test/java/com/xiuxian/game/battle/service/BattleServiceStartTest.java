package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.dto.BattlePrepareResponse;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.mapper.BattleRoomStateMapper;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleFollowUpAction;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleSupply;
import com.xiuxian.game.chat.service.ChatPresenceService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcDecisionService;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
import com.xiuxian.game.tower.service.TowerEncounterService;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class BattleServiceStartTest {

    private static final long PLAYER_ID = 1L;
    private static final long NPC_ID = 3001L;

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private NpcService npcService;
    private NpcDecisionService npcDecisionService;
    private PlayerEquipmentMapper playerEquipmentMapper;
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerSkillMapper playerSkillMapper;
    private SkillMapper skillMapper;
    private SkillEffectMapper skillEffectMapper;
    private BattleRecordMapper battleRecordMapper;
    private BattleRoomStateMapper battleRoomStateMapper;
    private BattleRewardResolver battleRewardResolver;
    private GoalService goalService;
    private RankingService rankingService;
    private WorldService worldService;
    private WorldMapService worldMapService;
    private TowerEncounterService towerEncounterService;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private SimpMessagingTemplate messagingTemplate;
    private BattleService battleService;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        npcService = mock(NpcService.class);
        npcDecisionService = mock(NpcDecisionService.class);
        playerEquipmentMapper = mock(PlayerEquipmentMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerSkillMapper = mock(PlayerSkillMapper.class);
        skillMapper = mock(SkillMapper.class);
        skillEffectMapper = mock(SkillEffectMapper.class);
        battleRecordMapper = mock(BattleRecordMapper.class);
        battleRoomStateMapper = mock(BattleRoomStateMapper.class);
        battleRewardResolver = mock(BattleRewardResolver.class);
        goalService = mock(GoalService.class);
        rankingService = mock(RankingService.class);
        worldService = mock(WorldService.class);
        worldMapService = mock(WorldMapService.class);
        towerEncounterService = mock(TowerEncounterService.class);
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(120, 120, 80, 80, 18, 8, 236));
        when(npcService.requireTemplate(NPC_ID)).thenReturn(npc());
        when(playerMapper.updateBattleVitals(eq(PLAYER_ID), any(Integer.class), any(Integer.class))).thenReturn(1);
        when(playerSkillMapper.selectList(any())).thenReturn(List.of());

        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        battleService = new BattleService(
                playerService,
                playerMapper,
                playerEquipmentMapper,
                playerItemMapper,
                itemTemplateMapper,
                playerSkillMapper,
                skillMapper,
                skillEffectMapper,
                npcService,
                npcDecisionService,
                mock(com.xiuxian.game.npc.mapper.NpcSkillMapper.class),
                battleRecordMapper,
                battleRoomStateMapper,
                battleRewardResolver,
                goalService,
                rankingService,
                worldService,
                worldMapService,
                mock(com.xiuxian.game.worldboss.service.WorldBossService.class),
                mock(ChatPresenceService.class),
                mock(RealtimeEventService.class),
                mock(SkyPhenomenonService.class),
                towerEncounterService,
                mock(org.springframework.context.ApplicationEventPublisher.class),
                redisTemplate,
                messagingTemplate,
                objectMapper,
                GameConfigStub.create(),
                battleRealmServiceStub(),
                30,
                30
        );
    }

    @Test
    void startNpcBattleReservesActiveBattleSlot() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);

        BattleRoom room = battleService.startNpcBattle(PLAYER_ID, new StartNpcBattleRequest(NPC_ID));

        assertThat(room.status()).isEqualTo("ACTIVE");
        verify(valueOperations).set(eq("battle:" + room.roomId()), contains(room.roomId()), any(Duration.class));
        verify(valueOperations).setIfAbsent(eq("battle:active:" + PLAYER_ID), eq(room.roomId()), any(Duration.class));
        verify(messagingTemplate).convertAndSendToUser(
                String.valueOf(PLAYER_ID),
                "/queue/battle/" + room.roomId(),
                room
        );
    }

    @Test
    void startNpcBattleSupportsGoldenCoreShadeTemplate() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);
        when(npcService.requireTemplate(3013L)).thenReturn(coreLightShade());

        BattleRoom room = battleService.startNpcBattle(PLAYER_ID, new StartNpcBattleRequest(3013L));

        assertThat(room.npcTemplateId()).isEqualTo(3013L);
        assertThat(room.npc().name()).isEqualTo("丹光照影");
        assertThat(room.npc().realm()).isEqualTo("GOLDEN_CORE");
        assertThat(room.npc().maxHp()).isEqualTo(520);
    }

    @Test
    void startNpcBattleSupportsCorePatternWardenTemplate() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);
        when(npcService.requireTemplate(3014L)).thenReturn(corePatternWarden());

        BattleRoom room = battleService.startNpcBattle(PLAYER_ID, new StartNpcBattleRequest(3014L));

        assertThat(room.npcTemplateId()).isEqualTo(3014L);
        assertThat(room.npc().name()).isEqualTo("丹纹守影");
        assertThat(room.npc().realm()).isEqualTo("GOLDEN_CORE");
        assertThat(room.npc().maxHp()).isEqualTo(560);
        assertThat(room.npc().defense()).isEqualTo(38);
    }


    @Test
    void startNpcBattleConsumesSelectedRetreatTalismanIntoRoomSnapshot() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);
        when(itemTemplateMapper.selectOne(any())).thenReturn(retreatTalisman());
        when(playerItemMapper.selectOne(any())).thenReturn(playerTalisman());
        when(playerItemMapper.decrementQuantity(90L, PLAYER_ID, 1)).thenReturn(1);

        BattleRoom room = battleService.startNpcBattle(PLAYER_ID, new StartNpcBattleRequest(NPC_ID, "EVENT_CHAIN", "chain-1", "遗迹剑鸣", List.of("SHADOW_RETREAT_TALISMAN")));

        verify(playerItemMapper).decrementQuantity(90L, PLAYER_ID, 1);
        assertThat(room.supplies()).hasSize(1);
        assertThat(room.supplies().get(0).code()).isEqualTo("SHADOW_RETREAT_TALISMAN");
        assertThat(room.supplies().get(0).consumed()).isFalse();
    }

    @Test
    void startNpcBattleDoesNotCreateRoomWhenActiveSlotIsAlreadyClaimed() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(false);

        assertThatThrownBy(() -> battleService.startNpcBattle(PLAYER_ID, new StartNpcBattleRequest(NPC_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已有进行中的战斗");

        verify(redisTemplate, never()).delete(any(String.class));
        verify(messagingTemplate, never()).convertAndSendToUser(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void persistPlayerBattleStateUpdatesOnlyVitals() throws Exception {
        when(playerMapper.updateBattleVitals(PLAYER_ID, 1, 0)).thenReturn(1);
        BattleFighter fighter = new BattleFighter(
                "player:" + PLAYER_ID,
                "测试修士",
                "PLAYER",
                PLAYER_ID,
                "WOOD",
                "QI_REFINING",
                1,
                0,
                120,
                -5,
                80,
                18,
                8,
                List.of()
        );

        Method method = BattleService.class.getDeclaredMethod("persistPlayerBattleState", Long.class, BattleFighter.class);
        method.setAccessible(true);
        method.invoke(battleService, PLAYER_ID, fighter);

        verify(playerMapper).updateBattleVitals(PLAYER_ID, 1, 0);
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void prepareNpcBattleReturnsSourceAwareSuggestions() {
        BattlePrepareResponse response = battleService.prepareNpcBattle(PLAYER_ID, NPC_ID, "EVENT_CHAIN", "灵草圃线索");

        assertThat(response.npcTemplateId()).isEqualTo(NPC_ID);
        assertThat(response.sourceType()).isEqualTo("EVENT_CHAIN");
        assertThat(response.sourceName()).isEqualTo("灵草圃线索");
        assertThat(response.preparationHints()).isNotEmpty();
        assertThat(response.failureBranches()).isNotEmpty();
        assertThat(response.retreatCosts()).isNotEmpty();
        assertThat(response.linkedSystems()).contains("事件链");
    }

    @Test
    void prepareNpcBattleDisplaysCanonicalNascentSoulRealm() {
        NpcTemplate nascentSoul = npc();
        nascentSoul.setId(4001L);
        nascentSoul.setRealm("NASCENT_SOUL");
        nascentSoul.setRealmLevel(3);
        when(npcService.requireTemplate(4001L)).thenReturn(nascentSoul);

        BattlePrepareResponse response = battleService.prepareNpcBattle(PLAYER_ID, 4001L, "WORLD_NODE_CORE", "元婴守关");

        assertThat(response.realmText()).isEqualTo("元婴 3 层");
    }

    @Test
    void prepareSourceBattleResolvesWorldNodeTargetWithoutNpcUrl() {
        when(worldMapService.battleNpcTemplateIdForSource(PLAYER_ID, "WORLD_NODE_CORE", "15001")).thenReturn(NPC_ID);
        when(worldMapService.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE_CORE", "15001")).thenReturn(npc());
        when(worldMapService.battleSourceName("WORLD_NODE_CORE", "15001")).thenReturn("青云渡");

        BattlePrepareResponse response = battleService.prepareSourceBattle(PLAYER_ID, "WORLD_NODE_CORE", "15001", null);

        assertThat(response.npcTemplateId()).isEqualTo(NPC_ID);
        assertThat(response.sourceType()).isEqualTo("WORLD_NODE_CORE");
        assertThat(response.sourceName()).isEqualTo("青云渡");
    }

    @Test
    void prepareSourceBattleUsesMapThreatAdjustedNpcSnapshot() {
        NpcTemplate adjusted = npc();
        adjusted.setRealm("GOLDEN_CORE");
        adjusted.setRealmLevel(7);
        adjusted.setMaxHp(760);
        adjusted.setMaxMp(230);
        adjusted.setAttack(80);
        adjusted.setDefense(50);
        when(worldMapService.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE_CORE", "15001")).thenReturn(adjusted);
        when(worldMapService.battleSourceName("WORLD_NODE_CORE", "15001")).thenReturn("风雷天门");
        when(playerService.combatPower(760, 230, 80, 50, "GOLDEN_CORE", 7)).thenReturn(1888);

        BattlePrepareResponse response = battleService.prepareSourceBattle(PLAYER_ID, "WORLD_NODE_CORE", "15001", null);

        assertThat(response.npcTemplateId()).isEqualTo(NPC_ID);
        assertThat(response.realmText()).contains("7 层");
        assertThat(response.npcPowerScore()).isEqualTo(1888);
    }

    @Test
    void chooseAffordableNpcSkillFallsBackToConfiguredBasicStrikeWhenDecisionPickIsNotAffordable() throws Exception {
        BattleRoom room = BattleRoom.singleUnit(
                "room-basic",
                0,
                PLAYER_ID,
                NPC_ID,
                null,
                false,
                false,
                null,
                "",
                null,
                "",
                "WORLD_NODE_CORE",
                "16304",
                "星鲸骨湾",
                "ACTIVE",
                1,
                java.time.Instant.now().plusSeconds(30),
                new BattleFighter("player:" + PLAYER_ID, "测试修士", "PLAYER", PLAYER_ID, "WOOD", "QI_REFINING", 1, 120, 120, 80, 80, 18, 8, List.of()),
                new BattleFighter("npc:" + NPC_ID, "星砂巨蟒", "NPC", NPC_ID, "", "QI_REFINING", 1, 580, 580, 0, 180, 42, 18, List.of()),
                List.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                null,
                null,
                null,
                List.of("战斗开始")
        );
        Skill expensive = npcSkill(1008L, "吞砂术", 30);
        Skill basicStrike = npcSkill(1099L, "普通攻击", 0);
        basicStrike.setCode("BASIC_STRIKE");
        when(npcDecisionService.chooseSkill(room.npc(), room.player(), List.of(expensive, basicStrike))).thenReturn(expensive);

        Method method = BattleService.class.getDeclaredMethod("chooseAffordableNpcSkill", BattleRoom.class, List.class);
        method.setAccessible(true);
        Skill chosen = (Skill) method.invoke(battleService, room, List.of(expensive, basicStrike));

        assertThat(chosen.getCode()).isEqualTo("BASIC_STRIKE");
        assertThat(chosen.getName()).isEqualTo("普通攻击");
        assertThat(chosen.getMpCost()).isZero();
    }

    @Test
    void startSourceBattleResolvesWorldNodeTargetWithoutNpcUrl() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);
        when(worldMapService.battleNpcTemplateIdForSource(PLAYER_ID, "WORLD_NODE_CORE", "15001")).thenReturn(NPC_ID);
        when(worldMapService.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE_CORE", "15001")).thenReturn(npc());
        when(worldMapService.battleSourceName("WORLD_NODE_CORE", "15001")).thenReturn("青云渡");

        BattleRoom room = battleService.startSourceBattle(PLAYER_ID, new StartNpcBattleRequest(null, "WORLD_NODE_CORE", "15001", null));

        assertThat(room.npcTemplateId()).isEqualTo(NPC_ID);
        assertThat(room.sourceType()).isEqualTo("WORLD_NODE_CORE");
        assertThat(room.sourceId()).isEqualTo("15001");
        assertThat(room.sourceName()).isEqualTo("青云渡");
        verify(valueOperations).setIfAbsent(eq("battle:active:" + PLAYER_ID), eq(room.roomId()), any(Duration.class));
    }

    @Test
    void startSourceBattleUsesMapThreatAdjustedNpcSnapshot() {
        NpcTemplate adjusted = npc();
        adjusted.setRealm("GOLDEN_CORE");
        adjusted.setRealmLevel(7);
        adjusted.setMaxHp(760);
        adjusted.setMaxMp(230);
        adjusted.setAttack(80);
        adjusted.setDefense(50);
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);
        when(worldMapService.battleNpcTemplateForSource(PLAYER_ID, "WORLD_NODE_CORE", "15001")).thenReturn(adjusted);
        when(worldMapService.battleSourceName("WORLD_NODE_CORE", "15001")).thenReturn("风雷天门");

        BattleRoom room = battleService.startSourceBattle(PLAYER_ID, new StartNpcBattleRequest(null, "WORLD_NODE_CORE", "15001", null));

        assertThat(room.npcTemplateId()).isEqualTo(NPC_ID);
        assertThat(room.npc().realm()).isEqualTo("GOLDEN_CORE");
        assertThat(room.npc().realmLevel()).isEqualTo(7);
        assertThat(room.npc().maxHp()).isEqualTo(760);
        assertThat(room.npc().attack()).isEqualTo(80);
    }

    @Test
    void startSourceBattleUsesTowerEncounterSnapshotForManualTowerBattle() {
        NpcTemplate scaled = npc();
        scaled.setRealm("NASCHANT_SOUL");
        scaled.setRealmLevel(9);
        scaled.setMaxHp(1240);
        scaled.setMaxMp(924);
        scaled.setAttack(178);
        scaled.setDefense(117);
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);
        when(towerEncounterService.encounterFor(50)).thenReturn(scaled);
        when(towerEncounterService.encounterName(50)).thenReturn("心魔塔·第 50 层");

        BattleRoom room = battleService.startSourceBattle(PLAYER_ID, new StartNpcBattleRequest(null, "TOWER", "2026-W24:50", null));

        assertThat(room.sourceType()).isEqualTo("TOWER");
        assertThat(room.sourceId()).isEqualTo("2026-W24:50");
        assertThat(room.sourceName()).isEqualTo("心魔塔·第 50 层");
        assertThat(room.npc().maxHp()).isEqualTo(1240);
        assertThat(room.npc().attack()).isEqualTo(178);
        assertThat(room.npc().defense()).isEqualTo(117);
        verify(towerEncounterService).encounterFor(50);
        verify(npcService, never()).requireTemplate(NPC_ID);
    }

    @Test
    void startNpcBattleWithPreparedTemplateUsesGivenStats() {
        NpcTemplate scaled = npc();
        scaled.setRealm("GOLDEN_CORE");
        scaled.setRealmLevel(5);
        scaled.setMaxHp(688);
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(true);

        BattleRoom room = battleService.startNpcBattle(PLAYER_ID, scaled, "SECRET_REALM", "777:3", "守关战");

        assertThat(room.sourceType()).isEqualTo("SECRET_REALM");
        assertThat(room.npc().realm()).isEqualTo("GOLDEN_CORE");
        assertThat(room.npc().maxHp()).isEqualTo(688);
    }

    @Test
    void finishedEventChainBattleAddsSourceOutcomeAndFollowUp() throws Exception {
        BattleRoom finishedRoom = finishedRoom("EVENT_CHAIN", "chain-1", "灵草圃线索", null);

        Method method = BattleService.class.getDeclaredMethod("applyFinishedBattleEffects", Long.class, BattleRoom.class, NpcTemplate.class);
        method.setAccessible(true);
        BattleRoom enriched = (BattleRoom) method.invoke(battleService, PLAYER_ID, finishedRoom, npc());

        assertThat(enriched.summary()).isNotNull();
        assertThat(enriched.battleLog()).anySatisfy(log -> assertThat(log).contains("事件链：战败已转入受伤、撤退或求援分支"));
        assertThat(enriched.summary().followUpActions())
                .extracting(BattleFollowUpAction::routeTarget)
                .contains("/world?intent=CLUE", "/sect", "/world?intent=ENCOUNTER");
        verify(goalService).recordAction(eq(PLAYER_ID), eq("BATTLE"), eq(1), contains("\"sourceType\":\"EVENT_CHAIN\""));
        verify(goalService).recordAction(eq(PLAYER_ID), eq("EXPLORE"), eq(1), contains("\"outcome\":\"DEFEAT\""));
        verify(battleRecordMapper).insert(any(com.xiuxian.game.battle.model.BattleRecord.class));
    }

    @Test
    void finishedWorldNodeBattleAddsWorldSourceOutcomeAndKeepsSourceId() throws Exception {
        BattleRoom finishedRoom = finishedRoom("WORLD_NODE", "2001", "青云渡", null);

        Method method = BattleService.class.getDeclaredMethod("applyFinishedBattleEffects", Long.class, BattleRoom.class, NpcTemplate.class);
        method.setAccessible(true);
        BattleRoom enriched = (BattleRoom) method.invoke(battleService, PLAYER_ID, finishedRoom, npc());

        assertThat(enriched.summary()).isNotNull();
        assertThat(enriched.battleLog()).anySatisfy(log -> assertThat(log).contains("世界：敌踪仍会保留"));
        assertThat(enriched.summary().followUpActions())
                .extracting(BattleFollowUpAction::routeTarget)
                .contains("/world");
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("BATTLE_LOSE"), any(String.class), any(String.class), contains("\"sourceId\":\"2001\""));
    }

    @Test
    void finishedDirectBattleAllowsNullSourceIdInChronicleDetail() throws Exception {
        BattleRoom finishedRoom = finishedRoom("DIRECT", null, "主动挑战", null);

        Method method = BattleService.class.getDeclaredMethod("applyFinishedBattleEffects", Long.class, BattleRoom.class, NpcTemplate.class);
        method.setAccessible(true);
        BattleRoom enriched = (BattleRoom) method.invoke(battleService, PLAYER_ID, finishedRoom, npc());

        assertThat(enriched.summary()).isNotNull();
        assertThat(enriched.battleLog()).anySatisfy(log -> assertThat(log).contains("战斗复盘"));
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("BATTLE_LOSE"), any(String.class), any(String.class), contains("\"sourceId\":null"));
        verify(battleRecordMapper).insert(any(com.xiuxian.game.battle.model.BattleRecord.class));
    }

    @Test
    void defeatedBattleConsumesRetreatTalismanAndChangesOutcomeText() throws Exception {
        BattleRoom finishedRoom = finishedRoom("EVENT_CHAIN", "chain-1", "遗迹剑鸣", null, List.of(new BattleSupply(6011L, "SHADOW_RETREAT_TALISMAN", "遁影符", "RETREAT_GUARD", 1, false)));

        Method method = BattleService.class.getDeclaredMethod("applyFinishedBattleEffects", Long.class, BattleRoom.class, NpcTemplate.class);
        method.setAccessible(true);
        BattleRoom enriched = (BattleRoom) method.invoke(battleService, PLAYER_ID, finishedRoom, npc());

        assertThat(enriched.supplies()).hasSize(1);
        assertThat(enriched.supplies().get(0).consumed()).isTrue();
        assertThat(enriched.battleLog()).anySatisfy(log -> assertThat(log).contains("遁影符燃尽"));
        assertThat(enriched.battleLog()).anySatisfy(log -> assertThat(log).contains("保守撤退分支"));
        assertThat(enriched.summary().followUpActions())
                .extracting(BattleFollowUpAction::label)
                .contains("符护调息");
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("测试修士");
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        return player;
    }

    private NpcTemplate npc() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(NPC_ID);
        npc.setCode("WILD_WOLF_DEMON");
        npc.setName("灰鬃狼妖");
        npc.setRealm("QI_REFINING");
        npc.setRealmLevel(2);
        npc.setMaxHp(95);
        npc.setMaxMp(30);
        npc.setAttack(16);
        npc.setDefense(5);
        return npc;
    }

    private NpcTemplate coreLightShade() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3013L);
        npc.setCode("CORE_LIGHT_SHADE");
        npc.setName("丹光照影");
        npc.setRealm("GOLDEN_CORE");
        npc.setRealmLevel(1);
        npc.setMaxHp(520);
        npc.setMaxMp(210);
        npc.setAttack(58);
        npc.setDefense(32);
        return npc;
    }

    private NpcTemplate corePatternWarden() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3014L);
        npc.setCode("CORE_PATTERN_WARDEN");
        npc.setName("丹纹守影");
        npc.setRealm("GOLDEN_CORE");
        npc.setRealmLevel(1);
        npc.setMaxHp(560);
        npc.setMaxMp(230);
        npc.setAttack(55);
        npc.setDefense(38);
        return npc;
    }

    private ItemTemplate retreatTalisman() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6011L);
        item.setCode("SHADOW_RETREAT_TALISMAN");
        item.setName("遁影符");
        item.setItemType("TALISMAN");
        item.setEnabled(1);
        return item;
    }

    private PlayerItem playerTalisman() {
        PlayerItem item = new PlayerItem();
        item.setId(90L);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6011L);
        item.setQuantity(1);
        item.setBindStatus("BOUND");
        return item;
    }

    private Skill npcSkill(Long id, String name, int mpCost) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setCode("NPC_" + id);
        skill.setName(name);
        skill.setType("ATTACK");
        skill.setElement("BEAST");
        skill.setDamage(20);
        skill.setMpCost(mpCost);
        skill.setCooldown(1);
        skill.setTargetScope("SINGLE_ENEMY");
        return skill;
    }

    private BattleRoom finishedRoom(String sourceType, String sourceId, String sourceName, Long winnerId) {
        return finishedRoom(sourceType, sourceId, sourceName, winnerId, List.of());
    }

    private BattleRoom finishedRoom(String sourceType, String sourceId, String sourceName, Long winnerId, List<BattleSupply> supplies) {
        return BattleRoom.singleUnit(
                "room-finished",
                1,
                PLAYER_ID,
                NPC_ID,
                null,
                false,
                false,
                null,
                "",
                null,
                "",
                sourceType,
                sourceId,
                sourceName,
                "FINISHED",
                3,
                java.time.Instant.now(),
                new BattleFighter("player:" + PLAYER_ID, "测试修士", "PLAYER", PLAYER_ID, "WOOD", "QI_REFINING", 1, 0, 120, 0, 80, 18, 8, List.of()),
                new BattleFighter("npc:" + NPC_ID, "灰鬃狼妖", "NPC", NPC_ID, "", "QI_REFINING", 2, 20, 95, 10, 30, 16, 5, List.of()),
                supplies,
                java.util.Map.of(),
                java.util.Map.of(),
                winnerId,
                null,
                null,
                List.of(
                        "战斗开始：" + sourceName + "：测试修士 遭遇 灰鬃狼妖",
                        "第 1 回合：测试修士 使用 基础剑气，平衡，造成 10 点影响",
                        "第 1 回合：灰鬃狼妖 使用 撕咬，造成 16 点影响",
                        "战斗结束：测试修士 战败"
                )
        );
    }

    private com.xiuxian.game.realm.service.RealmService battleRealmServiceStub() {
        com.xiuxian.game.realm.service.RealmService realm = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realm.axis()).thenReturn(com.xiuxian.game.realm.model.RealmAxis.legacyFourRealm());
        when(realm.getRealmName("QI_REFINING")).thenReturn("练气");
        when(realm.getRealmName("FOUNDATION")).thenReturn("筑基");
        when(realm.getRealmName("GOLDEN_CORE")).thenReturn("金丹");
        when(realm.getRealmName("NASCHANT_SOUL")).thenReturn("元婴");
        when(realm.getRealmName("NASCENT_SOUL")).thenReturn("元婴");
        return realm;
    }
}
