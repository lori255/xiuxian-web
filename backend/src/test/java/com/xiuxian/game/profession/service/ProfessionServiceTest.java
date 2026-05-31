package com.xiuxian.game.profession.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.profession.entity.CraftSession;
import com.xiuxian.game.profession.entity.PlayerProfession;
import com.xiuxian.game.profession.entity.ProfessionTemplate;
import com.xiuxian.game.profession.entity.RecipeTemplate;
import com.xiuxian.game.profession.mapper.CraftSessionMapper;
import com.xiuxian.game.profession.mapper.PlayerProfessionMapper;
import com.xiuxian.game.profession.mapper.ProfessionTemplateMapper;
import com.xiuxian.game.profession.mapper.RecipeTemplateMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ProfessionServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long HERB_ITEM_ID = 88L;
    private static final long WOLF_FANG_ITEM_ID = 89L;

    private ProfessionTemplateMapper professionTemplateMapper;
    private PlayerProfessionMapper playerProfessionMapper;
    private RecipeTemplateMapper recipeTemplateMapper;
    private CraftSessionMapper craftSessionMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private InventoryService inventoryService;
    private GoalService goalService;
    private ProfessionService professionService;

    @BeforeEach
    void setUp() {
        professionTemplateMapper = mock(ProfessionTemplateMapper.class);
        playerProfessionMapper = mock(PlayerProfessionMapper.class);
        recipeTemplateMapper = mock(RecipeTemplateMapper.class);
        craftSessionMapper = mock(CraftSessionMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        inventoryService = mock(InventoryService.class);
        goalService = mock(GoalService.class);
        professionService = new ProfessionService(
                professionTemplateMapper,
                playerProfessionMapper,
                recipeTemplateMapper,
                craftSessionMapper,
                itemTemplateMapper,
                playerItemMapper,
                mock(PlayerService.class),
                inventoryService,
                new ObjectMapper(),
                goalService,
                mock(RealtimeEventService.class)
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

    private void stubCatalog() {
        stubCatalog(lowHealRecipe());
    }

    private void stubCatalog(RecipeTemplate recipe) {
        ProfessionTemplate alchemy = new ProfessionTemplate();
        alchemy.setId(12001L);
        alchemy.setCode("ALCHEMY");
        alchemy.setName("炼丹");
        alchemy.setDescription("炼制补给");
        alchemy.setEnabled(1);

        when(recipeTemplateMapper.selectOne(any())).thenReturn(recipe);
        when(recipeTemplateMapper.selectList(any())).thenReturn(List.of(recipe));
        when(professionTemplateMapper.selectOne(any())).thenReturn(alchemy);
        when(professionTemplateMapper.selectList(any())).thenReturn(List.of(alchemy));
        when(itemTemplateMapper.selectList(any())).thenReturn(List.of(spiritHerb(), wolfFang(), healPill(), boneTemperingPowder()));
    }

    private RecipeTemplate lowHealRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12101L);
        recipe.setCode("LOW_HEAL_PILL_RECIPE");
        recipe.setProfessionCode("ALCHEMY");
        recipe.setName("炼制小还丹");
        recipe.setMinLevel(1);
        recipe.setInputJson("[{\"code\":\"SPIRIT_HERB\",\"quantity\":2}]");
        recipe.setOutputJson("{\"items\":[{\"code\":\"LOW_HEAL_PILL\",\"quantity\":1}],\"professionExp\":12}");
        recipe.setUsageTagsJson("[\"探索补给\",\"战斗恢复\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        return recipe;
    }

    private RecipeTemplate boneTemperingRecipe() {
        RecipeTemplate recipe = new RecipeTemplate();
        recipe.setId(12103L);
        recipe.setCode("BONE_TEMPERING_POWDER_RECIPE");
        recipe.setProfessionCode("ALCHEMY");
        recipe.setName("炼制淬骨散");
        recipe.setMinLevel(1);
        recipe.setInputJson("[{\"code\":\"WOLF_FANG\",\"quantity\":1},{\"code\":\"SPIRIT_HERB\",\"quantity\":1}]");
        recipe.setOutputJson("{\"items\":[{\"code\":\"BONE_TEMPERING_POWDER\",\"quantity\":1}],\"professionExp\":18}");
        recipe.setUsageTagsJson("[\"战斗掉落\",\"体魄温养\",\"坊市流通\"]");
        recipe.setSuccessRateJson("{\"base\":100}");
        return recipe;
    }

    private PlayerProfession playerProfession(int level, long exp) {
        PlayerProfession profession = new PlayerProfession();
        profession.setId(1L);
        profession.setPlayerId(PLAYER_ID);
        profession.setProfessionCode("ALCHEMY");
        profession.setLevel(level);
        profession.setExp(exp);
        return profession;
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

    private ItemTemplate spiritHerb() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6003L);
        item.setCode("SPIRIT_HERB");
        item.setName("凝露草");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");
        item.setSourceText("灵田、迷雾林");
        item.setDescription("常见灵草");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate healPill() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6001L);
        item.setCode("LOW_HEAL_PILL");
        item.setName("小还丹");
        item.setItemType("PILL");
        item.setRarity("COMMON");
        item.setSourceText("炼丹");
        item.setDescription("恢复少量气血");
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
        item.setSourceText("灰鬃狼妖");
        item.setDescription("低阶妖兽材料");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate boneTemperingPowder() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6008L);
        item.setCode("BONE_TEMPERING_POWDER");
        item.setName("淬骨散");
        item.setItemType("PILL");
        item.setRarity("UNCOMMON");
        item.setSourceText("石皮山豕、灵田守卫");
        item.setDescription("药性猛烈，能短暂温养筋骨并推动修为。");
        item.setEnabled(1);
        return item;
    }
}
