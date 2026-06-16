package com.xiuxian.game.player.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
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
import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.effect.entity.EffectRule;
import com.xiuxian.game.effect.entity.EffectRuleItem;
import com.xiuxian.game.effect.mapper.EffectRuleItemMapper;
import com.xiuxian.game.effect.mapper.EffectRuleMapper;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.CacheManager;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkillManualProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(SkillManualProvisioningService.class);
    private static final String MERCHANT_CODE = "QINGYUN_MERCHANT";
    private static final String MERCHANT_OFFER_TYPE = "DAILY_SPECIAL";
    private static final String SKILL_MANUAL_POOL_PREFIX = "SKILL_MANUAL_";
    private static final String WORLD_DROP_TYPE = "SKILL_MANUAL";

    private final SkillMapper skillMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final SkillManualMapper skillManualMapper;
    private final SectShopItemMapper sectShopItemMapper;
    private final MerchantTemplateMapper merchantTemplateMapper;
    private final MerchantOfferTemplateMapper merchantOfferTemplateMapper;
    private final MapNodeMapper mapNodeMapper;
    private final DropRuleMapper dropRuleMapper;
    private final DropRuleItemMapper dropRuleItemMapper;
    private final EffectRuleMapper effectRuleMapper;
    private final EffectRuleItemMapper effectRuleItemMapper;
    private final CacheManager cacheManager;
    private final com.xiuxian.game.meta.service.GameConfigService gameConfigService;
    private final com.xiuxian.game.realm.service.RealmService realmService;

    public SkillManualProvisioningService(
            SkillMapper skillMapper,
            ItemTemplateMapper itemTemplateMapper,
            SkillManualMapper skillManualMapper,
            SectShopItemMapper sectShopItemMapper,
            MerchantTemplateMapper merchantTemplateMapper,
            MerchantOfferTemplateMapper merchantOfferTemplateMapper,
            MapNodeMapper mapNodeMapper,
            DropRuleMapper dropRuleMapper,
            DropRuleItemMapper dropRuleItemMapper,
            EffectRuleMapper effectRuleMapper,
            EffectRuleItemMapper effectRuleItemMapper,
            CacheManager cacheManager,
            com.xiuxian.game.meta.service.GameConfigService gameConfigService,
            com.xiuxian.game.realm.service.RealmService realmService
    ) {
        this.skillMapper = skillMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.skillManualMapper = skillManualMapper;
        this.sectShopItemMapper = sectShopItemMapper;
        this.merchantTemplateMapper = merchantTemplateMapper;
        this.merchantOfferTemplateMapper = merchantOfferTemplateMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.dropRuleMapper = dropRuleMapper;
        this.dropRuleItemMapper = dropRuleItemMapper;
        this.effectRuleMapper = effectRuleMapper;
        this.effectRuleItemMapper = effectRuleItemMapper;
        this.cacheManager = cacheManager;
        this.gameConfigService = gameConfigService;
        this.realmService = realmService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void provisionOnStartup() {
        ProvisionStats stats = provisionAll();
        if (stats.changed()) {
            log.info("Provisioned skill manuals: {}", stats);
        }
    }

    @Transactional
    public ProvisionStats provisionAll() {
        List<Skill> skills = skillMapper.selectList(new LambdaQueryWrapper<Skill>()
                .eq(Skill::getEnabled, 1)
                .ne(Skill::getElement, "BEAST"));
        List<Skill> eligibleSkills = skills.stream()
                .filter(this::autoProvisionSkill)
                .toList();
        ProvisionStats stats = new ProvisionStats(eligibleSkills.size());
        if (eligibleSkills.isEmpty()) {
            return stats;
        }
        MerchantTemplate merchant = merchantTemplate();
        for (Skill skill : eligibleSkills) {
            ItemTemplate manual = ensureManualItem(skill, stats);
            ensureManualEffectRule(manual, stats);
            ensureManualMapping(skill, manual, stats);
            ensureSectShop(manual, skill, stats);
            ensureMerchantOffer(merchant, manual, skill, stats);
            ensureWorldNodeDrop(manual, skill, stats);
        }
        if (stats.changed()) {
            evictItemSourceCache();
        }
        return stats;
    }

    private ItemTemplate ensureManualItem(Skill skill, ProvisionStats stats) {
        String code = manualCode(skill);
        ItemTemplate existing = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .last("LIMIT 1"));
        if (existing == null) {
            ItemTemplate item = manualItem(skill);
            itemTemplateMapper.insert(item);
            stats.itemsInserted++;
            return item;
        }
        boolean changed = false;
        String name = manualName(skill);
        if (!Objects.equals(name, existing.getName())) {
            existing.setName(name);
            changed = true;
        }
        if (!ItemTypes.SKILL_MANUAL.equals(existing.getItemType())) {
            existing.setItemType(ItemTypes.SKILL_MANUAL);
            changed = true;
        }
        String rarity = manualRarity(skill);
        if (!rarity.equals(existing.getRarity())) {
            existing.setRarity(rarity);
            changed = true;
        }
        if (!Objects.equals(skill.getRealmRequired(), existing.getRealmRequired())) {
            existing.setRealmRequired(skill.getRealmRequired());
            changed = true;
        }
        String description = manualDescription(skill);
        if (!Objects.equals(description, existing.getDescription())) {
            existing.setDescription(description);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getEnabled())) {
            existing.setEnabled(1);
            changed = true;
        }
        if (changed) {
            itemTemplateMapper.updateById(existing);
            stats.itemsUpdated++;
        }
        return existing;
    }

    private void ensureManualMapping(Skill skill, ItemTemplate manual, ProvisionStats stats) {
        SkillManual existing = skillManualMapper.selectOne(new LambdaQueryWrapper<SkillManual>()
                .eq(SkillManual::getSkillId, skill.getId())
                .last("LIMIT 1"));
        if (existing == null) {
            existing = skillManualMapper.selectOne(new LambdaQueryWrapper<SkillManual>()
                    .eq(SkillManual::getItemTemplateId, manual.getId())
                    .last("LIMIT 1"));
        }
        if (existing == null) {
            SkillManual mapping = new SkillManual();
            mapping.setId(IdWorker.getId());
            mapping.setSkillId(skill.getId());
            mapping.setItemTemplateId(manual.getId());
            mapping.setEnabled(1);
            skillManualMapper.insert(mapping);
            stats.mappingsInserted++;
            return;
        }
        boolean changed = false;
        if (!skill.getId().equals(existing.getSkillId())) {
            existing.setSkillId(skill.getId());
            changed = true;
        }
        if (!manual.getId().equals(existing.getItemTemplateId())) {
            existing.setItemTemplateId(manual.getId());
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getEnabled())) {
            existing.setEnabled(1);
            changed = true;
        }
        if (changed) {
            skillManualMapper.updateById(existing);
            stats.mappingsUpdated++;
        }
    }

    /** 功法书使用效果（UNLOCK_SKILL）唯一载体：effect_rule / effect_rule_item。 */
    private void ensureManualEffectRule(ItemTemplate manual, ProvisionStats stats) {
        EffectRule rule = effectRuleMapper.selectOne(new LambdaQueryWrapper<EffectRule>()
                .eq(EffectRule::getOwnerType, "ITEM")
                .eq(EffectRule::getOwnerCode, manual.getCode())
                .eq(EffectRule::getEffectScope, "SKILL_MANUAL")
                .eq(EffectRule::getEnabled, 1)
                .last("LIMIT 1"));
        if (rule == null) {
            rule = new EffectRule();
            rule.setId(IdWorker.getId());
            rule.setOwnerType("ITEM");
            rule.setOwnerId(manual.getId());
            rule.setOwnerCode(manual.getCode());
            rule.setName(manual.getName() + " 使用效果");
            rule.setEffectScope("SKILL_MANUAL");
            rule.setEffectMode("APPLY_ALL");
            rule.setPriority(0);
            rule.setEnabled(1);
            effectRuleMapper.insert(rule);
            stats.effectRulesInserted++;
        }
        EffectRuleItem existing = effectRuleItemMapper.selectOne(new LambdaQueryWrapper<EffectRuleItem>()
                .eq(EffectRuleItem::getEffectRuleId, rule.getId())
                .eq(EffectRuleItem::getEffectType, "UNLOCK_SKILL")
                .last("LIMIT 1"));
        if (existing == null) {
            EffectRuleItem item = new EffectRuleItem();
            item.setId(IdWorker.getId());
            item.setEffectRuleId(rule.getId());
            item.setEffectType("UNLOCK_SKILL");
            item.setValueType("NONE");
            item.setPriority(101);
            item.setEnabled(1);
            effectRuleItemMapper.insert(item);
            stats.effectRulesInserted++;
            return;
        }
        if (!Integer.valueOf(1).equals(existing.getEnabled())) {
            existing.setEnabled(1);
            effectRuleItemMapper.updateById(existing);
            stats.effectRulesInserted++;
        }
    }

    private void ensureSectShop(ItemTemplate manual, Skill skill, ProvisionStats stats) {
        SectShopItem existing = sectShopItemMapper.selectOne(new LambdaQueryWrapper<SectShopItem>()
                .eq(SectShopItem::getItemTemplateId, manual.getId())
                .last("LIMIT 1"));
        if (existing == null) {
            SectShopItem item = new SectShopItem();
            item.setId(IdWorker.getId());
            item.setItemTemplateId(manual.getId());
            item.setSectLevelRequired(sectLevelRequired(skill));
            item.setCostContribution(sectContributionCost(skill));
            item.setWeeklyLimit(1);
            item.setEnabled(1);
            sectShopItemMapper.insert(item);
            stats.sectShopInserted++;
            return;
        }
        boolean changed = false;
        Integer sectLevelRequired = sectLevelRequired(skill);
        if (!Objects.equals(sectLevelRequired, existing.getSectLevelRequired())) {
            existing.setSectLevelRequired(sectLevelRequired);
            changed = true;
        }
        Long costContribution = sectContributionCost(skill);
        if (!Objects.equals(costContribution, existing.getCostContribution())) {
            existing.setCostContribution(costContribution);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getWeeklyLimit())) {
            existing.setWeeklyLimit(1);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getEnabled())) {
            existing.setEnabled(1);
            changed = true;
        }
        if (changed) {
            sectShopItemMapper.updateById(existing);
            stats.sectShopUpdated++;
        }
    }

    private void ensureMerchantOffer(MerchantTemplate merchant, ItemTemplate manual, Skill skill, ProvisionStats stats) {
        if (merchant == null) {
            return;
        }
        MerchantOfferTemplate existing = merchantOfferTemplateMapper.selectOne(new LambdaQueryWrapper<MerchantOfferTemplate>()
                .eq(MerchantOfferTemplate::getMerchantId, merchant.getId())
                .eq(MerchantOfferTemplate::getItemTemplateId, manual.getId())
                .eq(MerchantOfferTemplate::getOfferType, MERCHANT_OFFER_TYPE)
                .last("LIMIT 1"));
        if (existing == null) {
            MerchantOfferTemplate offer = new MerchantOfferTemplate();
            offer.setId(IdWorker.getId());
            offer.setMerchantId(merchant.getId());
            offer.setItemTemplateId(manual.getId());
            offer.setOfferType(MERCHANT_OFFER_TYPE);
            offer.setPoolCode(manualPoolCode(skill));
            offer.setPoolChancePercent(poolChancePercent(skill));
            offer.setStockLimit(1);
            offer.setRarityWeight(rarityWeight(skill));
            offer.setSortOrder(manualSortOrder(skill));
            offer.setEnabled(1);
            merchantOfferTemplateMapper.insert(offer);
            stats.merchantOffersInserted++;
            return;
        }
        boolean changed = false;
        String poolCode = manualPoolCode(skill);
        if (!poolCode.equals(existing.getPoolCode())) {
            existing.setPoolCode(poolCode);
            changed = true;
        }
        Integer poolChancePercent = poolChancePercent(skill);
        if (!Objects.equals(poolChancePercent, existing.getPoolChancePercent())) {
            existing.setPoolChancePercent(poolChancePercent);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getStockLimit())) {
            existing.setStockLimit(1);
            changed = true;
        }
        Integer rarityWeight = rarityWeight(skill);
        if (!Objects.equals(rarityWeight, existing.getRarityWeight())) {
            existing.setRarityWeight(rarityWeight);
            changed = true;
        }
        Integer sortOrder = manualSortOrder(skill);
        if (!Objects.equals(sortOrder, existing.getSortOrder())) {
            existing.setSortOrder(sortOrder);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getEnabled())) {
            existing.setEnabled(1);
            changed = true;
        }
        if (changed) {
            merchantOfferTemplateMapper.updateById(existing);
            stats.merchantOffersUpdated++;
        }
    }

    private void ensureWorldNodeDrop(ItemTemplate manual, Skill skill, ProvisionStats stats) {
        MapNode node = mapNode(skill);
        if (node == null) {
            return;
        }
        DropRule rule = ensureSkillManualDropRule(node, stats);
        DropRuleItem existing = dropRuleItemMapper.selectOne(new LambdaQueryWrapper<DropRuleItem>()
                .eq(DropRuleItem::getDropRuleId, rule.getId())
                .eq(DropRuleItem::getTargetType, "ITEM")
                .eq(DropRuleItem::getTargetCode, manual.getCode())
                .last("LIMIT 1"));
        if (existing == null) {
            DropRuleItem item = new DropRuleItem();
            item.setId(IdWorker.getId());
            item.setDropRuleId(rule.getId());
            item.setTargetType("ITEM");
            item.setTargetId(manual.getId());
            item.setTargetCode(manual.getCode());
            item.setQuantityMin(1);
            item.setQuantityMax(1);
            item.setWeight(worldDropWeight(skill));
            // 境界界限=玉简境界：探幽掉落仅对本境界玩家生效，避免高境界玩家刷到低境界玉简的无效产出。
            item.setRealmMin(realmRequired(skill));
            item.setRealmMax(realmRequired(skill));
            item.setPriority(0);
            item.setEnabled(1);
            dropRuleItemMapper.insert(item);
            stats.worldDropsInserted++;
            return;
        }
        boolean changed = false;
        String realm = realmRequired(skill);
        if (!Objects.equals(realm, existing.getRealmMin())) {
            existing.setRealmMin(realm);
            changed = true;
        }
        if (!Objects.equals(realm, existing.getRealmMax())) {
            existing.setRealmMax(realm);
            changed = true;
        }
        if (!Objects.equals(manual.getId(), existing.getTargetId())) {
            existing.setTargetId(manual.getId());
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getQuantityMin())) {
            existing.setQuantityMin(1);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getQuantityMax())) {
            existing.setQuantityMax(1);
            changed = true;
        }
        Integer weight = worldDropWeight(skill);
        if (!Objects.equals(weight, existing.getWeight())) {
            existing.setWeight(weight);
            changed = true;
        }
        if (!Integer.valueOf(1).equals(existing.getEnabled())) {
            existing.setEnabled(1);
            changed = true;
        }
        if (changed) {
            dropRuleItemMapper.updateById(existing);
            stats.worldDropsUpdated++;
        }
    }

    private DropRule ensureSkillManualDropRule(MapNode node, ProvisionStats stats) {
        DropRule rule = dropRuleMapper.selectOne(new LambdaQueryWrapper<DropRule>()
                .eq(DropRule::getOwnerType, "MAP_NODE")
                .eq(DropRule::getOwnerId, node.getId())
                .eq(DropRule::getDropChannel, WORLD_DROP_TYPE)
                .eq(DropRule::getEnabled, 1)
                .orderByAsc(DropRule::getPriority)
                .orderByAsc(DropRule::getId)
                .last("LIMIT 1"));
        if (rule != null) {
            return rule;
        }
        DropRule created = new DropRule();
        created.setId(IdWorker.getId());
        created.setOwnerType("MAP_NODE");
        created.setOwnerId(node.getId());
        created.setOwnerCode(node.getCode());
        created.setName(node.getName() + " SKILL_MANUAL 掉落");
        created.setDropMode("WEIGHTED");
        created.setDropChannel(WORLD_DROP_TYPE);
        created.setRollCountMin(1);
        created.setRollCountMax(1);
        created.setPriority(0);
        created.setEnabled(1);
        dropRuleMapper.insert(created);
        stats.worldDropsInserted++;
        return created;
    }

    private ItemTemplate manualItem(Skill skill) {
        ItemTemplate item = new ItemTemplate();
        item.setId(IdWorker.getId());
        item.setCode(manualCode(skill));
        item.setName(manualName(skill));
        item.setItemType(ItemTypes.SKILL_MANUAL);
        item.setRarity(manualRarity(skill));
        item.setRealmRequired(skill.getRealmRequired());
        item.setDescription(manualDescription(skill));
        item.setEnabled(1);
        return item;
    }

    private String manualCode(Skill skill) {
        return "SKILL_MANUAL_" + skill.getCode();
    }

    private String manualName(Skill skill) {
        return skill.getName() + "玉简";
    }

    private String manualDescription(Skill skill) {
        return "记载「" + skill.getName() + "」的功法玉简。使用后若境界足够，可习得该功法。";
    }

    /** 稀有度阶梯：基础 = 境界序号；特殊功法（被动/控制）再升一阶。由序号推导，加境界自动正确。 */
    private static final String[] RARITY_LADDER = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY"};

    private String manualRarity(Skill skill) {
        int index = realmOrder(skill) + (specialSkill(skill) ? 1 : 0);
        return RARITY_LADDER[Math.max(0, Math.min(RARITY_LADDER.length - 1, index))];
    }

    private boolean specialSkill(Skill skill) {
        return "PASSIVE".equals(skill.getType()) || "CONTROL".equals(skill.getType());
    }

    /** 宗门等级门槛 = 1 + 序号×2（练气1/筑基3/金丹5/元婴7…），由序号推导。 */
    private int sectLevelRequired(Skill skill) {
        return 1 + realmOrder(skill) * 2;
    }

    private long sectContributionCost(Skill skill) {
        long base = gameConfigService.longValue(
                "skill.manual.sect_contribution_base." + realmRequired(skill), defaultContributionBase(skill));
        return base * (specialSkill(skill) ? 2L : 1L);
    }

    private int poolChancePercent(Skill skill) {
        return gameConfigService.intValue(
                "skill.manual.pool_chance_percent." + realmRequired(skill), defaultPoolChance(skill));
    }

    private int rarityWeight(Skill skill) {
        return gameConfigService.intValue(
                "skill.manual.rarity_weight." + realmRequired(skill), defaultRarityWeight(skill));
    }

    private int manualSortOrder(Skill skill) {
        return Math.toIntExact(Math.min(Integer.MAX_VALUE, manualSortBase(skill) + safeSkillId(skill)));
    }

    /** 排序基数 = 6000 + 序号×1000，纯展示分组，由序号推导。 */
    private int manualSortBase(Skill skill) {
        return 6000 + realmOrder(skill) * 1000;
    }

    /** 玉简池 code = 前缀 + 境界码，由境界码推导。 */
    private String manualPoolCode(Skill skill) {
        String realm = realmRequired(skill);
        return SKILL_MANUAL_POOL_PREFIX + (realm.isBlank() ? "QI_REFINING" : realm);
    }

    private String worldNodeCode(Skill skill) {
        return gameConfigService.value(
                "skill.manual.world_node_code." + realmRequired(skill), defaultWorldNodeCode(skill));
    }

    private int worldDropWeight(Skill skill) {
        return gameConfigService.intValue(
                "skill.manual.world_drop_weight." + realmRequired(skill), defaultWorldDropWeight(skill));
    }

    /** 境界序号（走 RealmService 数据驱动；未知=0）。 */
    private int realmOrder(Skill skill) {
        return realmService.getRealmOrder(realmRequired(skill));
    }

    // —— 未配置环境/单测的兜底默认（与历史 switch 逐位一致）——
    private long defaultContributionBase(Skill skill) {
        return switch (realmRequired(skill)) {
            case "NASCHANT_SOUL" -> 900L;
            case "GOLDEN_CORE" -> 520L;
            case "FOUNDATION" -> 260L;
            default -> 120L;
        };
    }

    private int defaultPoolChance(Skill skill) {
        return switch (realmRequired(skill)) {
            case "NASCHANT_SOUL" -> 3;
            case "GOLDEN_CORE" -> 8;
            case "FOUNDATION" -> 18;
            default -> 30;
        };
    }

    private int defaultRarityWeight(Skill skill) {
        return switch (realmRequired(skill)) {
            case "NASCHANT_SOUL" -> 2;
            case "GOLDEN_CORE" -> 6;
            case "FOUNDATION" -> 18;
            default -> 40;
        };
    }

    private String defaultWorldNodeCode(Skill skill) {
        return switch (realmRequired(skill)) {
            case "NASCHANT_SOUL", "GOLDEN_CORE" -> "CORE_LIGHT_DAIS_NODE";
            case "FOUNDATION" -> "ANCIENT_RUINS_NODE";
            default -> "OUTER_SECT_HILL_NODE";
        };
    }

    private int defaultWorldDropWeight(Skill skill) {
        return switch (realmRequired(skill)) {
            case "NASCHANT_SOUL", "GOLDEN_CORE" -> 1;
            case "FOUNDATION" -> 2;
            default -> 4;
        };
    }

    private MerchantTemplate merchantTemplate() {
        return merchantTemplateMapper.selectOne(new LambdaQueryWrapper<MerchantTemplate>()
                .eq(MerchantTemplate::getCode, MERCHANT_CODE)
                .eq(MerchantTemplate::getEnabled, 1)
                .last("LIMIT 1"));
    }

    private MapNode mapNode(Skill skill) {
        return mapNodeMapper.selectOne(new LambdaQueryWrapper<MapNode>()
                .eq(MapNode::getCode, worldNodeCode(skill))
                .eq(MapNode::getEnabled, 1)
                .last("LIMIT 1"));
    }

    private long safeSkillId(Skill skill) {
        return skill.getId() == null ? 0L : Math.max(0L, skill.getId());
    }

    private boolean autoProvisionSkill(Skill skill) {
        return skill != null
                && Integer.valueOf(1).equals(skill.getEnabled())
                && !"BEAST".equals(normalize(skill.getElement()))
                && !"NATAL".equals(normalize(skill.getPathType()));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String realmRequired(Skill skill) {
        return skill.getRealmRequired() == null ? "" : skill.getRealmRequired();
    }

    private void evictItemSourceCache() {
        for (String name : new String[] {"itemSources", "itemEffectRules"}) {
            var cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        }
    }

    public static final class ProvisionStats {
        private final int skillsSeen;
        private int itemsInserted;
        private int itemsUpdated;
        private int mappingsInserted;
        private int mappingsUpdated;
        private int sectShopInserted;
        private int sectShopUpdated;
        private int merchantOffersInserted;
        private int merchantOffersUpdated;
        private int worldDropsInserted;
        private int worldDropsUpdated;
        private int effectRulesInserted;

        private ProvisionStats(int skillsSeen) {
            this.skillsSeen = skillsSeen;
        }

        public int skillsSeen() {
            return skillsSeen;
        }

        public int itemsInserted() {
            return itemsInserted;
        }

        public int mappingsInserted() {
            return mappingsInserted;
        }

        public int sectShopInserted() {
            return sectShopInserted;
        }

        public int merchantOffersInserted() {
            return merchantOffersInserted;
        }

        public int worldDropsInserted() {
            return worldDropsInserted;
        }

        public int effectRulesInserted() {
            return effectRulesInserted;
        }

        public boolean changed() {
            return itemsInserted + itemsUpdated
                    + mappingsInserted + mappingsUpdated
                    + sectShopInserted + sectShopUpdated
                    + merchantOffersInserted + merchantOffersUpdated
                    + worldDropsInserted + worldDropsUpdated
                    + effectRulesInserted > 0;
        }

        @Override
        public String toString() {
            return "ProvisionStats{"
                    + "skillsSeen=" + skillsSeen
                    + ", itemsInserted=" + itemsInserted
                    + ", itemsUpdated=" + itemsUpdated
                    + ", mappingsInserted=" + mappingsInserted
                    + ", mappingsUpdated=" + mappingsUpdated
                    + ", sectShopInserted=" + sectShopInserted
                    + ", sectShopUpdated=" + sectShopUpdated
                    + ", merchantOffersInserted=" + merchantOffersInserted
                    + ", merchantOffersUpdated=" + merchantOffersUpdated
                    + ", worldDropsInserted=" + worldDropsInserted
                    + ", worldDropsUpdated=" + worldDropsUpdated
                    + ", effectRulesInserted=" + effectRulesInserted
                    + '}';
        }
    }
}
