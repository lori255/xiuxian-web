package com.xiuxian.game.inventory.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.ItemCatalogResponse;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.dto.SellItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemUseLogMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerEquipment;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.dto.UpgradeEquipmentRequest;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.EquipmentEffect;
import com.xiuxian.game.player.service.EquipmentEffectParser;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import java.time.LocalDateTime;
import java.util.List;
import org.assertj.core.api.Assertions;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventoryServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long PLAYER_ITEM_ID = 10L;

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemUseLogMapper playerItemUseLogMapper;
    private PlayerStatusEffectMapper statusEffectMapper;
    private PlayerEquipmentMapper playerEquipmentMapper;
    private ItemEffectParser itemEffectParser;
    private EquipmentEffectParser equipmentEffectParser;
    private GoalService goalService;
    private ItemCatalogSourceService itemCatalogSourceService;
    private GameConfigService gameConfigService;
    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemUseLogMapper = mock(PlayerItemUseLogMapper.class);
        statusEffectMapper = mock(PlayerStatusEffectMapper.class);
        playerEquipmentMapper = mock(PlayerEquipmentMapper.class);
        itemEffectParser = mock(ItemEffectParser.class);
        equipmentEffectParser = mock(EquipmentEffectParser.class);
        goalService = mock(GoalService.class);
        itemCatalogSourceService = mock(ItemCatalogSourceService.class);
        gameConfigService = mock(GameConfigService.class);
        inventoryService = new InventoryService(
                playerService,
                playerMapper,
                playerItemMapper,
                playerItemUseLogMapper,
                itemTemplateMapper,
                mock(RewardRecordMapper.class),
                statusEffectMapper,
                playerEquipmentMapper,
                new ObjectMapper(),
                itemEffectParser,
                equipmentEffectParser,
                goalService,
                mock(DisplayNameService.class),
                mock(RankingService.class),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class),
                itemCatalogSourceService,
                new ItemPresentationService(itemEffectParser, gameConfigService),
                gameConfigService,
                mock(com.xiuxian.game.rarity.service.RarityService.class)
        );
    }

    @Test
    void useItemDoesNotApplyEffectsWhenConditionalDecrementFails() {
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1));
        when(itemTemplateMapper.selectById(6001L)).thenReturn(healPill());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.isInCultivation(any(Player.class))).thenReturn(false);
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(0);

        assertThatThrownBy(() -> inventoryService.useItem(PLAYER_ID, 6001L, 1))
                .isInstanceOf(BusinessException.class)
                .hasMessage("物品数量不足");

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1);
        verify(playerMapper, never()).applyItemEffectStats(anyLong(), anyInt(), anyInt(), anyLong(), anyInt(), anyInt());
        verify(playerMapper, never()).updateById(any(Player.class));
        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("USE_PILL"), anyInt(), anyString());
    }

    @Test
    void itemCatalogReturnsEnabledTemplatesInGameOrder() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(itemTemplateMapper.selectList(any())).thenReturn(List.of(
                catalogItem(7001L, "DISABLED_RELIC", "旧残卷", "MATERIAL", "COMMON", "QI_REFINING", 0),
                catalogItem(6105L, "RUIN_EDGE_SWORD", "残碑剑", "EQUIPMENT", "RARE", "FOUNDATION", 1),
                catalogItem(6003L, "SPIRIT_HERB", "凝露草", "MATERIAL", "COMMON", "QI_REFINING", 1),
                catalogItem(6001L, "LOW_HEAL_PILL", "小还丹", "PILL", "COMMON", "QI_REFINING", 1),
                catalogItem(6011L, "SHADOW_RETREAT_TALISMAN", "遁影符", "TALISMAN", "UNCOMMON", "QI_REFINING", 1)
        ));
        when(itemCatalogSourceService.sourcesByItemCode(any())).thenReturn(java.util.Map.of(
                "LOW_HEAL_PILL", List.of(new ItemCatalogSourceResponse("RECIPE", "炼制小还丹", "副业产出 x1", "/professions"))
        ));

        List<ItemCatalogResponse> responses = inventoryService.itemCatalog(PLAYER_ID);

        Assertions.assertThat(responses)
                .extracting(ItemCatalogResponse::code)
                .containsExactly("LOW_HEAL_PILL", "SPIRIT_HERB", "RUIN_EDGE_SWORD", "SHADOW_RETREAT_TALISMAN");
        Assertions.assertThat(responses.get(0).templateId()).isEqualTo(6001L);
        Assertions.assertThat(responses.get(0).sources())
                .extracting(ItemCatalogSourceResponse::label)
                .containsExactly("炼制小还丹");
        verify(playerService).requirePlayer(PLAYER_ID);
    }

    @Test
    void useItemAppliesPlayerStatsWithAtomicUpdate() {
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6002L));
        when(itemTemplateMapper.selectById(6002L)).thenReturn(qiPill());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(50, 120, 10, 80, 18, 8, 236));
        when(playerService.isInCultivation(any(Player.class))).thenReturn(false);
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(itemEffectParser.parse(anyString())).thenReturn(List.of(
                new ItemEffectSpec(ItemEffectType.RESTORE_MP, 35),
                new ItemEffectSpec(ItemEffectType.ADD_EXP, 40)
        ));
        when(playerMapper.applyItemEffectStats(PLAYER_ID, 0, 28, 40L, 120, 80)).thenReturn(1);
        // LOW_QI_PILL 未设品阶 -> 按 COMMON fallback，每颗 +5 层丹毒
        when(gameConfigService.intValue(eq("pill.toxin.per_pill.common"), anyInt())).thenReturn(5);
        when(statusEffectMapper.upsertStatusEffect(
                anyLong(),
                eq(PLAYER_ID),
                eq("PILL_TOXIN"),
                eq("丹毒"),
                eq("DEBUFF"),
                eq(5),
                eq(5),
                eq("ITEM"),
                eq("LOW_QI_PILL"),
                any(LocalDateTime.class)
        )).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        inventoryService.useItem(PLAYER_ID, 6002L, 1);

        verify(playerMapper).applyItemEffectStats(PLAYER_ID, 0, 28, 40L, 120, 80);
        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void useItemHealsAgainstEffectiveMaxHpWhenBaseHpIsFull() {
        Player player = player();
        player.setHp(120);
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1));
        when(itemTemplateMapper.selectById(6001L)).thenReturn(healPill());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(120, 180, 10, 80, 18, 8, 320));
        when(playerService.isInCultivation(any(Player.class))).thenReturn(false);
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(itemEffectParser.parse(anyString())).thenReturn(List.of(
                new ItemEffectSpec(ItemEffectType.HEAL_HP, 45)
        ));
        when(playerMapper.applyItemEffectStats(PLAYER_ID, 81, 0, 0L, 180, 80)).thenReturn(1);
        when(gameConfigService.intValue(eq("pill.toxin.per_pill.common"), anyInt())).thenReturn(5);
        when(statusEffectMapper.upsertStatusEffect(
                anyLong(),
                eq(PLAYER_ID),
                eq("PILL_TOXIN"),
                eq("丹毒"),
                eq("DEBUFF"),
                eq(5),
                eq(5),
                eq("ITEM"),
                eq("LOW_HEAL_PILL"),
                any(LocalDateTime.class)
        )).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        var response = inventoryService.useItem(PLAYER_ID, 6001L, 1);

        Assertions.assertThat(response.messages()).contains("恢复气血 60（45%）");
        verify(playerMapper).applyItemEffectStats(PLAYER_ID, 81, 0, 0L, 180, 80);
    }

    @Test
    void useItemAddsPillToxinWithAtomicUpsert() {
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1));
        when(itemTemplateMapper.selectById(6001L)).thenReturn(healPill());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.isInCultivation(any(Player.class))).thenReturn(false);
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(itemEffectParser.parse(anyString())).thenReturn(List.of());
        // COMMON 品丹药每颗 +5 层丹毒
        when(gameConfigService.intValue(eq("pill.toxin.per_pill.common"), anyInt())).thenReturn(5);
        when(statusEffectMapper.upsertStatusEffect(
                anyLong(),
                eq(PLAYER_ID),
                eq("PILL_TOXIN"),
                eq("丹毒"),
                eq("DEBUFF"),
                eq(5),
                eq(5),
                eq("ITEM"),
                eq("LOW_HEAL_PILL"),
                any(LocalDateTime.class)
        )).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        inventoryService.useItem(PLAYER_ID, 6001L, 1);

        verify(statusEffectMapper).upsertStatusEffect(
                anyLong(),
                eq(PLAYER_ID),
                eq("PILL_TOXIN"),
                eq("丹毒"),
                eq("DEBUFF"),
                eq(5),
                eq(5),
                eq("ITEM"),
                eq("LOW_HEAL_PILL"),
                any(LocalDateTime.class)
        );
    }

    @Test
    void useSkillManualUnlocksSkillWithoutPillToxin() {
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 111001L));
        when(itemTemplateMapper.selectById(111001L)).thenReturn(skillManual());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(itemEffectParser.parse(anyString())).thenReturn(List.of(new ItemEffectSpec(ItemEffectType.UNLOCK_SKILL, 0)));
        when(playerService.learnSkillFromManual(PLAYER_ID, 111001L)).thenReturn(skill("BASIC_SWORD_QI", "基础剑气"));
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        var response = inventoryService.useItem(PLAYER_ID, 111001L, 99);

        Assertions.assertThat(response.messages()).contains("领悟功法：基础剑气");
        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1);
        verify(playerService).learnSkillFromManual(PLAYER_ID, 111001L);
        verify(statusEffectMapper, never()).upsertStatusEffect(anyLong(), anyLong(), anyString(), anyString(), anyString(), anyInt(), anyInt(), anyString(), anyString(), any(LocalDateTime.class));
        verify(goalService).recordAction(eq(PLAYER_ID), eq("LEARN_SKILL"), eq(1), eq("{\"itemCode\":\"SKILL_MANUAL_BASIC_SWORD_QI\",\"skillId\":1001,\"skillCode\":\"BASIC_SWORD_QI\",\"action\":\"manual\"}"));
        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("USE_PILL"), anyInt(), anyString());
    }

    @Test
    void useItemWithLegendaryPillAddsNoToxin() {
        ItemTemplate legendary = new ItemTemplate();
        legendary.setId(6044L);
        legendary.setCode("NASCENT_REVIVE_PILL");
        legendary.setName("元婴养魂丹");
        legendary.setItemType("PILL");
        legendary.setRarity("LEGENDARY");
        legendary.setRealmRequired("QI_REFINING");
        legendary.setEffectJson("{\"effects\":[{\"type\":\"HEAL_HP\",\"value\":72}]}");
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6044L));
        when(itemTemplateMapper.selectById(6044L)).thenReturn(legendary);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(50, 120, 10, 80, 18, 8, 236));
        when(playerService.isInCultivation(any(Player.class))).thenReturn(false);
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(itemEffectParser.parse(anyString())).thenReturn(List.of(
                new ItemEffectSpec(ItemEffectType.HEAL_HP, 72)));
        when(playerMapper.applyItemEffectStats(anyLong(), anyInt(), anyInt(), anyLong(), anyInt(), anyInt())).thenReturn(1);
        // LEGENDARY 每颗 0 层丹毒
        when(gameConfigService.intValue(eq("pill.toxin.per_pill.legendary"), anyInt())).thenReturn(0);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        inventoryService.useItem(PLAYER_ID, 6044L, 1);

        // LEGENDARY 无毒：不应调用 upsertStatusEffect
        verify(statusEffectMapper, never()).upsertStatusEffect(
                anyLong(), anyLong(), anyString(), anyString(), anyString(),
                anyInt(), anyInt(), anyString(), anyString(), any(LocalDateTime.class));
    }

    @Test
    void equipItemConsumesOneEquipmentAndCreatesSlotRecord() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(itemTemplateMapper.selectById(6101L)).thenReturn(weapon());
        when(equipmentEffectParser.parse(anyString())).thenReturn(new EquipmentEffect("WEAPON", 0, 0, 6, 0));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6101L));
        when(playerEquipmentMapper.selectOne(any())).thenReturn(null);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);

        inventoryService.equipItem(PLAYER_ID, 6101L);

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1);
        ArgumentCaptor<PlayerEquipment> captor = ArgumentCaptor.forClass(PlayerEquipment.class);
        verify(playerEquipmentMapper).insert(captor.capture());
        Assertions.assertThat(captor.getValue().getLevel()).isEqualTo(1);
        Assertions.assertThat(captor.getValue().getAffixJson()).isEqualTo("{}");
        Assertions.assertThat(captor.getValue().getDurability()).isEqualTo(100);
        Assertions.assertThat(captor.getValue().getMaxDurability()).isEqualTo(100);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("EQUIP_ITEM"), eq(1), anyString());
    }

    @Test
    void equipItemDoesNotCreateRecordWhenConditionalDecrementFails() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(itemTemplateMapper.selectById(6101L)).thenReturn(weapon());
        when(equipmentEffectParser.parse(anyString())).thenReturn(new EquipmentEffect("WEAPON", 0, 0, 6, 0));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6101L));
        when(playerEquipmentMapper.selectOne(any())).thenReturn(null);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(0);

        assertThatThrownBy(() -> inventoryService.equipItem(PLAYER_ID, 6101L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("背包装备数量不足");

        verify(playerEquipmentMapper, never()).insert(any(PlayerEquipment.class));
    }

    @Test
    void unequipItemReturnsEquipmentToInventoryAndCapsVitals() {
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(20L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        when(playerEquipmentMapper.selectOne(any())).thenReturn(equipment);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(50, 120, 10, 80, 18, 8, 236));

        inventoryService.unequipItem(PLAYER_ID, 6101L);

        verify(playerEquipmentMapper).deleteById(20L);
        verify(playerItemMapper).upsertQuantity(anyLong(), eq(PLAYER_ID), eq(6101L), eq(1), eq("BOUND"));
        verify(playerMapper).capVitals(PLAYER_ID, 120, 80);
    }

    @Test
    void autoEquipChoosesBetterEquipmentFromInventory() {
        PlayerEquipment current = new PlayerEquipment();
        current.setId(30L);
        current.setPlayerId(PLAYER_ID);
        current.setSlot("WEAPON");
        current.setItemTemplateId(6101L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.selectList(any())).thenReturn(List.of(playerItem(1, 6102L)));
        when(itemTemplateMapper.selectById(6101L)).thenReturn(weapon());
        when(itemTemplateMapper.selectById(6102L)).thenReturn(strongerWeapon());
        when(equipmentEffectParser.parse("{\"slot\":\"WEAPON\",\"attack\":6}")).thenReturn(new EquipmentEffect("WEAPON", 0, 0, 6, 0));
        when(equipmentEffectParser.parse("{\"slot\":\"WEAPON\",\"attack\":10}")).thenReturn(new EquipmentEffect("WEAPON", 0, 0, 10, 0));
        when(playerEquipmentMapper.selectOne(any())).thenReturn(current, current);
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6102L));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);

        inventoryService.autoEquip(PLAYER_ID);

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).upsertQuantity(anyLong(), eq(PLAYER_ID), eq(6101L), eq(1), eq("BOUND"));
        verify(playerEquipmentMapper).deleteById(30L);
        verify(playerEquipmentMapper).insert(any(PlayerEquipment.class));
    }

    @Test
    void sellItemOnlyConsumesInventoryEquipmentAndAddsSpiritStone() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(itemTemplateMapper.selectById(6101L)).thenReturn(weapon());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(2, 6101L));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(equipmentEffectParser.parse("{\"slot\":\"WEAPON\",\"attack\":6}")).thenReturn(new EquipmentEffect("WEAPON", 0, 0, 6, 0));
        when(playerMapper.addRewardStats(PLAYER_ID, 0, 192L)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        SellItemResponse response = inventoryService.sellItem(PLAYER_ID, 6101L, 2);

        Assertions.assertThat(response.gainedSpiritStone()).isEqualTo(192L);
        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 2);
        verify(playerMapper).addRewardStats(PLAYER_ID, 0, 192L);
        verify(playerEquipmentMapper, never()).deleteById(anyLong());
    }

    @Test
    void sellItemRejectsNonInventoryEquipment() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(itemTemplateMapper.selectById(6101L)).thenReturn(weapon());
        when(playerItemMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> inventoryService.sellItem(PLAYER_ID, 6101L, 1))
                .isInstanceOf(BusinessException.class)
                .hasMessage("背包装备数量不足");

        verify(playerEquipmentMapper, never()).deleteById(anyLong());
        verify(playerMapper, never()).addRewardStats(anyLong(), anyLong(), anyLong());
    }

    @Test
    void upgradeEquipmentSpendsSpiritStoneAndIncrementsLevel() {
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(20L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        equipment.setLevel(2);
        equipment.setAffixJson("{}");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerEquipmentMapper.selectOne(any())).thenReturn(equipment);
        when(itemTemplateMapper.selectById(6101L)).thenReturn(weapon());
        when(gameConfigService.requiredValue("equipment.upgrade.material_code")).thenReturn("WOLF_FANG");
        when(itemTemplateMapper.selectOne(any())).thenReturn(wolfFang());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3, 6004L));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerService.equipmentUpgradeSpiritStoneCost(2)).thenReturn(240L);
        when(playerService.maxEquipmentLevel()).thenReturn(10);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 240L)).thenReturn(1);
        when(playerEquipmentMapper.upgrade(20L, PLAYER_ID, 2, 10)).thenReturn(1);
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(50, 120, 10, 80, 18, 8, 236));

        inventoryService.upgradeEquipment(PLAYER_ID, new UpgradeEquipmentRequest(20L));

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 2);
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 240L);
        verify(playerEquipmentMapper).upgrade(20L, PLAYER_ID, 2, 10);
        verify(playerMapper).capVitals(PLAYER_ID, 120, 80);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("UPGRADE_EQUIPMENT"), eq(1), eq("{\"equipmentId\":\"20\",\"itemCode\":\"IRONWOOD_SWORD\"}"));
    }

    @Test
    void upgradeEquipmentRejectsWhenMaterialIsMissingBeforeSpendingSpiritStone() {
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(20L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        equipment.setLevel(3);
        equipment.setAffixJson("{}");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.maxEquipmentLevel()).thenReturn(10);
        when(playerEquipmentMapper.selectOne(any())).thenReturn(equipment);
        when(gameConfigService.requiredValue("equipment.upgrade.material_code")).thenReturn("WOLF_FANG");
        when(itemTemplateMapper.selectOne(any())).thenReturn(wolfFang());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6004L));

        assertThatThrownBy(() -> inventoryService.upgradeEquipment(PLAYER_ID, new UpgradeEquipmentRequest(20L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("狼妖牙不足，强化需要 3");

        verify(playerItemMapper, never()).decrementQuantity(anyLong(), anyLong(), anyInt());
        verify(playerMapper, never()).spendSpiritStone(anyLong(), anyLong());
        verify(playerEquipmentMapper, never()).upgrade(anyLong(), anyLong(), anyInt(), anyInt());
    }

    @Test
    void upgradeEquipmentRejectsMaxLevel() {
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(20L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        equipment.setLevel(10);
        equipment.setAffixJson("{}");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.maxEquipmentLevel()).thenReturn(10);
        when(playerEquipmentMapper.selectOne(any())).thenReturn(equipment);

        assertThatThrownBy(() -> inventoryService.upgradeEquipment(PLAYER_ID, new UpgradeEquipmentRequest(20L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("装备已强化至当前上限");

        verify(playerMapper, never()).spendSpiritStone(anyLong(), anyLong());
        verify(playerEquipmentMapper, never()).upgrade(anyLong(), anyLong(), anyInt(), anyInt());
    }

    @Test
    void repairEquipmentSpendsMissingDurabilityCostMaterialsAndRestoresDurability() {
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(20L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        equipment.setDurability(88);
        equipment.setMaxDurability(100);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerEquipmentMapper.selectOne(any())).thenReturn(equipment);
        when(gameConfigService.requiredValue("equipment.repair.material_code")).thenReturn("SPIRIT_HERB");
        when(gameConfigService.requiredPositiveInt("equipment.repair.durability_per_material")).thenReturn(20);
        when(itemTemplateMapper.selectOne(any())).thenReturn(spiritHerb());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(2, 6003L));
        when(playerMapper.spendSpiritStone(PLAYER_ID, 36L)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerEquipmentMapper.repair(20L, PLAYER_ID)).thenReturn(1);

        inventoryService.repairEquipment(PLAYER_ID, 20L);

        verify(playerMapper).spendSpiritStone(PLAYER_ID, 36L);
        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1);
        verify(playerEquipmentMapper).repair(20L, PLAYER_ID);
    }

    @Test
    void repairEquipmentRejectsWhenRepairMaterialIsMissing() {
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(20L);
        equipment.setPlayerId(PLAYER_ID);
        equipment.setSlot("WEAPON");
        equipment.setItemTemplateId(6101L);
        equipment.setDurability(40);
        equipment.setMaxDurability(100);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerEquipmentMapper.selectOne(any())).thenReturn(equipment);
        when(gameConfigService.requiredValue("equipment.repair.material_code")).thenReturn("SPIRIT_HERB");
        when(gameConfigService.requiredPositiveInt("equipment.repair.durability_per_material")).thenReturn(20);
        when(itemTemplateMapper.selectOne(any())).thenReturn(spiritHerb());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6003L));

        assertThatThrownBy(() -> inventoryService.repairEquipment(PLAYER_ID, 20L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("凝露草不足，修理需要 3");

        verify(playerMapper, never()).spendSpiritStone(anyLong(), anyLong());
        verify(playerItemMapper, never()).decrementQuantity(anyLong(), anyLong(), anyInt());
        verify(playerEquipmentMapper, never()).repair(anyLong(), anyLong());
    }

    private PlayerItem playerItem(int quantity) {
        return playerItem(quantity, 6001L);
    }

    private PlayerItem playerItem(int quantity, Long itemTemplateId) {
        PlayerItem item = new PlayerItem();
        item.setId(PLAYER_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(itemTemplateId);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private ItemTemplate healPill() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6001L);
        item.setCode("LOW_HEAL_PILL");
        item.setName("小还丹");
        item.setItemType("PILL");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"effects\":[{\"type\":\"HEAL_HP\",\"value\":45}]}");
        return item;
    }

    private ItemTemplate qiPill() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6002L);
        item.setCode("LOW_QI_PILL");
        item.setName("凝气丹");
        item.setItemType("PILL");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"effects\":[{\"type\":\"RESTORE_MP\",\"value\":35},{\"type\":\"ADD_EXP\",\"value\":40}]}");
        return item;
    }

    private ItemTemplate skillManual() {
        ItemTemplate item = new ItemTemplate();
        item.setId(111001L);
        item.setCode("SKILL_MANUAL_BASIC_SWORD_QI");
        item.setName("基础剑气玉简");
        item.setItemType("SKILL_MANUAL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"effects\":[{\"type\":\"UNLOCK_SKILL\"}]}");
        item.setDescription("记载基础剑气的玉简。");
        item.setEnabled(1);
        return item;
    }

    private Skill skill(String code, String name) {
        Skill skill = new Skill();
        skill.setId(1001L);
        skill.setCode(code);
        skill.setName(name);
        return skill;
    }

    private ItemTemplate spiritHerb() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6003L);
        item.setCode("SPIRIT_HERB");
        item.setName("凝露草");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"effects\":[]}");
        item.setDescription("常见灵草，可作为后续炼丹材料。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate wolfFang() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6004L);
        item.setCode("WOLF_FANG");
        item.setName("狼妖牙");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"effects\":[]}");
        item.setDescription("低阶妖兽材料，可用于后续装备打造。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate catalogItem(Long id, String code, String name, String itemType, String rarity, String realmRequired, int enabled) {
        ItemTemplate item = new ItemTemplate();
        item.setId(id);
        item.setCode(code);
        item.setName(name);
        item.setItemType(itemType);
        item.setRarity(rarity);
        item.setRealmRequired(realmRequired);
        item.setEffectJson("{\"effects\":[]}");
        item.setDescription("测试描述");
        item.setEnabled(enabled);
        return item;
    }

    private ItemTemplate weapon() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6101L);
        item.setCode("IRONWOOD_SWORD");
        item.setName("铁木剑");
        item.setItemType("EQUIPMENT");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"slot\":\"WEAPON\",\"attack\":6}");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate strongerWeapon() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6102L);
        item.setCode("IRONWOOD_SWORD_PLUS");
        item.setName("精炼铁木剑");
        item.setItemType("EQUIPMENT");
        item.setRealmRequired("QI_REFINING");
        item.setEffectJson("{\"slot\":\"WEAPON\",\"attack\":10}");
        item.setEnabled(1);
        return item;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setExp(0L);
        player.setHp(50);
        player.setMaxHp(120);
        player.setMp(10);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        return player;
    }
}
