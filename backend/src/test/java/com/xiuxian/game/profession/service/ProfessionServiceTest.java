package com.xiuxian.game.profession.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.profession.entity.CraftSession;
import com.xiuxian.game.profession.entity.PlayerProfession;
import com.xiuxian.game.profession.entity.ProfessionTemplate;
import com.xiuxian.game.profession.entity.RecipeTemplate;
import com.xiuxian.game.profession.mapper.CraftSessionMapper;
import com.xiuxian.game.profession.mapper.PlayerProfessionMapper;
import com.xiuxian.game.profession.mapper.ProfessionTemplateMapper;
import com.xiuxian.game.profession.mapper.RecipeInputMapper;
import com.xiuxian.game.profession.mapper.RecipeOutputMapper;
import com.xiuxian.game.profession.mapper.RecipeTemplateMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

class ProfessionServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long HERB_ITEM_ID = 88L;
    private static final long WOLF_FANG_ITEM_ID = 89L;
    private static final long CORE_LIGHT_FRAGMENT_ITEM_ID = 90L;
    private static final long RUIN_SWORD_FRAGMENT_ITEM_ID = 91L;
    private static final long ASH_HEART_CINDER_ITEM_ID = 92L;
    private static final long BRINE_SPIRIT_INK_ITEM_ID = 93L;
    private static final long ASH_RESONANCE_BELL_ITEM_ID = 94L;
    private static final long CORE_PATTERN_TALISMAN_ITEM_ID = 95L;
    private static final long BLACK_IRON_ORE_ITEM_ID = 96L;
    private static final long IRON_VEIN_CORE_ITEM_ID = 97L;

    private ProfessionTemplateMapper professionTemplateMapper;
    private PlayerProfessionMapper playerProfessionMapper;
    private RecipeTemplateMapper recipeTemplateMapper;
    private RecipeInputMapper recipeInputMapper;
    private RecipeOutputMapper recipeOutputMapper;
    private CraftSessionMapper craftSessionMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private InventoryService inventoryService;
    private ItemCatalogSourceService itemCatalogSourceService;
    private PlayerService playerService;
    private GoalService goalService;
    private GameConfigService gameConfigService;
    private ProfessionService professionService;

    @BeforeEach
    void setUp() {
        professionTemplateMapper = mock(ProfessionTemplateMapper.class);
        playerProfessionMapper = mock(PlayerProfessionMapper.class);
        recipeTemplateMapper = mock(RecipeTemplateMapper.class);
        recipeInputMapper = mock(RecipeInputMapper.class);
        recipeOutputMapper = mock(RecipeOutputMapper.class);
        craftSessionMapper = mock(CraftSessionMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        inventoryService = mock(InventoryService.class);
        itemCatalogSourceService = mock(ItemCatalogSourceService.class);
        playerService = mock(PlayerService.class);
        goalService = mock(GoalService.class);
        gameConfigService = mock(GameConfigService.class);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.lockPlayerForUpdate(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(playerService.realmIndex("NASCHANT_SOUL")).thenReturn(3);
        when(gameConfigService.requiredPositiveInt("profession.max_level")).thenReturn(10);
        when(gameConfigService.requiredLong("profession.level_exp_base")).thenReturn(100L);
        professionService = new ProfessionService(
                professionTemplateMapper,
                playerProfessionMapper,
                recipeTemplateMapper,
                recipeInputMapper,
                recipeOutputMapper,
                craftSessionMapper,
                itemTemplateMapper,
                playerItemMapper,
                playerService,
                inventoryService,
                itemCatalogSourceService,
                new ObjectMapper(),
                goalService,
                mock(RealtimeEventService.class),
                gameConfigService
        );
    }

    @Test
    void craftConsumesMaterialsGrantsOutputAndRecordsProgress() {
        stubCatalog();
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession(1, 12L)));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of(playerItem(1)));
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE");

        verify(playerProfessionMapper).upsertInitial(any(), eq(PLAYER_ID), eq("ALCHEMY"));
        verify(playerItemMapper).decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 2);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(6001L), eq(1), eq("BOUND"));
        verify(playerProfessionMapper).addExp(PLAYER_ID, "ALCHEMY", 12L);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("PROFESSION_CRAFT"), eq(1), eq("{\"recipeCode\":\"LOW_HEAL_PILL_RECIPE\"}"));

        ArgumentCaptor<CraftSession> captor = ArgumentCaptor.forClass(CraftSession.class);
        verify(craftSessionMapper).insert(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("SUCCESS");
        assertThat(captor.getValue().getResultJson()).contains("professionExp");
        assertThat(response.messages()).containsExactly("炼制小还丹成功：获得 小还丹 x1，副业经验 +12");
        assertThat(response.overview().recipes()).hasSize(1);
    }

    @Test
    void craftRejectsWhenMaterialsAreMissing() {
        stubCatalog();
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1));

        assertThatThrownBy(() -> professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("凝露草不足：1/2");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(PLAYER_ID), eq(2));
        verify(playerItemMapper, never()).upsertQuantity(any(), eq(PLAYER_ID), eq(6001L), eq(1), eq("BOUND"));
        verify(craftSessionMapper, never()).insert(any(CraftSession.class));
        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("PROFESSION_CRAFT"), eq(1), any());
    }

    @Test
    void craftRejectsWhenProfessionIsNotSelected() {
        stubCatalog();
        when(playerProfessionMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("请先选择副业");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(PLAYER_ID), any(Integer.class));
    }

    @Test
    void selectRejectsChangingProfessionAfterChoice() {
        stubCatalog();
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession("ALCHEMY", 1, 0L));

        assertThatThrownBy(() -> professionService.select(PLAYER_ID, "ARTIFACT"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已选择副业，不能更改");
    }

    @Test
    void selectUnlocksAtFoundationFirstLevel() {
        stubCatalog();
        when(playerProfessionMapper.selectOne(any())).thenReturn(null);
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of());

        professionService.select(PLAYER_ID, "ALCHEMY");

        verify(playerProfessionMapper).upsertSelected(any(), eq(PLAYER_ID), eq("ALCHEMY"));
    }

    @Test
    void selectLocksPlayerBeforeCheckingExistingSelection() {
        stubCatalog();
        when(playerProfessionMapper.selectOne(any())).thenReturn(null);
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of());

        professionService.select(PLAYER_ID, "ALCHEMY");

        InOrder inOrder = inOrder(playerService, playerProfessionMapper);
        inOrder.verify(playerService).lockPlayerForUpdate(PLAYER_ID);
        inOrder.verify(playerProfessionMapper).selectOne(any());
        inOrder.verify(playerProfessionMapper).upsertSelected(any(), eq(PLAYER_ID), eq("ALCHEMY"));
    }

    @Test
    void selectRejectsAtQiRefiningNinthLevel() {
        Player player = player();
        player.setRealm("QI_REFINING");
        player.setRealmLevel(9);
        when(playerService.lockPlayerForUpdate(PLAYER_ID)).thenReturn(player);
        stubCatalog();

        assertThatThrownBy(() -> professionService.select(PLAYER_ID, "ALCHEMY"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("筑基 1 层后才能选择副业");

        verify(playerProfessionMapper, never()).upsertSelected(any(), eq(PLAYER_ID), eq("ALCHEMY"));
    }

    @Test
    void craftAutoLevelsProfessionAndKeepsOverflowExp() {
        stubCatalog();
        RecipeTemplate recipe = lowHealRecipe();
        recipe.setProfessionExp(16);
        when(professionTemplateMapper.selectOne(any())).thenReturn(alchemyProfession());
        when(recipeTemplateMapper.selectOne(any())).thenReturn(recipe);
        when(recipeInputMapper.selectInputsByRecipe(12101L)).thenReturn(List.of(new RecipeInputMapper.ItemQuantityRow("SPIRIT_HERB", 2)));
        when(recipeOutputMapper.selectOutputsByRecipe(12101L)).thenReturn(List.of(new RecipeOutputMapper.ItemQuantityRow("LOW_HEAL_PILL", 1)));
        PlayerProfession before = playerProfession(1, 90L);
        PlayerProfession afterAdd = playerProfession(1, 106L);
        when(playerProfessionMapper.selectOne(any())).thenReturn(before, before, afterAdd);
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession(2, 6L)));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of(playerItem(1)));
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE");

        verify(playerProfessionMapper).addExp(PLAYER_ID, "ALCHEMY", 16L);
        verify(playerProfessionMapper).updateProgress(PLAYER_ID, "ALCHEMY", 2, 6L);
        assertThat(response.messages()).containsExactly(
                "炼制小还丹成功：获得 小还丹 x1，副业经验 +16",
                "炼丹提升至 Lv.2"
        );
    }

    @Test
    void craftRejectsNonPositiveInputQuantityBeforeMutatingInventory() {
        stubCatalog();
        when(professionTemplateMapper.selectOne(any())).thenReturn(alchemyProfession());
        when(recipeTemplateMapper.selectOne(any())).thenReturn(lowHealRecipe());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L), playerProfession(1, 0L));
        when(recipeInputMapper.selectInputsByRecipe(12101L)).thenReturn(List.of(new RecipeInputMapper.ItemQuantityRow("SPIRIT_HERB", -1)));
        when(recipeOutputMapper.selectOutputsByRecipe(12101L)).thenReturn(List.of(new RecipeOutputMapper.ItemQuantityRow("LOW_HEAL_PILL", 1)));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));

        assertThatThrownBy(() -> professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("配方材料数量必须为正数：SPIRIT_HERB");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(PLAYER_ID), any(Integer.class));
        verify(playerItemMapper, never()).upsertQuantity(any(), eq(PLAYER_ID), any(), any(Integer.class), any());
        verify(craftSessionMapper, never()).insert(any(CraftSession.class));
    }

    @Test
    void craftRejectsNonPositiveOutputQuantityBeforeMutatingInventory() {
        stubCatalog();
        when(professionTemplateMapper.selectOne(any())).thenReturn(alchemyProfession());
        when(recipeTemplateMapper.selectOne(any())).thenReturn(lowHealRecipe());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L), playerProfession(1, 0L));
        when(recipeInputMapper.selectInputsByRecipe(12101L)).thenReturn(List.of(new RecipeInputMapper.ItemQuantityRow("SPIRIT_HERB", 2)));
        when(recipeOutputMapper.selectOutputsByRecipe(12101L)).thenReturn(List.of(new RecipeOutputMapper.ItemQuantityRow("LOW_HEAL_PILL", 0)));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));

        assertThatThrownBy(() -> professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("配方产物数量必须为正数：LOW_HEAL_PILL");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(PLAYER_ID), any(Integer.class));
        verify(playerItemMapper, never()).upsertQuantity(any(), eq(PLAYER_ID), any(), any(Integer.class), any());
        verify(craftSessionMapper, never()).insert(any(CraftSession.class));
    }

    @Test
    void craftLocksPlayerBeforeMutatingMaterials() {
        stubCatalog();
        when(professionTemplateMapper.selectOne(any())).thenReturn(alchemyProfession());
        when(recipeTemplateMapper.selectOne(any())).thenReturn(lowHealRecipe());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L), playerProfession(1, 0L));
        when(recipeInputMapper.selectInputsByRecipe(12101L)).thenReturn(List.of(new RecipeInputMapper.ItemQuantityRow("SPIRIT_HERB", 2)));
        when(recipeOutputMapper.selectOutputsByRecipe(12101L)).thenReturn(List.of(new RecipeOutputMapper.ItemQuantityRow("LOW_HEAL_PILL", 1)));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        professionService.craft(PLAYER_ID, "LOW_HEAL_PILL_RECIPE");

        InOrder inOrder = inOrder(playerService, playerItemMapper);
        inOrder.verify(playerService).lockPlayerForUpdate(PLAYER_ID);
        inOrder.verify(playerItemMapper).decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 2);
    }

    @Test
    void battleDropMaterialRecipeConsumesWolfFangAndGrantsOutput() {
        stubCatalog(boneTemperingRecipe());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession(1, 18L)));
        when(playerItemMapper.selectOne(any())).thenReturn(wolfFangItem(1), playerItem(1));
        when(playerItemMapper.decrementQuantity(WOLF_FANG_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "BONE_TEMPERING_POWDER_RECIPE");

        verify(playerItemMapper).decrementQuantity(WOLF_FANG_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).decrementQuantity(HERB_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(6008L), eq(1), eq("BOUND"));
        verify(playerProfessionMapper).addExp(PLAYER_ID, "ALCHEMY", 18L);
        assertThat(response.messages()).containsExactly("炼制淬骨散成功：获得 淬骨散 x1，副业经验 +18");
    }

    @Test
    void goldenCoreArtifactRecipeConsumesCoreMaterialsAndRecordsProgress() {
        stubCatalog(coreLightSwordRecipe(), coreLightCatalog());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession("ARTIFACT", 5, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession("ARTIFACT", 5, 90L)));
        when(playerItemMapper.selectOne(any())).thenReturn(coreLightFragmentItem(2), ruinSwordFragmentItem(1), ashHeartCinderItem(1));
        when(playerItemMapper.decrementQuantity(CORE_LIGHT_FRAGMENT_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(RUIN_SWORD_FRAGMENT_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(ASH_HEART_CINDER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "CORE_LIGHT_SWORD_RECIPE");

        verify(playerItemMapper).decrementQuantity(CORE_LIGHT_FRAGMENT_ITEM_ID, PLAYER_ID, 2);
        verify(playerItemMapper).decrementQuantity(RUIN_SWORD_FRAGMENT_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).decrementQuantity(ASH_HEART_CINDER_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(6115L), eq(1), eq("BOUND"));
        verify(playerProfessionMapper).addExp(PLAYER_ID, "ARTIFACT", 90L);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("PROFESSION_CRAFT"), eq(1), eq("{\"recipeCode\":\"CORE_LIGHT_SWORD_RECIPE\"}"));
        assertThat(response.messages()).containsExactly("锻造丹光小剑成功：获得 丹光小剑 x1，副业经验 +90");
    }

    @Test
    void mineSwordBlankEdgeRecipeConsumesFoundationMaterialsAndRecordsProgress() {
        stubCatalog(mineSwordBlankEdgeRecipe(), mineSwordBlankEdgeCatalog());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession("ARTIFACT", 3, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession("ARTIFACT", 3, 52L)));
        when(playerItemMapper.selectOne(any())).thenReturn(ruinSwordFragmentItem(1), blackIronOreItem(2), ironVeinCoreItem(1));
        when(playerItemMapper.decrementQuantity(RUIN_SWORD_FRAGMENT_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(BLACK_IRON_ORE_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(IRON_VEIN_CORE_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "MINE_SWORD_BLANK_EDGE_RECIPE");

        verify(playerItemMapper).decrementQuantity(RUIN_SWORD_FRAGMENT_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).decrementQuantity(BLACK_IRON_ORE_ITEM_ID, PLAYER_ID, 2);
        verify(playerItemMapper).decrementQuantity(IRON_VEIN_CORE_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(6118L), eq(1), eq("BOUND"));
        verify(playerProfessionMapper).addExp(PLAYER_ID, "ARTIFACT", 52L);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("PROFESSION_CRAFT"), eq(1), eq("{\"recipeCode\":\"MINE_SWORD_BLANK_EDGE_RECIPE\"}"));
        assertThat(response.messages()).containsExactly("锻造矿槽温锋剑成功：获得 矿槽温锋剑 x1，副业经验 +52");
    }

    @Test
    void goldenCorePatternTalismanRecipeConsumesClueMaterialsAndRecordsProgress() {
        stubCatalog(corePatternTalismanRecipe(), corePatternCatalog());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession("TALISMAN", 5, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession("TALISMAN", 5, 86L)));
        when(playerItemMapper.selectOne(any())).thenReturn(coreLightFragmentItem(1), brineSpiritInkItem(2), ashResonanceBellItem(1));
        when(playerItemMapper.decrementQuantity(CORE_LIGHT_FRAGMENT_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(BRINE_SPIRIT_INK_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(ASH_RESONANCE_BELL_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "CORE_PATTERN_TALISMAN_RECIPE");

        verify(playerItemMapper).decrementQuantity(CORE_LIGHT_FRAGMENT_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).decrementQuantity(BRINE_SPIRIT_INK_ITEM_ID, PLAYER_ID, 2);
        verify(playerItemMapper).decrementQuantity(ASH_RESONANCE_BELL_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(6116L), eq(1), eq("BOUND"));
        verify(playerProfessionMapper).addExp(PLAYER_ID, "TALISMAN", 86L);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("PROFESSION_CRAFT"), eq(1), eq("{\"recipeCode\":\"CORE_PATTERN_TALISMAN_RECIPE\"}"));
        assertThat(response.messages()).containsExactly("绘制丹纹护符成功：获得 丹纹护符 x1，副业经验 +86");
    }

    @Test
    void goldenCorePatternSettledCharmRecipeConsumesCorridorMaterialsAndRecordsProgress() {
        stubCatalog(corePatternSettledCharmRecipe(), corePatternSettledCatalog());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession("TALISMAN", 5, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession("TALISMAN", 5, 94L)));
        when(playerItemMapper.selectOne(any())).thenReturn(corePatternTalismanItem(1), coreLightFragmentItem(2), brineSpiritInkItem(2));
        when(playerItemMapper.decrementQuantity(CORE_PATTERN_TALISMAN_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(CORE_LIGHT_FRAGMENT_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(BRINE_SPIRIT_INK_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = professionService.craft(PLAYER_ID, "CORE_PATTERN_SETTLED_CHARM_RECIPE");

        verify(playerItemMapper).decrementQuantity(CORE_PATTERN_TALISMAN_ITEM_ID, PLAYER_ID, 1);
        verify(playerItemMapper).decrementQuantity(CORE_LIGHT_FRAGMENT_ITEM_ID, PLAYER_ID, 2);
        verify(playerItemMapper).decrementQuantity(BRINE_SPIRIT_INK_ITEM_ID, PLAYER_ID, 2);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(6117L), eq(1), eq("BOUND"));
        verify(playerProfessionMapper).addExp(PLAYER_ID, "TALISMAN", 94L);
        verify(goalService).recordAction(eq(PLAYER_ID), eq("PROFESSION_CRAFT"), eq(1), eq("{\"recipeCode\":\"CORE_PATTERN_SETTLED_CHARM_RECIPE\"}"));
        assertThat(response.messages()).containsExactly("重调丹纹定佩成功：获得 丹纹定佩 x1，副业经验 +94");
    }

    @Test
    void overviewBatchesRecipeMaterialSourcesWithoutFullCatalogCache() {
        stubCatalog(boneTemperingRecipe());
        when(playerProfessionMapper.selectOne(any())).thenReturn(playerProfession(1, 0L));
        when(playerProfessionMapper.selectList(any())).thenReturn(List.of(playerProfession(1, 0L)));
        when(playerItemMapper.selectList(any())).thenReturn(List.of(wolfFangItem(1), playerItem(1)));
        ItemCatalogSourceResponse dropSource = new ItemCatalogSourceResponse("NPC_DROP", "灰鬃狼妖", "战胜后掉落，概率 35%", "/battle");
        ItemCatalogSourceResponse gatherSource = new ItemCatalogSourceResponse("WORLD_NODE", "青云坊", "采集 x1", "/world");
        when(itemCatalogSourceService.sourcesByItemCode(any(), any())).thenReturn(Map.of(
                "WOLF_FANG", List.of(dropSource),
                "SPIRIT_HERB", List.of(gatherSource)
        ));

        var response = professionService.overview(PLAYER_ID);

        assertThat(response.recipes()).hasSize(1);
        assertThat(response.recipes().get(0).requirements())
                .extracting(requirement -> requirement.sources().get(0))
                .containsExactly(dropSource, gatherSource);
        verify(itemCatalogSourceService).sourcesByItemCode(any(), any());
        verify(itemCatalogSourceService, never()).allSourcesByCode();
        verify(itemCatalogSourceService, never()).sourcesForCode(any());
    }

    private void stubCatalog() {
        stubCatalog(lowHealRecipe());
    }

    private void stubCatalog(RecipeTemplate recipe) {
        stubCatalog(recipe, List.of(spiritHerb(), wolfFang(), healPill(), boneTemperingPowder()));
    }

    private void stubCatalog(RecipeTemplate recipe, List<ItemTemplate> items) {
        ProfessionTemplate alchemy = alchemyProfession();
        ProfessionTemplate artifact = new ProfessionTemplate();
        artifact.setId(12002L);
        artifact.setCode("ARTIFACT");
        artifact.setName("炼器");
        artifact.setDescription("锻造装备");
        artifact.setEnabled(1);

        when(recipeTemplateMapper.selectOne(any())).thenReturn(recipe);
        when(recipeTemplateMapper.selectList(any())).thenReturn(List.of(recipe));
        when(professionTemplateMapper.selectOne(any())).thenReturn(alchemy, artifact);
        when(professionTemplateMapper.selectList(any())).thenReturn(List.of(alchemy, artifact));
        when(itemTemplateMapper.selectList(any())).thenReturn(items);
        stubRecipeRows(recipe);
    }

    private ProfessionTemplate alchemyProfession() {
        ProfessionTemplate alchemy = new ProfessionTemplate();
        alchemy.setId(12001L);
        alchemy.setCode("ALCHEMY");
        alchemy.setName("炼丹");
        alchemy.setDescription("炼制补给");
        alchemy.setEnabled(1);
        return alchemy;
    }

    private RecipeTemplate lowHealRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12101L);
        recipe.setCode("LOW_HEAL_PILL_RECIPE");
        recipe.setProfessionCode("ALCHEMY");
        recipe.setName("炼制小还丹");
        recipe.setMinLevel(1);
        recipe.setUsageTagsJson("[\"探索补给\",\"战斗恢复\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        recipe.setProfessionExp(12);
        return recipe;
    }

    private RecipeTemplate boneTemperingRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12103L);
        recipe.setCode("BONE_TEMPERING_POWDER_RECIPE");
        recipe.setProfessionCode("ALCHEMY");
        recipe.setName("炼制淬骨散");
        recipe.setMinLevel(1);
        recipe.setUsageTagsJson("[\"战斗掉落\",\"体魄温养\",\"坊市流通\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        recipe.setProfessionExp(18);
        return recipe;
    }

    private RecipeTemplate coreLightSwordRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12123L);
        recipe.setCode("CORE_LIGHT_SWORD_RECIPE");
        recipe.setProfessionCode("ARTIFACT");
        recipe.setName("锻造丹光小剑");
        recipe.setMinLevel(5);
        recipe.setUsageTagsJson("[\"金丹初期\",\"遗迹剑意\",\"丹光炼器\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        recipe.setProfessionExp(90);
        return recipe;
    }

    private RecipeTemplate corePatternTalismanRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12124L);
        recipe.setCode("CORE_PATTERN_TALISMAN_RECIPE");
        recipe.setProfessionCode("TALISMAN");
        recipe.setName("绘制丹纹护符");
        recipe.setMinLevel(5);
        recipe.setUsageTagsJson("[\"金丹初期\",\"丹纹稳压\",\"制符护身\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        recipe.setProfessionExp(86);
        return recipe;
    }

    private RecipeTemplate corePatternSettledCharmRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12125L);
        recipe.setCode("CORE_PATTERN_SETTLED_CHARM_RECIPE");
        recipe.setProfessionCode("TALISMAN");
        recipe.setName("重调丹纹定佩");
        recipe.setMinLevel(5);
        recipe.setUsageTagsJson("[\"金丹初期\",\"丹纹回廊\",\"制符护身\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        recipe.setProfessionExp(94);
        return recipe;
    }

    private RecipeTemplate mineSwordBlankEdgeRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12126L);
        recipe.setCode("MINE_SWORD_BLANK_EDGE_RECIPE");
        recipe.setProfessionCode("ARTIFACT");
        recipe.setName("锻造矿槽温锋剑");
        recipe.setMinLevel(3);
        recipe.setUsageTagsJson("[\"筑基剑器\",\"矿槽锋意\",\"丹光小剑前置\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        recipe.setProfessionExp(52);
        return recipe;
    }

    private void stubRecipeRows(RecipeTemplate recipe) {
        when(recipeInputMapper.selectInputsByRecipe(recipe.getId())).thenReturn(recipeInputs(recipe.getCode()));
        when(recipeOutputMapper.selectOutputsByRecipe(recipe.getId())).thenReturn(recipeOutputs(recipe.getCode()));
    }

    private List<RecipeInputMapper.ItemQuantityRow> recipeInputs(String recipeCode) {
        return switch (recipeCode) {
            case "LOW_HEAL_PILL_RECIPE" -> List.of(new RecipeInputMapper.ItemQuantityRow("SPIRIT_HERB", 2));
            case "BONE_TEMPERING_POWDER_RECIPE" -> List.of(
                    new RecipeInputMapper.ItemQuantityRow("WOLF_FANG", 1),
                    new RecipeInputMapper.ItemQuantityRow("SPIRIT_HERB", 1)
            );
            case "CORE_LIGHT_SWORD_RECIPE" -> List.of(
                    new RecipeInputMapper.ItemQuantityRow("CORE_LIGHT_FRAGMENT", 2),
                    new RecipeInputMapper.ItemQuantityRow("RUIN_SWORD_FRAGMENT", 1),
                    new RecipeInputMapper.ItemQuantityRow("ASH_HEART_CINDER", 1)
            );
            case "MINE_SWORD_BLANK_EDGE_RECIPE" -> List.of(
                    new RecipeInputMapper.ItemQuantityRow("RUIN_SWORD_FRAGMENT", 1),
                    new RecipeInputMapper.ItemQuantityRow("BLACK_IRON_ORE", 2),
                    new RecipeInputMapper.ItemQuantityRow("IRON_VEIN_CORE", 1)
            );
            case "CORE_PATTERN_TALISMAN_RECIPE" -> List.of(
                    new RecipeInputMapper.ItemQuantityRow("CORE_LIGHT_FRAGMENT", 1),
                    new RecipeInputMapper.ItemQuantityRow("BRINE_SPIRIT_INK", 2),
                    new RecipeInputMapper.ItemQuantityRow("ASH_RESONANCE_BELL", 1)
            );
            case "CORE_PATTERN_SETTLED_CHARM_RECIPE" -> List.of(
                    new RecipeInputMapper.ItemQuantityRow("CORE_PATTERN_TALISMAN", 1),
                    new RecipeInputMapper.ItemQuantityRow("CORE_LIGHT_FRAGMENT", 2),
                    new RecipeInputMapper.ItemQuantityRow("BRINE_SPIRIT_INK", 2)
            );
            default -> List.of();
        };
    }

    private List<RecipeOutputMapper.ItemQuantityRow> recipeOutputs(String recipeCode) {
        return switch (recipeCode) {
            case "LOW_HEAL_PILL_RECIPE" -> List.of(new RecipeOutputMapper.ItemQuantityRow("LOW_HEAL_PILL", 1));
            case "BONE_TEMPERING_POWDER_RECIPE" -> List.of(new RecipeOutputMapper.ItemQuantityRow("BONE_TEMPERING_POWDER", 1));
            case "CORE_LIGHT_SWORD_RECIPE" -> List.of(new RecipeOutputMapper.ItemQuantityRow("CORE_LIGHT_SWORD", 1));
            case "MINE_SWORD_BLANK_EDGE_RECIPE" -> List.of(new RecipeOutputMapper.ItemQuantityRow("MINE_SWORD_BLANK_EDGE", 1));
            case "CORE_PATTERN_TALISMAN_RECIPE" -> List.of(new RecipeOutputMapper.ItemQuantityRow("CORE_PATTERN_TALISMAN", 1));
            case "CORE_PATTERN_SETTLED_CHARM_RECIPE" -> List.of(new RecipeOutputMapper.ItemQuantityRow("CORE_PATTERN_SETTLED_CHARM", 1));
            default -> List.of();
        };
    }

    private PlayerProfession playerProfession(int level, long exp) {
        return playerProfession("ALCHEMY", level, exp);
    }

    private PlayerProfession playerProfession(String professionCode, int level, long exp) {
        PlayerProfession profession = new PlayerProfession();
        profession.setId(1L);
        profession.setPlayerId(PLAYER_ID);
        profession.setProfessionCode(professionCode);
        profession.setLevel(level);
        profession.setExp(exp);
        profession.setSelected(1);
        return profession;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("FOUNDATION");
        player.setRealmLevel(1);
        return player;
    }

    private PlayerItem playerItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(HERB_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6003L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem wolfFangItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(WOLF_FANG_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6004L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem coreLightFragmentItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(CORE_LIGHT_FRAGMENT_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6028L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem ruinSwordFragmentItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(RUIN_SWORD_FRAGMENT_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6009L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem ashHeartCinderItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(ASH_HEART_CINDER_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6025L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem brineSpiritInkItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(BRINE_SPIRIT_INK_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6019L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem ashResonanceBellItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(ASH_RESONANCE_BELL_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6113L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem corePatternTalismanItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(CORE_PATTERN_TALISMAN_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6116L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem blackIronOreItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(BLACK_IRON_ORE_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6012L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private PlayerItem ironVeinCoreItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(IRON_VEIN_CORE_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(6020L);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private ItemTemplate spiritHerb() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6003L);
        item.setCode("SPIRIT_HERB");
        item.setName("凝露草");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");        item.setDescription("常见灵草");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate healPill() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6001L);
        item.setCode("LOW_HEAL_PILL");
        item.setName("小还丹");
        item.setItemType("PILL");
        item.setRarity("COMMON");        item.setDescription("恢复少量气血");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate wolfFang() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6004L);
        item.setCode("WOLF_FANG");
        item.setName("狼妖牙");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");        item.setDescription("低阶妖兽材料");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate boneTemperingPowder() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6008L);
        item.setCode("BONE_TEMPERING_POWDER");
        item.setName("淬骨散");
        item.setItemType("PILL");
        item.setRarity("UNCOMMON");        item.setDescription("药性猛烈，能短暂温养筋骨并推动修为。");
        item.setEnabled(1);
        return item;
    }

    private List<ItemTemplate> coreLightCatalog() {
        return List.of(coreLightFragment(), ruinSwordFragment(), ashHeartCinder(), coreLightSword());
    }

    private List<ItemTemplate> corePatternCatalog() {
        return List.of(coreLightFragment(), brineSpiritInk(), ashResonanceBell(), corePatternTalisman());
    }

    private List<ItemTemplate> corePatternSettledCatalog() {
        return List.of(corePatternTalisman(), coreLightFragment(), brineSpiritInk(), corePatternSettledCharm());
    }

    private List<ItemTemplate> mineSwordBlankEdgeCatalog() {
        return List.of(ruinSwordFragment(), blackIronOre(), ironVeinCore(), mineSwordBlankEdge());
    }

    private ItemTemplate coreLightFragment() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6028L);
        item.setCode("CORE_LIGHT_FRAGMENT");
        item.setName("丹光碎片");
        item.setItemType("MATERIAL");
        item.setRarity("RARE");        item.setDescription("金丹照影台中剥落的细碎丹光。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate ruinSwordFragment() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6009L);
        item.setCode("RUIN_SWORD_FRAGMENT");
        item.setName("遗迹剑片");
        item.setItemType("MATERIAL");
        item.setRarity("RARE");        item.setDescription("断裂剑器残片。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate ashHeartCinder() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6025L);
        item.setCode("ASH_HEART_CINDER");
        item.setName("炉心灰晶");
        item.setItemType("MATERIAL");
        item.setRarity("RARE");        item.setDescription("灰烬熔窟深处凝出的暗红灰晶。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate coreLightSword() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6115L);
        item.setCode("CORE_LIGHT_SWORD");
        item.setName("丹光小剑");
        item.setItemType("EQUIPMENT");
        item.setRarity("EPIC");        item.setDescription("以丹光碎片贴合残碑剑意重炼的小剑。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate blackIronOre() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6012L);
        item.setCode("BLACK_IRON_ORE");
        item.setName("黑铁矿");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");        item.setDescription("矿脉中常见的炼器矿材。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate ironVeinCore() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6020L);
        item.setCode("IRON_VEIN_CORE");
        item.setName("铁脉心");
        item.setItemType("MATERIAL");
        item.setRarity("UNCOMMON");        item.setDescription("矿脉深处凝成的铁质灵核。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate mineSwordBlankEdge() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6118L);
        item.setCode("MINE_SWORD_BLANK_EDGE");
        item.setName("矿槽温锋剑");
        item.setItemType("EQUIPMENT");
        item.setRarity("RARE");        item.setDescription("以矿槽剑坯的锋意碎片、黑铁矿和铁脉心锻成的过渡剑器。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate brineSpiritInk() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6019L);
        item.setCode("BRINE_SPIRIT_INK");
        item.setName("咸灵墨");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");        item.setDescription("适合绘制水系护符和补给标记。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate ashResonanceBell() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6113L);
        item.setCode("ASH_RESONANCE_BELL");
        item.setName("灰响铃");
        item.setItemType("EQUIPMENT");
        item.setRarity("RARE");        item.setDescription("以炉心灰晶和焦骨板炼成的小铃。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate corePatternTalisman() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6116L);
        item.setCode("CORE_PATTERN_TALISMAN");
        item.setName("丹纹护符");
        item.setItemType("EQUIPMENT");
        item.setRarity("EPIC");        item.setDescription("以咸灵墨拓下照影台丹纹，再封入丹光碎片。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate corePatternSettledCharm() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6117L);
        item.setCode("CORE_PATTERN_SETTLED_CHARM");
        item.setName("丹纹定佩");
        item.setItemType("EQUIPMENT");
        item.setRarity("EPIC");        item.setDescription("以丹纹护符为底重调成的金丹初期护符。");
        item.setEnabled(1);
        return item;
    }
}
