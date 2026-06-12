package com.xiuxian.game.market.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.effect.service.ItemEffectExecutionService;
import com.xiuxian.game.inventory.constant.ItemTypes;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.market.dto.CreateMarketBuyOrderRequest;
import com.xiuxian.game.market.dto.CreateMarketListingRequest;
import com.xiuxian.game.market.dto.MarketBuyOrderActionResponse;
import com.xiuxian.game.market.dto.MarketBuyOrderResponse;
import com.xiuxian.game.market.dto.MarketCatalogItemResponse;
import com.xiuxian.game.market.dto.MarketActionResponse;
import com.xiuxian.game.market.dto.MarketEventResponse;
import com.xiuxian.game.market.dto.MarketListingResponse;
import com.xiuxian.game.market.dto.MarketPriceSignalResponse;
import com.xiuxian.game.market.entity.MarketBuyOrder;
import com.xiuxian.game.market.entity.MarketBuyOrderTradeRecord;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.entity.MarketTradeRecord;
import com.xiuxian.game.market.mapper.MarketBuyOrderMapper;
import com.xiuxian.game.market.mapper.MarketBuyOrderTradeRecordMapper;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.market.mapper.MarketTradeRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.dto.RealtimeEventResponse;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sky.service.SkyPhenomenonEffect;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketService {

    private final MarketListingMapper listingMapper;
    private final MarketTradeRecordMapper tradeRecordMapper;
    private final MarketBuyOrderMapper buyOrderMapper;
    private final MarketBuyOrderTradeRecordMapper buyOrderTradeRecordMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final InventoryService inventoryService;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final ItemPresentationService itemPresentationService;
    private final ItemEffectExecutionService itemEffectExecutionService;
    private final RankingService rankingService;
    private final SimpMessagingTemplate messagingTemplate;
    private final RealtimeEventService realtimeEventService;
    private final GameConfigService gameConfigService;
    private final SkyPhenomenonService skyPhenomenonService;

    public MarketService(
            MarketListingMapper listingMapper,
            MarketTradeRecordMapper tradeRecordMapper,
            MarketBuyOrderMapper buyOrderMapper,
            MarketBuyOrderTradeRecordMapper buyOrderTradeRecordMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            ItemCatalogSourceService itemCatalogSourceService,
            ItemPresentationService itemPresentationService,
            ItemEffectExecutionService itemEffectExecutionService,
            RankingService rankingService,
            SimpMessagingTemplate messagingTemplate,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService
    ) {
        this(listingMapper, tradeRecordMapper, buyOrderMapper, buyOrderTradeRecordMapper, playerItemMapper,
                itemTemplateMapper, playerMapper, playerService, inventoryService, itemCatalogSourceService,
                itemPresentationService, itemEffectExecutionService, rankingService, messagingTemplate,
                realtimeEventService, gameConfigService, null);
    }

    @Autowired
    public MarketService(
            MarketListingMapper listingMapper,
            MarketTradeRecordMapper tradeRecordMapper,
            MarketBuyOrderMapper buyOrderMapper,
            MarketBuyOrderTradeRecordMapper buyOrderTradeRecordMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            ItemCatalogSourceService itemCatalogSourceService,
            ItemPresentationService itemPresentationService,
            ItemEffectExecutionService itemEffectExecutionService,
            RankingService rankingService,
            SimpMessagingTemplate messagingTemplate,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService,
            SkyPhenomenonService skyPhenomenonService
    ) {
        this.listingMapper = listingMapper;
        this.tradeRecordMapper = tradeRecordMapper;
        this.buyOrderMapper = buyOrderMapper;
        this.buyOrderTradeRecordMapper = buyOrderTradeRecordMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.inventoryService = inventoryService;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.itemPresentationService = itemPresentationService;
        this.itemEffectExecutionService = itemEffectExecutionService;
        this.rankingService = rankingService;
        this.messagingTemplate = messagingTemplate;
        this.realtimeEventService = realtimeEventService;
        this.gameConfigService = gameConfigService;
        this.skyPhenomenonService = skyPhenomenonService;
    }

    private int listLimit() {
        return gameConfigService.requiredPositiveInt("market.list_limit");
    }

    public List<MarketListingResponse> listings() {
        Page<MarketListing> page = listingMapper.selectPage(
                Page.of(1, listLimit()),
                new LambdaQueryWrapper<MarketListing>()
                        .eq(MarketListing::getStatus, "LISTED")
                        .orderByAsc(MarketListing::getUnitPrice)
                        .orderByDesc(MarketListing::getListedAt)
        );
        return page.getRecords().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<MarketListingResponse> myListings(Long playerId) {
        playerService.requirePlayer(playerId);
        Page<MarketListing> page = listingMapper.selectPage(
                Page.of(1, listLimit()),
                new LambdaQueryWrapper<MarketListing>()
                        .eq(MarketListing::getSellerPlayerId, playerId)
                        .orderByDesc(MarketListing::getListedAt)
        );
        return page.getRecords().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<MarketBuyOrderResponse> buyOrders() {
        Page<MarketBuyOrder> page = buyOrderMapper.selectPage(
                Page.of(1, listLimit()),
                new LambdaQueryWrapper<MarketBuyOrder>()
                        .eq(MarketBuyOrder::getStatus, "OPEN")
                        .orderByDesc(MarketBuyOrder::getUnitPrice)
                        .orderByDesc(MarketBuyOrder::getCreatedAt)
        );
        return page.getRecords().stream()
                .map(this::toBuyOrderResponse)
                .toList();
    }

    public List<MarketBuyOrderResponse> myBuyOrders(Long playerId) {
        playerService.requirePlayer(playerId);
        Page<MarketBuyOrder> page = buyOrderMapper.selectPage(
                Page.of(1, listLimit()),
                new LambdaQueryWrapper<MarketBuyOrder>()
                        .eq(MarketBuyOrder::getBuyerPlayerId, playerId)
                        .orderByDesc(MarketBuyOrder::getCreatedAt)
        );
        return page.getRecords().stream()
                .map(this::toBuyOrderResponse)
                .toList();
    }

    public List<MarketCatalogItemResponse> catalog() {
        Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode = itemCatalogSourceService.allSourcesByCode();
        return itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .eq(ItemTemplate::getEnabled, 1)
                        .in(ItemTemplate::getItemType, ItemTypes.marketTradeableTypes())
                        .orderByAsc(ItemTemplate::getItemType)
                        .orderByAsc(ItemTemplate::getId))
                .stream()
                .map(template -> toCatalogItem(template, sourcesByItemCode))
                .toList();
    }

    public List<MarketPriceSignalResponse> priceSignals() {
        return itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .eq(ItemTemplate::getEnabled, 1)
                        .in(ItemTemplate::getItemType, ItemTypes.marketTradeableTypes())
                        .orderByAsc(ItemTemplate::getItemType)
                        .orderByAsc(ItemTemplate::getId))
                .stream()
                .map(this::priceSignal)
                .toList();
    }

    @Transactional
    public MarketActionResponse createListing(Long playerId, CreateMarketListingRequest request) {
        playerService.requirePlayer(playerId);
        Long itemTemplateId = request == null ? null : request.itemTemplateId();
        int quantity = Math.max(1, request == null || request.quantity() == null ? 1 : request.quantity());
        long unitPrice = request == null || request.unitPrice() == null ? 0 : request.unitPrice();
        if (itemTemplateId == null || unitPrice <= 0) {
            throw new BusinessException("上架物品和单价不能为空");
        }
        ItemTemplate template = requireTradeableTemplate(itemTemplateId);
        long estimate = estimateUnitPrice(template);
        long maxPrice = maxUnitPrice(estimate);
        if (unitPrice > maxPrice) {
            throw new BusinessException("上架单价超过坊市熔断价：" + maxPrice);
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, itemTemplateId)
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() < quantity) {
            throw new BusinessException("背包物品数量不足");
        }
        int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, quantity);
        if (decremented != 1) {
            throw new BusinessException("背包物品数量不足");
        }

        MarketListing listing = new MarketListing();
        listing.setId(IdWorker.getId());
        listing.setSellerPlayerId(playerId);
        listing.setItemTemplateId(itemTemplateId);
        listing.setQuantity(quantity);
        listing.setUnitPrice(unitPrice);
        listing.setEstimateUnitPrice(estimate);
        listing.setTaxRatePercent(baseTaxRate(unitPrice, estimate));
        listing.setTaxAmount(0L);
        listing.setStatus("LISTED");
        listing.setListedAt(LocalDateTime.now());
        listingMapper.insert(listing);
        MarketListingResponse listingResponse = toResponse(listing);
        publishMarketChanged("LISTED", listingResponse);
        realtimeEventService.sendPlayerInventoryChanged(playerId);

        return new MarketActionResponse(
                listingResponse,
                playerService.toProfile(playerService.requirePlayer(playerId)),
                inventoryService.list(playerId),
                List.of("已上架 " + template.getName() + " x" + quantity + "，单价 " + unitPrice)
        );
    }

    @Transactional
    public MarketBuyOrderActionResponse createBuyOrder(Long playerId, CreateMarketBuyOrderRequest request) {
        playerService.requirePlayer(playerId);
        Long itemTemplateId = request == null ? null : request.itemTemplateId();
        int quantity = Math.max(1, request == null || request.quantity() == null ? 1 : request.quantity());
        long unitPrice = request == null || request.unitPrice() == null ? 0 : request.unitPrice();
        if (itemTemplateId == null || unitPrice <= 0) {
            throw new BusinessException("求购物品和单价不能为空");
        }
        ItemTemplate template = requireTradeableTemplate(itemTemplateId);
        long estimate = estimateUnitPrice(template);
        long maxPrice = maxUnitPrice(estimate);
        if (unitPrice > maxPrice) {
            throw new BusinessException("求购单价超过坊市熔断价：" + maxPrice);
        }
        long escrowAmount = checkedTotalPrice(unitPrice, quantity);
        int spent = playerMapper.spendSpiritStone(playerId, escrowAmount);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法发布求购");
        }

        MarketBuyOrder order = new MarketBuyOrder();
        order.setId(IdWorker.getId());
        order.setBuyerPlayerId(playerId);
        order.setItemTemplateId(itemTemplateId);
        order.setQuantity(quantity);
        order.setUnitPrice(unitPrice);
        order.setEstimateUnitPrice(estimate);
        order.setTaxRatePercent(baseTaxRate(unitPrice, estimate));
        order.setTaxAmount(0L);
        order.setEscrowAmount(escrowAmount);
        order.setStatus("OPEN");
        order.setIntentType(intentType(request == null ? null : request.intentType()));
        order.setIntentText(intentText(request == null ? null : request.intentText()));
        order.setCreatedAt(LocalDateTime.now());
        buyOrderMapper.insert(order);
        MarketBuyOrderResponse orderResponse = toBuyOrderResponse(order);
        publishMarketChanged("BUY_ORDER_OPENED", null);
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.MARKET_UPDATED);

        return new MarketBuyOrderActionResponse(
                orderResponse,
                playerService.toProfile(playerService.requirePlayer(playerId)),
                inventoryService.list(playerId),
                List.of("已发布求购 " + template.getName() + " x" + quantity + "，托管 " + escrowAmount + " 灵石")
        );
    }

    @Transactional
    public MarketBuyOrderActionResponse fulfillBuyOrder(Long sellerPlayerId, Long orderId) {
        playerService.requirePlayer(sellerPlayerId);
        MarketBuyOrder order = requireBuyOrder(orderId);
        if (!"OPEN".equals(order.getStatus())) {
            throw new BusinessException("该求购已关闭");
        }
        if (order.getBuyerPlayerId().equals(sellerPlayerId)) {
            throw new BusinessException("不能完成自己的求购");
        }
        ItemTemplate template = requireTemplate(order.getItemTemplateId());
        long totalPrice = buyOrderTotal(order);
        int taxRate = baseTaxRate(order.getUnitPrice(), order.getEstimateUnitPrice());
        long taxAmount = Math.min(totalPrice, Math.round(totalPrice * taxRate / 100.0));
        long sellerIncome = totalPrice - taxAmount;
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, sellerPlayerId)
                .eq(PlayerItem::getItemTemplateId, order.getItemTemplateId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() < order.getQuantity()) {
            throw new BusinessException("背包物品数量不足，无法交付求购");
        }
        int decremented = playerItemMapper.decrementQuantity(owned.getId(), sellerPlayerId, order.getQuantity());
        if (decremented != 1) {
            throw new BusinessException("背包物品数量不足，无法交付求购");
        }
        int filled = buyOrderMapper.markFilled(orderId, sellerPlayerId, taxRate, taxAmount, LocalDateTime.now());
        if (filled != 1) {
            throw new BusinessException("求购状态已变化，请重试");
        }
        int paid = playerMapper.addRewardStats(sellerPlayerId, 0, sellerIncome);
        if (paid != 1) {
            throw new BusinessException("求购结算失败");
        }
        grantMarketItem(order.getBuyerPlayerId(), template.getId(), order.getQuantity(), "坊市物品入账失败");
        recordBuyOrderTrade(order, sellerPlayerId, totalPrice, taxRate, taxAmount, sellerIncome);
        rankingService.evict("wealth");

        MarketBuyOrder filledOrder = buyOrderMapper.selectById(orderId);
        MarketBuyOrderResponse orderResponse = toBuyOrderResponse(filledOrder);
        publishMarketChanged("BUY_ORDER_FILLED", null);
        realtimeEventService.sendPlayerInventoryChanged(sellerPlayerId);
        realtimeEventService.sendPlayerInventoryChanged(order.getBuyerPlayerId(), RealtimeEventService.MARKET_UPDATED);

        return new MarketBuyOrderActionResponse(
                orderResponse,
                playerService.toProfile(playerService.requirePlayer(sellerPlayerId)),
                inventoryService.list(sellerPlayerId),
                List.of("交付求购 " + template.getName() + " x" + order.getQuantity() + "，收入 " + sellerIncome + "；坊市扣税 " + taxAmount)
        );
    }

    @Transactional
    public MarketBuyOrderActionResponse cancelBuyOrder(Long buyerPlayerId, Long orderId) {
        playerService.requirePlayer(buyerPlayerId);
        MarketBuyOrder order = requireBuyOrder(orderId);
        if (!order.getBuyerPlayerId().equals(buyerPlayerId)) {
            throw new BusinessException("只能撤销自己的求购");
        }
        if (!"OPEN".equals(order.getStatus())) {
            throw new BusinessException("该求购已无法撤销");
        }
        int canceled = buyOrderMapper.markCanceled(orderId, buyerPlayerId, LocalDateTime.now());
        if (canceled != 1) {
            throw new BusinessException("求购状态已变化，请重试");
        }
        int refunded = playerMapper.addRewardStats(buyerPlayerId, 0, order.getEscrowAmount());
        if (refunded != 1) {
            throw new BusinessException("求购托管返还失败");
        }
        MarketBuyOrder canceledOrder = buyOrderMapper.selectById(orderId);
        MarketBuyOrderResponse orderResponse = toBuyOrderResponse(canceledOrder);
        publishMarketChanged("BUY_ORDER_CANCELED", null);
        realtimeEventService.sendPlayerChanged(buyerPlayerId, RealtimeEventService.MARKET_UPDATED);
        return new MarketBuyOrderActionResponse(
                orderResponse,
                playerService.toProfile(playerService.requirePlayer(buyerPlayerId)),
                inventoryService.list(buyerPlayerId),
                List.of("已撤销求购，返还托管灵石 " + order.getEscrowAmount())
        );
    }

    @Transactional
    public MarketActionResponse buy(Long buyerPlayerId, Long listingId) {
        Player buyer = playerService.requirePlayer(buyerPlayerId);
        MarketListing listing = requireListing(listingId);
        if (!"LISTED".equals(listing.getStatus())) {
            throw new BusinessException("该商品已下架或成交");
        }
        if (listing.getSellerPlayerId().equals(buyerPlayerId)) {
            throw new BusinessException("不能购买自己上架的物品");
        }
        ItemTemplate template = requireTemplate(listing.getItemTemplateId());
        long totalPrice = totalPrice(listing);
        int taxRate = taxRatePercent(listing, buyer);
        long taxAmount = Math.min(totalPrice, Math.round(totalPrice * taxRate / 100.0));
        long sellerIncome = totalPrice - taxAmount;

        int spent = playerMapper.spendSpiritStone(buyerPlayerId, totalPrice);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法购买");
        }
        int sold = listingMapper.markSold(listingId, buyerPlayerId, taxRate, taxAmount, LocalDateTime.now());
        if (sold != 1) {
            throw new BusinessException("商品状态已变化，请重试");
        }
        int paid = playerMapper.addRewardStats(listing.getSellerPlayerId(), 0, sellerIncome);
        if (paid != 1) {
            throw new BusinessException("卖家结算失败");
        }
        grantMarketItem(buyerPlayerId, template.getId(), listing.getQuantity(), "坊市物品入账失败");
        recordTrade(listing, buyerPlayerId, totalPrice, taxRate, taxAmount, sellerIncome);
        rankingService.evict("wealth");

        MarketListing soldListing = listingMapper.selectById(listingId);
        MarketListingResponse listingResponse = toResponse(soldListing);
        publishMarketChanged("SOLD", listingResponse);
        realtimeEventService.sendPlayerInventoryChanged(buyerPlayerId);
        realtimeEventService.sendPlayerChanged(listing.getSellerPlayerId(), RealtimeEventService.MARKET_UPDATED);
        return new MarketActionResponse(
                listingResponse,
                playerService.toProfile(playerService.requirePlayer(buyerPlayerId)),
                inventoryService.list(buyerPlayerId),
                List.of("购得 " + template.getName() + " x" + listing.getQuantity() + "，成交价 " + totalPrice + "；坊市扣税 " + taxAmount)
        );
    }

    @Transactional
    public MarketActionResponse cancel(Long sellerPlayerId, Long listingId) {
        playerService.requirePlayer(sellerPlayerId);
        MarketListing listing = requireListing(listingId);
        if (!listing.getSellerPlayerId().equals(sellerPlayerId)) {
            throw new BusinessException("只能下架自己的商品");
        }
        if (!"LISTED".equals(listing.getStatus())) {
            throw new BusinessException("该商品已无法下架");
        }
        int canceled = listingMapper.markCanceled(listingId, sellerPlayerId, LocalDateTime.now());
        if (canceled != 1) {
            throw new BusinessException("商品状态已变化，请重试");
        }
        ItemTemplate template = requireTemplate(listing.getItemTemplateId());
        grantMarketItem(sellerPlayerId, template.getId(), listing.getQuantity(), "坊市物品返还失败");
        MarketListing canceledListing = listingMapper.selectById(listingId);
        MarketListingResponse listingResponse = toResponse(canceledListing);
        publishMarketChanged("CANCELED", listingResponse);
        realtimeEventService.sendPlayerInventoryChanged(sellerPlayerId);
        return new MarketActionResponse(
                listingResponse,
                playerService.toProfile(playerService.requirePlayer(sellerPlayerId)),
                inventoryService.list(sellerPlayerId),
                List.of("已下架 " + template.getName() + " x" + listing.getQuantity())
        );
    }

    private ItemTemplate requireTradeableTemplate(Long itemTemplateId) {
        ItemTemplate template = requireTemplate(itemTemplateId);
        if (!ItemTypes.isMarketTradeable(template.getItemType())) {
            throw new BusinessException("当前坊市只允许交易丹药、材料和功法书");
        }
        return template;
    }

    private void grantMarketItem(Long playerId, Long itemTemplateId, int quantity, String failureMessage) {
        int updated = playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, itemTemplateId, quantity, "BOUND");
        if (updated < 1) {
            throw new BusinessException(failureMessage);
        }
    }

    private ItemTemplate requireTemplate(Long itemTemplateId) {
        ItemTemplate template = itemTemplateMapper.selectById(itemTemplateId);
        if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
            throw new BusinessException("物品不存在或未开放交易");
        }
        return template;
    }

    private MarketListing requireListing(Long listingId) {
        MarketListing listing = listingMapper.selectById(listingId);
        if (listing == null) {
            throw new BusinessException("商品不存在");
        }
        return listing;
    }

    private MarketBuyOrder requireBuyOrder(Long orderId) {
        MarketBuyOrder order = buyOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("求购不存在");
        }
        return order;
    }

    private long estimateUnitPrice(ItemTemplate template) {
        long typeBase = switch (template.getItemType()) {
            case "PILL" -> 35L;
            case "MATERIAL" -> 18L;
            case "SKILL_MANUAL" -> 80L;
            case "EQUIPMENT" -> 50L;
            default -> 20L;
        };
        long rarityMultiplier = switch (template.getRarity()) {
            case "UNCOMMON" -> 2L;
            case "RARE" -> 4L;
            case "EPIC" -> 8L;
            case "LEGENDARY" -> 16L;
            default -> 1L;
        };
        return typeBase * rarityMultiplier * Math.max(1, realmIndex(template.getRealmRequired()) + 1);
    }

    private long maxUnitPrice(long estimateUnitPrice) {
        return Math.max(50L, estimateUnitPrice * 5L);
    }

    private int baseTaxRate(long unitPrice, long estimateUnitPrice) {
        if (unitPrice > estimateUnitPrice * 4L) {
            return 25;
        }
        if (unitPrice > estimateUnitPrice * 2L) {
            return 15;
        }
        return 8;
    }

    private int taxRatePercent(MarketListing listing, Player buyer) {
        Player seller = playerMapper.selectById(listing.getSellerPlayerId());
        int taxRate = baseTaxRate(listing.getUnitPrice(), listing.getEstimateUnitPrice());
        if (seller != null && realmIndex(seller.getRealm()) - realmIndex(buyer.getRealm()) >= 2) {
            taxRate += 8;
        }
        if (skyPhenomenonService != null) {
            for (SkyPhenomenonEffect effect : skyPhenomenonService.activeEffects("MARKET_FEE")) {
                taxRate += effect.percent() == null ? 0 : effect.percent();
            }
        }
        return Math.max(0, Math.min(35, taxRate));
    }

    private long totalPrice(MarketListing listing) {
        return checkedTotalPrice(listing.getUnitPrice(), listing.getQuantity());
    }

    private long buyOrderTotal(MarketBuyOrder order) {
        return checkedTotalPrice(order.getUnitPrice(), order.getQuantity());
    }

    private long checkedTotalPrice(Long unitPrice, Integer quantity) {
        long normalizedUnitPrice = unitPrice == null ? 0L : unitPrice;
        int normalizedQuantity = quantity == null ? 0 : quantity;
        if (normalizedUnitPrice <= 0 || normalizedQuantity <= 0) {
            throw new BusinessException("交易金额异常");
        }
        try {
            return Math.multiplyExact(normalizedUnitPrice, (long) normalizedQuantity);
        } catch (ArithmeticException exception) {
            throw new BusinessException("交易金额异常");
        }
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

    private void recordTrade(MarketListing listing, Long buyerPlayerId, long totalPrice, int taxRate, long taxAmount, long sellerIncome) {
        MarketTradeRecord record = new MarketTradeRecord();
        record.setId(IdWorker.getId());
        record.setListingId(listing.getId());
        record.setSellerPlayerId(listing.getSellerPlayerId());
        record.setBuyerPlayerId(buyerPlayerId);
        record.setItemTemplateId(listing.getItemTemplateId());
        record.setQuantity(listing.getQuantity());
        record.setUnitPrice(listing.getUnitPrice());
        record.setTotalPrice(totalPrice);
        record.setTaxRatePercent(taxRate);
        record.setTaxAmount(taxAmount);
        record.setSellerIncome(sellerIncome);
        tradeRecordMapper.insert(record);
    }

    private void recordBuyOrderTrade(MarketBuyOrder order, Long sellerPlayerId, long totalPrice, int taxRate, long taxAmount, long sellerIncome) {
        MarketBuyOrderTradeRecord record = new MarketBuyOrderTradeRecord();
        record.setId(IdWorker.getId());
        record.setBuyOrderId(order.getId());
        record.setBuyerPlayerId(order.getBuyerPlayerId());
        record.setSellerPlayerId(sellerPlayerId);
        record.setItemTemplateId(order.getItemTemplateId());
        record.setQuantity(order.getQuantity());
        record.setUnitPrice(order.getUnitPrice());
        record.setTotalPrice(totalPrice);
        record.setTaxRatePercent(taxRate);
        record.setTaxAmount(taxAmount);
        record.setSellerIncome(sellerIncome);
        buyOrderTradeRecordMapper.insert(record);
    }

    private void publishMarketChanged(String type, MarketListingResponse listing) {
        MarketEventResponse event = new MarketEventResponse(type, listing);
        RealtimeEventResponse realtimeEvent = new RealtimeEventResponse(
                RealtimeEventService.MARKET_UPDATED,
                "PUBLIC",
                "market",
                type
        );
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            messagingTemplate.convertAndSend("/topic/market", event);
            messagingTemplate.convertAndSend("/topic/events", realtimeEvent);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                messagingTemplate.convertAndSend("/topic/market", event);
                messagingTemplate.convertAndSend("/topic/events", realtimeEvent);
            }
        });
    }

    private MarketCatalogItemResponse toCatalogItem(ItemTemplate template, Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode) {
        long estimate = estimateUnitPrice(template);
        return new MarketCatalogItemResponse(
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                sourcesByItemCode.getOrDefault(template.getCode(), List.of()),
                template.getDescription(),
                itemEffectExecutionService.previewFor(template),
                itemPresentationService.pillToxinPerUse(template),
                estimate,
                maxUnitPrice(estimate)
        );
    }

    private MarketPriceSignalResponse priceSignal(ItemTemplate template) {
        List<MarketListing> openListings = listingMapper.selectList(new LambdaQueryWrapper<MarketListing>()
                .eq(MarketListing::getStatus, "LISTED")
                .eq(MarketListing::getItemTemplateId, template.getId()));
        List<MarketBuyOrder> openBuyOrders = buyOrderMapper.selectList(new LambdaQueryWrapper<MarketBuyOrder>()
                .eq(MarketBuyOrder::getStatus, "OPEN")
                .eq(MarketBuyOrder::getItemTemplateId, template.getId()));

        Long minListingUnitPrice = openListings.stream()
                .map(MarketListing::getUnitPrice)
                .filter(price -> price != null && price > 0)
                .min(Long::compareTo)
                .orElse(null);
        Long maxBuyOrderUnitPrice = openBuyOrders.stream()
                .map(MarketBuyOrder::getUnitPrice)
                .filter(price -> price != null && price > 0)
                .max(Long::compareTo)
                .orElse(null);
        long listedQuantity = openListings.stream()
                .mapToLong(listing -> listing.getQuantity() == null ? 0L : listing.getQuantity())
                .sum();
        long demandedQuantity = openBuyOrders.stream()
                .mapToLong(order -> order.getQuantity() == null ? 0L : order.getQuantity())
                .sum();
        TradeSnapshot latestTrade = latestTrade(template.getId()).orElse(null);
        long estimate = estimateUnitPrice(template);

        return new MarketPriceSignalResponse(
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                estimate,
                minListingUnitPrice,
                maxBuyOrderUnitPrice,
                latestTrade == null ? null : latestTrade.unitPrice(),
                latestTrade == null ? null : latestTrade.totalPrice(),
                latestTrade == null ? null : latestTrade.tradeType(),
                latestTrade == null || latestTrade.tradedAt() == null ? null : latestTrade.tradedAt().toString(),
                listedQuantity,
                demandedQuantity,
                signalText(minListingUnitPrice, maxBuyOrderUnitPrice, latestTrade == null ? null : latestTrade.unitPrice(), estimate)
        );
    }

    private Optional<TradeSnapshot> latestTrade(Long itemTemplateId) {
        List<TradeSnapshot> snapshots = new ArrayList<>();
        MarketTradeRecord listingTrade = tradeRecordMapper.selectList(new LambdaQueryWrapper<MarketTradeRecord>()
                        .eq(MarketTradeRecord::getItemTemplateId, itemTemplateId)
                        .orderByDesc(MarketTradeRecord::getCreatedAt)
                        .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
        if (listingTrade != null) {
            snapshots.add(new TradeSnapshot("LISTING", listingTrade.getUnitPrice(), listingTrade.getTotalPrice(), listingTrade.getCreatedAt()));
        }

        MarketBuyOrderTradeRecord buyOrderTrade = buyOrderTradeRecordMapper.selectList(new LambdaQueryWrapper<MarketBuyOrderTradeRecord>()
                        .eq(MarketBuyOrderTradeRecord::getItemTemplateId, itemTemplateId)
                        .orderByDesc(MarketBuyOrderTradeRecord::getCreatedAt)
                        .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
        if (buyOrderTrade != null) {
            snapshots.add(new TradeSnapshot("BUY_ORDER", buyOrderTrade.getUnitPrice(), buyOrderTrade.getTotalPrice(), buyOrderTrade.getCreatedAt()));
        }

        return snapshots.stream()
                .max(Comparator.comparing(snapshot -> snapshot.tradedAt() == null ? LocalDateTime.MIN : snapshot.tradedAt()));
    }

    private String signalText(Long minListingUnitPrice, Long maxBuyOrderUnitPrice, Long latestTradeUnitPrice, long estimateUnitPrice) {
        if (maxBuyOrderUnitPrice != null && maxBuyOrderUnitPrice >= Math.round(estimateUnitPrice * 1.2)) {
            return "高价求购";
        }
        if (minListingUnitPrice != null && minListingUnitPrice <= Math.round(estimateUnitPrice * 0.8)) {
            return "低价在售";
        }
        if (latestTradeUnitPrice != null) {
            return "近期成交";
        }
        return "参考估值";
    }

    private MarketBuyOrderResponse toBuyOrderResponse(MarketBuyOrder order) {
        ItemTemplate template = itemTemplateMapper.selectById(order.getItemTemplateId());
        Player buyer = playerMapper.selectById(order.getBuyerPlayerId());
        Player seller = order.getSellerPlayerId() == null ? null : playerMapper.selectById(order.getSellerPlayerId());
        long estimate = order.getEstimateUnitPrice() == null
                ? template == null ? 20L : estimateUnitPrice(template)
                : order.getEstimateUnitPrice();
        long totalPrice = buyOrderTotal(order);
        return new MarketBuyOrderResponse(
                String.valueOf(order.getId()),
                order.getBuyerPlayerId(),
                buyer == null ? "散修" : buyer.getNickname(),
                order.getSellerPlayerId(),
                seller == null ? "" : seller.getNickname(),
                order.getItemTemplateId(),
                template == null ? "UNKNOWN" : template.getCode(),
                template == null ? "未知物品" : template.getName(),
                template == null ? "UNKNOWN" : template.getItemType(),
                template == null ? "COMMON" : template.getRarity(),
                order.getQuantity(),
                order.getUnitPrice(),
                totalPrice,
                estimate,
                maxUnitPrice(estimate),
                order.getTaxRatePercent(),
                order.getTaxAmount() == null ? 0L : order.getTaxAmount(),
                order.getEscrowAmount() == null ? totalPrice : order.getEscrowAmount(),
                order.getStatus(),
                order.getIntentType(),
                order.getIntentText(),
                order.getCreatedAt() == null ? null : order.getCreatedAt().toString(),
                order.getFilledAt() == null ? null : order.getFilledAt().toString(),
                order.getCanceledAt() == null ? null : order.getCanceledAt().toString()
        );
    }

    private String intentType(String value) {
        String normalized = value == null || value.isBlank() ? "GENERAL" : value.trim().toUpperCase();
        return switch (normalized) {
            case "ALCHEMY", "SECT_BUILD", "BREAKTHROUGH", "SKILL", "SPECULATION", "GENERAL" -> normalized;
            default -> "GENERAL";
        };
    }

    private String intentText(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > 128 ? trimmed.substring(0, 128) : trimmed;
    }

    private MarketListingResponse toResponse(MarketListing listing) {
        ItemTemplate template = itemTemplateMapper.selectById(listing.getItemTemplateId());
        Player seller = playerMapper.selectById(listing.getSellerPlayerId());
        long estimate = listing.getEstimateUnitPrice() == null
                ? template == null ? 20L : estimateUnitPrice(template)
                : listing.getEstimateUnitPrice();
        long totalPrice = totalPrice(listing);
        return new MarketListingResponse(
                String.valueOf(listing.getId()),
                listing.getSellerPlayerId(),
                seller == null ? "散修" : seller.getNickname(),
                listing.getBuyerPlayerId(),
                listing.getItemTemplateId(),
                template == null ? "UNKNOWN" : template.getCode(),
                template == null ? "未知物品" : template.getName(),
                template == null ? "UNKNOWN" : template.getItemType(),
                template == null ? "COMMON" : template.getRarity(),
                listing.getQuantity(),
                listing.getUnitPrice(),
                totalPrice,
                estimate,
                maxUnitPrice(estimate),
                listing.getTaxRatePercent(),
                listing.getTaxAmount() == null ? 0L : listing.getTaxAmount(),
                listing.getStatus(),
                listing.getListedAt() == null ? null : listing.getListedAt().toString(),
                listing.getSoldAt() == null ? null : listing.getSoldAt().toString(),
                listing.getCanceledAt() == null ? null : listing.getCanceledAt().toString()
        );
    }

    private record TradeSnapshot(String tradeType, Long unitPrice, Long totalPrice, LocalDateTime tradedAt) {
    }

}
