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
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemUseLogMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import java.time.LocalDateTime;
import java.util.List;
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
    private ItemEffectParser itemEffectParser;
    private GoalService goalService;
    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemUseLogMapper = mock(PlayerItemUseLogMapper.class);
        statusEffectMapper = mock(PlayerStatusEffectMapper.class);
        itemEffectParser = mock(ItemEffectParser.class);
        goalService = mock(GoalService.class);
        inventoryService = new InventoryService(
                playerService,
                playerMapper,
                playerItemMapper,
                playerItemUseLogMapper,
                itemTemplateMapper,
                mock(RewardRecordMapper.class),
                statusEffectMapper,
                new ObjectMapper(),
                itemEffectParser,
                goalService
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
        verify(playerMapper, never()).applyItemEffectStats(anyLong(), anyInt(), anyInt(), anyLong());
        verify(playerMapper, never()).updateById(any(Player.class));
        verify(goalService, never()).recordAction(eq(PLAYER_ID), eq("USE_PILL"), anyInt(), anyString());
    }

    @Test
    void useItemAppliesPlayerStatsWithAtomicUpdate() {
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, 6002L));
        when(itemTemplateMapper.selectById(6002L)).thenReturn(qiPill());
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.isInCultivation(any(Player.class))).thenReturn(false);
        when(playerService.realmIndex(anyString())).thenReturn(0);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 1)).thenReturn(1);
        when(itemEffectParser.parse(anyString())).thenReturn(List.of(
                new ItemEffectSpec(ItemEffectType.RESTORE_MP, 35),
                new ItemEffectSpec(ItemEffectType.ADD_EXP, 40)
        ));
        when(playerMapper.applyItemEffectStats(PLAYER_ID, 0, 35, 40L)).thenReturn(1);
        when(statusEffectMapper.upsertStatusEffect(
                anyLong(),
                eq(PLAYER_ID),
                eq("PILL_TOXIN"),
                eq("丹毒"),
                eq("DEBUFF"),
                eq(1),
                eq(1),
                eq("ITEM"),
                eq("LOW_QI_PILL"),
                any(LocalDateTime.class)
        )).thenReturn(1);
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        inventoryService.useItem(PLAYER_ID, 6002L, 1);

        verify(playerMapper).applyItemEffectStats(PLAYER_ID, 0, 35, 40L);
        verify(playerMapper, never()).updateById(any(Player.class));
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
        when(statusEffectMapper.upsertStatusEffect(
                anyLong(),
                eq(PLAYER_ID),
                eq("PILL_TOXIN"),
                eq("丹毒"),
                eq("DEBUFF"),
                eq(1),
                eq(1),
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
                eq(1),
                eq(1),
                eq("ITEM"),
                eq("LOW_HEAL_PILL"),
                any(LocalDateTime.class)
        );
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

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setExp(0L);
        player.setHp(50);
        player.setMaxHp(120);
        player.setMp(10);
        player.setMaxMp(80);
        return player;
    }
}
