package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.world.entity.WorldStateDaily;
import com.xiuxian.game.world.entity.WorldStateTemplate;
import com.xiuxian.game.world.entity.WorldChronicle;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.WorldChronicleMapper;
import com.xiuxian.game.world.mapper.WorldStateDailyMapper;
import com.xiuxian.game.world.mapper.WorldStateTemplateMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class WorldServiceTest {

    private WorldChronicleMapper worldChronicleMapper;
    private WorldStateDailyMapper worldStateDailyMapper;
    private WorldStateTemplateMapper worldStateTemplateMapper;
    private WorldService worldService;

    @BeforeEach
    void setUp() {
        worldChronicleMapper = mock(WorldChronicleMapper.class);
        worldStateDailyMapper = mock(WorldStateDailyMapper.class);
        worldStateTemplateMapper = mock(WorldStateTemplateMapper.class);
        worldService = new WorldService(
                mock(MapRegionMapper.class),
                worldChronicleMapper,
                worldStateTemplateMapper,
                worldStateDailyMapper,
                new ObjectMapper()
        );
    }

    @Test
    void todayParsesCoreLightRippleModifiers() {
        when(worldStateDailyMapper.selectOne(any())).thenReturn(todayState("CORE_LIGHT_RIPPLE"));
        when(worldStateTemplateMapper.selectOne(any())).thenReturn(coreLightRipple());

        var response = worldService.today();

        assertThat(response.code()).isEqualTo("CORE_LIGHT_RIPPLE");
        assertThat(response.name()).isEqualTo("丹光回澜");
        assertThat(response.cultivationRateMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.04));
        assertThat(response.battleRewardMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.00));
        assertThat(response.explorationRewardMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.10));
        assertThat(response.explorationRiskMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(0.92));
        assertThat(response.rareDropChanceMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.18));
        verify(worldStateDailyMapper, never()).insert(any(WorldStateDaily.class));
        verify(worldChronicleMapper, never()).insert(any(WorldChronicle.class));
    }

    @Test
    void todayParsesCorePatternTideModifiers() {
        when(worldStateDailyMapper.selectOne(any())).thenReturn(todayState("CORE_PATTERN_TIDE"));
        when(worldStateTemplateMapper.selectOne(any())).thenReturn(corePatternTide());

        var response = worldService.today();

        assertThat(response.code()).isEqualTo("CORE_PATTERN_TIDE");
        assertThat(response.name()).isEqualTo("丹纹回潮");
        assertThat(response.cultivationRateMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.03));
        assertThat(response.battleRewardMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.00));
        assertThat(response.explorationRewardMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.08));
        assertThat(response.explorationRiskMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(0.90));
        assertThat(response.rareDropChanceMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.12));
        verify(worldStateDailyMapper, never()).insert(any(WorldStateDaily.class));
        verify(worldChronicleMapper, never()).insert(any(WorldChronicle.class));
    }

    @Test
    void todayReadsRacedStateWhenConcurrentRequestCreatesIt() {
        when(worldStateDailyMapper.selectOne(any()))
                .thenReturn(null)
                .thenReturn(null)
                .thenReturn(todayState("CORE_LIGHT_RIPPLE"));
        when(worldStateTemplateMapper.selectList(any())).thenReturn(List.of(coreLightRipple()));
        when(worldStateTemplateMapper.selectOne(any())).thenReturn(coreLightRipple());
        doThrow(new DuplicateKeyException("duplicate state")).when(worldStateDailyMapper).insert(any(WorldStateDaily.class));

        var response = worldService.today();

        assertThat(response.code()).isEqualTo("CORE_LIGHT_RIPPLE");
        assertThat(response.name()).isEqualTo("丹光回澜");
    }

    private WorldStateDaily todayState(String stateCode) {
        WorldStateDaily daily = new WorldStateDaily();
        daily.setId(1L);
        daily.setStateDate(LocalDate.now());
        daily.setGroupScope("GLOBAL");
        daily.setStateCode(stateCode);
        daily.setGeneratedAt(LocalDateTime.now());
        return daily;
    }

    private WorldStateTemplate coreLightRipple() {
        WorldStateTemplate template = new WorldStateTemplate();
        template.setId(2108L);
        template.setCode("CORE_LIGHT_RIPPLE");
        template.setName("丹光回澜");
        template.setSummary("断碑遗迹深处丹光回澜，金丹照影台周边线索更容易显露。");
        template.setModifierJson("{\"cultivationRateMultiplier\":1.04,\"battleRewardMultiplier\":1.00,\"explorationRewardMultiplier\":1.10,\"explorationRiskMultiplier\":0.92,\"rareDropChanceMultiplier\":1.18}");
        template.setWeight(1);
        template.setEnabled(1);
        return template;
    }

    private WorldStateTemplate corePatternTide() {
        WorldStateTemplate template = new WorldStateTemplate();
        template.setId(2109L);
        template.setCode("CORE_PATTERN_TIDE");
        template.setName("丹纹回潮");
        template.setSummary("断碑遗迹的丹纹余痕随潮灵墨气回涌，金丹修士在照影台周边探索更易稳住回压。");
        template.setModifierJson("{\"cultivationRateMultiplier\":1.03,\"battleRewardMultiplier\":1.00,\"explorationRewardMultiplier\":1.08,\"explorationRiskMultiplier\":0.90,\"rareDropChanceMultiplier\":1.12}");
        template.setWeight(1);
        template.setEnabled(1);
        return template;
    }
}
