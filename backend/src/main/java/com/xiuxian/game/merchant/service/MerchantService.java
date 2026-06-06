package com.xiuxian.game.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.merchant.dto.MerchantBuyRequest;
import com.xiuxian.game.merchant.dto.MerchantOfferResponse;
import com.xiuxian.game.merchant.dto.MerchantOverviewResponse;
import com.xiuxian.game.merchant.dto.MerchantResponse;
import com.xiuxian.game.merchant.dto.MerchantSellRequest;
import com.xiuxian.game.merchant.dto.MerchantSellableItemResponse;
import com.xiuxian.game.merchant.dto.MerchantTradeActionResponse;
import com.xiuxian.game.merchant.dto.MerchantTradeRecordResponse;
import com.xiuxian.game.merchant.entity.MerchantDailyOffer;
import com.xiuxian.game.merchant.entity.MerchantTemplate;
import com.xiuxian.game.merchant.entity.MerchantTradeRecord;
import com.xiuxian.game.merchant.mapper.MerchantDailyOfferMapper;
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
import java.util.Optional;
import java.util.Random;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MerchantService {

    private static final String DEFAULT_MERCHANT_CODE = "QINGYUN_MERCHANT";
    private static final int TRADE_RECORD_LIMIT = 20;
    private static final List<OfferSeed> NORMAL_POOL = List.of(
            new OfferSeed("LOW_HEAL_PILL", "NORMAL", 8, 100),
            new OfferSeed("LOW_QI_PILL", "NORMAL", 6, 100),
            new OfferSeed("CLEAR_TOXIN_PILL", "NORMAL", 4, 100),
            new OfferSeed("SPIRIT_HERB", "NORMAL", 12, 100),
            new OfferSeed("WARM_JADE_DEW", "NORMAL", 8, 100)
    );
    private static final List<SpecialPool> SPECIAL_POOLS = List.of(
            new SpecialPool("COMMON", 100, List.of(
                    new OfferSeed("WOLF_FANG", "DAILY_SPECIAL", 4, 100),
                    new OfferSeed("WATER_SPIRIT_SHELL", "DAILY_SPECIAL", 4, 100),
                    new OfferSeed("SMALL_SPIRIT_STONE_POUCH", "DAILY_SPECIAL", 3, 100)
            )),
            new SpecialPool("UNCOMMON", 30, List.of(
                    new OfferSeed("MINOR_MERIDIAN_PILL", "DAILY_SPECIAL", 2, 30),
                    new OfferSeed("ASH_GUARD_POWDER", "DAILY_SPECIAL", 2, 30),
                    new OfferSeed("BLACK_IRON_ORE", "DAILY_SPECIAL", 4, 30)
            )),
            new SpecialPool("RARE", 8, List.of(
                    new OfferSeed("MYSTIC_ICE_CORE", "DAILY_SPECIAL", 1, 8),
                    new OfferSeed("LIGHTNING_MARROW", "DAILY_SPECIAL", 1, 8),
                    new OfferSeed("PURE_JADE_MARROW", "DAILY_SPECIAL", 1, 8)
            )),
            new SpecialPool("EPIC", 2, List.of(
                    new OfferSeed("FIVE_ELEMENT_ORIGIN", "DAILY_SPECIAL", 1, 2),
                    new OfferSeed("HEAVEN_MARROW_CRYSTAL", "DAILY_SPECIAL", 1, 2),
                    new OfferSeed("CHAOS_SOURCE_CORE", "DAILY_SPECIAL", 1, 2)
            ))
    );

    private final MerchantTemplateMapper merchantTemplateMapper;
    private final MerchantDailyOfferMapper offerMapper;
    private final MerchantTradeRecordMapper tradeRecordMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final InventoryService inventoryService;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;
    private final Clock clock;

    public MerchantService(
            MerchantTemplateMapper merchantTemplateMapper,
            MerchantDailyOfferMapper offerMapper,
            MerchantTradeRecordMapper tradeRecordMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            RankingService rankingService,
            RealtimeEventService realtimeEventService,
            Clock clock
    ) {
        this.merchantTemplateMapper = merchantTemplateMapper;
        this.offerMapper = offerMapper;
        this.tradeRecordMapper = tradeRecordMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.inventoryService = inventoryService;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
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
                Page.of(1, TRADE_RECORD_LIMIT),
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
        long totalPrice = offer.getBuyPrice() * quantity;
        int spent = playerMapper.spendSpiritStone(playerId, totalPrice);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法购买商人货物");
        }
        int decremented = offerMapper.decrementStock(offer.getId(), quantity);
        if (decremented != 1) {
            throw new BusinessException("商人库存不足");
        }
        playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
        recordTrade(playerId, merchant.getId(), offer.getId(), template.getId(), "BUY", quantity, offer.getBuyPrice(), totalPrice, offer.getEstimateUnitPrice());
        rankingService.evict("wealth");
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED, RealtimeEventService.INVENTORY_UPDATED);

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
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED, RealtimeEventService.INVENTORY_UPDATED);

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
        NORMAL_POOL.forEach(seed -> seeds.put(seed.itemCode() + ":" + seed.offerType(), seed));
        selectSpecialSeeds(merchant, today).forEach(seed -> seeds.put(seed.itemCode() + ":" + seed.offerType(), seed));
        for (OfferSeed seed : seeds.values()) {
            findTemplateByCode(seed.itemCode()).ifPresent(template -> insertOffer(merchant, template, seed, today));
        }
    }

    private List<OfferSeed> selectSpecialSeeds(MerchantTemplate merchant, LocalDate today) {
        Random random = new Random(Objects.hash(merchant.getCode(), today));
        List<OfferSeed> selected = new ArrayList<>();
        int target = Math.max(1, merchant.getDailySpecialCount() == null ? 3 : merchant.getDailySpecialCount());
        for (SpecialPool pool : SPECIAL_POOLS) {
            if (selected.size() >= target) {
                break;
            }
            if (random.nextInt(100) >= pool.chancePercent()) {
                continue;
            }
            List<OfferSeed> candidates = new ArrayList<>(pool.items());
            candidates.sort(Comparator.comparing(OfferSeed::itemCode));
            OfferSeed seed = candidates.get(random.nextInt(candidates.size()));
            selected.add(seed);
        }
        return selected;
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

    private long sellPrice(long estimate, MerchantTemplate merchant) {
        int discount = Math.min(95, Math.max(1, merchant.getSellDiscountPercent() == null ? 55 : merchant.getSellDiscountPercent()));
        return Math.max(1L, Math.round(estimate * discount / 100.0));
    }

    private MerchantTemplate defaultMerchant() {
        MerchantTemplate merchant = merchantTemplateMapper.selectOne(new LambdaQueryWrapper<MerchantTemplate>()
                .eq(MerchantTemplate::getCode, DEFAULT_MERCHANT_CODE)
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
        return playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .gt(PlayerItem::getQuantity, 0))
                .stream()
                .map(item -> {
                    ItemTemplate template = itemTemplateMapper.selectById(item.getItemTemplateId());
                    if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
                        return null;
                    }
                    return toSellableItem(item, template, merchant, item.getQuantity());
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(MerchantSellableItemResponse::itemType).thenComparing(MerchantSellableItemResponse::name))
                .toList();
    }

    private Optional<ItemTemplate> findTemplateByCode(String itemCode) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, itemCode)
                .eq(ItemTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        return Optional.ofNullable(template);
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
                template.getSourceText(),
                template.getDescription(),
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
                template.getSourceText(),
                template.getDescription(),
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

    private int realmIndex(String realm) {
        return switch (realm) {
            case "FOUNDATION" -> 1;
            case "GOLDEN_CORE" -> 2;
            case "NASCHANT_SOUL" -> 3;
            default -> 0;
        };
    }

    private record OfferSeed(String itemCode, String offerType, int stockLimit, int rarityWeight) {
    }

    private record SpecialPool(String name, int chancePercent, List<OfferSeed> items) {
    }
}
