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
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcDecisionService;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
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
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(120, 120, 80, 80, 18, 8, 236));
        when(npcService.requireTemplate(NPC_ID)).thenReturn(npc());

        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        battleService = new BattleService(
                playerService,
                playerMapper,
                mock(PlayerEquipmentMapper.class),
                mock(PlayerSkillMapper.class),
                mock(SkillMapper.class),
                npcService,
                mock(NpcDecisionService.class),
                mock(BattleRecordMapper.class),
                mock(BattleRewardResolver.class),
                mock(GoalService.class),
                mock(RankingService.class),
                mock(WorldService.class),
                redisTemplate,
                messagingTemplate,
                objectMapper,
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
    void startNpcBattleDeletesCreatedRoomWhenActiveSlotIsAlreadyClaimed() {
        when(valueOperations.get("battle:active:" + PLAYER_ID)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("battle:active:" + PLAYER_ID), any(String.class), any(Duration.class))).thenReturn(false);

        assertThatThrownBy(() -> battleService.startNpcBattle(PLAYER_ID, new StartNpcBattleRequest(NPC_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已有进行中的战斗");

        ArgumentCaptor<String> deletedKey = ArgumentCaptor.forClass(String.class);
        verify(redisTemplate).delete(deletedKey.capture());
        assertThat(deletedKey.getValue())
                .startsWith("battle:")
                .isNotEqualTo("battle:active:" + PLAYER_ID);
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
}
