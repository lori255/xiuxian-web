package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.ExploreResolveResponse;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExplorationServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long SESSION_ID = 10L;
    private static final long EVENT_ID = 7001L;
    private static final long REGION_ID = 2002L;

    private ExplorationEventTemplateMapper eventTemplateMapper;
    private PlayerExplorationSessionMapper sessionMapper;
    private PlayerMapper playerMapper;
    private ExplorationService explorationService;

    @BeforeEach
    void setUp() {
        eventTemplateMapper = mock(ExplorationEventTemplateMapper.class);
        sessionMapper = mock(PlayerExplorationSessionMapper.class);
        playerMapper = mock(PlayerMapper.class);
        PlayerService playerService = mock(PlayerService.class);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        explorationService = new ExplorationService(
                eventTemplateMapper,
                sessionMapper,
                mock(PlayerExplorationStateMapper.class),
                mock(MapRegionMapper.class),
                playerService,
                playerMapper,
                mock(RewardService.class),
                mock(GoalService.class),
                new ExploreChoiceParser(new ObjectMapper()),
                new ObjectMapper()
        );
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session());
        when(sessionMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1, 1);
    }

    @Test
    void resolvePaidChoiceUsesConditionalSpiritStoneSpend() {
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"BUY","label":"购入物资","costSpiritStone":25,"risk":0}]
                """));
        when(playerMapper.spendSpiritStone(PLAYER_ID, 25L)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "BUY");

        assertThat(response.success()).isTrue();
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 25L);
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void resolveFailedChoiceDamagesHpWithFloorOneUpdate() {
        when(eventTemplateMapper.selectById(EVENT_ID)).thenReturn(event("""
                [{"code":"RISK","label":"冒险追踪","risk":100}]
                """));
        when(playerMapper.damageHpFloorOne(PLAYER_ID, 50)).thenReturn(1);

        ExploreResolveResponse response = explorationService.resolve(PLAYER_ID, SESSION_ID, "RISK");

        assertThat(response.success()).isFalse();
        verify(playerMapper).damageHpFloorOne(PLAYER_ID, 50);
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    private PlayerExplorationSession session() {
        PlayerExplorationSession session = new PlayerExplorationSession();
        session.setId(SESSION_ID);
        session.setPlayerId(PLAYER_ID);
        session.setRegionId(REGION_ID);
        session.setEventTemplateId(EVENT_ID);
        session.setStatus("ACTIVE");
        session.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        return session;
    }

    private ExplorationEventTemplate event(String choicesJson) {
        ExplorationEventTemplate event = new ExplorationEventTemplate();
        event.setId(EVENT_ID);
        event.setCode("TEST_EVENT");
        event.setRegionId(REGION_ID);
        event.setName("测试事件");
        event.setEventType("RISK");
        event.setDescription("测试描述");
        event.setChoicesJson(choicesJson);
        event.setEnabled(1);
        return event;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setSpiritRoot("WOOD");
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setSpiritStone(100L);
        player.setCurrentRegionId(REGION_ID);
        return player;
    }
}
