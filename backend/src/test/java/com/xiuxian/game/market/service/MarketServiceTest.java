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
import com.xiuxian.game.market.dto.CreateMarketListingRequest;
import com.xiuxian.game.market.dto.MarketEventResponse;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.entity.MarketTradeRecord;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.market.mapper.MarketTradeRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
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
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private InventoryService inventoryService;
    private RankingService rankingService;
    private SimpMessagingTemplate messagingTemplate;
    private MarketService marketService;

    @BeforeEach
    void setUp() {
        listingMapper = mock(MarketListingMapper.class);
        tradeRecordMapper = mock(MarketTradeRecordMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        inventoryService = mock(InventoryService.class);
        rankingService = mock(RankingService.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        marketService = new MarketService(
                listingMapper,
                tradeRecordMapper,
                playerItemMapper,
                itemTemplateMapper,
                playerMapper,
                playerService,
                inventoryService,
                rankingService,
                messagingTemplate,
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class)
        );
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
        PlayerItem item = new PlayerItem();
        item.setId(PLAYER_ITEM_ID);
        item.setPlayerId(SELLER_ID);
        item.setItemTemplateId(ITEM_TEMPLATE_ID);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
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
