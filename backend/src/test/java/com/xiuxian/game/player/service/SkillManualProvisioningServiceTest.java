package com.xiuxian.game.player.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.effect.entity.EffectRule;
import com.xiuxian.game.effect.entity.EffectRuleItem;
import com.xiuxian.game.effect.mapper.EffectRuleItemMapper;
import com.xiuxian.game.effect.mapper.EffectRuleMapper;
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
    private DropRuleMapper dropRuleMapper;
    private DropRuleItemMapper dropRuleItemMapper;
    private EffectRuleMapper effectRuleMapper;
    private EffectRuleItemMapper effectRuleItemMapper;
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
        dropRuleMapper = mock(DropRuleMapper.class);
        dropRuleItemMapper = mock(DropRuleItemMapper.class);
        effectRuleMapper = mock(EffectRuleMapper.class);
        effectRuleItemMapper = mock(EffectRuleItemMapper.class);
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
                dropRuleMapper,
                dropRuleItemMapper,
                effectRuleMapper,
                effectRuleItemMapper,
                cacheManager,
                com.xiuxian.game.support.GameConfigStub.create(),
                skillManualRealmStub()
        );
    }

    /** RealmService 桩：境界序号 0/1/2/3，供稀有度阶梯/宗门等级/排序基数推导（与旧 switch 一致）。 */
    private com.xiuxian.game.realm.service.RealmService skillManualRealmStub() {
        com.xiuxian.game.realm.service.RealmService realm = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realm.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(realm.getRealmOrder("FOUNDATION")).thenReturn(1);
        when(realm.getRealmOrder("GOLDEN_CORE")).thenReturn(2);
        when(realm.getRealmOrder("NASCHANT_SOUL")).thenReturn(3);
        return realm;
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
        when(dropRuleMapper.selectOne(any())).thenReturn(null);
        when(dropRuleItemMapper.selectOne(any())).thenReturn(null);
        when(effectRuleMapper.selectOne(any())).thenReturn(null);
        when(effectRuleItemMapper.selectOne(any())).thenReturn(null);

        SkillManualProvisioningService.ProvisionStats stats = service.provisionAll();

        assertThat(stats.skillsSeen()).isEqualTo(1);
        assertThat(stats.itemsInserted()).isEqualTo(1);
        assertThat(stats.mappingsInserted()).isEqualTo(1);
        assertThat(stats.sectShopInserted()).isEqualTo(1);
        assertThat(stats.merchantOffersInserted()).isEqualTo(1);
        assertThat(stats.worldDropsInserted()).isEqualTo(2);
        assertThat(stats.effectRulesInserted()).isEqualTo(2);
        assertThat(stats.changed()).isTrue();

        ArgumentCaptor<ItemTemplate> itemCaptor = ArgumentCaptor.forClass(ItemTemplate.class);
        verify(itemTemplateMapper).insert(itemCaptor.capture());
        ItemTemplate manual = itemCaptor.getValue();
        assertThat(manual.getCode()).isEqualTo("SKILL_MANUAL_FIRE_STAR");
        assertThat(manual.getName()).isEqualTo("星火诀玉简");
        assertThat(manual.getItemType()).isEqualTo(ItemTypes.SKILL_MANUAL);
        assertThat(manual.getRarity()).isEqualTo("EPIC");
        assertThat(manual.getRealmRequired()).isEqualTo("GOLDEN_CORE");
        assertThat(manual.getEnabled()).isEqualTo(1);

        ArgumentCaptor<EffectRule> ruleCaptor = ArgumentCaptor.forClass(EffectRule.class);
        verify(effectRuleMapper).insert(ruleCaptor.capture());
        EffectRule rule = ruleCaptor.getValue();
        assertThat(rule.getOwnerType()).isEqualTo("ITEM");
        assertThat(rule.getOwnerCode()).isEqualTo("SKILL_MANUAL_FIRE_STAR");
        assertThat(rule.getEffectScope()).isEqualTo("SKILL_MANUAL");

        ArgumentCaptor<EffectRuleItem> ruleItemCaptor = ArgumentCaptor.forClass(EffectRuleItem.class);
        verify(effectRuleItemMapper).insert(ruleItemCaptor.capture());
        EffectRuleItem ruleItem = ruleItemCaptor.getValue();
        assertThat(ruleItem.getEffectType()).isEqualTo("UNLOCK_SKILL");
        assertThat(ruleItem.getValueType()).isEqualTo("NONE");
        assertThat(ruleItem.getPriority()).isEqualTo(101);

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

        ArgumentCaptor<DropRule> dropRuleCaptor = ArgumentCaptor.forClass(DropRule.class);
        verify(dropRuleMapper).insert(dropRuleCaptor.capture());
        DropRule dropRule = dropRuleCaptor.getValue();
        assertThat(dropRule.getOwnerType()).isEqualTo("MAP_NODE");
        assertThat(dropRule.getOwnerId()).isEqualTo(node.getId());
        assertThat(dropRule.getOwnerCode()).isEqualTo(node.getCode());
        assertThat(dropRule.getDropChannel()).isEqualTo("SKILL_MANUAL");
        assertThat(dropRule.getDropMode()).isEqualTo("WEIGHTED");
        assertThat(dropRule.getRollCountMin()).isEqualTo(1);
        assertThat(dropRule.getRollCountMax()).isEqualTo(1);
        assertThat(dropRule.getEnabled()).isEqualTo(1);

        ArgumentCaptor<DropRuleItem> dropItemCaptor = ArgumentCaptor.forClass(DropRuleItem.class);
        verify(dropRuleItemMapper).insert(dropItemCaptor.capture());
        DropRuleItem dropItem = dropItemCaptor.getValue();
        assertThat(dropItem.getDropRuleId()).isEqualTo(dropRule.getId());
        assertThat(dropItem.getTargetType()).isEqualTo("ITEM");
        assertThat(dropItem.getTargetId()).isEqualTo(manual.getId());
        assertThat(dropItem.getTargetCode()).isEqualTo("SKILL_MANUAL_FIRE_STAR");
        assertThat(dropItem.getQuantityMin()).isEqualTo(1);
        assertThat(dropItem.getQuantityMax()).isEqualTo(1);
        assertThat(dropItem.getWeight()).isEqualTo(1);
        assertThat(dropItem.getEnabled()).isEqualTo(1);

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
        DropRule rule = dropRule(500L, node);
        DropRuleItem dropItem = dropRuleItem(600L, rule.getId(), manual.getId(), manual.getCode(), 2);
        // 已完整 provision 的玉简掉落应带本境界界限(FOUNDATION)，使重跑判定无变更(幂等)。
        dropItem.setRealmMin("FOUNDATION");
        dropItem.setRealmMax("FOUNDATION");
        EffectRule effectRule = effectRule(700L, manual.getCode());
        EffectRuleItem effectRuleItem = effectRuleItem(800L, effectRule.getId());

        when(skillMapper.selectList(any())).thenReturn(List.of(skill));
        when(itemTemplateMapper.selectOne(any())).thenReturn(manual);
        when(skillManualMapper.selectOne(any())).thenReturn(mapping);
        when(sectShopItemMapper.selectOne(any())).thenReturn(sectShopItem);
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant);
        when(merchantOfferTemplateMapper.selectOne(any())).thenReturn(offer);
        when(mapNodeMapper.selectOne(any())).thenReturn(node);
        when(dropRuleMapper.selectOne(any())).thenReturn(rule);
        when(dropRuleItemMapper.selectOne(any())).thenReturn(dropItem);
        when(effectRuleMapper.selectOne(any())).thenReturn(effectRule);
        when(effectRuleItemMapper.selectOne(any())).thenReturn(effectRuleItem);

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
        verify(dropRuleMapper, never()).insert(any(DropRule.class));
        verify(dropRuleMapper, never()).updateById(any(DropRule.class));
        verify(dropRuleItemMapper, never()).insert(any(DropRuleItem.class));
        verify(dropRuleItemMapper, never()).updateById(any(DropRuleItem.class));
        verify(effectRuleMapper, never()).insert(any(EffectRule.class));
        verify(effectRuleItemMapper, never()).insert(any(EffectRuleItem.class));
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
        verifyNoInteractions(dropRuleMapper);
        verifyNoInteractions(dropRuleItemMapper);
        verify(cacheManager, never()).getCache(any());
    }

    @Test
    void skipsNatalSkillsBecauseTheyAreUnlockedByNatalArtifactForge() {
        Skill natalSkill = skill(980203L, "NATAL_FURNACE_SKILL", "丹火护心", "SUPPORT", "FIRE", "QI_REFINING", 1);
        natalSkill.setPathType("NATAL");
        when(skillMapper.selectList(any())).thenReturn(List.of(natalSkill));

        SkillManualProvisioningService.ProvisionStats stats = service.provisionAll();

        assertThat(stats.skillsSeen()).isZero();
        assertThat(stats.changed()).isFalse();
        verifyNoInteractions(itemTemplateMapper);
        verifyNoInteractions(skillManualMapper);
        verifyNoInteractions(sectShopItemMapper);
        verifyNoInteractions(merchantTemplateMapper);
        verifyNoInteractions(merchantOfferTemplateMapper);
        verifyNoInteractions(mapNodeMapper);
        verifyNoInteractions(dropRuleMapper);
        verifyNoInteractions(dropRuleItemMapper);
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
        item.setDescription("记载「" + skill.getName() + "」的功法玉简。使用后若境界足够，可习得该功法。");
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

    private DropRule dropRule(Long id, MapNode node) {
        DropRule rule = new DropRule();
        rule.setId(id);
        rule.setOwnerType("MAP_NODE");
        rule.setOwnerId(node.getId());
        rule.setOwnerCode(node.getCode());
        rule.setName(node.getName() + " SKILL_MANUAL 掉落");
        rule.setDropMode("WEIGHTED");
        rule.setDropChannel("SKILL_MANUAL");
        rule.setRollCountMin(1);
        rule.setRollCountMax(1);
        rule.setPriority(0);
        rule.setEnabled(1);
        return rule;
    }

    private DropRuleItem dropRuleItem(Long id, Long dropRuleId, Long targetId, String targetCode, Integer weight) {
        DropRuleItem item = new DropRuleItem();
        item.setId(id);
        item.setDropRuleId(dropRuleId);
        item.setTargetType("ITEM");
        item.setTargetId(targetId);
        item.setTargetCode(targetCode);
        item.setQuantityMin(1);
        item.setQuantityMax(1);
        item.setWeight(weight);
        item.setPriority(0);
        item.setEnabled(1);
        return item;
    }

    private EffectRule effectRule(Long id, String itemCode) {
        EffectRule rule = new EffectRule();
        rule.setId(id);
        rule.setOwnerType("ITEM");
        rule.setOwnerCode(itemCode);
        rule.setEffectScope("SKILL_MANUAL");
        rule.setEnabled(1);
        return rule;
    }

    private EffectRuleItem effectRuleItem(Long id, Long ruleId) {
        EffectRuleItem item = new EffectRuleItem();
        item.setId(id);
        item.setEffectRuleId(ruleId);
        item.setEffectType("UNLOCK_SKILL");
        item.setValueType("NONE");
        item.setPriority(101);
        item.setEnabled(1);
        return item;
    }
}
