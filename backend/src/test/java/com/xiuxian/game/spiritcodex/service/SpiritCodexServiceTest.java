package com.xiuxian.game.spiritcodex.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.pet.mapper.PetTemplateMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.spiritcodex.entity.PlayerCodexEntry;
import com.xiuxian.game.spiritcodex.mapper.PlayerCodexEntryMapper;
import com.xiuxian.game.support.GameConfigStub;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SpiritCodexServiceTest {

    private PlayerCodexEntryMapper codexEntryMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PetTemplateMapper petTemplateMapper;
    private PlayerMapper playerMapper;
    private SpiritCodexService service;

    @BeforeEach
    void setUp() {
        codexEntryMapper = mock(PlayerCodexEntryMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        petTemplateMapper = mock(PetTemplateMapper.class);
        playerMapper = mock(PlayerMapper.class);
        service = new SpiritCodexService(codexEntryMapper, itemTemplateMapper, petTemplateMapper,
                playerMapper, GameConfigStub.create());
        // PET 类总数动态统计为 10。
        when(petTemplateMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(10L);
        when(codexEntryMapper.insert(any(PlayerCodexEntry.class))).thenReturn(1);
    }

    @Test
    void unlockInsertsEntryAndAwardsNoMilestoneBelowThreshold() {
        // 解锁前已有 1 个 PET（before=1 → after=2，30% 阈值=ceil(10*0.3)=3，未跨越）。
        when(codexEntryMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        service.unlock(7L, "PET", "PET_STONE_BEAST");

        verify(codexEntryMapper).insert(any(PlayerCodexEntry.class));
        verify(playerMapper, never()).addRewardStats(eq(7L), any(Long.class), any(Long.class));
    }

    @Test
    void unlockCrossingBronzeThresholdAwardsSpiritStone() {
        // before=2 → after=3，正好跨过 30% 阈值（3），应发铜档奖励 500 灵石。
        when(codexEntryMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(2L);

        service.unlock(7L, "PET", "PET_SPIRIT_FOX");

        verify(playerMapper, times(1)).addRewardStats(7L, 0L, 500L);
    }

    @Test
    void unlockIgnoresUnknownCodexType() {
        service.unlock(7L, "BOGUS_TYPE", "X");
        verify(codexEntryMapper, never()).insert(any(PlayerCodexEntry.class));
    }

    @Test
    void unlockIsNullSafe() {
        service.unlock(null, "PET", "X");
        service.unlock(7L, null, "X");
        service.unlock(7L, "PET", null);
        verify(codexEntryMapper, never()).insert(any(PlayerCodexEntry.class));
    }
}
