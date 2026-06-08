package com.xiuxian.game.cultivation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cultivation.dto.BreakthroughMaterialResponse;
import com.xiuxian.game.cultivation.entity.BreakthroughRequirement;
import com.xiuxian.game.cultivation.mapper.BreakthroughRequirementMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.entity.Player;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BreakthroughRequirementServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long PILL_ID = 6005L;

    private BreakthroughRequirementMapper breakthroughRequirementMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private BreakthroughRequirementService service;

    @BeforeEach
    void setUp() {
        breakthroughRequirementMapper = mock(BreakthroughRequirementMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        service = new BreakthroughRequirementService(breakthroughRequirementMapper, itemTemplateMapper, playerItemMapper,
                mock(ItemCatalogSourceService.class));
    }

    @Test
    void materialStatusReturnsRequiredQuantityAndOwnedQuantity() {
        when(breakthroughRequirementMapper.selectEnabledBySourceRealm("QI_REFINING"))
                .thenReturn(List.of(requirement(PILL_ID, "BREAKTHROUGH_PILL", 1, 10)));
        when(itemTemplateMapper.selectById(PILL_ID)).thenReturn(item("BREAKTHROUGH_PILL", "破障丹", PILL_ID));
        when(playerItemMapper.selectList(any())).thenReturn(List.of(playerItem(11L, 1)));

        List<BreakthroughMaterialResponse> status = service.materialStatus(PLAYER_ID, player("QI_REFINING", 9));

        assertThat(status).hasSize(1);
        assertThat(status.get(0).code()).isEqualTo("BREAKTHROUGH_PILL");
        assertThat(status.get(0).requiredQuantity()).isEqualTo(1);
        assertThat(status.get(0).ownedQuantity()).isEqualTo(1);
        assertThat(status.get(0).sufficient()).isTrue();
    }

    @Test
    void consumeThrowsWhenMaterialIsMissing() {
        when(breakthroughRequirementMapper.selectEnabledBySourceRealm("QI_REFINING"))
                .thenReturn(List.of(requirement(PILL_ID, "BREAKTHROUGH_PILL", 1, 10)));
        when(itemTemplateMapper.selectById(PILL_ID)).thenReturn(item("BREAKTHROUGH_PILL", "破障丹", PILL_ID));
        when(itemTemplateMapper.selectOne(any())).thenReturn(item("BREAKTHROUGH_PILL", "破障丹", PILL_ID));
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.consume(PLAYER_ID, player("QI_REFINING", 9)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("突破材料不足：破障丹 0/1");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(PLAYER_ID), any(Integer.class));
    }

    @Test
    void consumeDeductsExistingMaterialStack() {
        when(breakthroughRequirementMapper.selectEnabledBySourceRealm("QI_REFINING"))
                .thenReturn(List.of(requirement(PILL_ID, "BREAKTHROUGH_PILL", 1, 10)));
        when(itemTemplateMapper.selectById(PILL_ID)).thenReturn(item("BREAKTHROUGH_PILL", "破障丹", PILL_ID));
        when(itemTemplateMapper.selectOne(any())).thenReturn(item("BREAKTHROUGH_PILL", "破障丹", PILL_ID));
        when(playerItemMapper.selectList(any()))
                .thenReturn(List.of(playerItem(11L, 1)))
                .thenReturn(List.of(playerItem(11L, 1)));
        when(playerItemMapper.decrementQuantity(11L, PLAYER_ID, 1)).thenReturn(1);

        service.consume(PLAYER_ID, player("QI_REFINING", 9));

        verify(playerItemMapper).decrementQuantity(11L, PLAYER_ID, 1);
    }

    @Test
    void noMaterialsRequiredForNormalLayerBreakthrough() {
        List<BreakthroughMaterialResponse> status = service.materialStatus(PLAYER_ID, player("QI_REFINING", 3));

        assertThat(status).isEmpty();
        verify(itemTemplateMapper, never()).selectById(any());
    }

    @Test
    void foundationNinthLayerRequiresAshVaultCoreMaterials() {
        when(breakthroughRequirementMapper.selectEnabledBySourceRealm("FOUNDATION"))
                .thenReturn(List.of(
                        requirement(6027L, "CORE_SEED_PILL", 1, 10),
                        requirement(6025L, "ASH_HEART_CINDER", 1, 20),
                        requirement(6009L, "RUIN_SWORD_FRAGMENT", 1, 30)
                ));
        when(itemTemplateMapper.selectById(any()))
                .thenReturn(
                        item("CORE_SEED_PILL", "凝丹引", 6027L),
                        item("ASH_HEART_CINDER", "炉心灰晶", 6025L),
                        item("RUIN_SWORD_FRAGMENT", "遗迹剑片", 6009L)
                );
        when(playerItemMapper.selectList(any()))
                .thenReturn(
                        List.of(playerItem(21L, 1, 6027L)),
                        List.of(playerItem(22L, 1, 6025L)),
                        List.of(playerItem(23L, 0, 6009L))
                );

        List<BreakthroughMaterialResponse> status = service.materialStatus(PLAYER_ID, player("FOUNDATION", 9));

        assertThat(status).extracting(BreakthroughMaterialResponse::code)
                .containsExactly("CORE_SEED_PILL", "ASH_HEART_CINDER", "RUIN_SWORD_FRAGMENT");
        assertThat(status).extracting(BreakthroughMaterialResponse::sufficient)
                .containsExactly(true, true, false);
    }

    private BreakthroughRequirement requirement(Long itemTemplateId, String itemCode, int quantity, int sortOrder) {
        BreakthroughRequirement requirement = new BreakthroughRequirement();
        requirement.setId(18100L + sortOrder);
        requirement.setSourceRealm("QI_REFINING");
        requirement.setMinRealmLevel(9);
        requirement.setItemTemplateId(itemTemplateId);
        requirement.setItemCode(itemCode);
        requirement.setQuantity(quantity);
        requirement.setSortOrder(sortOrder);
        requirement.setEnabled(1);
        return requirement;
    }

    private Player player(String realm, int realmLevel) {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm(realm);
        player.setRealmLevel(realmLevel);
        return player;
    }

    private ItemTemplate item(String code, String name, Long id) {
        ItemTemplate item = new ItemTemplate();
        item.setId(id);
        item.setCode(code);
        item.setName(name);
        item.setItemType("PILL");
        item.setRarity("RARE");        item.setEnabled(1);
        return item;
    }

    private PlayerItem playerItem(Long id, int quantity) {
        return playerItem(id, quantity, PILL_ID);
    }

    private PlayerItem playerItem(Long id, int quantity, Long itemTemplateId) {
        PlayerItem item = new PlayerItem();
        item.setId(id);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(itemTemplateId);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }
}
