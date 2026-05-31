package com.xiuxian.game.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SocialCardServiceTest {

    private PlayerIntelService playerIntelService;
    private BattleRecordMapper battleRecordMapper;
    private MarketListingMapper marketListingMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private DisplayNameService displayNameService;
    private SocialCardService service;

    @BeforeEach
    void setUp() {
        playerIntelService = mock(PlayerIntelService.class);
        battleRecordMapper = mock(BattleRecordMapper.class);
        marketListingMapper = mock(MarketListingMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        displayNameService = mock(DisplayNameService.class);
        service = new SocialCardService(playerIntelService, battleRecordMapper, marketListingMapper, itemTemplateMapper, displayNameService, new ObjectMapper());
    }

    @Test
    void cardsMergeIntelAssistAndAuctionSuggestions() {
        when(playerIntelService.recent(1L, 6)).thenReturn(List.of(intel()));
        when(battleRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(loss()));
        when(marketListingMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(listing()));
        when(itemTemplateMapper.selectById(6003L)).thenReturn(item());
        when(displayNameService.sourceLabel("BATTLE", "7001")).thenReturn("战斗记录");

        var cards = service.cards(1L);

        assertThat(cards).extracting("cardType").contains("INTEL", "ASSIST", "AUCTION");
        assertThat(cards).anySatisfy(card -> {
            assertThat(card.title()).isEqualTo("灵草圃情报");
            assertThat(card.routeTarget()).isEqualTo("/world");
        });
        assertThat(cards).anySatisfy(card -> {
            assertThat(card.cardType()).isEqualTo("ASSIST");
            assertThat(card.routeTarget()).isEqualTo("/sect");
        });
        assertThat(cards).anySatisfy(card -> {
            assertThat(card.cardType()).isEqualTo("AUCTION");
            assertThat(card.routeTarget()).isEqualTo("/market");
        });
    }

    private PlayerIntelResponse intel() {
        return new PlayerIntelResponse(1L, "RESOURCE", "资源情报", "WORLD_TILE", "世界地块", "100:GATHER", "青木林", "灵草圃情报", "灵草可用于炼丹", "/world", "PRIVATE", null, LocalDateTime.now());
    }

    private BattleRecord loss() {
        BattleRecord record = new BattleRecord();
        record.setId(7001L);
        record.setAttackerId(1L);
        record.setWinnerId(999L);
        record.setBattleLogJson("[\"战斗复盘：斗法失利\"]");
        record.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        return record;
    }

    private MarketListing listing() {
        MarketListing listing = new MarketListing();
        listing.setId(8001L);
        listing.setItemTemplateId(6003L);
        listing.setQuantity(2);
        listing.setUnitPrice(50L);
        listing.setStatus("LISTED");
        listing.setListedAt(LocalDateTime.now().minusMinutes(2));
        return listing;
    }

    private ItemTemplate item() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6003L);
        item.setName("凝露草");
        item.setRarity("COMMON");
        return item;
    }
}
