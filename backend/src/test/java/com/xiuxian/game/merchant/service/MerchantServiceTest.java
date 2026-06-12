package com.xiuxian.game.merchant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.merchant.dto.MerchantBuyRequest;
import com.xiuxian.game.merchant.dto.MerchantSellRequest;
import com.xiuxian.game.merchant.entity.MerchantDailyOffer;
import com.xiuxian.game.merchant.entity.MerchantOfferTemplate;
import com.xiuxian.game.merchant.entity.MerchantTemplate;
import com.xiuxian.game.merchant.entity.MerchantTradeRecord;
import com.xiuxian.game.merchant.mapper.MerchantDailyOfferMapper;
import com.xiuxian.game.merchant.mapper.MerchantOfferTemplateMapper;
import com.xiuxian.game.merchant.mapper.MerchantTemplateMapper;
import com.xiuxian.game.merchant.mapper.MerchantTradeRecordMapper;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.support.GameConfigStub;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MerchantServiceTest {

    private static final long PLAYER_ID = 2L;
    private static final long MERCHANT_ID = 17001L;
    private static final long OFFER_ID = 88L;
    private static final long HEAL_PILL_ID = 6001L;
    private static final long HERB_ID = 6003L;
    private static final long QI_MANUAL_ID = 7001L;
    private static final long FOUNDATION_MANUAL_ID = 7002L;
    private static final long ZERO_WEIGHT_ITEM_ID = 7003L;
    private static final long WEIGHTED_ITEM_ID = 7004L;
    private static final long PLAYER_ITEM_ID = 100L;
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 5);

    private MerchantTemplateMapper merchantTemplateMapper;
    private MerchantOfferTemplateMapper merchantOfferTemplateMapper;
    private MerchantDailyOfferMapper offerMapper;
    private MerchantTradeRecordMapper tradeRecordMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private InventoryService inventoryService;
    private ItemCatalogSourceService itemCatalogSourceService;
    private ItemPresentationService itemPresentationService;
    private com.xiuxian.game.effect.service.ItemEffectExecutionService itemEffectExecutionService;
    private RankingService rankingService;
    private RealtimeEventService realtimeEventService;
    private MerchantService merchantService;

    @BeforeEach
    void setUp() {
        merchantTemplateMapper = mock(MerchantTemplateMapper.class);
        merchantOfferTemplateMapper = mock(MerchantOfferTemplateMapper.class);
        offerMapper = mock(MerchantDailyOfferMapper.class);
        tradeRecordMapper = mock(MerchantTradeRecordMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        inventoryService = mock(InventoryService.class);
        itemCatalogSourceService = mock(ItemCatalogSourceService.class);
        itemPresentationService = mock(ItemPresentationService.class);
        itemEffectExecutionService = mock(com.xiuxian.game.effect.service.ItemEffectExecutionService.class);
        rankingService = mock(RankingService.class);
        realtimeEventService = mock(RealtimeEventService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-05T08:00:00Z"), ZoneOffset.UTC);
        merchantService = new MerchantService(
                merchantTemplateMapper,
                merchantOfferTemplateMapper,
                offerMapper,
                tradeRecordMapper,
                itemTemplateMapper,
                playerItemMapper,
                playerMapper,
                playerService,
                inventoryService,
                rankingService,
                realtimeEventService,
                GameConfigStub.create(),
                itemCatalogSourceService,
                itemPresentationService,
                itemEffectExecutionService,
                clock
        );
        when(playerItemMapper.upsertQuantity(any(), any(), any(), any(Integer.class), any())).thenReturn(1);
    }

    @Test
    void overviewCreatesDailyOffersWhenMissingAndUsesMarkupAndDiscountPrices() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectCount(any())).thenReturn(0L);
        when(merchantOfferTemplateMapper.selectEnabledByMerchantId(MERCHANT_ID)).thenReturn(List.of(offerTemplate(HEAL_PILL_ID, "LOW_HEAL_PILL", "NORMAL", "NORMAL", 100, 5, 100, 10)));
        when(offerMapper.selectList(any())).thenReturn(List.of(normalOffer(5)));
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        var overview = merchantService.overview(PLAYER_ID);

        ArgumentCaptor<MerchantDailyOffer> offerCaptor = ArgumentCaptor.forClass(MerchantDailyOffer.class);
        verify(offerMapper, atLeastOnce()).insert(offerCaptor.capture());
        MerchantDailyOffer healOffer = offerCaptor.getAllValues().stream()
                .filter(offer -> offer.getItemTemplateId().equals(HEAL_PILL_ID))
                .findFirst()
                .orElseThrow();
        assertThat(healOffer.getBuyPrice()).isEqualTo(53L);
        assertThat(healOffer.getSellPrice()).isEqualTo(19L);
        assertThat(healOffer.getRefreshDate()).isEqualTo(TODAY);
        assertThat(overview.normalOffers()).hasSize(1);
        assertThat(overview.normalOffers().get(0).buyPrice()).isGreaterThan(overview.normalOffers().get(0).estimateUnitPrice());
        assertThat(overview.normalOffers().get(0).sellPrice()).isLessThan(overview.normalOffers().get(0).estimateUnitPrice());
    }

    @Test
    void overviewDoesNotRefreshAgainOnSameDay() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectCount(any())).thenReturn(1L);
        when(offerMapper.selectList(any())).thenReturn(List.of(normalOffer(5)));
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        merchantService.overview(PLAYER_ID);

        verify(offerMapper, never()).insert(any(MerchantDailyOffer.class));
    }

    @Test
    void overviewCanSelectSeparateSkillManualRealmPools() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectCount(any())).thenReturn(0L);
        when(merchantOfferTemplateMapper.selectEnabledByMerchantId(MERCHANT_ID)).thenReturn(List.of(
                offerTemplate(QI_MANUAL_ID, "SKILL_MANUAL_QI_EDGE", "DAILY_SPECIAL", "SKILL_MANUAL_QI_REFINING", 100, 1, 40, 6100),
                offerTemplate(FOUNDATION_MANUAL_ID, "SKILL_MANUAL_FOUNDATION_EDGE", "DAILY_SPECIAL", "SKILL_MANUAL_FOUNDATION", 100, 1, 18, 7200)
        ));
        when(itemTemplateMapper.selectById(QI_MANUAL_ID)).thenReturn(skillManual(QI_MANUAL_ID, "SKILL_MANUAL_QI_EDGE", "QI_REFINING", "COMMON"));
        when(itemTemplateMapper.selectById(FOUNDATION_MANUAL_ID)).thenReturn(skillManual(FOUNDATION_MANUAL_ID, "SKILL_MANUAL_FOUNDATION_EDGE", "FOUNDATION", "UNCOMMON"));
        when(offerMapper.selectList(any())).thenReturn(List.of());
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        merchantService.overview(PLAYER_ID);

        ArgumentCaptor<MerchantDailyOffer> offerCaptor = ArgumentCaptor.forClass(MerchantDailyOffer.class);
        verify(offerMapper, atLeastOnce()).insert(offerCaptor.capture());
        assertThat(offerCaptor.getAllValues())
                .extracting(MerchantDailyOffer::getItemTemplateId)
                .contains(QI_MANUAL_ID, FOUNDATION_MANUAL_ID);
    }

    @Test
    void overviewUsesRarityWeightWhenChoosingWithinSpecialPool() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectCount(any())).thenReturn(0L);
        when(merchantOfferTemplateMapper.selectEnabledByMerchantId(MERCHANT_ID)).thenReturn(List.of(
                offerTemplate(ZERO_WEIGHT_ITEM_ID, "ZERO_WEIGHT", "DAILY_SPECIAL", "TEST_POOL", 100, 1, 0, 10),
                offerTemplate(WEIGHTED_ITEM_ID, "WEIGHTED_ITEM", "DAILY_SPECIAL", "TEST_POOL", 100, 1, 100, 20)
        ));
        when(itemTemplateMapper.selectById(WEIGHTED_ITEM_ID)).thenReturn(skillManual(WEIGHTED_ITEM_ID, "WEIGHTED_ITEM", "QI_REFINING", "COMMON"));
        when(offerMapper.selectList(any())).thenReturn(List.of());
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        merchantService.overview(PLAYER_ID);

        ArgumentCaptor<MerchantDailyOffer> offerCaptor = ArgumentCaptor.forClass(MerchantDailyOffer.class);
        verify(offerMapper, atLeastOnce()).insert(offerCaptor.capture());
        assertThat(offerCaptor.getAllValues())
                .extracting(MerchantDailyOffer::getItemTemplateId)
                .containsExactly(WEIGHTED_ITEM_ID);
    }

    @Test
    void overviewRefreshesForDifferentDateFromClock() {
        MerchantService nextDayService = new MerchantService(
                merchantTemplateMapper,
                merchantOfferTemplateMapper,
                offerMapper,
                tradeRecordMapper,
                itemTemplateMapper,
                playerItemMapper,
                playerMapper,
                playerService,
                inventoryService,
                rankingService,
                realtimeEventService,
                GameConfigStub.create(),
                itemCatalogSourceService,
                itemPresentationService,
                itemEffectExecutionService,
                Clock.fixed(Instant.parse("2026-06-06T08:00:00Z"), ZoneOffset.UTC)
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectCount(any())).thenReturn(0L);
        when(merchantOfferTemplateMapper.selectEnabledByMerchantId(MERCHANT_ID)).thenReturn(List.of(offerTemplate(HEAL_PILL_ID, "LOW_HEAL_PILL", "NORMAL", "NORMAL", 100, 5, 100, 10)));
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());
        when(offerMapper.selectList(any())).thenReturn(List.of());
        when(playerItemMapper.selectList(any())).thenReturn(List.of());

        nextDayService.overview(PLAYER_ID);

        ArgumentCaptor<MerchantDailyOffer> offerCaptor = ArgumentCaptor.forClass(MerchantDailyOffer.class);
        verify(offerMapper, atLeastOnce()).insert(offerCaptor.capture());
        assertThat(offerCaptor.getAllValues()).allMatch(offer -> offer.getRefreshDate().equals(LocalDate.of(2026, 6, 6)));
    }

    @Test
    void buySpendsSpiritStonesAddsInventoryDecrementsStockAndRecordsTrade() {
        MerchantDailyOffer offer = normalOffer(5);
        MerchantDailyOffer refreshed = normalOffer(3);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.toProfile(any())).thenReturn(profile());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectOne(any())).thenReturn(offer);
        when(offerMapper.selectById(OFFER_ID)).thenReturn(refreshed);
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());
        when(playerMapper.spendSpiritStone(PLAYER_ID, 106L)).thenReturn(1);
        when(offerMapper.decrementStock(OFFER_ID, 2)).thenReturn(1);
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = merchantService.buy(PLAYER_ID, new MerchantBuyRequest(OFFER_ID, 2));

        verify(playerMapper).spendSpiritStone(PLAYER_ID, 106L);
        verify(offerMapper).decrementStock(OFFER_ID, 2);
        verify(playerItemMapper).upsertQuantity(any(), eq(PLAYER_ID), eq(HEAL_PILL_ID), eq(2), eq("BOUND"));
        ArgumentCaptor<MerchantTradeRecord> recordCaptor = ArgumentCaptor.forClass(MerchantTradeRecord.class);
        verify(tradeRecordMapper).insert(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getTradeType()).isEqualTo("BUY");
        assertThat(recordCaptor.getValue().getTotalPrice()).isEqualTo(106L);
        assertThat(response.offer().remainingStock()).isEqualTo(3);
    }

    @Test
    void buyRejectsWhenInventoryGrantFailsBeforeRecordingTrade() {
        MerchantDailyOffer offer = normalOffer(5);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectOne(any())).thenReturn(offer);
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());
        when(playerMapper.spendSpiritStone(PLAYER_ID, 53L)).thenReturn(1);
        when(offerMapper.decrementStock(OFFER_ID, 1)).thenReturn(1);
        when(offerMapper.selectById(OFFER_ID)).thenReturn(normalOffer(4));
        when(playerItemMapper.upsertQuantity(any(), eq(PLAYER_ID), eq(HEAL_PILL_ID), eq(1), eq("BOUND"))).thenReturn(0);

        assertThatThrownBy(() -> merchantService.buy(PLAYER_ID, new MerchantBuyRequest(OFFER_ID, 1)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商人物品入账失败");

        verify(tradeRecordMapper, never()).insert(any(MerchantTradeRecord.class));
        verify(rankingService, never()).evict("wealth");
    }

    @Test
    void buyRejectsOverflowingTotalPriceBeforeSpending() {
        MerchantDailyOffer offer = normalOffer(5);
        offer.setBuyPrice(Long.MAX_VALUE);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectOne(any())).thenReturn(offer);
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());

        assertThatThrownBy(() -> merchantService.buy(PLAYER_ID, new MerchantBuyRequest(OFFER_ID, 2)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("交易金额异常");

        verify(playerMapper, never()).spendSpiritStone(eq(PLAYER_ID), any(Long.class));
        verify(offerMapper, never()).decrementStock(any(), any(Integer.class));
    }

    @Test
    void buyRejectsWhenStockInsufficient() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectOne(any())).thenReturn(normalOffer(1));

        assertThatThrownBy(() -> merchantService.buy(PLAYER_ID, new MerchantBuyRequest(OFFER_ID, 2)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商人库存不足");

        verify(playerMapper, never()).spendSpiritStone(any(), any(Long.class));
    }

    @Test
    void buyRejectsWhenSpiritStonesInsufficient() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(offerMapper.selectOne(any())).thenReturn(normalOffer(5));
        when(itemTemplateMapper.selectById(HEAL_PILL_ID)).thenReturn(healPill());
        when(playerMapper.spendSpiritStone(PLAYER_ID, 53L)).thenReturn(0);

        assertThatThrownBy(() -> merchantService.buy(PLAYER_ID, new MerchantBuyRequest(OFFER_ID, 1)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("灵石不足，无法购买商人货物");

        verify(offerMapper, never()).decrementStock(any(), any(Integer.class));
        verify(playerItemMapper, never()).upsertQuantity(any(), any(), any(), any(Integer.class), any());
    }

    @Test
    void sellDecrementsInventoryPaysDiscountAndRecordsTrade() {
        PlayerItem owned = playerItem(3);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.toProfile(any())).thenReturn(profile());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(itemTemplateMapper.selectById(HERB_ID)).thenReturn(herb());
        when(playerItemMapper.selectOne(any())).thenReturn(owned);
        when(playerItemMapper.decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 2)).thenReturn(1);
        when(playerMapper.addRewardStats(PLAYER_ID, 0, 20L)).thenReturn(1);
        when(inventoryService.list(PLAYER_ID)).thenReturn(List.of());

        var response = merchantService.sell(PLAYER_ID, new MerchantSellRequest(HERB_ID, 2));

        verify(playerItemMapper).decrementQuantity(PLAYER_ITEM_ID, PLAYER_ID, 2);
        verify(playerMapper).addRewardStats(PLAYER_ID, 0, 20L);
        ArgumentCaptor<MerchantTradeRecord> recordCaptor = ArgumentCaptor.forClass(MerchantTradeRecord.class);
        verify(tradeRecordMapper).insert(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getTradeType()).isEqualTo("SELL");
        assertThat(recordCaptor.getValue().getUnitPrice()).isEqualTo(10L);
        assertThat(response.soldItem().sellPrice()).isEqualTo(10L);
    }

    @Test
    void sellRejectsWhenInventoryInsufficient() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(merchantTemplateMapper.selectOne(any())).thenReturn(merchant());
        when(itemTemplateMapper.selectById(HERB_ID)).thenReturn(herb());
        when(playerItemMapper.selectOne(any())).thenReturn(playerItem(1));

        assertThatThrownBy(() -> merchantService.sell(PLAYER_ID, new MerchantSellRequest(HERB_ID, 2)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("背包物品数量不足，无法出售");

        verify(playerMapper, never()).addRewardStats(any(), any(Long.class), any(Long.class));
    }

    private MerchantTemplate merchant() {
        MerchantTemplate merchant = new MerchantTemplate();
        merchant.setId(MERCHANT_ID);
        merchant.setCode("QINGYUN_MERCHANT");
        merchant.setName("青云行商");
        merchant.setDescription("系统商人");
        merchant.setBuyMarkupPercent(150);
        merchant.setSellDiscountPercent(55);
        merchant.setDailySpecialCount(3);
        merchant.setEnabled(1);
        return merchant;
    }

    private MerchantDailyOffer normalOffer(int stock) {
        MerchantDailyOffer offer = new MerchantDailyOffer();
        offer.setId(OFFER_ID);
        offer.setMerchantId(MERCHANT_ID);
        offer.setItemTemplateId(HEAL_PILL_ID);
        offer.setOfferType("NORMAL");
        offer.setBuyPrice(53L);
        offer.setSellPrice(19L);
        offer.setEstimateUnitPrice(35L);
        offer.setStockLimit(5);
        offer.setRemainingStock(stock);
        offer.setRefreshDate(TODAY);
        offer.setRarityWeight(100);
        offer.setEnabled(1);
        return offer;
    }

    private MerchantOfferTemplate offerTemplate(Long itemTemplateId, String itemCode, String offerType, String poolCode, int poolChancePercent, int stockLimit, int rarityWeight, int sortOrder) {
        MerchantOfferTemplate offer = new MerchantOfferTemplate();
        offer.setId(17101L);
        offer.setMerchantId(MERCHANT_ID);
        offer.setItemTemplateId(itemTemplateId);
        offer.setItemCode(itemCode);
        offer.setOfferType(offerType);
        offer.setPoolCode(poolCode);
        offer.setPoolChancePercent(poolChancePercent);
        offer.setStockLimit(stockLimit);
        offer.setRarityWeight(rarityWeight);
        offer.setSortOrder(sortOrder);
        offer.setEnabled(1);
        return offer;
    }

    private ItemTemplate healPill() {
        ItemTemplate item = new ItemTemplate();
        item.setId(HEAL_PILL_ID);
        item.setCode("LOW_HEAL_PILL");
        item.setName("小还丹");
        item.setItemType("PILL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");        item.setDescription("恢复少量气血。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate herb() {
        ItemTemplate item = new ItemTemplate();
        item.setId(HERB_ID);
        item.setCode("SPIRIT_HERB");
        item.setName("凝露草");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");        item.setDescription("常见灵草。");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate skillManual(Long id, String code, String realm, String rarity) {
        ItemTemplate item = new ItemTemplate();
        item.setId(id);
        item.setCode(code);
        item.setName(code + "玉简");
        item.setItemType("SKILL_MANUAL");
        item.setRarity(rarity);
        item.setRealmRequired(realm);
        item.setEnabled(1);
        return item;
    }

    private PlayerItem playerItem(int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(PLAYER_ITEM_ID);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(HERB_ID);
        item.setQuantity(quantity);
        item.setBindStatus("BOUND");
        return item;
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setUsername("player");
        player.setRole("PLAYER");
        player.setNickname("道友");
        player.setSpiritRoot("WOOD");
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setExp(0L);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        player.setSpiritStone(500L);
        player.setCurrentRegionId(2001L);
        player.setCultivationStatus("IDLE");
        player.setLastOnlineAt(LocalDateTime.now());
        player.setDeleted(0);
        return player;
    }

    private PlayerProfileResponse profile() {
        return new PlayerProfileResponse(
                PLAYER_ID,
                "player",
                "PLAYER",
                "道友",
                "WOOD",
                null,
                "QI_REFINING",
                1,
                0L,
                100L,
                120,
                120,
                80,
                80,
                18,
                8,
                26,
                500L,
                2001L,
                "IDLE",
                null,
                List.of(),
                List.of(),
                List.of()
        );
    }
}
