package com.xiuxian.game.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.effect.service.ItemEffectExecutionService;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.merchant.dto.MerchantBuyRequest;
import com.xiuxian.game.merchant.dto.MerchantOfferResponse;
import com.xiuxian.game.merchant.dto.MerchantOverviewResponse;
import com.xiuxian.game.merchant.dto.MerchantResponse;
import com.xiuxian.game.merchant.dto.MerchantSellRequest;
import com.xiuxian.game.merchant.dto.MerchantSellableItemResponse;
import com.xiuxian.game.merchant.dto.MerchantTradeActionResponse;
import com.xiuxian.game.merchant.dto.MerchantTradeRecordResponse;
import com.xiuxian.game.merchant.entity.MerchantDailyOffer;
import com.xiuxian.game.merchant.entity.MerchantOfferTemplate;
import com.xiuxian.game.merchant.entity.MerchantTemplate;
import com.xiuxian.game.merchant.entity.MerchantTradeRecord;
import com.xiuxian.game.merchant.mapper.MerchantDailyOfferMapper;
import com.xiuxian.game.merchant.mapper.MerchantOfferTemplateMapper;
import com.xiuxian.game.merchant.mapper.MerchantTemplateMapper;
import com.xiuxian.game.merchant.mapper.MerchantTradeRecordMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MerchantService {

    private final MerchantTemplateMapper merchantTemplateMapper;
    private final MerchantOfferTemplateMapper merchantOfferTemplateMapper;
    private final MerchantDailyOfferMapper offerMapper;
    private final MerchantTradeRecordMapper tradeRecordMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final InventoryService inventoryService;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;
    private final GameConfigService gameConfigService;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final ItemPresentationService itemPresentationService;
    private final ItemEffectExecutionService itemEffectExecutionService;
    private final Clock clock;

    public MerchantService(
            MerchantTemplateMapper merchantTemplateMapper,
            MerchantOfferTemplateMapper merchantOfferTemplateMapper,
            MerchantDailyOfferMapper offerMapper,
            MerchantTradeRecordMapper tradeRecordMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            RankingService rankingService,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService,
            ItemCatalogSourceService itemCatalogSourceService,
            ItemPresentationService itemPresentationService,
            ItemEffectExecutionService itemEffectExecutionService,
            Clock clock
    ) {
        this.merchantTemplateMapper = merchantTemplateMapper;
        this.merchantOfferTemplateMapper = merchantOfferTemplateMapper;
        this.offerMapper = offerMapper;
        this.tradeRecordMapper = tradeRecordMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.inventoryService = inventoryService;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
        this.gameConfigService = gameConfigService;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.itemPresentationService = itemPresentationService;
        this.itemEffectExecutionService = itemEffectExecutionService;
        this.clock = clock;
    }

    @Transactional
    public MerchantOverviewResponse overview(Long playerId) {
        playerService.requirePlayer(playerId);
        MerchantTemplate merchant = defaultMerchant();
        LocalDate today = LocalDate.now(clock);
        ensureDailyOffers(merchant, today);
        List<MerchantDailyOffer> offers = todayOffers(merchant.getId(), today);
        return new MerchantOverviewResponse(
                toMerchantResponse(merchant),
                offers.stream()
                        .filter(offer -> "NORMAL".equals(offer.getOfferType()))
                        .map(offer -> toOfferResponse(merchant, offer))
                        .toList(),
                offers.stream()
                        .filter(offer -> "DAILY_SPECIAL".equals(offer.getOfferType()))
                        .map(offer -> toOfferResponse(merchant, offer))
                        .toList(),
                sellableItems(playerId, merchant)
        );
    }

    public List<MerchantTradeRecordResponse> recentTrades(Long playerId) {
        playerService.requirePlayer(playerId);
        Page<MerchantTradeRecord> page = tradeRecordMapper.selectPage(
                Page.of(1, gameConfigService.requiredPositiveInt("merchant.trade_record_limit")),
                new LambdaQueryWrapper<MerchantTradeRecord>()
                        .eq(MerchantTradeRecord::getPlayerId, playerId)
                        .orderByDesc(MerchantTradeRecord::getCreatedAt)
        );
        return page.getRecords().stream()
                .map(this::toTradeRecordResponse)
                .toList();
    }

    @Transactional
    public MerchantTradeActionResponse buy(Long playerId, MerchantBuyRequest request) {
        playerService.requirePlayer(playerId);
        Long offerId = request == null ? null : request.offerId();
        int quantity = Math.max(1, request == null || request.quantity() == null ? 1 : request.quantity());
        MerchantTemplate merchant = defaultMerchant();
        MerchantDailyOffer offer = requireOffer(offerId, merchant.getId(), LocalDate.now(clock));
        if (!Integer.valueOf(1).equals(offer.getEnabled()) || offer.getRemainingStock() == null || offer.getRemainingStock() < quantity) {
            throw new BusinessException("商人库存不足");
        }
        ItemTemplate template = requireTemplate(offer.getItemTemplateId());
        long totalPrice = checkedTotalPrice(offer.getBuyPrice(), quantity);
        int spent = playerMapper.spendSpiritStone(playerId, totalPrice);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法购买商人货物");
        }
        int decremented = offerMapper.decrementStock(offer.getId(), quantity);
        if (decremented != 1) {
            throw new BusinessException("商人库存不足");
        }
        int granted = playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
        if (granted < 1) {
            throw new BusinessException("商人物品入账失败");
        }
        recordTrade(playerId, merchant.getId(), offer.getId(), template.getId(), "BUY", quantity, offer.getBuyPrice(), totalPrice, offer.getEstimateUnitPrice());
        rankingService.evict("wealth");
        realtimeEventService.sendPlayerInventoryChanged(playerId);

        MerchantDailyOffer refreshedOffer = offerMapper.selectById(offer.getId());
        return new MerchantTradeActionResponse(
                playerService.toProfile(playerService.requirePlayer(playerId)),
                inventoryService.list(playerId),
                toOfferResponse(merchant, refreshedOffer),
                null,
                List.of("向" + merchant.getName() + "购得 " + template.getName() + " x" + quantity + "，花费 " + totalPrice + " 灵石")
        );
    }

    @Transactional
    public MerchantTradeActionResponse sell(Long playerId, MerchantSellRequest request) {
        playerService.requirePlayer(playerId);
        Long itemTemplateId = request == null ? null : request.itemTemplateId();
        int quantity = Math.max(1, request == null || request.quantity() == null ? 1 : request.quantity());
        if (itemTemplateId == null) {
            throw new BusinessException("请选择出售物品");
        }
        MerchantTemplate merchant = defaultMerchant();
        ItemTemplate template = requireTemplate(itemTemplateId);
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, itemTemplateId)
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() < quantity) {
            throw new BusinessException("背包物品数量不足，无法出售");
        }
        long estimate = estimateUnitPrice(template);
        long sellPrice = sellPrice(estimate, merchant);
        long totalPrice = sellPrice * quantity;
        int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, quantity);
        if (decremented != 1) {
            throw new BusinessException("背包物品数量不足，无法出售");
        }
        int paid = playerMapper.addRewardStats(playerId, 0, totalPrice);
        if (paid != 1) {
            throw new BusinessException("商人结算失败");
        }
        recordTrade(playerId, merchant.getId(), null, template.getId(), "SELL", quantity, sellPrice, totalPrice, estimate);
        rankingService.evict("wealth");
        realtimeEventService.sendPlayerInventoryChanged(playerId);

        return new MerchantTradeActionResponse(
                playerService.toProfile(playerService.requirePlayer(playerId)),
                inventoryService.list(playerId),
                null,
                toSellableItem(owned, template, merchant, Math.max(0, owned.getQuantity() - quantity)),
                List.of("卖出 " + template.getName() + " x" + quantity + "，获得 " + totalPrice + " 灵石")
        );
    }

    long estimateUnitPrice(ItemTemplate template) {
        long typeBase = switch (template.getItemType()) {
            case "PILL" -> 35L;
            case "MATERIAL" -> 18L;
            case "EQUIPMENT" -> 55L;
            case "SKILL_MANUAL" -> 80L;
            default -> 20L;
        };
        long rarity = switch (template.getRarity()) {
            case "UNCOMMON" -> 2L;
            case "RARE" -> 4L;
            case "EPIC" -> 8L;
            case "LEGENDARY" -> 16L;
            default -> 1L;
        };
        return typeBase * rarity * Math.max(1, realmIndex(template.getRealmRequired()) + 1);
    }

    private void ensureDailyOffers(MerchantTemplate merchant, LocalDate today) {
        Long existing = offerMapper.selectCount(new LambdaQueryWrapper<MerchantDailyOffer>()
                .eq(MerchantDailyOffer::getMerchantId, merchant.getId())
                .eq(MerchantDailyOffer::getRefreshDate, today));
        if (existing != null && existing > 0) {
            return;
        }
        Map<String, OfferSeed> seeds = new LinkedHashMap<>();
        List<MerchantOfferTemplate> offerTemplates = merchantOfferTemplateMapper.selectEnabledByMerchantId(merchant.getId());
        offerTemplates.stream()
                .filter(template -> "NORMAL".equals(template.getOfferType()))
                .map(this::toSeed)
                .forEach(seed -> seeds.put(seed.itemTemplateId() + ":" + seed.offerType(), seed));
        selectSpecialSeeds(merchant, today, offerTemplates)
                .forEach(seed -> seeds.put(seed.itemTemplateId() + ":" + seed.offerType(), seed));
        for (OfferSeed seed : seeds.values()) {
            ItemTemplate template = itemTemplateMapper.selectById(seed.itemTemplateId());
            if (template != null && Integer.valueOf(1).equals(template.getEnabled())) {
                insertOffer(merchant, template, seed, today);
            }
        }
    }

    private List<OfferSeed> selectSpecialSeeds(MerchantTemplate merchant, LocalDate today, List<MerchantOfferTemplate> offerTemplates) {
        Random random = new Random(Objects.hash(merchant.getCode(), today));
        List<OfferSeed> selected = new ArrayList<>();
        int target = Math.max(1, merchant.getDailySpecialCount() == null ? 3 : merchant.getDailySpecialCount());
        for (SpecialPool pool : specialPools(offerTemplates)) {
            if (selected.size() >= target) {
                break;
            }
            if (random.nextInt(100) >= pool.chancePercent()) {
                continue;
            }
            selected.add(selectWeightedSeed(pool.items(), random));
        }
        return selected;
    }

    private List<SpecialPool> specialPools(List<MerchantOfferTemplate> offerTemplates) {
        Map<String, List<MerchantOfferTemplate>> grouped = new LinkedHashMap<>();
        offerTemplates.stream()
                .filter(template -> "DAILY_SPECIAL".equals(template.getOfferType()))
                .forEach(template -> grouped.computeIfAbsent(template.getPoolCode(), ignored -> new ArrayList<>()).add(template));
        List<SpecialPool> pools = new ArrayList<>();
        for (Map.Entry<String, List<MerchantOfferTemplate>> entry : grouped.entrySet()) {
            List<OfferSeed> items = entry.getValue().stream()
                    .sorted(Comparator.comparing(template -> template.getSortOrder() == null ? Integer.MAX_VALUE : template.getSortOrder()))
                    .map(this::toSeed)
                    .toList();
            if (!items.isEmpty()) {
                int chance = Math.max(0, Math.min(100, entry.getValue().get(0).getPoolChancePercent() == null ? 100 : entry.getValue().get(0).getPoolChancePercent()));
                int sortOrder = entry.getValue().stream()
                        .map(MerchantOfferTemplate::getSortOrder)
                        .filter(Objects::nonNull)
                        .min(Integer::compareTo)
                        .orElse(Integer.MAX_VALUE);
                pools.add(new SpecialPool(entry.getKey(), chance, sortOrder, items));
            }
        }
        return pools.stream()
                .sorted(Comparator.comparingInt(SpecialPool::sortOrder).thenComparing(SpecialPool::name))
                .toList();
    }

    private OfferSeed selectWeightedSeed(List<OfferSeed> candidates, Random random) {
        int totalWeight = candidates.stream()
                .mapToInt(seed -> Math.max(0, seed.rarityWeight()))
                .sum();
        if (totalWeight <= 0) {
            return candidates.stream()
                    .sorted(Comparator.comparing(OfferSeed::itemCode))
                    .findFirst()
                    .orElseThrow();
        }
        int cursor = random.nextInt(totalWeight);
        List<OfferSeed> sorted = candidates.stream()
                .sorted(Comparator.comparing(OfferSeed::itemCode))
                .toList();
        for (OfferSeed seed : sorted) {
            cursor -= Math.max(0, seed.rarityWeight());
            if (cursor < 0) {
                return seed;
            }
        }
        return sorted.get(sorted.size() - 1);
    }

    private OfferSeed toSeed(MerchantOfferTemplate template) {
        return new OfferSeed(
                template.getItemTemplateId(),
                template.getItemCode(),
                template.getOfferType(),
                Math.max(1, template.getStockLimit() == null ? 1 : template.getStockLimit()),
                Math.max(1, template.getRarityWeight() == null ? 100 : template.getRarityWeight())
        );
    }

    private void insertOffer(MerchantTemplate merchant, ItemTemplate template, OfferSeed seed, LocalDate today) {
        long estimate = estimateUnitPrice(template);
        MerchantDailyOffer offer = new MerchantDailyOffer();
        offer.setId(IdWorker.getId());
        offer.setMerchantId(merchant.getId());
        offer.setItemTemplateId(template.getId());
        offer.setOfferType(seed.offerType());
        offer.setBuyPrice(buyPrice(estimate, merchant, seed));
        offer.setSellPrice(sellPrice(estimate, merchant));
        offer.setEstimateUnitPrice(estimate);
        offer.setStockLimit(seed.stockLimit());
        offer.setRemainingStock(seed.stockLimit());
        offer.setRefreshDate(today);
        offer.setRarityWeight(seed.rarityWeight());
        offer.setEnabled(1);
        try {
            offerMapper.insert(offer);
        } catch (DuplicateKeyException ignored) {
            // Another request initialized the same deterministic daily offer first.
        }
    }

    private long buyPrice(long estimate, MerchantTemplate merchant, OfferSeed seed) {
        long markup = Math.max(101, merchant.getBuyMarkupPercent() == null ? 150 : merchant.getBuyMarkupPercent());
        long rareExtra = "DAILY_SPECIAL".equals(seed.offerType()) && seed.rarityWeight() <= 8 ? 25L : 0L;
        return Math.max(1L, Math.round(estimate * (markup + rareExtra) / 100.0));
    }

    private long checkedTotalPrice(Long unitPrice, int quantity) {
        long normalizedUnitPrice = unitPrice == null ? 0L : unitPrice;
        if (normalizedUnitPrice <= 0 || quantity <= 0) {
            throw new BusinessException("交易金额异常");
        }
        try {
            return Math.multiplyExact(normalizedUnitPrice, (long) quantity);
        } catch (ArithmeticException exception) {
            throw new BusinessException("交易金额异常");
        }
    }

    private long sellPrice(long estimate, MerchantTemplate merchant) {
        int discount = Math.min(95, Math.max(1, merchant.getSellDiscountPercent() == null ? 55 : merchant.getSellDiscountPercent()));
        return Math.max(1L, Math.round(estimate * discount / 100.0));
    }

    private MerchantTemplate defaultMerchant() {
        MerchantTemplate merchant = merchantTemplateMapper.selectOne(new LambdaQueryWrapper<MerchantTemplate>()
                .eq(MerchantTemplate::getCode, gameConfigService.requiredValue("merchant.default_merchant_code"))
                .eq(MerchantTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (merchant == null) {
            throw new BusinessException("系统商人暂未开放");
        }
        return merchant;
    }

    private MerchantDailyOffer requireOffer(Long offerId, Long merchantId, LocalDate today) {
        if (offerId == null) {
            throw new BusinessException("请选择商人货物");
        }
        MerchantDailyOffer offer = offerMapper.selectOne(new LambdaQueryWrapper<MerchantDailyOffer>()
                .eq(MerchantDailyOffer::getId, offerId)
                .eq(MerchantDailyOffer::getMerchantId, merchantId)
                .eq(MerchantDailyOffer::getRefreshDate, today)
                .last("LIMIT 1"));
        if (offer == null) {
            throw new BusinessException("商人货物不存在或已刷新");
        }
        return offer;
    }

    private List<MerchantDailyOffer> todayOffers(Long merchantId, LocalDate today) {
        return offerMapper.selectList(new LambdaQueryWrapper<MerchantDailyOffer>()
                .eq(MerchantDailyOffer::getMerchantId, merchantId)
                .eq(MerchantDailyOffer::getRefreshDate, today)
                .eq(MerchantDailyOffer::getEnabled, 1)
                .orderByAsc(MerchantDailyOffer::getOfferType)
                .orderByDesc(MerchantDailyOffer::getRarityWeight)
                .orderByAsc(MerchantDailyOffer::getBuyPrice));
    }

    private List<MerchantSellableItemResponse> sellableItems(Long playerId, MerchantTemplate merchant) {
        List<PlayerItem> items = playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .gt(PlayerItem::getQuantity, 0));

        if (items.isEmpty()) {
            return List.of();
        }

        // 批量加载物品模板，避免 N+1 查询
        Set<Long> templateIds = items.stream()
                .map(PlayerItem::getItemTemplateId)
                .collect(Collectors.toSet());

        Map<Long, ItemTemplate> templateMap = itemTemplateMapper.selectBatchIds(templateIds).stream()
                .filter(t -> Integer.valueOf(1).equals(t.getEnabled()))
                .collect(Collectors.toMap(ItemTemplate::getId, t -> t));

        return items.stream()
                .map(item -> {
                    ItemTemplate template = templateMap.get(item.getItemTemplateId());
                    if (template == null) {
                        return null;
                    }
                    return toSellableItem(item, template, merchant, item.getQuantity());
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(MerchantSellableItemResponse::itemType).thenComparing(MerchantSellableItemResponse::name))
                .toList();
    }

    private ItemTemplate requireTemplate(Long itemTemplateId) {
        ItemTemplate template = itemTemplateMapper.selectById(itemTemplateId);
        if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
            throw new BusinessException("物品不存在或商人暂不收购");
        }
        return template;
    }

    private void recordTrade(Long playerId, Long merchantId, Long offerId, Long itemTemplateId, String tradeType, int quantity, long unitPrice, long totalPrice, long estimate) {
        MerchantTradeRecord record = new MerchantTradeRecord();
        record.setId(IdWorker.getId());
        record.setPlayerId(playerId);
        record.setMerchantId(merchantId);
        record.setOfferId(offerId);
        record.setItemTemplateId(itemTemplateId);
        record.setTradeType(tradeType);
        record.setQuantity(quantity);
        record.setUnitPrice(unitPrice);
        record.setTotalPrice(totalPrice);
        record.setEstimateUnitPrice(estimate);
        tradeRecordMapper.insert(record);
    }

    private MerchantResponse toMerchantResponse(MerchantTemplate merchant) {
        return new MerchantResponse(
                merchant.getId(),
                merchant.getCode(),
                merchant.getName(),
                merchant.getDescription(),
                merchant.getBuyMarkupPercent() == null ? 150 : merchant.getBuyMarkupPercent(),
                merchant.getSellDiscountPercent() == null ? 55 : merchant.getSellDiscountPercent(),
                merchant.getDailySpecialCount() == null ? 3 : merchant.getDailySpecialCount()
        );
    }

    private MerchantOfferResponse toOfferResponse(MerchantTemplate merchant, MerchantDailyOffer offer) {
        ItemTemplate template = requireTemplate(offer.getItemTemplateId());
        return new MerchantOfferResponse(
                String.valueOf(offer.getId()),
                merchant.getId(),
                merchant.getName(),
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                itemCatalogSourceService.sourcesForCode(template.getCode()),
                template.getDescription(),
                itemEffectExecutionService.previewFor(template),
                itemPresentationService.pillToxinPerUse(template),
                offer.getOfferType(),
                offer.getEstimateUnitPrice(),
                offer.getBuyPrice(),
                offer.getSellPrice(),
                offer.getStockLimit(),
                offer.getRemainingStock(),
                offer.getRarityWeight(),
                offer.getRefreshDate() == null ? null : offer.getRefreshDate().toString()
        );
    }

    private MerchantSellableItemResponse toSellableItem(PlayerItem item, ItemTemplate template, MerchantTemplate merchant, int quantity) {
        long estimate = estimateUnitPrice(template);
        return new MerchantSellableItemResponse(
                item.getId(),
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                itemCatalogSourceService.sourcesForCode(template.getCode()),
                template.getDescription(),
                itemEffectExecutionService.previewFor(template),
                itemPresentationService.pillToxinPerUse(template),
                quantity,
                estimate,
                sellPrice(estimate, merchant)
        );
    }

    private MerchantTradeRecordResponse toTradeRecordResponse(MerchantTradeRecord record) {
        MerchantTemplate merchant = merchantTemplateMapper.selectById(record.getMerchantId());
        ItemTemplate template = itemTemplateMapper.selectById(record.getItemTemplateId());
        return new MerchantTradeRecordResponse(
                String.valueOf(record.getId()),
                record.getMerchantId(),
                merchant == null ? "系统商人" : merchant.getName(),
                record.getItemTemplateId(),
                template == null ? "UNKNOWN" : template.getCode(),
                template == null ? "未知物品" : template.getName(),
                record.getTradeType(),
                record.getQuantity(),
                record.getUnitPrice(),
                record.getTotalPrice(),
                record.getEstimateUnitPrice(),
                record.getCreatedAt() == null ? null : record.getCreatedAt().toString()
        );
    }

    /**
     * 获取境界序号（用于价格计算）
     *
     * @deprecated 使用 {@link com.xiuxian.game.player.service.PlayerService#realmIndex(String)} 替代
     */
    @Deprecated
    private int realmIndex(String realm) {
        return playerService.realmIndex(realm);
    }

    private record OfferSeed(Long itemTemplateId, String itemCode, String offerType, int stockLimit, int rarityWeight) {
    }

    private record SpecialPool(String name, int chancePercent, int sortOrder, List<OfferSeed> items) {
    }
}
