package com.xiuxian.game.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RewardServiceTest {

    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private RewardRecordMapper rewardRecordMapper;
    private RealtimeEventService realtimeEventService;
    private RewardService rewardService;

    @BeforeEach
    void setUp() {
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        rewardRecordMapper = mock(RewardRecordMapper.class);
        realtimeEventService = mock(RealtimeEventService.class);
        rewardService = new RewardService(playerService, playerMapper, itemTemplateMapper, playerItemMapper, rewardRecordMapper, new ObjectMapper(), mock(RankingService.class), realtimeEventService);
    }

    @Test
    void parsesValidRewardSpec() {
        when(itemTemplateMapper.selectOne(any())).thenReturn(item("LOW_HEAL_PILL", "小还丹"));

        RewardSpec reward = rewardService.parseRewardSpec("""
                {"exp":80,"spiritStone":20,"items":[{"code":"LOW_HEAL_PILL","quantity":1}]}
                """);

        assertThat(reward.exp()).isEqualTo(80);
        assertThat(reward.spiritStone()).isEqualTo(20);
        assertThat(reward.items()).containsExactly(new RewardItemSpec("LOW_HEAL_PILL", 1));
    }

    @ParameterizedTest
    @MethodSource("invalidRewards")
    void rejectsInvalidRewardSpec(String rewardJson, String message) {
        assertThatThrownBy(() -> rewardService.parseRewardSpec(rewardJson))
                .isInstanceOf(BusinessException.class)
                .hasMessage(message);
    }

    @Test
    void rejectsUnknownRewardItemBeforeGranting() {
        when(itemTemplateMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> rewardService.parseRewardSpec("""
                {"items":[{"code":"NO_SUCH_ITEM","quantity":1}]}
                """))
                .isInstanceOf(BusinessException.class)
                .hasMessage("奖励物品不存在：NO_SUCH_ITEM");
    }

    @Test
    void addsRewardItemWithAtomicUpsert() {
        ItemTemplate item = item("LOW_HEAL_PILL", "小还丹");
        when(playerItemMapper.upsertQuantity(anyLong(), eq(99L), eq(item.getId()), eq(2), eq("BOUND"))).thenReturn(1);

        rewardService.addItem(99L, item, 2);

        verify(playerItemMapper).upsertQuantity(anyLong(), eq(99L), eq(item.getId()), eq(2), eq("BOUND"));
    }

    @Test
    void grantsPlayerStatsWithAtomicIncrement() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(playerMapper.addRewardStats(42L, 80L, 20L)).thenReturn(1);

        rewardService.grant(42L, "{\"exp\":80,\"spiritStone\":20}", "TEST", "stats");

        verify(playerMapper).addRewardStats(42L, 80L, 20L);
        verify(playerMapper, never()).updateById(any(Player.class));
        verify(realtimeEventService).sendPlayerInventoryChanged(42L, RealtimeEventService.RANKING_UPDATED);
    }

    @Test
    void grantAppliesRewardMultiplierToStatsAndRecord() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(playerMapper.addRewardStats(42L, 90L, 23L)).thenReturn(1);

        rewardService.grant(42L, "{\"exp\":80,\"spiritStone\":20}", "EXPLORE", "event", BigDecimal.valueOf(1.125));

        verify(playerMapper).addRewardStats(42L, 90L, 23L);
        verify(rewardRecordMapper).insert(org.mockito.ArgumentMatchers.<RewardRecord>argThat(record ->
                record.getRewardJson().contains("\"exp\":90")
                        && record.getRewardJson().contains("\"spiritStone\":23")
        ));
    }

    private static Stream<Arguments> invalidRewards() {
        return Stream.of(
                Arguments.of("[]", "奖励配置必须是对象"),
                Arguments.of("{\"silver\":1}", "未知奖励字段：silver"),
                Arguments.of("{\"exp\":\"80\"}", "奖励字段 exp 必须是整数"),
                Arguments.of("{\"exp\":1.5}", "奖励字段 exp 必须是整数"),
                Arguments.of("{\"exp\":-1}", "奖励字段 exp 不能为负数"),
                Arguments.of("{\"spiritStone\":\"20\"}", "奖励字段 spiritStone 必须是整数"),
                Arguments.of("{\"items\":{}}", "奖励物品配置必须是数组"),
                Arguments.of("{\"items\":[\"LOW_HEAL_PILL\"]}", "奖励物品配置必须是对象"),
                Arguments.of("{\"items\":[{\"code\":\"LOW_HEAL_PILL\",\"quantity\":\"1\"}]}", "奖励物品数量必须是整数"),
                Arguments.of("{\"items\":[{\"code\":\"LOW_HEAL_PILL\",\"quantity\":0}]}", "奖励物品数量必须大于 0"),
                Arguments.of("{\"items\":[{\"code\":12,\"quantity\":1}]}", "奖励物品 code 必须是文本"),
                Arguments.of("{\"items\":[{\"code\":\"LOW_HEAL_PILL\",\"quantity\":1,\"bind\":true}]}", "未知奖励物品字段：bind")
        );
    }

    private ItemTemplate item(String code, String name) {
        ItemTemplate item = new ItemTemplate();
        item.setId(1L);
        item.setCode(code);
        item.setName(name);
        item.setEnabled(1);
        return item;
    }

    private Player player(Long id) {
        Player player = new Player();
        player.setId(id);
        player.setExp(0L);
        player.setSpiritStone(0L);
        return player;
    }
}
