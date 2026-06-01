package com.xiuxian.game.player.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.mapper.PlayerTitleMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class PlayerServiceTest {

    private static final long PLAYER_ID = 1L;

    private PlayerMapper playerMapper;
    private SkillMapper skillMapper;
    private PlayerSkillMapper playerSkillMapper;
    private PlayerEquipmentMapper playerEquipmentMapper;
    private PlayerTitleMapper playerTitleMapper;
    private PlayerService playerService;

    @BeforeEach
    void setUp() {
        playerMapper = mock(PlayerMapper.class);
        skillMapper = mock(SkillMapper.class);
        playerSkillMapper = mock(PlayerSkillMapper.class);
        playerEquipmentMapper = mock(PlayerEquipmentMapper.class);
        playerTitleMapper = mock(PlayerTitleMapper.class);
        playerService = new PlayerService(
                playerMapper,
                skillMapper,
                playerSkillMapper,
                mock(PlayerStatusEffectMapper.class),
                playerEquipmentMapper,
                mock(ItemTemplateMapper.class),
                new EquipmentEffectParser(new ObjectMapper()),
                playerTitleMapper,
                mock(TitleTemplateMapper.class),
                new ObjectMapper()
        );
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(goldenCorePlayer());
        when(playerSkillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerEquipmentMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerTitleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
    }

    @Test
    void skillCatalogSummarizesCorePatternReflowPassiveAndCosts() {
        when(skillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(corePatternReflowSkill()));

        List<SkillResponse> skills = playerService.skillCatalog(PLAYER_ID);

        assertThat(skills).singleElement().satisfies(skill -> {
            assertThat(skill.code()).isEqualTo("CORE_PATTERN_REFLOW");
            assertThat(skill.type()).isEqualTo("PASSIVE");
            assertThat(skill.passiveSummary()).isEqualTo("灵力 +12 / 防御 +2 / 探索风险 -2%");
            assertThat(skill.nextLevelSummary()).isEqualTo("灵力 +12 / 防御 +2 / 探索风险 -2%");
            assertThat(skill.upgradeExpCost()).isEqualTo(820L);
            assertThat(skill.upgradeSpiritStoneCost()).isEqualTo(205L);
        });
    }

    @Test
    void effectiveStatsIncludeSpiritRootBonuses() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("THUNDER");
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);

        EffectivePlayerStats stats = playerService.effectiveStats(player);

        assertThat(stats.maxHp()).isEqualTo(132);
        assertThat(stats.maxMp()).isEqualTo(98);
        assertThat(stats.attack()).isEqualTo(24);
        assertThat(stats.defense()).isEqualTo(9);
        assertThat(stats.powerScore()).isGreaterThan(playerService.combatPower(120, 80, 18, 8, "GOLDEN_CORE", 1));
        assertThat(playerService.spiritRootCultivationRatePercent(player)).isEqualTo(9);
        assertThat(playerService.spiritRootBreakthroughRatePercent(player)).isEqualTo(5);
    }

    private Player goldenCorePlayer() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("金丹道友");
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(1);
        player.setDeleted(0);
        return player;
    }

    private Skill corePatternReflowSkill() {
        Skill skill = new Skill();
        skill.setId(1019L);
        skill.setCode("CORE_PATTERN_REFLOW");
        skill.setName("丹纹回息");
        skill.setType("PASSIVE");
        skill.setPathType("TUNA");
        skill.setElement("METAL");
        skill.setDamage(0);
        skill.setMpCost(0);
        skill.setCooldown(0);
        skill.setRealmRequired("GOLDEN_CORE");
        skill.setPassiveEffectJson("{\"mp\":12,\"defense\":2,\"exploreRiskReduction\":2}");
        skill.setUpgradeCostJson("{\"learnExp\":820,\"learnSpiritStone\":205,\"upgradeExpBase\":285,\"upgradeSpiritStoneBase\":82}");
        skill.setDescription("以定佩巡纹后的回压痕路反照金丹气机。");
        skill.setEnabled(1);
        return skill;
    }
}
