package com.xiuxian.game.player.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.xiuxian.game.inventory.constant.ItemTypes;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.merchant.entity.MerchantOfferTemplate;
import com.xiuxian.game.merchant.entity.MerchantTemplate;
import com.xiuxian.game.merchant.mapper.MerchantOfferTemplateMapper;
import com.xiuxian.game.merchant.mapper.MerchantTemplateMapper;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillManual;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapNodeItemDrop;
import com.xiuxian.game.world.mapper.MapNodeItemDropMapper;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

class SkillManualProvisioningServiceTest {

    private SkillMapper skillMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private SkillManualMapper skillManualMapper;
    private SectShopItemMapper sectShopItemMapper;
    private MerchantTemplateMapper merchantTemplateMapper;
    private MerchantOfferTemplateMapper merchantOfferTemplateMapper;
    private MapNodeMapper mapNodeMapper;
    private MapNodeItemDropMapper mapNodeItemDropMapper;
    private CacheManager cacheManager;
    private Cache itemSourceCache;
    private SkillManualProvisioningService service;

    @BeforeEach
    void setUp() {
        skillMapper = mock(SkillMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        skillManualMapper = mock(SkillManualMapper.class);
        sectShopItemMapper = mock(SectShopItemMapper.class);
        merchantTemplateMapper = mock(MerchantTemplateMapper.class);
        merchantOfferTemplateMapper = mock(MerchantOfferTemplateMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        mapNodeItemDropMapper = mock(MapNodeItemDropMapper.class);
        cacheManager = mock(CacheManager.class);
        itemSourceCache = mock(Cache.class);
        when(cacheManager.getCache("itemSources")).thenReturn(itemSourceCache);

        service = new SkillManualProvisioningService(
                skillMapper,
                itemTemplateMapper,
                skillManualMapper,
                sectShopItemMapper,
                merchantTemplateMapper,
                merchantOfferTemplateMapper,
                mapNodeMapper,
                mapNodeItemDropMapper,
                cacheManager
        );
    }

    @Test
    void provisionsManualAndAcquisitionChannelsForNewSkill() {
        Skill skill = skill(201L, "FIRE_STAR", "星火诀", "CONTROL", "FIRE", "GOLDEN_CORE", 1);
        MerchantTemplate merchant = merchant(11L);
        MapNode node = node(21L);

        when(skillMapper.selectList(any())).thenReturn(List.of(skill));
        when(itemTemplateMapper.selectOne(any())).thenReturn(null);
        when(skillManualMapper.selectOne(any())).thenReturn(null);
        when(sectShopItemMapper.selectOne(any())).thenReturn(null);
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant);
        when(merchantOfferTemplateMapper.selectOne(any())).thenReturn(null);
        when(mapNodeMapper.selectOne(any())).thenReturn(node);
        when(mapNodeItemDropMapper.selectOne(any())).thenReturn(null);

        SkillManualProvisioningService.ProvisionStats stats = service.provisionAll();

        assertThat(stats.skillsSeen()).isEqualTo(1);
        assertThat(stats.itemsInserted()).isEqualTo(1);
        assertThat(stats.mappingsInserted()).isEqualTo(1);
        assertThat(stats.sectShopInserted()).isEqualTo(1);
        assertThat(stats.merchantOffersInserted()).isEqualTo(1);
        assertThat(stats.worldDropsInserted()).isEqualTo(1);
        assertThat(stats.changed()).isTrue();

        ArgumentCaptor<ItemTemplate> itemCaptor = ArgumentCaptor.forClass(ItemTemplate.class);
        verify(itemTemplateMapper).insert(itemCaptor.capture());
        ItemTemplate manual = itemCaptor.getValue();
        assertThat(manual.getCode()).isEqualTo("SKILL_MANUAL_FIRE_STAR");
        assertThat(manual.getName()).isEqualTo("星火诀玉简");
        assertThat(manual.getItemType()).isEqualTo(ItemTypes.SKILL_MANUAL);
        assertThat(manual.getRarity()).isEqualTo("EPIC");
        assertThat(manual.getRealmRequired()).isEqualTo("GOLDEN_CORE");
        assertThat(manual.getEffectJson()).isEqualTo("{\"effects\":[{\"type\":\"UNLOCK_SKILL\"}]}");
        assertThat(manual.getEnabled()).isEqualTo(1);

        ArgumentCaptor<SkillManual> mappingCaptor = ArgumentCaptor.forClass(SkillManual.class);
        verify(skillManualMapper).insert(mappingCaptor.capture());
        assertThat(mappingCaptor.getValue().getSkillId()).isEqualTo(skill.getId());
        assertThat(mappingCaptor.getValue().getItemTemplateId()).isEqualTo(manual.getId());

        ArgumentCaptor<SectShopItem> sectCaptor = ArgumentCaptor.forClass(SectShopItem.class);
        verify(sectShopItemMapper).insert(sectCaptor.capture());
        assertThat(sectCaptor.getValue().getItemTemplateId()).isEqualTo(manual.getId());
        assertThat(sectCaptor.getValue().getSectLevelRequired()).isEqualTo(5);
        assertThat(sectCaptor.getValue().getCostContribution()).isEqualTo(1040L);
        assertThat(sectCaptor.getValue().getWeeklyLimit()).isEqualTo(1);

        ArgumentCaptor<MerchantOfferTemplate> offerCaptor = ArgumentCaptor.forClass(MerchantOfferTemplate.class);
        verify(merchantOfferTemplateMapper).insert(offerCaptor.capture());
        assertThat(offerCaptor.getValue().getMerchantId()).isEqualTo(merchant.getId());
        assertThat(offerCaptor.getValue().getItemTemplateId()).isEqualTo(manual.getId());
        assertThat(offerCaptor.getValue().getOfferType()).isEqualTo("DAILY_SPECIAL");
        assertThat(offerCaptor.getValue().getPoolCode()).isEqualTo("SKILL_MANUAL_GOLDEN_CORE");
        assertThat(offerCaptor.getValue().getPoolChancePercent()).isEqualTo(8);
        assertThat(offerCaptor.getValue().getRarityWeight()).isEqualTo(6);
        assertThat(offerCaptor.getValue().getSortOrder()).isEqualTo(8201);

        ArgumentCaptor<MapNodeItemDrop> dropCaptor = ArgumentCaptor.forClass(MapNodeItemDrop.class);
        verify(mapNodeItemDropMapper).insert(dropCaptor.capture());
        assertThat(dropCaptor.getValue().getMapNodeId()).isEqualTo(node.getId());
        assertThat(dropCaptor.getValue().getItemTemplateId()).isEqualTo(manual.getId());
        assertThat(dropCaptor.getValue().getDropType()).isEqualTo("SKILL_MANUAL");
        assertThat(dropCaptor.getValue().getQuantityMin()).isEqualTo(1);
        assertThat(dropCaptor.getValue().getQuantityMax()).isEqualTo(1);
        assertThat(dropCaptor.getValue().getWeight()).isEqualTo(1);

        verify(itemSourceCache).clear();
    }

    @Test
    void doesNotRewriteExistingProvisionedData() {
        Skill skill = skill(12L, "WOOD_ROOT", "青木根法", "PASSIVE", "WOOD", "FOUNDATION", 1);
        ItemTemplate manual = manualItem(100L, skill, "RARE");
        SkillManual mapping = mapping(200L, skill.getId(), manual.getId());
        SectShopItem sectShopItem = sectShopItem(300L, manual.getId(), 3, 520L);
        MerchantTemplate merchant = merchant(11L);
        MerchantOfferTemplate offer = merchantOffer(400L, merchant.getId(), manual.getId(), 18, 18, 7012);
        MapNode node = node(21L);
        MapNodeItemDrop drop = nodeDrop(500L, node.getId(), manual.getId(), 2);

        when(skillMapper.selectList(any())).thenReturn(List.of(skill));
        when(itemTemplateMapper.selectOne(any())).thenReturn(manual);
        when(skillManualMapper.selectOne(any())).thenReturn(mapping);
        when(sectShopItemMapper.selectOne(any())).thenReturn(sectShopItem);
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant);
        when(merchantOfferTemplateMapper.selectOne(any())).thenReturn(offer);
        when(mapNodeMapper.selectOne(any())).thenReturn(node);
        when(mapNodeItemDropMapper.selectOne(any())).thenReturn(drop);

        SkillManualProvisioningService.ProvisionStats stats = service.provisionAll();

        assertThat(stats.skillsSeen()).isEqualTo(1);
        assertThat(stats.changed()).isFalse();
        verify(itemTemplateMapper, never()).insert(any(ItemTemplate.class));
        verify(itemTemplateMapper, never()).updateById(any(ItemTemplate.class));
        verify(skillManualMapper, never()).insert(any(SkillManual.class));
        verify(skillManualMapper, never()).updateById(any(SkillManual.class));
        verify(sectShopItemMapper, never()).insert(any(SectShopItem.class));
        verify(sectShopItemMapper, never()).updateById(any(SectShopItem.class));
        verify(merchantOfferTemplateMapper, never()).insert(any(MerchantOfferTemplate.class));
        verify(merchantOfferTemplateMapper, never()).updateById(any(MerchantOfferTemplate.class));
        verify(mapNodeItemDropMapper, never()).insert(any(MapNodeItemDrop.class));
        verify(mapNodeItemDropMapper, never()).updateById(any(MapNodeItemDrop.class));
        verify(cacheManager, never()).getCache(any());
    }

