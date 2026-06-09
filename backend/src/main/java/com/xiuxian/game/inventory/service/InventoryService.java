package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.dto.ItemCatalogResponse;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.dto.RewardRecordResponse;
import com.xiuxian.game.inventory.dto.SellItemResponse;
import com.xiuxian.game.inventory.dto.UseItemResponse;
import com.xiuxian.game.inventory.constant.ItemTypes;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.entity.PlayerItemUseLog;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemUseLogMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.common.constant.Rarity;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerEquipment;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.UpgradeEquipmentRequest;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.entity.PlayerStatusEffect;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.EquipmentEffect;
import com.xiuxian.game.player.service.EquipmentEffectParser;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Map<String, Integer> ITEM_TYPE_ORDER = Map.of(
            "PILL", 1,
            "SKILL_MANUAL", 2,
            "MATERIAL", 3,
            "EQUIPMENT", 4,
            "TALISMAN", 5
    );
    private static final Map<String, Integer> REALM_ORDER = Map.of(
            "QI_REFINING", 1,
            "FOUNDATION", 2,
            "GOLDEN_CORE", 3,
            "NASCHANT_SOUL", 4
    );
    /**
     * 稀有度排序映射（已废弃）
     *
     * @deprecated 使用 {@link RarityService#getDisplayOrder(String)} 替代
     */
    @Deprecated
    private static final Map<String, Integer> RARITY_ORDER = Map.of(
            "COMMON", 1,
            "UNCOMMON", 2,
            "RARE", 3,
            "EPIC", 4,
            "LEGENDARY", 5
    );

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerItemUseLogMapper playerItemUseLogMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final PlayerStatusEffectMapper statusEffectMapper;
    private final PlayerEquipmentMapper playerEquipmentMapper;
    private final ObjectMapper objectMapper;
    private final ItemEffectParser itemEffectParser;
    private final EquipmentEffectParser equipmentEffectParser;
    private final GoalService goalService;
    private final DisplayNameService displayNameService;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final GameConfigService gameConfigService;
    private final RarityService rarityService;

    public InventoryService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerItemMapper playerItemMapper,
            PlayerItemUseLogMapper playerItemUseLogMapper,
            ItemTemplateMapper itemTemplateMapper,
            RewardRecordMapper rewardRecordMapper,
            PlayerStatusEffectMapper statusEffectMapper,
            PlayerEquipmentMapper playerEquipmentMapper,
            ObjectMapper objectMapper,
            ItemEffectParser itemEffectParser,
            EquipmentEffectParser equipmentEffectParser,
            GoalService goalService,
            DisplayNameService displayNameService,
            RankingService rankingService,
            RealtimeEventService realtimeEventService,
            ItemCatalogSourceService itemCatalogSourceService,
            GameConfigService gameConfigService,
            RarityService rarityService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerItemUseLogMapper = playerItemUseLogMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.statusEffectMapper = statusEffectMapper;
        this.playerEquipmentMapper = playerEquipmentMapper;
        this.objectMapper = objectMapper;
        this.itemEffectParser = itemEffectParser;
        this.equipmentEffectParser = equipmentEffectParser;
        this.goalService = goalService;
        this.displayNameService = displayNameService;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.gameConfigService = gameConfigService;
        this.rarityService = rarityService;
    }

    public List<InventoryItemResponse> list(Long playerId) {
        playerService.requirePlayer(playerId);
        Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode = itemCatalogSourceService.allSourcesByCode();
        return playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .gt(PlayerItem::getQuantity, 0))
                .stream()
                .map(item -> toResponse(item, sourcesByItemCode))
                .sorted(Comparator.comparing(InventoryItemResponse::itemType).thenComparing(InventoryItemResponse::name))
                .toList();
    }

    public List<ItemCatalogResponse> itemCatalog(Long playerId) {
        playerService.requirePlayer(playerId);
        List<ItemTemplate> templates = itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getEnabled, 1));
        Map<Long, String> itemCodeByTemplateId = templates.stream()
                .filter(item -> item.getId() != null && item.getCode() != null)
                .collect(Collectors.toMap(ItemTemplate::getId, ItemTemplate::getCode, (left, ignored) -> left));
        Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode = itemCatalogSourceService.sourcesByItemCode(itemCodeByTemplateId);
        return templates
                .stream()
                .filter(item -> Integer.valueOf(1).equals(item.getEnabled()))
                .sorted(Comparator
                        .comparing((ItemTemplate item) -> orderOf(ITEM_TYPE_ORDER, item.getItemType()))
                        .thenComparing((ItemTemplate item) -> orderOf(REALM_ORDER, item.getRealmRequired()))
                        .thenComparing((ItemTemplate item) -> rarityService.getDisplayOrder(item.getRarity()))
                        .thenComparing(item -> nullSafe(item.getName())))
                .map(item -> toCatalogResponse(item, sourcesByItemCode))
                .toList();
    }

    @Transactional
    public UseItemResponse useItem(Long playerId, Long itemId, int quantity) {
        int requestedQuantity = Math.max(1, quantity);
        PlayerItem playerItem = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, itemId)
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (playerItem == null || playerItem.getQuantity() < 1) {
            throw new BusinessException("物品数量不足");
        }
        ItemTemplate template = itemTemplateMapper.selectById(playerItem.getItemTemplateId());
        if (template == null || !ItemTypes.isUsable(template.getItemType())) {
            throw new BusinessException("该物品暂不能使用");
        }
        int useQuantity = ItemTypes.SKILL_MANUAL.equals(template.getItemType()) ? 1 : requestedQuantity;
        if (playerItem.getQuantity() < useQuantity) {
            throw new BusinessException("物品数量不足");
        }

        Player player = playerService.requirePlayer(playerId);
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(template.getRealmRequired())) {
            throw new BusinessException("境界不足，暂不能使用该物品");
        }
        int decremented = playerItemMapper.decrementQuantity(playerItem.getId(), playerId, useQuantity);
        if (decremented != 1) {
            throw new BusinessException("物品数量不足");
        }
        List<ItemEffectSpec> effects = itemEffectParser.parse(template.getEffectJson());
        List<String> messages = applyEffects(player, template, effects, useQuantity);

        if (ItemTypes.PILL.equals(template.getItemType()) && shouldAddPillToxin(effects)) {
            int per = pillToxinPerPill(template.getRarity());
            if (per > 0) {
                addPillToxin(playerId, useQuantity, template);
                messages.add("丹毒累积 " + (per * useQuantity) + " 层（"
                        + Rarity.getDisplayName(template.getRarity()) + "品丹药），24 小时后缓慢消散");
            }
        }
        logItemUse(playerId, template, useQuantity, messages);
        recordItemUseGoal(playerId, template, useQuantity);
        rankingService.evictAll();
        notifyPlayerState(playerId);

        return new UseItemResponse(playerService.toProfile(playerService.requirePlayer(playerId)), list(playerId), messages);
    }

    public List<RewardRecordResponse> recentRewards(Long playerId) {
        playerService.requirePlayer(playerId);
        Page<RewardRecord> page = rewardRecordMapper.selectPage(
                Page.of(1, 10),
                new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getPlayerId, playerId)
                        .orderByDesc(RewardRecord::getCreatedAt)
        );
        return page.getRecords().stream()
                .map(this::toRewardRecordResponse)
                .toList();
    }

    public List<RewardRecordResponse> rewardHistory(Long playerId) {
        playerService.requirePlayer(playerId);
        Page<RewardRecord> page = rewardRecordMapper.selectPage(
                Page.of(1, 50),
                new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getPlayerId, playerId)
                        .orderByDesc(RewardRecord::getCreatedAt)
        );
        return page.getRecords().stream()
                .map(this::toRewardRecordResponse)
                .toList();
    }

    private RewardRecordResponse toRewardRecordResponse(RewardRecord record) {
        return new RewardRecordResponse(
                record.getId(),
                record.getSourceType(),
                displayNameService.sourceTypeLabel(record.getSourceType()),
                record.getSourceId(),
                displayNameService.sourceLabel(record.getSourceType(), record.getSourceId()),
                record.getRewardJson(),
                record.getCreatedAt()
        );
    }

    @Transactional
    public PlayerProfileResponse equipItem(Long playerId, Long itemTemplateId) {
        Player player = playerService.requirePlayer(playerId);
        ItemTemplate template = itemTemplateMapper.selectById(itemTemplateId);
        if (template == null || !"EQUIPMENT".equals(template.getItemType()) || !Integer.valueOf(1).equals(template.getEnabled())) {
            throw new BusinessException("该物品不能穿戴");
        }
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(template.getRealmRequired())) {
            throw new BusinessException("境界不足，暂不能穿戴该装备");
        }
        EquipmentEffect effect = equipmentEffectParser.parse(template.getEffectJson());
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, template.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null) {
            throw new BusinessException("背包中没有该装备");
        }

        PlayerEquipment previous = playerEquipmentMapper.selectOne(new LambdaQueryWrapper<PlayerEquipment>()
                .eq(PlayerEquipment::getPlayerId, playerId)
                .eq(PlayerEquipment::getSlot, effect.slot())
                .last("LIMIT 1"));
        if (previous != null && previous.getItemTemplateId().equals(template.getId())) {
            throw new BusinessException("该装备已穿戴");
        }

        int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, 1);
        if (decremented != 1) {
            throw new BusinessException("背包装备数量不足");
        }
        if (previous != null) {
            playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, previous.getItemTemplateId(), 1, "BOUND");
            playerEquipmentMapper.deleteById(previous.getId());
        }
        PlayerEquipment equipment = new PlayerEquipment();
        equipment.setId(IdWorker.getId());
        equipment.setPlayerId(playerId);
        equipment.setSlot(effect.slot());
        equipment.setItemTemplateId(template.getId());
        equipment.setLevel(1);
        equipment.setAffixJson(initialAffixJson(effect, template.getRarity()));
        equipment.setDurability(100);
        equipment.setMaxDurability(100);
        equipment.setEquippedAt(LocalDateTime.now());
        playerEquipmentMapper.insert(equipment);
        goalService.recordAction(playerId, "EQUIP_ITEM", 1, JsonText.of("itemCode", template.getCode()));
        rankingService.evict("power");
        notifyPlayerState(playerId);
        return playerService.toProfile(playerService.requirePlayer(playerId));
    }

    @Transactional
    public PlayerProfileResponse upgradeEquipment(Long playerId, UpgradeEquipmentRequest request) {
        Player player = playerService.requirePlayer(playerId);
        Long equipmentId = request == null ? null : request.equipmentId();
        if (equipmentId == null) {
            throw new BusinessException("缺少装备实例");
        }
        PlayerEquipment equipment = playerEquipmentMapper.selectOne(new LambdaQueryWrapper<PlayerEquipment>()
                .eq(PlayerEquipment::getId, equipmentId)
                .eq(PlayerEquipment::getPlayerId, playerId)
                .last("LIMIT 1"));
        if (equipment == null) {
            throw new BusinessException("未找到已穿戴装备");
        }
        ItemTemplate equipmentTemplate = itemTemplateMapper.selectById(equipment.getItemTemplateId());
        String itemCode = equipmentTemplate == null || equipmentTemplate.getCode() == null ? "" : equipmentTemplate.getCode();
        int level = Math.max(1, equipment.getLevel() == null ? 1 : equipment.getLevel());
        if (level >= playerService.maxEquipmentLevel()) {
            throw new BusinessException("装备已强化至当前上限");
        }
        String equipmentRealm = equipmentTemplate == null ? null : equipmentTemplate.getRealmRequired();
        UpgradeMaterial upgradeMaterial = requireUpgradeMaterial(playerId, level, equipmentRealm);
        long stoneCost = playerService.equipmentUpgradeSpiritStoneCost(level);
        int materialDecremented = playerItemMapper.decrementQuantity(upgradeMaterial.ownedItem().getId(), playerId, upgradeMaterial.quantity());
        if (materialDecremented != 1) {
            throw new BusinessException(upgradeMaterial.template().getName() + "数量不足");
        }
        int spent = playerMapper.spendSpiritStone(playerId, stoneCost);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法强化装备");
        }
        int upgraded = playerEquipmentMapper.upgrade(equipmentId, playerId, level, playerService.maxEquipmentLevel());
        if (upgraded != 1) {
            throw new BusinessException("装备状态已变化，请重试");
        }
        var stats = playerService.effectiveStats(player);
        playerMapper.capVitals(playerId, stats.maxHp(), stats.maxMp());
        goalService.recordAction(playerId, "UPGRADE_EQUIPMENT", 1,
                JsonText.of("equipmentId", String.valueOf(equipmentId), "itemCode", itemCode));
        rankingService.evict("power");
        rankingService.evict("wealth");
        notifyPlayerState(playerId);
        return playerService.toProfile(playerService.requirePlayer(playerId));
    }

    private UpgradeMaterial requireUpgradeMaterial(Long playerId, int currentLevel, String realm) {
        ItemTemplate material = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, upgradeMaterialCode(realm))
                .eq(ItemTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (material == null) {
            throw new BusinessException("强化材料未开放");
        }
        int quantity = upgradeMaterialCost(currentLevel);
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, material.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        int ownedQuantity = owned == null || owned.getQuantity() == null ? 0 : owned.getQuantity();
        if (ownedQuantity < quantity) {
            throw new BusinessException(material.getName() + "不足，强化需要 " + quantity);
        }
        return new UpgradeMaterial(material, owned, quantity);
    }

    private int upgradeMaterialCost(int currentLevel) {
        return Math.max(1, currentLevel);
    }

    private String upgradeMaterialCode(String realm) {
        return materialCodeForRealm("equipment.upgrade.material_code", realm);
    }

    private String repairMaterialCode(String realm) {
        return materialCodeForRealm("equipment.repair.material_code", realm);
    }

    // 按装备境界选材料：优先 <baseKey>.<REALM>，未配置时回退到旧的统一键 <baseKey>。
    private String materialCodeForRealm(String baseKey, String realm) {
        if (realm != null && !realm.isBlank()) {
            String byRealm = gameConfigService.value(baseKey + "." + realm, null);
            if (byRealm != null && !byRealm.isBlank()) {
                return byRealm;
            }
        }
        return gameConfigService.requiredValue(baseKey);
    }

    @Transactional
    public PlayerProfileResponse repairEquipment(Long playerId, Long equipmentId) {
        playerService.requirePlayer(playerId);
        PlayerEquipment equipment = playerEquipmentMapper.selectOne(new LambdaQueryWrapper<PlayerEquipment>()
                .eq(PlayerEquipment::getId, equipmentId)
                .eq(PlayerEquipment::getPlayerId, playerId)
                .last("LIMIT 1"));
        if (equipment == null) {
            throw new BusinessException("未找到已穿戴装备");
        }
        int maxDurability = Math.max(1, equipment.getMaxDurability() == null ? 100 : equipment.getMaxDurability());
        int durability = Math.max(0, equipment.getDurability() == null ? maxDurability : equipment.getDurability());
        if (durability >= maxDurability) {
            throw new BusinessException("装备耐久已满");
        }
        int missingDurability = maxDurability - durability;
        int materialCost = repairMaterialCost(missingDurability);
        ItemTemplate equipmentTemplate = itemTemplateMapper.selectById(equipment.getItemTemplateId());
        String equipmentRealm = equipmentTemplate == null ? null : equipmentTemplate.getRealmRequired();
        ItemTemplate repairMaterial = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, repairMaterialCode(equipmentRealm))
                .eq(ItemTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (repairMaterial == null) {
            throw new BusinessException("修理材料未开放");
        }
        PlayerItem ownedMaterial = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, repairMaterial.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        int ownedQuantity = ownedMaterial == null || ownedMaterial.getQuantity() == null ? 0 : ownedMaterial.getQuantity();
        if (ownedQuantity < materialCost) {
            throw new BusinessException(repairMaterial.getName() + "不足，修理需要 " + materialCost);
        }
        long cost = (long) missingDurability * 3L;
        int spent = playerMapper.spendSpiritStone(playerId, cost);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法修理装备");
        }
        int decremented = playerItemMapper.decrementQuantity(ownedMaterial.getId(), playerId, materialCost);
        if (decremented != 1) {
            throw new BusinessException(repairMaterial.getName() + "数量不足");
        }
        int repaired = playerEquipmentMapper.repair(equipmentId, playerId);
        if (repaired != 1) {
            throw new BusinessException("装备状态已变化，请重试");
        }
        rankingService.evict("power");
        rankingService.evict("wealth");
        notifyPlayerState(playerId);
        return playerService.toProfile(playerService.requirePlayer(playerId));
    }

    private int repairMaterialCost(int missingDurability) {
        int durabilityPerMaterial = gameConfigService.requiredPositiveInt("equipment.repair.durability_per_material");
        return Math.max(1, (int) Math.ceil(missingDurability / (double) durabilityPerMaterial));
    }

    @Transactional
    public PlayerProfileResponse unequipItem(Long playerId, Long itemTemplateId) {
        playerService.requirePlayer(playerId);
        PlayerEquipment equipment = playerEquipmentMapper.selectOne(new LambdaQueryWrapper<PlayerEquipment>()
                .eq(PlayerEquipment::getPlayerId, playerId)
                .eq(PlayerEquipment::getItemTemplateId, itemTemplateId)
                .last("LIMIT 1"));
        if (equipment == null) {
            throw new BusinessException("未穿戴该装备");
        }
        playerEquipmentMapper.deleteById(equipment.getId());
        playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, equipment.getItemTemplateId(), 1, "BOUND");
        Player refreshed = playerService.requirePlayer(playerId);
        var stats = playerService.effectiveStats(refreshed);
        playerMapper.capVitals(playerId, stats.maxHp(), stats.maxMp());
        rankingService.evict("power");
        notifyPlayerState(playerId);
        return playerService.toProfile(playerService.requirePlayer(playerId));
    }

    @Transactional
    public PlayerProfileResponse autoEquip(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<PlayerItem> equipmentItems = playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .gt(PlayerItem::getQuantity, 0));
        int equippedCount = 0;
        for (PlayerItem item : equipmentItems) {
            ItemTemplate template = itemTemplateMapper.selectById(item.getItemTemplateId());
            if (template == null || !"EQUIPMENT".equals(template.getItemType()) || !Integer.valueOf(1).equals(template.getEnabled())) {
                continue;
            }
            if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(template.getRealmRequired())) {
                continue;
            }
            EquipmentEffect effect = equipmentEffectParser.parse(template.getEffectJson());
            PlayerEquipment current = playerEquipmentMapper.selectOne(new LambdaQueryWrapper<PlayerEquipment>()
                    .eq(PlayerEquipment::getPlayerId, playerId)
                    .eq(PlayerEquipment::getSlot, effect.slot())
                    .last("LIMIT 1"));
            if (current != null) {
                ItemTemplate currentTemplate = itemTemplateMapper.selectById(current.getItemTemplateId());
                if (currentTemplate != null && equipmentScore(equipmentEffectParser.parse(currentTemplate.getEffectJson())) >= equipmentScore(effect)) {
                    continue;
                }
            }
            equipItem(playerId, template.getId());
            equippedCount++;
        }
        if (equippedCount == 0) {
            throw new BusinessException("没有可替换的更强装备");
        }
        notifyPlayerState(playerId);
        return playerService.toProfile(playerService.requirePlayer(playerId));
    }

    @Transactional
    public SellItemResponse sellItem(Long playerId, Long itemTemplateId, int quantity) {
        int sellQuantity = Math.max(1, quantity);        playerService.requirePlayer(playerId);
        ItemTemplate template = itemTemplateMapper.selectById(itemTemplateId);
        if (template == null || !"EQUIPMENT".equals(template.getItemType())) {
            throw new BusinessException("只能出售未穿戴装备");
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, itemTemplateId)
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() < sellQuantity) {
            throw new BusinessException("背包装备数量不足");
        }
        int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, sellQuantity);
        if (decremented != 1) {
            throw new BusinessException("背包装备数量不足");
        }
        long price = equipmentSellPrice(template) * sellQuantity;
        int updated = playerMapper.addRewardStats(playerId, 0, price);
        if (updated != 1) {
            throw new BusinessException("装备出售失败");
        }
        PlayerProfileResponse profile = playerService.toProfile(playerService.requirePlayer(playerId));
        rankingService.evict("wealth");
        notifyPlayerState(playerId);
        return new SellItemResponse(profile, list(playerId), price, List.of("出售 " + template.getName() + " x" + sellQuantity + "，获得灵石 " + price));
    }

    private void notifyPlayerState(Long playerId) {
        realtimeEventService.sendPlayerInventoryChanged(playerId,
                RealtimeEventService.GOALS_UPDATED,
                RealtimeEventService.RANKING_UPDATED);
    }

    public boolean hasUsablePill(Long playerId) {
        return list(playerId).stream().anyMatch(item -> "PILL".equals(item.itemType()) && item.quantity() > 0);
    }

    private int equipmentScore(EquipmentEffect effect) {
        // 灵力权重偏低会让补灵护符评分/卖价/词缀都吃亏，上调灵力权重（可热调）。
        int mpWeight = gameConfigService.intValue("equipment.score.mp_weight", 4);
        return effect.attackBonus() * 8 + effect.defenseBonus() * 6 + effect.hpBonus() * 2 + effect.mpBonus() * mpWeight;
    }

    private String initialAffixJson(EquipmentEffect effect, String rarity) {
        try {
            // 词缀按稀有度判定，去掉原先 score>=60 的硬断崖：COMMON 无词缀，UNCOMMON 及以上随稀有度递增。
            int rarityRank = rarityService.getDisplayOrder(rarity == null || rarity.isBlank() ? "COMMON" : rarity);
            if (rarityRank <= 1) {
                return "{}";
            }
            String primaryField = effect.attackBonus() >= effect.defenseBonus()
                    && effect.attackBonus() >= effect.hpBonus()
                    && effect.attackBonus() >= effect.mpBonus() ? "attack"
                    : effect.defenseBonus() >= effect.hpBonus() && effect.defenseBonus() >= effect.mpBonus() ? "defense"
                    : effect.hpBonus() >= effect.mpBonus() ? "hp" : "mp";
            int bonus = Math.max(1, Math.round(equipmentScore(effect) / 80.0f) + (rarityRank - 2));
            return objectMapper.writeValueAsString(java.util.Map.of(primaryField, bonus));
        } catch (Exception exception) {
            throw new BusinessException("装备词缀生成失败");
        }
    }

    private long equipmentSellPrice(ItemTemplate template) {
        EquipmentEffect effect = equipmentEffectParser.parse(template.getEffectJson());
        long base = Math.max(10, equipmentScore(effect) * 2L);
        String rarity = template.getRarity() == null ? "COMMON" : template.getRarity();
        long rarityMultiplier = switch (rarity) {
            case "RARE" -> 2L;
            case "EPIC" -> 4L;
            case "LEGENDARY" -> 8L;
            default -> 1L;
        };
        return base * rarityMultiplier;
    }

    private List<String> applyEffects(Player player, ItemTemplate template, List<ItemEffectSpec> effects, int quantity) {
        List<String> messages = new ArrayList<>();
        int healHp = 0;
        int restoreMp = 0;
        long exp = 0L;
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        for (ItemEffectSpec effect : effects) {
            int value = effect.value() * quantity;
            switch (effect.type()) {
                case HEAL_HP -> {
                    // 数值按最大气血百分比生效，随境界提升保持有效。
                    int heal = Math.round(Math.max(1, stats.maxHp()) * value / 100.0f);
                    healHp += heal;
                    messages.add("恢复气血 " + Math.min(heal, Math.max(0, stats.maxHp() - stats.hp())) + "（" + value + "%）");
                }
                case RESTORE_MP -> {
                    int restore = Math.round(Math.max(1, stats.maxMp()) * value / 100.0f);
                    restoreMp += restore;
                    messages.add("恢复灵力 " + Math.min(restore, Math.max(0, stats.maxMp() - stats.mp())) + "（" + value + "%）");
                }
                case ADD_EXP -> {
                    exp += value;
                    messages.add("获得修为 " + value);
                }
                case CLEAR_PILL_TOXIN -> messages.add(clearPillToxin(player.getId()));
                case REDUCE_PILL_TOXIN -> messages.add(reducePillToxin(player.getId(), value));
                case UNLOCK_SKILL -> {
                    Skill skill = playerService.learnSkillFromManual(player.getId(), template.getId());
                    messages.add("领悟功法：" + skill.getName());
                    goalService.recordAction(player.getId(), "LEARN_SKILL", 1,
                            JsonText.of("itemCode", template.getCode(), "skillId", skill.getId(), "skillCode", skill.getCode(), "action", "manual"));
                }
            }
        }
        if (healHp > 0 || restoreMp > 0 || exp > 0) {
            int updated = playerMapper.applyItemEffectStats(player.getId(), healHp, restoreMp, exp, stats.maxHp(), stats.maxMp());
            if (updated != 1) {
                throw new BusinessException("丹药效果保存失败");
            }
        }
        if (messages.isEmpty()) {
            messages.add(template.getName() + " 暂无可触发效果");
        }
        return messages;
    }

    private void recordItemUseGoal(Long playerId, ItemTemplate template, int quantity) {
        if (ItemTypes.PILL.equals(template.getItemType())) {
            goalService.recordAction(playerId, "USE_PILL", quantity, JsonText.of("itemCode", template.getCode()));
        }
    }

    private boolean shouldAddPillToxin(List<ItemEffectSpec> effects) {
        for (ItemEffectSpec effect : effects) {
            if (effect.type() == ItemEffectType.CLEAR_PILL_TOXIN || effect.type() == ItemEffectType.REDUCE_PILL_TOXIN) {
                return false;
            }
        }
        return true;
    }

    private String clearPillToxin(Long playerId) {
        PlayerStatusEffect existing = findPillToxin(playerId);
        if (existing == null) {
            return "丹田清明，当前没有丹毒";
        }
        statusEffectMapper.deleteById(existing.getId());
        return "清除丹毒 " + existing.getStackCount() + " 层";
    }

    private String reducePillToxin(Long playerId, int quantity) {
        PlayerStatusEffect existing = findPillToxin(playerId);
        if (existing == null) {
            return "丹田清明，当前没有丹毒";
        }
        int reduced = Math.max(1, quantity);
        int remaining = Math.max(0, existing.getStackCount() - reduced);
        if (remaining == 0) {
            statusEffectMapper.deleteById(existing.getId());
            return "化解丹毒 " + existing.getStackCount() + " 层";
        }
        statusEffectMapper.update(null, new LambdaUpdateWrapper<PlayerStatusEffect>()
                .eq(PlayerStatusEffect::getId, existing.getId())
                .set(PlayerStatusEffect::getStackCount, remaining)
                .set(PlayerStatusEffect::getEffectValue, remaining));
        return "化解丹毒 " + reduced + " 层，剩余 " + remaining + " 层";
    }

    private PlayerStatusEffect findPillToxin(Long playerId) {
        return statusEffectMapper.selectOne(new LambdaQueryWrapper<PlayerStatusEffect>()
                .eq(PlayerStatusEffect::getPlayerId, playerId)
                .eq(PlayerStatusEffect::getEffectCode, "PILL_TOXIN")
                .and(wrapper -> wrapper.isNull(PlayerStatusEffect::getExpiresAt)
                        .or()
                        .gt(PlayerStatusEffect::getExpiresAt, LocalDateTime.now())));
    }

    private void addPillToxin(Long playerId, int quantity, ItemTemplate template) {
        int totalToxin = pillToxinPerPill(template.getRarity()) * quantity;
        if (totalToxin <= 0) {
            return;
        }
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);
        int updated = statusEffectMapper.upsertStatusEffect(
                IdWorker.getId(),
                playerId,
                "PILL_TOXIN",
                "丹毒",
                "DEBUFF",
                totalToxin,
                totalToxin,
                "ITEM",
                template.getCode(),
                expiresAt
        );
        if (updated < 1) {
            throw new BusinessException("丹毒状态保存失败");
        }
    }

    /** 按丹药品阶返回每颗累积的丹毒层数：品阶越低丹毒越多，LEGENDARY 无毒。走 game_config 可调。 */
    private int pillToxinPerPill(String rarity) {
        String normalized = rarity == null ? "COMMON" : rarity;
        int fallback = switch (normalized) {
            case "UNCOMMON" -> 3;
            case "RARE" -> 2;
            case "EPIC" -> 1;
            case "LEGENDARY" -> 0;
            default -> 5; // COMMON
        };
        return gameConfigService.intValue("pill.toxin.per_pill." + normalized.toLowerCase(), fallback);
    }

    private void logItemUse(Long playerId, ItemTemplate template, int quantity, List<String> messages) {
        try {
            PlayerItemUseLog log = new PlayerItemUseLog();
            log.setId(IdWorker.getId());
            log.setPlayerId(playerId);
            log.setItemTemplateId(template.getId());
            log.setQuantity(quantity);
            log.setEffectResultJson(objectMapper.writeValueAsString(messages));
            playerItemUseLogMapper.insert(log);
        } catch (Exception exception) {
            throw new BusinessException("物品使用记录保存失败");
        }
    }

    private InventoryItemResponse toResponse(PlayerItem playerItem, Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode) {
        ItemTemplate template = itemTemplateMapper.selectById(playerItem.getItemTemplateId());
        if (template == null) {
            return new InventoryItemResponse(playerItem.getId(), playerItem.getItemTemplateId(), "UNKNOWN", "未知物品", "UNKNOWN", "COMMON", "QI_REFINING", List.of(), "", "{}", 0, playerItem.getQuantity());
        }
        return new InventoryItemResponse(
                playerItem.getId(),
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                sourcesByItemCode.getOrDefault(template.getCode(), List.of()),
                template.getDescription(),
                template.getEffectJson(),
                pillToxinPerUse(template),
                playerItem.getQuantity()
        );
    }

    private ItemCatalogResponse toCatalogResponse(ItemTemplate template, Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode) {
        return new ItemCatalogResponse(
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                template.getDescription(),
                template.getEffectJson(),
                pillToxinPerUse(template),
                sourcesByItemCode.getOrDefault(template.getCode(), List.of())
        );
    }

    /** 该物品服用一颗累积的丹毒层数：仅对会加毒的丹药有值，解毒丹/非丹药为 0。供前端展示。 */
    private int pillToxinPerUse(ItemTemplate template) {
        if (template == null || !"PILL".equals(template.getItemType())) {
            return 0;
        }
        try {
            if (!shouldAddPillToxin(itemEffectParser.parse(template.getEffectJson()))) {
                return 0;
            }
        } catch (Exception ignored) {
            return 0;
        }
        return pillToxinPerPill(template.getRarity());
    }

    private static int orderOf(Map<String, Integer> order, String code) {
        return order.getOrDefault(code == null ? "" : code, 999);
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private record UpgradeMaterial(ItemTemplate template, PlayerItem ownedItem, int quantity) {
    }
}
