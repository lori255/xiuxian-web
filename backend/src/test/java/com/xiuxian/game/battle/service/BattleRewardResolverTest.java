package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BattleRewardResolverTest {

    private static final long PLAYER_ID = 1L;

    private WorldService worldService;
    private BattleNpcDropRewardService battleNpcDropRewardService;
    private WorldStateResponse worldState;
    private BattleRewardResolver resolver;

    @BeforeEach
    void setUp() {
        worldService = mock(WorldService.class);
        battleNpcDropRewardService = mock(BattleNpcDropRewardService.class);
        worldState = new WorldStateResponse(
                LocalDate.now(),
                "BEAST_RESTLESS",
                "妖兽躁动",
                "战斗收益提升。",
                BigDecimal.ONE,
                BigDecimal.valueOf(1.12),
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.valueOf(1.25),
                LocalDateTime.now()
        );
        when(worldService.today()).thenReturn(worldState);
        resolver = new BattleRewardResolver(worldService, battleNpcDropRewardService);
    }

    @Test
    void grantWinnerDelegatesToNpcDropRewardChainWithTodayWorldState() {
        NpcTemplate npc = npc();
        RewardSummary summary = new RewardSummary(90, 28, List.of("狼妖獠牙 x2"), List.of("获得修为 90", "获得灵石 28"));
        when(battleNpcDropRewardService.grantWithDropRules(PLAYER_ID, npc, worldState)).thenReturn(summary);

        RewardSummary response = resolver.grantWinner(PLAYER_ID, npc);

        assertThat(response).isSameAs(summary);
        verify(worldService).today();
        verify(battleNpcDropRewardService).grantWithDropRules(PLAYER_ID, npc, worldState);
    }

    @Test
    void grantWinnerPropagatesDropChainException() {
        NpcTemplate npc = npc();
        when(battleNpcDropRewardService.grantWithDropRules(PLAYER_ID, npc, worldState))
                .thenThrow(new IllegalStateException("drop chain failure"));

        assertThatThrownBy(() -> resolver.grantWinner(PLAYER_ID, npc))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("drop chain failure");
    }

    private NpcTemplate npc() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3001L);
        npc.setCode("WILD_WOLF_DEMON");
        npc.setRealm("QI_REFINING");  // 炼气境界
        npc.setRealmLevel(2);
        return npc;
    }
}
