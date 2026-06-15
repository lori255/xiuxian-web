package com.xiuxian.game.player.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.mapper.PlayerTitleMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.effect.service.ItemEffectExecutionService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.dto.PlayerInspectResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import com.xiuxian.game.player.entity.SkillManual;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.realm.service.RealmService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.support.GameConfigStub;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class PlayerServiceTest {

    private static final long PLAYER_ID = 1L;

    private PlayerMapper playerMapper;
    private SkillMapper skillMapper;
    private SkillEffectMapper skillEffectMapper;
    private SkillManualMapper skillManualMapper;
    private PlayerSkillMapper playerSkillMapper;
    private PlayerEquipmentMapper playerEquipmentMapper;
    private PlayerTitleMapper playerTitleMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private RealmService realmService;
    private RealtimeEventService realtimeEventService;
    private ItemEffectExecutionService itemEffectExecutionService;
    private PlayerService playerService;

    @BeforeEach
    void setUp() {
        playerMapper = mock(PlayerMapper.class);
        skillMapper = mock(SkillMapper.class);
        skillEffectMapper = mock(SkillEffectMapper.class);
        skillManualMapper = mock(SkillManualMapper.class);
        playerSkillMapper = mock(PlayerSkillMapper.class);
        playerEquipmentMapper = mock(PlayerEquipmentMapper.class);
        playerTitleMapper = mock(PlayerTitleMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        realmService = mock(RealmService.class);
        realtimeEventService = mock(RealtimeEventService.class);
        itemEffectExecutionService = mock(ItemEffectExecutionService.class);

        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(realmService.getRealmOrder("FOUNDATION")).thenReturn(1);
        when(realmService.getRealmOrder("GOLDEN_CORE")).thenReturn(2);
        when(realmService.getRealmOrder("NASCHANT_SOUL")).thenReturn(3);
        when(realmService.getRealmOrder("NASCENT_SOUL")).thenReturn(3);

        when(itemEffectExecutionService.equipmentEffect(any())).thenReturn(new EquipmentEffect("WEAPON", 10, 5, 20, 15));

        playerService = new PlayerService(
                playerMapper,
                skillMapper,
                skillEffectMapper,
                skillManualMapper,
                playerSkillMapper,
                mock(PlayerStatusEffectMapper.class),
                playerEquipmentMapper,
                itemTemplateMapper,
                mock(ItemCatalogSourceService.class),
                itemEffectExecutionService,
                playerTitleMapper,
                mock(TitleTemplateMapper.class),
                new ObjectMapper(),
                GameConfigStub.create(),
                realmService,
                realtimeEventService,
                natalEffectStub()
        );
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(goldenCorePlayer());
        when(playerSkillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(skillEffectMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(skillManualMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerEquipmentMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(playerTitleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(itemTemplateMapper.selectBatchIds(any())).thenReturn(List.of());
    }

    @Test
    void createPlayerEquipsConfiguredInitialAttackSkillForSpiritRoot() {
        Skill fireAttack = testSkill(11010L, "QI_FIRE_SPARK", "ATTACK", "FIRE");
        when(skillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(fireAttack);

        playerService.createPlayer("fire-user", "{bcrypt}hash", "火修", "FIRE");

        ArgumentCaptor<PlayerSkill> skillCaptor = ArgumentCaptor.forClass(PlayerSkill.class);
        verify(playerSkillMapper).insert(skillCaptor.capture());
        assertThat(skillCaptor.getValue().getSkillId()).isEqualTo(11010L);
        assertThat(skillCaptor.getValue().getEquipped()).isEqualTo(1);
        assertThat(skillCaptor.getValue().getSlotType()).isEqualTo("ACTIVE");
    }

    @Test
    void createPlayerUsesIceSkillForIceRootInsteadOfWaterAffinitySkill() {
        Skill iceAttack = testSkill(11022L, "QI_ICE_SPIKE", "ATTACK", "ICE");
        when(skillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(iceAttack);

        playerService.createPlayer("ice-user", "{bcrypt}hash", "冰修", "ICE");

        ArgumentCaptor<PlayerSkill> skillCaptor = ArgumentCaptor.forClass(PlayerSkill.class);
        verify(playerSkillMapper).insert(skillCaptor.capture());
        assertThat(skillCaptor.getValue().getSkillId()).isEqualTo(11022L);
    }

    @Test
    void skillCatalogSummarizesCorePatternReflowPassiveAndCosts() {
        when(skillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(corePatternReflowSkill()));
        when(skillEffectMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                passiveEffect(1019L, "MP", 12, 20),
                passiveEffect(1019L, "DEFENSE", 2, 40),
                passiveEffect(1019L, "EXPLORE_RISK", 2, 70)
        ));

        List<SkillResponse> skills = playerService.skillCatalog(PLAYER_ID);

        assertThat(skills).singleElement().satisfies(skill -> {
            assertThat(skill.code()).isEqualTo("CORE_PATTERN_REFLOW");
            assertThat(skill.type()).isEqualTo("PASSIVE");
            assertThat(skill.passiveSummary()).isEqualTo("灵力 +12 / 防御 +2 / 探索风险 -2%");
            assertThat(skill.nextLevelSummary()).isEqualTo("灵力 +12 / 防御 +2 / 探索风险 -2%");
            // 未学习技能显示学习消耗，不是升级消耗
            assertThat(skill.upgradeExpCost()).isEqualTo(500L);  // learnExp
            assertThat(skill.upgradeSpiritStoneCost()).isEqualTo(125L);  // learnSpiritStone
        });
    }

    @Test
    void learnSkillRejectsDirectLearning() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("FIRE");
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        when(skillMapper.selectById(2001L)).thenReturn(testSkill(2001L, "WATER_BLADE", "ATTACK", "WATER"));

        assertThatThrownBy(() -> playerService.learnSkill(PLAYER_ID, 2001L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("特殊渠道");

        verify(playerSkillMapper, never()).insert(any(PlayerSkill.class));
    }

    @Test
    void battleUseAllowsOwnedNatalSkillWithoutSpiritRootAffinity() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("FIRE");
        Skill natalSkill = testSkill(980101L, "NATAL_METAL_EDGE", "ATTACK", "METAL");
        natalSkill.setPathType("NATAL");

        playerService.validatePlayerCanUseBattleSkill(player, natalSkill);

        assertThat(playerService.canUseSkillInAutoBattle(player, natalSkill)).isTrue();
    }

    @Test
    void playerManagedSkillActionsStillRejectNatalSkills() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("METAL");
        Skill natalSkill = testSkill(980101L, "NATAL_METAL_EDGE", "ATTACK", "METAL");
        natalSkill.setPathType("NATAL");
        when(playerSkillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(playerSkill(980101L, 0, "ACTIVE"));
        when(skillMapper.selectById(980101L)).thenReturn(natalSkill);

        assertThatThrownBy(() -> playerService.equipSkill(PLAYER_ID, 980101L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("该功法不可使用");

        verify(playerSkillMapper, never()).equip(any(), any(), any());
    }

    @Test
    void playerManagedRemovalActionsStillRejectNatalSkills() {
        Skill natalSkill = testSkill(980101L, "NATAL_METAL_EDGE", "ATTACK", "METAL");
        natalSkill.setPathType("NATAL");
        when(playerSkillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(playerSkill(980101L, 1, "NATAL"));
        when(skillMapper.selectById(980101L)).thenReturn(natalSkill);

        assertThatThrownBy(() -> playerService.unequipSkill(PLAYER_ID, 980101L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("该功法不可卸下");
        assertThatThrownBy(() -> playerService.forgetSkill(PLAYER_ID, 980101L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("该功法不可遗忘");

        verify(playerSkillMapper, never()).unequip(any(), any());
        verify(playerSkillMapper, never()).deleteOwnedSkill(any(), any());
    }

    @Test
    void learnSkillFromManualRejectsMismatchedSpiritRootElement() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("FIRE");
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        when(skillManualMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(skillManual(3001L, 2001L));
        when(skillMapper.selectById(2001L)).thenReturn(testSkill(2001L, "WATER_BLADE", "ATTACK", "WATER"));

        assertThatThrownBy(() -> playerService.learnSkillFromManual(PLAYER_ID, 3001L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("灵根不合");

        verify(playerSkillMapper, never()).insert(any(PlayerSkill.class));
    }

    @Test
    void equipSkillRejectsFourthActiveSkill() {
        when(playerSkillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(playerSkill(2004L, 0, "ACTIVE"));
        when(skillMapper.selectById(2004L)).thenReturn(testSkill(2004L, "METAL_BURST", "ATTACK", "METAL"));
        List<PlayerSkill> equipped = List.of(
                playerSkill(2001L, 1, "ACTIVE"),
                playerSkill(2002L, 1, "ACTIVE"),
                playerSkill(2003L, 1, "ACTIVE")
        );
        when(playerSkillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(equipped);
        when(skillMapper.selectBatchIds(any())).thenReturn(List.of(
                testSkill(2001L, "METAL_EDGE_1", "ATTACK", "METAL"),
                testSkill(2002L, "METAL_EDGE_2", "CONTROL", "METAL"),
                testSkill(2003L, "METAL_EDGE_3", "DEFENSE", "METAL")
        ));

        assertThatThrownBy(() -> playerService.equipSkill(PLAYER_ID, 2004L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("主动功法栏已满");

        verify(playerSkillMapper, never()).equip(any(), any(), any());
    }

    @Test
    void equipSkillAllowsPassiveWhenActiveSlotsAreFull() {
        when(playerSkillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(playerSkill(2010L, 0, "PASSIVE"));
        when(skillMapper.selectById(2010L)).thenReturn(testSkill(2010L, "METAL_HEART", "PASSIVE", "METAL"));
        List<PlayerSkill> equipped = List.of(
                playerSkill(2001L, 1, "ACTIVE"),
                playerSkill(2002L, 1, "ACTIVE"),
                playerSkill(2003L, 1, "ACTIVE")
        );
        when(playerSkillMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(equipped)
                .thenReturn(List.of());
        when(skillMapper.selectBatchIds(any())).thenReturn(List.of(
                testSkill(2001L, "METAL_EDGE_1", "ATTACK", "METAL"),
                testSkill(2002L, "METAL_EDGE_2", "CONTROL", "METAL"),
                testSkill(2003L, "METAL_EDGE_3", "DEFENSE", "METAL")
        ));
        when(playerSkillMapper.equip(PLAYER_ID, 2010L, "PASSIVE")).thenReturn(1);

        playerService.equipSkill(PLAYER_ID, 2010L);

        verify(playerSkillMapper).equip(PLAYER_ID, 2010L, "PASSIVE");
    }

    @Test
    void forgetSkillRefundsThirtyPercentOfUpgradeCostsOnly() {
        PlayerSkill owned = playerSkill(2011L, 1, "ACTIVE");
        owned.setLevel(4);
        Skill skill = testSkill(2011L, "METAL_FLASH", "ATTACK", "METAL");
        skill.setLearnExp(1000L);
        skill.setLearnSpiritStone(300L);
        skill.setUpgradeExpBase(100L);
        skill.setUpgradeSpiritStoneBase(50L);
        when(playerSkillMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(owned);
        when(skillMapper.selectById(2011L)).thenReturn(skill);
        when(playerSkillMapper.deleteOwnedSkill(PLAYER_ID, 2011L)).thenReturn(1);
        when(playerMapper.refundSkillResources(PLAYER_ID, 180L, 90L)).thenReturn(1);

        var response = playerService.forgetSkill(PLAYER_ID, 2011L);

        assertThat(response.refundedExp()).isEqualTo(180L);
        assertThat(response.refundedSpiritStone()).isEqualTo(90L);
        verify(playerSkillMapper).deleteOwnedSkill(PLAYER_ID, 2011L);
        verify(playerMapper).refundSkillResources(PLAYER_ID, 180L, 90L);
    }

    @Test
    void unequipIncompatibleSkillsOnlyRemovesSkillsBlockedByNewRoot() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("EARTH");
        List<PlayerSkill> equipped = List.of(
                playerSkill(2020L, 1, "ACTIVE"),
                playerSkill(2021L, 1, "ACTIVE"),
                playerSkill(2022L, 1, "PASSIVE")
        );
        when(playerSkillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(equipped);
        when(skillMapper.selectBatchIds(any())).thenReturn(List.of(
                testSkill(2020L, "EARTH_WALL", "DEFENSE", "EARTH"),
                testSkill(2021L, "FIRE_BURST", "ATTACK", "FIRE"),
                testSkill(2022L, "MIXED_BREATH", "PASSIVE", "MIXED")
        ));

        List<String> removed = playerService.unequipIncompatibleSkills(PLAYER_ID, player);

        assertThat(removed).containsExactly("FIRE_BURST", "MIXED_BREATH");
        verify(playerSkillMapper).unequipBatch(PLAYER_ID, "2021,2022");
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

        assertThat(stats.maxHp()).isEqualTo(133);
        assertThat(stats.maxMp()).isEqualTo(101);
        assertThat(stats.attack()).isEqualTo(25);
        assertThat(stats.defense()).isEqualTo(9);
        assertThat(stats.powerScore()).isGreaterThan(playerService.combatPower(120, 80, 18, 8, "GOLDEN_CORE", 1));
        assertThat(playerService.spiritRootCultivationRatePercent(player)).isEqualTo(13);
        assertThat(playerService.spiritRootBreakthroughRatePercent(player)).isEqualTo(5);
    }

    @Test
    void profileIncludesSpiritRootEffectSummary() {
        Player player = goldenCorePlayer();
        player.setUsername("daoist");
        player.setSpiritRoot("THUNDER");
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);

        PlayerProfileResponse profile = playerService.toProfile(player);

        assertThat(profile.spiritRootEffect().code()).isEqualTo("THUNDER");
        assertThat(profile.spiritRootEffect().cultivationRatePercent()).isEqualTo(13);
        assertThat(profile.spiritRootEffect().elementDamagePercent()).isEqualTo(10);
        assertThat(profile.spiritRootEffect().affinityElements()).containsExactly("THUNDER");
        assertThat(profile.spiritRootEffect().effectTexts())
                .anySatisfy(text -> assertThat(text).contains("元素亲和", "雷", "10%").doesNotContain("THUNDER"))
                .anySatisfy(text -> assertThat(text).contains("副业亲和", "探索亲和"));
    }

    @Test
    void inspectReturnsPublicCombatPanelOnly() {
        Player player = goldenCorePlayer();
        player.setUsername("hidden-account");
        player.setSpiritRoot("THUNDER");
        player.setHp(90);
        player.setMaxHp(120);
        player.setMp(50);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        player.setSpiritStone(9999L);
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);

        PlayerInspectResponse response = playerService.inspect(PLAYER_ID);

        assertThat(response.playerId()).isEqualTo(PLAYER_ID);
        assertThat(response.nickname()).isEqualTo("金丹道友");
        assertThat(response.spiritRoot()).isEqualTo("THUNDER");
        assertThat(response.attack()).isEqualTo(25);
        assertThat(response.defense()).isEqualTo(9);
        assertThat(response.powerScore()).isGreaterThan(0);
        assertThat(response.equipment()).isEmpty();
    }

    @Test
    void naturalRecoveryRestoresHpAndMpWhenNotCultivating() {
        Player player = idlePlayer();
        player.setLastOnlineAt(LocalDateTime.now().minusHours(1));
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        // 1 小时真实流逝：金灵根有效上限为气血 131、灵力 86，恢复 floor(131*0.20)=26、floor(86*0.15)=12。
        when(playerMapper.recoverIdleVitals(eq(PLAYER_ID), eq(26), eq(12), eq(131), eq(86), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(1);

        playerService.profileWithNaturalRecovery(PLAYER_ID);

        assertThat(player.getHp()).isEqualTo(86);
        assertThat(player.getMp()).isEqualTo(22);
        verify(playerMapper).recoverIdleVitals(eq(PLAYER_ID), eq(26), eq(12), eq(131), eq(86), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    void naturalRecoveryCapsAtMissingVitals() {
        Player player = idlePlayer();
        player.setHp(118);
        player.setMp(78);
        // 离线很久：按有效上限结算，只补到有效上限差额，不会溢出。
        player.setLastOnlineAt(LocalDateTime.now().minusDays(10));
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        when(playerMapper.recoverIdleVitals(eq(PLAYER_ID), eq(13), eq(8), eq(131), eq(86), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(1);

        playerService.profileWithNaturalRecovery(PLAYER_ID);

        assertThat(player.getHp()).isEqualTo(131);
        assertThat(player.getMp()).isEqualTo(86);
    }

    @Test
    void naturalRecoveryUsesEffectiveVitalsFromEquipmentAndPassives() {
        Player player = idlePlayer();
        player.setHp(120);
        player.setMp(80);
        player.setLastOnlineAt(LocalDateTime.now().minusHours(1));
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);
        when(playerMapper.recoverIdleVitals(eq(PLAYER_ID), eq(38), eq(18), eq(192), eq(126), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(1);
        when(playerEquipmentMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(equipment()));
        when(itemTemplateMapper.selectBatchIds(any())).thenReturn(List.of(equipmentTemplate()));
        when(itemEffectExecutionService.equipmentEffect(any())).thenReturn(new EquipmentEffect("WEAPON", 60, 40, 0, 0));

        playerService.profileWithNaturalRecovery(PLAYER_ID);

        assertThat(player.getHp()).isEqualTo(158);
        assertThat(player.getMp()).isEqualTo(98);
        verify(playerMapper).recoverIdleVitals(eq(PLAYER_ID), eq(38), eq(18), eq(192), eq(126), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    void naturalRecoverySkippedDuringCultivation() {
        Player player = idlePlayer();
        player.setCultivationStatus("CULTIVATING");
        player.setLastOnlineAt(LocalDateTime.now().minusHours(1));
        when(playerMapper.selectById(PLAYER_ID)).thenReturn(player);

        playerService.profileWithNaturalRecovery(PLAYER_ID);

        assertThat(player.getHp()).isEqualTo(60);
        assertThat(player.getMp()).isEqualTo(10);
        verify(playerMapper, never()).recoverIdleVitals(any(), any(Integer.class), any(Integer.class), any(Integer.class), any(Integer.class), any(), any());
    }

    private Player idlePlayer() {
        Player player = goldenCorePlayer();
        player.setSpiritRoot("METAL");
        player.setHp(60);
        player.setMaxHp(120);
        player.setMp(10);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        player.setCultivationStatus("IDLE");
        return player;
    }

    private com.xiuxian.game.player.entity.PlayerEquipment equipment() {
        com.xiuxian.game.player.entity.PlayerEquipment equipment = new com.xiuxian.game.player.entity.PlayerEquipment();
        equipment.setId(11L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        equipment.setLevel(1);
        equipment.setDurability(100);
        equipment.setMaxDurability(100);
        equipment.setAffixJson("{}");
        return equipment;
    }

    private ItemTemplate equipmentTemplate() {
        ItemTemplate template = new ItemTemplate();
        template.setId(6101L);
        template.setCode("TEST_WEAPON");
        template.setItemType("EQUIPMENT");
        template.setEnabled(1);
        return template;
    }

    private Player goldenCorePlayer() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setUsername("daoist");
        player.setRole("PLAYER");
        player.setNickname("金丹道友");
        player.setSpiritRoot("METAL");
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(1);
        player.setExp(1000L);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        player.setSpiritStone(1000L);
        player.setCurrentRegionId(2001L);
        player.setCultivationStatus("IDLE");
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
        skill.setDescription("以定佩巡纹后的回压痕路反照金丹气机。");
        skill.setEnabled(1);
        // 技能升级消耗（已从 upgrade_cost_json 拆分为列）
        skill.setLearnExp(500L);
        skill.setLearnSpiritStone(125L);
        skill.setUpgradeExpBase(820L);
        skill.setUpgradeSpiritStoneBase(205L);
        return skill;
    }

    private Skill testSkill(Long id, String code, String type, String element) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setCode(code);
        skill.setName(code);
        skill.setType(type);
        skill.setPathType("COMBAT");
        skill.setElement(element);
        skill.setDamage(20);
        skill.setMpCost(5);
        skill.setCooldown(1);
        skill.setRealmRequired("QI_REFINING");
        skill.setLearnExp(0L);
        skill.setLearnSpiritStone(0L);
        skill.setUpgradeExpBase(80L);
        skill.setUpgradeSpiritStoneBase(20L);
        skill.setEnabled(1);
        skill.setDescription(code);
        return skill;
    }

    private PlayerSkill playerSkill(Long skillId, int equipped, String slotType) {
        PlayerSkill playerSkill = new PlayerSkill();
        playerSkill.setId(skillId + 100000L);
        playerSkill.setPlayerId(PLAYER_ID);
        playerSkill.setSkillId(skillId);
        playerSkill.setLevel(1);
        playerSkill.setExp(0L);
        playerSkill.setEquipped(equipped);
        playerSkill.setSlotType(slotType);
        return playerSkill;
    }

    private SkillManual skillManual(Long itemTemplateId, Long skillId) {
        SkillManual manual = new SkillManual();
        manual.setId(itemTemplateId + 100000L);
        manual.setItemTemplateId(itemTemplateId);
        manual.setSkillId(skillId);
        manual.setEnabled(1);
        return manual;
    }

    private SkillEffect passiveEffect(Long skillId, String statKey, int value, int priority) {
        SkillEffect effect = new SkillEffect();
        effect.setId(skillId * 100 + priority);
        effect.setSkillId(skillId);
        effect.setScope("PASSIVE");
        effect.setTriggerTiming("ON_EQUIP");
        effect.setTarget("SELF");
        effect.setEffectType("STAT_BONUS");
        effect.setStatKey(statKey);
        effect.setBaseValue(value);
        effect.setValuePerLevel(value);
        effect.setPercentValue(0);
        effect.setPercentPerLevel(0);
        effect.setDurationRounds(0);
        effect.setDurationPerLevel(0);
        effect.setChancePercent(100);
        effect.setPriority(priority);
        effect.setEnabled(1);
        return effect;
    }

    private com.xiuxian.game.natal.service.NatalArtifactEffectService natalEffectStub() {
        com.xiuxian.game.natal.service.NatalArtifactEffectService stub =
                mock(com.xiuxian.game.natal.service.NatalArtifactEffectService.class);
        when(stub.effect(any())).thenReturn(com.xiuxian.game.natal.service.NatalArtifactEffect.empty());
        return stub;
    }
}
