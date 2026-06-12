package com.xiuxian.game.market.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.market.dto.CreateMarketBuyOrderRequest;
import com.xiuxian.game.market.dto.CreateMarketListingRequest;
import com.xiuxian.game.market.dto.MarketEventResponse;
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
import com.xiuxian.game.support.GameConfigStub;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.mockito.ArgumentCaptor;

class MarketServiceTest {

    private static final long SELLER_ID = 1L;
    private static final long BUYER_ID = 2L;
    private static final long ITEM_TEMPLATE_ID = 6003L;
    private static final long PLAYER_ITEM_ID = 10L;

    private MarketListingMapper listingMapper;
    private MarketTradeRecordMapper tradeRecordMapper;
    private MarketBuyOrderMapper buyOrderMapper;
    private MarketBuyOrderTradeRecordMapper buyOrderTradeRecordMapper;
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private InventoryService inventoryService;
    private ItemCatalogSourceService itemCatalogSourceService;
    private ItemPresentationService itemPresentationService;
    private com.xiuxian.game.effect.service.ItemEffectExecutionService itemEffectExecutionService;
    private RankingService rankingService;
    private SimpMessagingTemplate messagingTemplate;
    private MarketService marketService;

    @BeforeEach
    void setUp() {
        listingMapper = mock(MarketListingMapper.class);
        tradeRecordMapper = mock(MarketTradeRecordMapper.class);
        buyOrderMapper = mock(MarketBuyOrderMapper.class);
        buyOrderTradeRecordMapper = mock(MarketBuyOrderTradeRecordMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        inventoryService = mock(InventoryService.class);
        itemCatalogSourceService = mock(ItemCatalogSourceService.class);
        itemPresentationService = mock(ItemPresentationService.class);
        itemEffectExecutionService = mock(com.xiuxian.game.effect.service.ItemEffectExecutionService.class);
        rankingService = mock(RankingService.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        marketService = new MarketService(
                listingMapper,
                tradeRecordMapper,
                buyOrderMapper,
                buyOrderTradeRecordMapper,
                playerItemMapper,
                itemTemplateMapper,
                playerMapper,
                playerService,
                inventoryService,
                itemCatalogSourceService,
                itemPresentationService,
                itemEffectExecutionService,
                rankingService,
                messagingTemplate,
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class),
                GameConfigStub.create()
        );
        when(playerItemMapper.upsertQuantity(any(), any(), any(), any(Integer.class), any())).thenReturn(1);
    }

    @Test
    void createListingRejectsPriceAboveFuseLimit() {
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());

        assertThatThrownBy(() -> marketService.createListing(SELLER_ID, new CreateMarketListingRequest(ITEM_TEMPLATE_ID, 1, 500L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("上架单价超过坊市熔断价：90");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(SELLER_ID), any(Integer.class));
        verify(listingMapper, never()).insert(any(MarketListing.class));
    }

    @Test
    void createListingEscrowsInventoryAndCreatesListedOrder() {
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 2)).thenReturn(1);
        when(inventoryService.list(SELLER_ID)).thenReturn(List.of());

        var response = marketService.createListing(SELLER_ID, new CreateMarketListingRequest(ITEM_TEMPLATE_ID, 2, 20L));

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 2);
        ArgumentCaptor<MarketListing> captor = ArgumentCaptor.forClass(MarketListing.class);
        verify(listingMapper).insert(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("LISTED");
        assertThat(captor.getValue().getEstimateUnitPrice()).isEqualTo(18L);
        assertThat(captor.getValue().getTaxRatePercent()).isEqualTo(8);
        assertThat(response.listing().id()).isEqualTo(String.valueOf(captor.getValue().getId()));
        verify(messagingTemplate).convertAndSend(eq("/topic/market"), any(MarketEventResponse.class));
    }

