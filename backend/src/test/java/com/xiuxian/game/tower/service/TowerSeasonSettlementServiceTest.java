package com.xiuxian.game.tower.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import com.xiuxian.game.tower.entity.TowerSeasonSettlement;
import com.xiuxian.game.tower.mapper.PlayerTowerProgressMapper;
import com.xiuxian.game.tower.mapper.TowerSeasonSettlementMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TowerSeasonSettlementServiceTest {

    private PlayerTowerProgressMapper progressMapper;
    private TowerSeasonSettlementMapper settlementMapper;
    private DirectRewardGrantService grantService;
    private TowerSeasonSettlementService service;

    @BeforeEach
    void setUp() {
        progressMapper = mock(PlayerTowerProgressMapper.class);
        settlementMapper = mock(TowerSeasonSettlementMapper.class);
        grantService = mock(DirectRewardGrantService.class);
        service = new TowerSeasonSettlementService(
                progressMapper, settlementMapper, grantService, GameConfigStub.create(),
                Clock.fixed(Instant.parse("2026-06-15T08:00:00Z"), ZoneOffset.UTC));
    }

    private PlayerTowerProgress row(long playerId, int floor) {
        PlayerTowerProgress p = new PlayerTowerProgress();
        p.setPlayerId(playerId);
        p.setHighestFloor(floor);
        return p;
    }

    @Test
    void settlesTopRanksWithDescendingRewards() {
        when(settlementMapper.selectOne(any())).thenReturn(null);
        when(progressMapper.topByWeek(eq("2026-W24"), anyInt()))
                .thenReturn(List.of(row(1L, 100), row(2L, 80), row(3L, 60)));

        int settled = service.settleWeek("2026-W24");

        assertThat(settled).isEqualTo(3);
        // 第1名 base(2000)×5.0=10000；第2名 ×4.0=8000；第3名 ×3.2=6400。
        verify(grantService).grant(eq(1L), eq("TOWER_RANK"), eq("2026-W24:rank_1"), any(), eq(0L), eq(10000L), any());
        verify(grantService).grant(eq(2L), eq("TOWER_RANK"), eq("2026-W24:rank_2"), any(), eq(0L), eq(8000L), any());
        verify(grantService).grant(eq(3L), eq("TOWER_RANK"), eq("2026-W24:rank_3"), any(), eq(0L), eq(6400L), any());
        verify(settlementMapper).insert(any(TowerSeasonSettlement.class));
    }

    @Test
    void skipsAlreadySettledWeek() {
        TowerSeasonSettlement existing = new TowerSeasonSettlement();
        existing.setWeekKey("2026-W24");
        when(settlementMapper.selectOne(any())).thenReturn(existing);

        int settled = service.settleWeek("2026-W24");

        assertThat(settled).isZero();
        verify(grantService, never()).grant(anyLong(), any(), any(), any(), anyLong(), anyLong(), any());
        verify(settlementMapper, never()).insert(any(TowerSeasonSettlement.class));
    }

    @Test
    void previousWeekKeyIsoFormat() {
        // 2026-06-15 是 ISO 2026-W25 的周一；上一周应为 2026-W24。
        assertThat(service.previousWeekKey()).isEqualTo("2026-W24");
    }
}
