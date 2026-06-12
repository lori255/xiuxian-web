package com.xiuxian.game.material.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.material.entity.PlayerWeeklyMaterialCounter;
import com.xiuxian.game.material.mapper.PlayerWeeklyMaterialCounterMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.support.GameConfigStub;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings("unchecked")
class MaterialCapServiceTest {

    private PlayerWeeklyMaterialCounterMapper counterMapper;
    private PlayerMapper playerMapper;
    private MaterialCapService service;

    @BeforeEach
    void setUp() {
        counterMapper = mock(PlayerWeeklyMaterialCounterMapper.class);
        playerMapper = mock(PlayerMapper.class);
        service = new MaterialCapService(
                counterMapper,
                playerMapper,
                GameConfigStub.create(),
                Clock.fixed(Instant.parse("2026-06-12T08:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void grantsRequestedAuxiliaryMaterialsWhenUnderWeeklyCap() {
        when(counterMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(counter(8));

        MaterialCapResult result = service.tryGrantAuxiliary(1L, 5);

        assertThat(result.grantedCount()).isEqualTo(5);
        assertThat(result.convertedCount()).isZero();
        assertThat(result.spiritStone()).isZero();
        assertThat(result.weekKey()).isEqualTo("2026-W24");
        verify(counterMapper).updateById(any(PlayerWeeklyMaterialCounter.class));
    }

    @Test
    void partiallyConvertsAuxiliaryMaterialsWhenRequestCrossesCap() {
        when(counterMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(counter(18));
        when(playerMapper.addRewardStats(1L, 0L, 75L)).thenReturn(1);

        MaterialCapResult result = service.tryGrantAuxiliary(1L, 5);

        assertThat(result.grantedCount()).isEqualTo(2);
        assertThat(result.convertedCount()).isEqualTo(3);
        assertThat(result.spiritStone()).isEqualTo(75);
        assertThat(result.messages()).contains("本周灵纹收集已达上限，3 份辅料折为灵石 75");
        verify(playerMapper).addRewardStats(1L, 0L, 75L);
    }

    @Test
    void createsCurrentWeekCounterOnFirstGrant() {
        when(counterMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        ArgumentCaptor<PlayerWeeklyMaterialCounter> captor = ArgumentCaptor.forClass(PlayerWeeklyMaterialCounter.class);

        MaterialCapResult result = service.tryGrantAuxiliary(1L, 3);

        assertThat(result.grantedCount()).isEqualTo(3);
        verify(counterMapper).insert(captor.capture());
        assertThat(captor.getValue().getPlayerId()).isEqualTo(1L);
        assertThat(captor.getValue().getWeekKey()).isEqualTo("2026-W24");
        assertThat(captor.getValue().getCounterType()).isEqualTo("AUX_MATERIAL");
        assertThat(captor.getValue().getCount()).isEqualTo(3);
        assertThat(captor.getValue().getId()).isNotNull();
        assertThat(captor.getValue().getId()).isNotEqualTo(IdWorker.getId());
    }

    private PlayerWeeklyMaterialCounter counter(int count) {
        PlayerWeeklyMaterialCounter counter = new PlayerWeeklyMaterialCounter();
        counter.setId(10L);
        counter.setPlayerId(1L);
        counter.setWeekKey("2026-W24");
        counter.setCounterType("AUX_MATERIAL");
        counter.setCount(count);
        return counter;
    }
}
