package com.xiuxian.game.sect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sect.entity.Sect;
import com.xiuxian.game.sect.entity.SectMember;
import com.xiuxian.game.sect.entity.PlayerSectShopPurchase;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.mapper.PlayerSectShopPurchaseMapper;
import com.xiuxian.game.sect.mapper.PlayerSectTaskMapper;
import com.xiuxian.game.sect.mapper.SectMapper;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class SectServiceTest {

    private SectMapper sectMapper;
    private SectMemberMapper sectMemberMapper;
    private PlayerSectShopPurchaseMapper shopPurchaseMapper;
    private SectShopItemMapper shopItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private RewardService rewardService;
    private SectService sectService;

    @BeforeEach
    void setUp() {
        sectMapper = mock(SectMapper.class);
        sectMemberMapper = mock(SectMemberMapper.class);
        shopPurchaseMapper = mock(PlayerSectShopPurchaseMapper.class);
        shopItemMapper = mock(SectShopItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        rewardService = mock(RewardService.class);
        PlayerMapper playerMapper = mock(PlayerMapper.class);

        sectService = new SectService(
                sectMapper,
                sectMemberMapper,
                mock(SectTaskTemplateMapper.class),
                mock(PlayerSectTaskMapper.class),
                shopPurchaseMapper,
                shopItemMapper,
                itemTemplateMapper,
                playerMapper,
                mock(PlayerService.class),
                rewardService,
                mock(GoalService.class),
                mock(RankingService.class),
                new ObjectMapper(),
                mock(RealtimeEventService.class)
        );

        when(sectMemberMapper.selectOne(any())).thenReturn(member(500L));
        when(sectMapper.selectById(500L)).thenReturn(sect());
        when(shopItemMapper.selectById(700L)).thenReturn(shopItem());
        when(itemTemplateMapper.selectById(900L)).thenReturn(itemTemplate());
        when(playerMapper.selectById(1L)).thenReturn(player());
    }

    @Test
    void buyShopItemRejectsWhenWeeklyLimitReachedBeforeSpendingContribution() {
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(700L), any(), eq(1), eq(1)))
                .thenReturn(0);
        when(shopPurchaseMapper.insert(any(PlayerSectShopPurchase.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> sectService.buyShopItem(1L, 700L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("本周兑换次数已用完");

        verify(sectMemberMapper, never()).spendContribution(any(), any(Long.class));
        verify(rewardService, never()).addItem(any(), any(), any(Integer.class));
    }

    @Test
    void buyShopItemConsumesQuotaAndReturnsRemainingLimit() {
        SectMember refreshed = member(500L);
        refreshed.setContribution(40L);
        when(shopPurchaseMapper.incrementExistingWithinWeeklyLimit(eq(1L), eq(700L), any(), eq(1), eq(1)))
                .thenReturn(1);
        when(sectMemberMapper.spendContribution(100L, 60L)).thenReturn(1);
        when(sectMemberMapper.selectById(100L)).thenReturn(refreshed);
        when(shopPurchaseMapper.selectList(any())).thenReturn(java.util.List.of(purchase(700L, 1)));

        var response = sectService.buyShopItem(1L, 700L);

        assertThat(response.item().purchasedThisWeek()).isEqualTo(1);
        assertThat(response.item().remainingThisWeek()).isZero();
        assertThat(response.item().available()).isFalse();
        verify(rewardService).addItem(eq(1L), eq(itemTemplate()), eq(1));
    }

    private SectMember member(Long sectId) {
        SectMember member = new SectMember();
        member.setId(100L);
        member.setPlayerId(1L);
        member.setSectId(sectId);
        member.setRole("MEMBER");
        member.setContribution(100L);
        return member;
    }

    private Sect sect() {
        Sect sect = new Sect();
        sect.setId(500L);
        sect.setName("烟测宗");
        sect.setLevel(1);
        sect.setFund(0L);
        sect.setOwnerPlayerId(1L);
        return sect;
    }

    private SectShopItem shopItem() {
        SectShopItem item = new SectShopItem();
        item.setId(700L);
        item.setSectLevelRequired(1);
        item.setItemTemplateId(900L);
        item.setCostContribution(60L);
        item.setWeeklyLimit(1);
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate itemTemplate() {
        ItemTemplate template = new ItemTemplate();
        template.setId(900L);
        template.setCode("SPIRIT_HERB");
        template.setName("凝露草");
        template.setRarity("COMMON");
        template.setRealmRequired("QI_REFINING");
        template.setEnabled(1);
        return template;
    }

    private Player player() {
        Player player = new Player();
        player.setId(1L);
        player.setNickname("道友");
        return player;
    }

    private PlayerSectShopPurchase purchase(Long shopItemId, int quantity) {
        var purchase = new PlayerSectShopPurchase();
        purchase.setShopItemId(shopItemId);
        purchase.setQuantity(quantity);
        return purchase;
    }
}
