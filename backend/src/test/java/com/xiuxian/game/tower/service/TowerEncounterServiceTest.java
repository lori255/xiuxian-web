package com.xiuxian.game.tower.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.support.GameConfigStub;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class TowerEncounterServiceTest {

    private NpcTemplateMapper npcTemplateMapper;
    private TowerEncounterService service;

    /** 旧 4 境界轴(天花板36)的 RealmService 桩，保证缩放数值与解耦前逐位一致。 */
    private com.xiuxian.game.realm.service.RealmService realmStub() {
        com.xiuxian.game.realm.service.RealmService realm = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realm.axis()).thenReturn(com.xiuxian.game.realm.model.RealmAxis.legacyFourRealm());
        return realm;
    }

    @BeforeEach
    void setUp() {
        npcTemplateMapper = mock(NpcTemplateMapper.class);
        // 池中只有一只元婴9级（战斗等级36）模板，四维取 canonical(36) 基准。
        when(npcTemplateMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(nascentSoulNine()));
        service = new TowerEncounterService(npcTemplateMapper, GameConfigStub.create(), realmStub());
    }

    @Test
    void atOrBelowCapFloorKeepsBaseStats() {
        // 第 36 层 rawLevel=36，无 overflow，保持元婴9基准属性。
        NpcTemplate floor36 = service.encounterFor(36);
        assertThat(floor36.getMaxHp()).isEqualTo(400);
        assertThat(floor36.getAttack()).isEqualTo(74);
        assertThat(floor36.getDefense()).isEqualTo(55);
    }

    @Test
    void beyondCapFloorScalesStatsLinearlyByGrowthPercent() {
        // 第 50 层 rawLevel=50，overflow=14；growth: hp15%/atk10%/def8% 每 overflow 层（线性）。
        NpcTemplate floor50 = service.encounterFor(50);
        assertThat(floor50.getMaxHp()).isEqualTo(1240);   // 400 * (1 + 0.15*14) = 400*3.1
        assertThat(floor50.getAttack()).isEqualTo(178);   // 74  * (1 + 0.10*14) = 74*2.4
        assertThat(floor50.getDefense()).isEqualTo(117);  // 55  * (1 + 0.08*14) = 55*2.12
    }

    @Test
    void deeperFloorsKeepGrowingMonotonically() {
        assertThat(service.encounterFor(100).getMaxHp())
                .isGreaterThan(service.encounterFor(50).getMaxHp());
        assertThat(service.encounterFor(50).getMaxHp())
                .isGreaterThan(service.encounterFor(36).getMaxHp());
    }

    @Test
    void overflowGrowthUsesDedicatedTowerOverflowConfigInsteadOfDeprecatedGrowthKeys() {
        GameConfigService config = mock(GameConfigService.class);
        when(config.doubleValue(eq("tower.level.per_floor"), anyDouble())).thenReturn(1.0);
        when(config.intValue(eq("tower.level.base"), anyInt())).thenReturn(0);
        when(config.doubleValue(eq("tower.overflow.hp_growth_percent"), anyDouble())).thenReturn(15.0);
        when(config.doubleValue(eq("tower.overflow.attack_growth_percent"), anyDouble())).thenReturn(10.0);
        when(config.doubleValue(eq("tower.overflow.defense_growth_percent"), anyDouble())).thenReturn(8.0);
        when(config.doubleValue(eq("tower.hp_growth_percent"), anyDouble())).thenReturn(0.0);
        when(config.doubleValue(eq("tower.attack_growth_percent"), anyDouble())).thenReturn(0.0);
        when(config.doubleValue(eq("tower.defense_growth_percent"), anyDouble())).thenReturn(0.0);
        service = new TowerEncounterService(npcTemplateMapper, config, realmStub());

        NpcTemplate floor50 = service.encounterFor(50);

        assertThat(floor50.getMaxHp()).isEqualTo(1240);
        assertThat(floor50.getAttack()).isEqualTo(178);
        assertThat(floor50.getDefense()).isEqualTo(117);
        verify(config, never()).doubleValue(eq("tower.hp_growth_percent"), anyDouble());
        verify(config, never()).doubleValue(eq("tower.attack_growth_percent"), anyDouble());
        verify(config, never()).doubleValue(eq("tower.defense_growth_percent"), anyDouble());
    }

    private NpcTemplate nascentSoulNine() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3026L);
        npc.setCode("NETHER_KING_REMNANT");
        npc.setName("冥君残识");
        npc.setNpcType("ELITE");
        npc.setRealm("NASCHANT_SOUL");
        npc.setRealmLevel(9);
        npc.setMaxHp(400);
        npc.setMaxMp(298);
        npc.setAttack(74);
        npc.setDefense(55);
        return npc;
    }
}
