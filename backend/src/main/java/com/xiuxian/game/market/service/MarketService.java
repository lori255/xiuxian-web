package com.xiuxian.game.market.service;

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
import com.xiuxian.game.market.dto.CreateMarketListingRequest;
import com.xiuxian.game.market.dto.MarketActionResponse;
import com.xiuxian.game.market.dto.MarketEventResponse;
import com.xiuxian.game.market.dto.MarketListingResponse;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.entity.MarketTradeRecord;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.market.mapper.MarketTradeRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.dto.RealtimeEventResponse;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketService {

    private static final int LIST_LIMIT = 50;

    private final MarketListingMapper listingMapper;
    private final MarketTradeRecordMapper tradeRecordMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final InventoryService inventoryService;
    private final RankingService rankingService;
    private final SimpMessagingTemplate messagingTemplate;
    private final RealtimeEventService realtimeEventService;

    public MarketService(
            MarketListingMapper listingMapper,
            MarketTradeRecordMapper tradeRecordMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            RankingService rankingService,
            SimpMessagingTemplate messagingTemplate,
            RealtimeEventService realtimeEventService
    ) {
        this.listingMapper = listingMapper;
        this.tradeRecordMapper = tradeRecordMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.inventoryService = inventoryService;
        this.rankingService = rankingService;
        this.messagingTemplate = messagingTemplate;
        this.realtimeEventService = realtimeEventService;
    }

    public List<MarketListingResponse> listings() {
        Page<MarketListing> page = listingMapper.selectPage(
                Page.of(1, LIST_LIMIT),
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
                Page.of(1, LIST_LIMIT),
                new LambdaQueryWrapper<MarketListing>()
                        .eq(MarketListing::getSellerPlayerId, playerId)
                        .orderByDesc(MarketListing::getListedAt)
        );
        return page.getRecords().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MarketActionResponse createListing(Long playerId, CreateMarketListingRequest request) {
        playerService.requireNotInCultivation(playerId);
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
        notifyPlayer(playerId, RealtimeEventService.PLAYER_UPDATED);
        notifyPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);

        return new MarketActionResponse(
                listingResponse,
                playerService.toProfile(playerService.requirePlayer(playerId)),
                inventoryService.list(playerId),
                List.of("已上架 " + template.getName() + " x" + quantity + "，单价 " + unitPrice)
        );
    }

    @Transactional
    public MarketActionResponse buy(Long buyerPlayerId, Long listingId) {
        playerService.requireNotInCultivation(buyerPlayerId);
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
        playerItemMapper.upsertQuantity(IdWorker.getId(), buyerPlayerId, template.getId(), listing.getQuantity(), "BOUND");
        recordTrade(listing, buyerPlayerId, totalPrice, taxRate, taxAmount, sellerIncome);
        rankingService.evict("wealth");

        MarketListing soldListing = listingMapper.selectById(listingId);
        MarketListingResponse listingResponse = toResponse(soldListing);
        publishMarketChanged("SOLD", listingResponse);
        notifyPlayer(buyerPlayerId, RealtimeEventService.PLAYER_UPDATED);
        notifyPlayer(buyerPlayerId, RealtimeEventService.INVENTORY_UPDATED);
        notifyPlayer(listing.getSellerPlayerId(), RealtimeEventService.PLAYER_UPDATED);
        notifyPlayer(listing.getSellerPlayerId(), RealtimeEventService.MARKET_UPDATED);
        return new MarketActionResponse(
                listingResponse,
                playerService.toProfile(playerService.requirePlayer(buyerPlayerId)),
                inventoryService.list(buyerPlayerId),
                List.of("购得 " + template.getName() + " x" + listing.getQuantity() + "，成交价 " + totalPrice + "；坊市扣税 " + taxAmount)
        );
    }

    @Transactional
    public MarketActionResponse cancel(Long sellerPlayerId, Long listingId) {
        playerService.requireNotInCultivation(sellerPlayerId);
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
        playerItemMapper.upsertQuantity(IdWorker.getId(), sellerPlayerId, template.getId(), listing.getQuantity(), "BOUND");
        MarketListing canceledListing = listingMapper.selectById(listingId);
        MarketListingResponse listingResponse = toResponse(canceledListing);
        publishMarketChanged("CANCELED", listingResponse);
        notifyPlayer(sellerPlayerId, RealtimeEventService.PLAYER_UPDATED);
        notifyPlayer(sellerPlayerId, RealtimeEventService.INVENTORY_UPDATED);
        return new MarketActionResponse(
                listingResponse,
                playerService.toProfile(playerService.requirePlayer(sellerPlayerId)),
                inventoryService.list(sellerPlayerId),
                List.of("已下架 " + template.getName() + " x" + listing.getQuantity())
        );
    }

    private ItemTemplate requireTradeableTemplate(Long itemTemplateId) {
        ItemTemplate template = requireTemplate(itemTemplateId);
        if (!"PILL".equals(template.getItemType()) && !"MATERIAL".equals(template.getItemType())) {
            throw new BusinessException("当前坊市只允许交易丹药和材料");
        }
        return template;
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

    private long estimateUnitPrice(ItemTemplate template) {
        long typeBase = switch (template.getItemType()) {
            case "PILL" -> 35L;
            case "MATERIAL" -> 18L;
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
        return Math.min(35, taxRate);
    }

    private long totalPrice(MarketListing listing) {
        return Math.max(1L, listing.getUnitPrice()) * Math.max(1, listing.getQuantity());
    }

    private int realmIndex(String realm) {
        return switch (realm) {
            case "FOUNDATION" -> 1;
            case "GOLDEN_CORE" -> 2;
            case "NASCHANT_SOUL" -> 3;
            default -> 0;
        };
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

    private void notifyPlayer(Long playerId, String type) {
        realtimeEventService.sendToPlayer(playerId, type, type, "");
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
}