    @Test
    void skipsSkillsThatShouldNotAutoProvisionManuals() {
        when(skillMapper.selectList(any())).thenReturn(List.of(
                skill(1L, "BEAST_CLAW", "兽爪", "ATTACK", "BEAST", "QI_REFINING", 1),
                skill(2L, "DISABLED_FIRE", "旧火诀", "ATTACK", "FIRE", "QI_REFINING", 0)
        ));

        SkillManualProvisioningService.ProvisionStats stats = service.provisionAll();

        assertThat(stats.skillsSeen()).isZero();
        assertThat(stats.changed()).isFalse();
        verifyNoInteractions(itemTemplateMapper);
        verifyNoInteractions(skillManualMapper);
        verifyNoInteractions(sectShopItemMapper);
        verifyNoInteractions(merchantTemplateMapper);
        verifyNoInteractions(merchantOfferTemplateMapper);
        verifyNoInteractions(mapNodeMapper);
        verifyNoInteractions(mapNodeItemDropMapper);
        verify(cacheManager, never()).getCache(any());
    }

    private Skill skill(Long id, String code, String name, String type, String element, String realm, Integer enabled) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setCode(code);
        skill.setName(name);
        skill.setType(type);
        skill.setElement(element);
        skill.setRealmRequired(realm);
        skill.setEnabled(enabled);
        return skill;
    }

    private ItemTemplate manualItem(Long id, Skill skill, String rarity) {
        ItemTemplate item = new ItemTemplate();
        item.setId(id);
        item.setCode("SKILL_MANUAL_" + skill.getCode());
        item.setName(skill.getName() + "玉简");
        item.setItemType(ItemTypes.SKILL_MANUAL);
        item.setRarity(rarity);
        item.setRealmRequired(skill.getRealmRequired());
        item.setEffectJson("{\"effects\": [{\"type\": \"UNLOCK_SKILL\"}]}");
        item.setDescription("记载「" + skill.getName() + "」的功法玉简。使用后若境界足够，可直接领悟该功法。");
        item.setEnabled(1);
        return item;
    }

    private SkillManual mapping(Long id, Long skillId, Long itemTemplateId) {
        SkillManual mapping = new SkillManual();
        mapping.setId(id);
        mapping.setSkillId(skillId);
        mapping.setItemTemplateId(itemTemplateId);
        mapping.setEnabled(1);
        return mapping;
    }

    private SectShopItem sectShopItem(Long id, Long itemTemplateId, Integer sectLevel, Long cost) {
        SectShopItem item = new SectShopItem();
        item.setId(id);
        item.setItemTemplateId(itemTemplateId);
        item.setSectLevelRequired(sectLevel);
        item.setCostContribution(cost);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private MerchantTemplate merchant(Long id) {
        MerchantTemplate merchant = new MerchantTemplate();
        merchant.setId(id);
        merchant.setCode("QINGYUN_MERCHANT");
        merchant.setEnabled(1);
        return merchant;
    }

    private MerchantOfferTemplate merchantOffer(
            Long id,
            Long merchantId,
            Long itemTemplateId,
            Integer poolChance,
            Integer rarityWeight,
            Integer sortOrder
    ) {
        MerchantOfferTemplate offer = new MerchantOfferTemplate();
        offer.setId(id);
        offer.setMerchantId(merchantId);
        offer.setItemTemplateId(itemTemplateId);
        offer.setOfferType("DAILY_SPECIAL");
        offer.setPoolCode("SKILL_MANUAL_FOUNDATION");
        offer.setPoolChancePercent(poolChance);
        offer.setStockLimit(1);
        offer.setRarityWeight(rarityWeight);
        offer.setSortOrder(sortOrder);
        offer.setEnabled(1);
        return offer;
    }

    private MapNode node(Long id) {
        MapNode node = new MapNode();
        node.setId(id);
        node.setCode("ANCIENT_RUINS_NODE");
        node.setEnabled(1);
        return node;
    }

    private MapNodeItemDrop nodeDrop(Long id, Long nodeId, Long itemTemplateId, Integer weight) {
        MapNodeItemDrop drop = new MapNodeItemDrop();
        drop.setId(id);
        drop.setMapNodeId(nodeId);
        drop.setItemTemplateId(itemTemplateId);
        drop.setDropType("SKILL_MANUAL");
        drop.setQuantityMin(1);
        drop.setQuantityMax(1);
        drop.setWeight(weight);
        drop.setEnabled(1);
        return drop;
    }
}
