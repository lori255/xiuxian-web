package com.xiuxian.game.sky.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.sky.entity.SkyPhenomenonTemplate;
import com.xiuxian.game.sky.entity.WorldSkyPhenomenon;
import com.xiuxian.game.sky.mapper.SkyPhenomenonTemplateMapper;
import com.xiuxian.game.sky.mapper.WorldSkyPhenomenonMapper;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.service.WorldService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SkyPhenomenonServiceTest {

    private SkyPhenomenonTemplateMapper templateMapper;
    private WorldSkyPhenomenonMapper dailyMapper;
    private SkyPhenomenonService service;

    @BeforeEach
    void setUp() {
        templateMapper = mock(SkyPhenomenonTemplateMapper.class);
        dailyMapper = mock(WorldSkyPhenomenonMapper.class);
        service = new SkyPhenomenonService(
                templateMapper,
                dailyMapper,
                GameConfigStub.create(),
                mock(WorldService.class),
                new ObjectMapper(),
                Clock.fixed(Instant.parse("2026-06-12T01:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void clampsPercentEffectsToConfiguredCap() {
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(active("FIRE_TIDE")));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template(
                "FIRE_TIDE",
                "火灵潮",
                "[{\"type\":\"BATTLE_ELEMENT_DAMAGE\",\"element\":\"FIRE\",\"percent\":30}]"
        )));

        List<SkyPhenomenonEffect> effects = service.activeEffects("BATTLE_ELEMENT_DAMAGE");

        assertThat(effects).hasSize(1);
        assertThat(effects.get(0).percent()).isEqualTo(15);
        assertThat(service.today().phenomena()).extracting("code").containsExactly("FIRE_TIDE");
    }

    @Test
    void createsTodayRowsWhenMissing() {
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                template("FIRE_TIDE", "火灵潮", "[{\"type\":\"BATTLE_ELEMENT_DAMAGE\",\"element\":\"FIRE\",\"percent\":10}]"),
                template("WOOD_GROWTH", "木气滋长", "[{\"type\":\"DROP_RATE\",\"itemTag\":\"HERB\",\"percent\":12}]")
        ));

        var response = service.today();

        assertThat(response.phenomena()).hasSize(2);
        verify(dailyMapper, times(2)).insert(any(WorldSkyPhenomenon.class));
    }

    @Test
    void returnsEmptyEffectsWhenNoMatchingTypeIsActive() {
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(active("FIRE_TIDE")));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template(
                "FIRE_TIDE",
                "火灵潮",
                "[{\"type\":\"BATTLE_ELEMENT_DAMAGE\",\"element\":\"FIRE\",\"percent\":10}]"
        )));

        assertThat(service.activeEffects("MARKET_FEE")).isEmpty();
    }

    @Test
    void localizesElementNameInEffectSummary() {
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(active("EARTH_QUAKE")));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template(
                "EARTH_QUAKE",
                "厚土震荡",
                "[{\"type\":\"BATTLE_ELEMENT_DAMAGE\",\"element\":\"EARTH\",\"percent\":10}]"
        )));

        var summary = service.today().phenomena().get(0);

        assertThat(summary.effectSummaries()).containsExactly("土系伤害+10%");
    }

    @Test
    void localizesProfessionNameInCraftBonusSummary() {
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(active("FIRE_TIDE")));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template(
                "FIRE_TIDE",
                "火灵潮",
                "[{\"type\":\"CRAFT_OUTPUT_BONUS\",\"professionCode\":\"ALCHEMY\",\"extraCount\":1}]"
        )));

        var summary = service.today().phenomena().get(0);

        assertThat(summary.effectSummaries()).containsExactly("炼丹产出+1");
    }

    @Test
    void localizesDropTagInDropRateSummary() {
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(active("EARTH_VEIN_QUAKE")));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template(
                "EARTH_VEIN_QUAKE",
                "地脉震动",
                "[{\"type\":\"DROP_RATE\",\"itemTag\":\"ORE\",\"percent\":15}]"
        )));

        var summary = service.today().phenomena().get(0);

        assertThat(summary.effectSummaries()).containsExactly("矿料掉落+15%");
    }

    private WorldSkyPhenomenon active(String code) {
        WorldSkyPhenomenon active = new WorldSkyPhenomenon();
        active.setId(1L);
        active.setPhenomenonCode(code);
        active.setActiveDate(java.time.LocalDate.of(2026, 6, 12));
        return active;
    }

    private SkyPhenomenonTemplate template(String code, String name, String effectJson) {
        SkyPhenomenonTemplate template = new SkyPhenomenonTemplate();
        template.setId((long) code.hashCode());
        template.setCode(code);
        template.setName(name);
        template.setDescription(name + "影响全服灵机。");
        template.setEffectJson(effectJson);
        template.setWeight(100);
        template.setEnabled(1);
        return template;
    }
}