    @Test
    void createListingAllowsSkillManuals() {
        ItemTemplate manual = skillManual();
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(itemTemplateMapper.selectById(manual.getId())).thenReturn(manual);
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1, manual.getId()));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 1)).thenReturn(1);
        when(inventoryService.list(SELLER_ID)).thenReturn(List.of());

        var response = marketService.createListing(SELLER_ID, new CreateMarketListingRequest(manual.getId(), 1, 80L));

        assertThat(response.listing().code()).isEqualTo("SKILL_MANUAL_BASIC_SWORD_QI");
        assertThat(response.listing().estimateUnitPrice()).isEqualTo(80L);
        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 1);
    }

    @Test
    void buyListingPaysSellerAfterTaxAndRecordsTrade() {
        MarketListing listing = listing();
        MarketListing soldListing = listing();
        soldListing.setStatus("SOLD");
        soldListing.setBuyerPlayerId(BUYER_ID);
        soldListing.setTaxRatePercent(8);
        soldListing.setTaxAmount(4L);
        when(listingMapper.selectById(99L)).thenReturn(listing, soldListing);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerService.requirePlayer(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(playerMapper.selectById(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerMapper.spendSpiritStone(BUYER_ID, 50L)).thenReturn(1);
        when(listingMapper.markSold(eq(99L), eq(BUYER_ID), eq(8), eq(4L), any(LocalDateTime.class))).thenReturn(1);
        when(playerMapper.addRewardStats(SELLER_ID, 0, 46L)).thenReturn(1);
        when(inventoryService.list(BUYER_ID)).thenReturn(List.of());

        marketService.buy(BUYER_ID, 99L);

        verify(playerMapper).spendSpiritStone(BUYER_ID, 50L);
        verify(playerMapper).addRewardStats(SELLER_ID, 0, 46L);
        verify(playerItemMapper).upsertQuantity(any(), eq(BUYER_ID), eq(ITEM_TEMPLATE_ID), eq(2), eq("BOUND"));
        ArgumentCaptor<MarketTradeRecord> captor = ArgumentCaptor.forClass(MarketTradeRecord.class);
        verify(tradeRecordMapper).insert(captor.capture());
        assertThat(captor.getValue().getTaxAmount()).isEqualTo(4L);
        verify(rankingService).evict("wealth");
        verify(messagingTemplate).convertAndSend(eq("/topic/market"), any(MarketEventResponse.class));
    }

    @Test
    void buyListingRejectsWhenBuyerInventoryGrantFailsBeforeRecordingTrade() {
        MarketListing listing = listing();
        when(listingMapper.selectById(99L)).thenReturn(listing);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerService.requirePlayer(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(playerMapper.selectById(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerMapper.spendSpiritStone(BUYER_ID, 50L)).thenReturn(1);
        when(listingMapper.markSold(eq(99L), eq(BUYER_ID), eq(8), eq(4L), any(LocalDateTime.class))).thenReturn(1);
        when(playerMapper.addRewardStats(SELLER_ID, 0, 46L)).thenReturn(1);
        when(playerItemMapper.upsertQuantity(any(), eq(BUYER_ID), eq(ITEM_TEMPLATE_ID), eq(2), eq("BOUND"))).thenReturn(0);

        assertThatThrownBy(() -> marketService.buy(BUYER_ID, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("坊市物品入账失败");

        verify(tradeRecordMapper, never()).insert(any(MarketTradeRecord.class));
        verify(rankingService, never()).evict("wealth");
    }

    @Test
    void buyListingRejectsOverflowingTotalPriceBeforeSpending() {
        MarketListing listing = listing();
        listing.setUnitPrice(Long.MAX_VALUE);
        listing.setQuantity(2);
        when(listingMapper.selectById(99L)).thenReturn(listing);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerService.requirePlayer(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(playerMapper.selectById(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));

        assertThatThrownBy(() -> marketService.buy(BUYER_ID, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("交易金额异常");

        verify(playerMapper, never()).spendSpiritStone(eq(BUYER_ID), any(Long.class));
        verify(listingMapper, never()).markSold(any(), any(), any(Integer.class), any(Long.class), any(LocalDateTime.class));
    }

    @Test
    void createBuyOrderEscrowsSpiritStonesAndRecordsIntent() {
        when(playerService.requirePlayer(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerMapper.spendSpiritStone(BUYER_ID, 60L)).thenReturn(1);
        when(inventoryService.list(BUYER_ID)).thenReturn(List.of());

        var response = marketService.createBuyOrder(BUYER_ID, new CreateMarketBuyOrderRequest(ITEM_TEMPLATE_ID, 3, 20L, "ALCHEMY", "炼丹缺药材"));

        verify(playerMapper).spendSpiritStone(BUYER_ID, 60L);
        ArgumentCaptor<MarketBuyOrder> captor = ArgumentCaptor.forClass(MarketBuyOrder.class);
        verify(buyOrderMapper).insert(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("OPEN");
        assertThat(captor.getValue().getEscrowAmount()).isEqualTo(60L);
        assertThat(captor.getValue().getIntentType()).isEqualTo("ALCHEMY");
        assertThat(response.order().intentText()).isEqualTo("炼丹缺药材");
        verify(messagingTemplate).convertAndSend(eq("/topic/market"), any(MarketEventResponse.class));
    }

    @Test
    void fulfillBuyOrderTransfersItemAndPaysSellerAfterTax() {
        MarketBuyOrder order = buyOrder();
        MarketBuyOrder filled = buyOrder();
        filled.setStatus("FILLED");
        filled.setSellerPlayerId(SELLER_ID);
        filled.setTaxAmount(5L);
        when(buyOrderMapper.selectById(77L)).thenReturn(order, filled);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerMapper.selectById(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(playerMapper.selectById(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 2)).thenReturn(1);
        when(buyOrderMapper.markFilled(eq(77L), eq(SELLER_ID), eq(8), eq(4L), any(LocalDateTime.class))).thenReturn(1);
        when(playerMapper.addRewardStats(SELLER_ID, 0, 46L)).thenReturn(1);
        when(inventoryService.list(SELLER_ID)).thenReturn(List.of());

        marketService.fulfillBuyOrder(SELLER_ID, 77L);

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 2);
        verify(playerItemMapper).upsertQuantity(any(), eq(BUYER_ID), eq(ITEM_TEMPLATE_ID), eq(2), eq("BOUND"));
        verify(playerMapper).addRewardStats(SELLER_ID, 0, 46L);
        ArgumentCaptor<MarketBuyOrderTradeRecord> captor = ArgumentCaptor.forClass(MarketBuyOrderTradeRecord.class);
        verify(buyOrderTradeRecordMapper).insert(captor.capture());
        assertThat(captor.getValue().getTaxAmount()).isEqualTo(4L);
        assertThat(captor.getValue().getSellerIncome()).isEqualTo(46L);
        verify(rankingService).evict("wealth");
    }

    @Test
    void fulfillBuyOrderRejectsWhenBuyerInventoryGrantFailsBeforeRecordingTrade() {
        MarketBuyOrder order = buyOrder();
        when(buyOrderMapper.selectById(77L)).thenReturn(order);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerMapper.selectById(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(playerMapper.selectById(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 2)).thenReturn(1);
        when(buyOrderMapper.markFilled(eq(77L), eq(SELLER_ID), eq(8), eq(4L), any(LocalDateTime.class))).thenReturn(1);
        when(playerMapper.addRewardStats(SELLER_ID, 0, 46L)).thenReturn(1);
        when(playerItemMapper.upsertQuantity(any(), eq(BUYER_ID), eq(ITEM_TEMPLATE_ID), eq(2), eq("BOUND"))).thenReturn(0);

        assertThatThrownBy(() -> marketService.fulfillBuyOrder(SELLER_ID, 77L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("坊市物品入账失败");

        verify(buyOrderTradeRecordMapper, never()).insert(any(MarketBuyOrderTradeRecord.class));
        verify(rankingService, never()).evict("wealth");
    }

    @Test
    void fulfillBuyOrderRejectsOverflowingTotalPriceBeforeDecrementingInventory() {
        MarketBuyOrder order = buyOrder();
        order.setUnitPrice(Long.MAX_VALUE);
        order.setQuantity(2);
        when(buyOrderMapper.selectById(77L)).thenReturn(order);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(3));
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, SELLER_ID, 2)).thenReturn(1);

        assertThatThrownBy(() -> marketService.fulfillBuyOrder(SELLER_ID, 77L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("交易金额异常");

        verify(playerItemMapper, never()).decrementQuantity(any(), eq(SELLER_ID), any(Integer.class));
        verify(buyOrderMapper, never()).markFilled(any(), any(), any(Integer.class), any(Long.class), any(LocalDateTime.class));
    }

    @Test
    void cancelBuyOrderRefundsEscrow() {
        MarketBuyOrder order = buyOrder();
        MarketBuyOrder canceled = buyOrder();
        canceled.setStatus("CANCELED");
        when(buyOrderMapper.selectById(77L)).thenReturn(order, canceled);
        when(playerService.requirePlayer(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(buyOrderMapper.markCanceled(eq(77L), eq(BUYER_ID), any(LocalDateTime.class))).thenReturn(1);
        when(playerMapper.addRewardStats(BUYER_ID, 0, 50L)).thenReturn(1);
        when(inventoryService.list(BUYER_ID)).thenReturn(List.of());

        marketService.cancelBuyOrder(BUYER_ID, 77L);

        verify(buyOrderMapper).markCanceled(eq(77L), eq(BUYER_ID), any(LocalDateTime.class));
        verify(playerMapper).addRewardStats(BUYER_ID, 0, 50L);
    }

    @Test
    void cancelBuyOrderRejectsWhenEscrowRefundFails() {
        MarketBuyOrder order = buyOrder();
        when(buyOrderMapper.selectById(77L)).thenReturn(order);
        when(playerService.requirePlayer(BUYER_ID)).thenReturn(player(BUYER_ID, "QI_REFINING"));
        when(buyOrderMapper.markCanceled(eq(77L), eq(BUYER_ID), any(LocalDateTime.class))).thenReturn(1);
        when(playerMapper.addRewardStats(BUYER_ID, 0, 50L)).thenReturn(0);

        assertThatThrownBy(() -> marketService.cancelBuyOrder(BUYER_ID, 77L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("求购托管返还失败");

        verify(messagingTemplate, never()).convertAndSend(eq("/topic/market"), any(MarketEventResponse.class));
    }

    @Test
    void cancelListingRejectsWhenInventoryRestoreFails() {
        MarketListing listing = listing();
        when(listingMapper.selectById(99L)).thenReturn(listing);
        when(playerService.requirePlayer(SELLER_ID)).thenReturn(player(SELLER_ID, "QI_REFINING"));
        when(listingMapper.markCanceled(eq(99L), eq(SELLER_ID), any(LocalDateTime.class))).thenReturn(1);
        when(itemTemplateMapper.selectById(ITEM_TEMPLATE_ID)).thenReturn(material());
        when(playerItemMapper.upsertQuantity(any(), eq(SELLER_ID), eq(ITEM_TEMPLATE_ID), eq(2), eq("BOUND"))).thenReturn(0);

        assertThatThrownBy(() -> marketService.cancel(SELLER_ID, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("坊市物品返还失败");

        verify(messagingTemplate, never()).convertAndSend(eq("/topic/market"), any(MarketEventResponse.class));
    }

    @Test
    void priceSignalsMergeOpenListingsBuyOrdersAndLatestTrade() {
        LocalDateTime older = LocalDateTime.now().minusHours(2);
        LocalDateTime newer = LocalDateTime.now().minusMinutes(20);
        when(itemTemplateMapper.selectList(any())).thenReturn(List.of(material()));
        when(listingMapper.selectList(any())).thenReturn(List.of(listing()));
        when(buyOrderMapper.selectList(any())).thenReturn(List.of(buyOrder()));
        when(tradeRecordMapper.selectList(any())).thenReturn(List.of(listingTradeRecord(older)));
        when(buyOrderTradeRecordMapper.selectList(any())).thenReturn(List.of(buyOrderTradeRecord(newer)));

        var signals = marketService.priceSignals();

        assertThat(signals).hasSize(1);
        var signal = signals.get(0);
        assertThat(signal.itemTemplateId()).isEqualTo(ITEM_TEMPLATE_ID);
        assertThat(signal.minListingUnitPrice()).isEqualTo(25L);
        assertThat(signal.maxBuyOrderUnitPrice()).isEqualTo(25L);
        assertThat(signal.latestTradeType()).isEqualTo("BUY_ORDER");
        assertThat(signal.latestTradeUnitPrice()).isEqualTo(28L);
        assertThat(signal.latestTradeTotalPrice()).isEqualTo(56L);
        assertThat(signal.listedQuantity()).isEqualTo(2L);
        assertThat(signal.demandedQuantity()).isEqualTo(2L);
        assertThat(signal.signalText()).isEqualTo("高价求购");
    }

    private ItemTemplate material() {
        ItemTemplate item = new ItemTemplate();
        item.setId(ITEM_TEMPLATE_ID);
        item.setCode("SPIRIT_HERB");
        item.setName("凝露草");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setEnabled(1);
        return item;
    }

    private PlayerItem playerItem(int quantity) {
        return playerItem(quantity, ITEM_TEMPLATE_ID);
    }

    private PlayerItem playerItem(int quantity, Long itemTemplateId) {
        PlayerItem item = new PlayerItem();
        item.setId(PLAYER_ITEM_ID);
        item.setPlayerId(SELLER_ID);
        item.setItemTemplateId(itemTemplateId);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private ItemTemplate skillManual() {
        ItemTemplate item = new ItemTemplate();
        item.setId(111001L);
        item.setCode("SKILL_MANUAL_BASIC_SWORD_QI");
        item.setName("基础剑气玉简");
        item.setItemType("SKILL_MANUAL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setEnabled(1);
        return item;
    }

    private MarketListing listing() {
        MarketListing listing = new MarketListing();
        listing.setId(99L);
        listing.setSellerPlayerId(SELLER_ID);
        listing.setItemTemplateId(ITEM_TEMPLATE_ID);
        listing.setQuantity(2);
        listing.setUnitPrice(25L);
        listing.setEstimateUnitPrice(18L);
        listing.setTaxRatePercent(8);
        listing.setTaxAmount(0L);
        listing.setStatus("LISTED");
        listing.setListedAt(LocalDateTime.now());
        return listing;
    }

    private MarketBuyOrder buyOrder() {
        MarketBuyOrder order = new MarketBuyOrder();
        order.setId(77L);
        order.setBuyerPlayerId(BUYER_ID);
        order.setItemTemplateId(ITEM_TEMPLATE_ID);
        order.setQuantity(2);
        order.setUnitPrice(25L);
        order.setEstimateUnitPrice(18L);
        order.setTaxRatePercent(8);
        order.setTaxAmount(0L);
        order.setEscrowAmount(50L);
        order.setStatus("OPEN");
        order.setIntentType("ALCHEMY");
        order.setIntentText("炼丹缺药材");
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }

    private MarketTradeRecord listingTradeRecord(LocalDateTime createdAt) {
        MarketTradeRecord record = new MarketTradeRecord();
        record.setId(199L);
        record.setListingId(99L);
        record.setSellerPlayerId(SELLER_ID);
        record.setBuyerPlayerId(BUYER_ID);
        record.setItemTemplateId(ITEM_TEMPLATE_ID);
        record.setQuantity(2);
        record.setUnitPrice(22L);
        record.setTotalPrice(44L);
        record.setTaxRatePercent(8);
        record.setTaxAmount(4L);
        record.setSellerIncome(40L);
        record.setCreatedAt(createdAt);
        return record;
    }

    private MarketBuyOrderTradeRecord buyOrderTradeRecord(LocalDateTime createdAt) {
        MarketBuyOrderTradeRecord record = new MarketBuyOrderTradeRecord();
        record.setId(299L);
        record.setBuyOrderId(77L);
        record.setBuyerPlayerId(BUYER_ID);
        record.setSellerPlayerId(SELLER_ID);
        record.setItemTemplateId(ITEM_TEMPLATE_ID);
        record.setQuantity(2);
        record.setUnitPrice(28L);
        record.setTotalPrice(56L);
        record.setTaxRatePercent(8);
        record.setTaxAmount(4L);
        record.setSellerIncome(52L);
        record.setCreatedAt(createdAt);
        return record;
    }

    private Player player(Long id, String realm) {
        Player player = new Player();
        player.setId(id);
        player.setNickname("道友" + id);
        player.setRealm(realm);
        player.setRealmLevel(1);
        player.setSpiritStone(500L);
        return player;
    }
}
