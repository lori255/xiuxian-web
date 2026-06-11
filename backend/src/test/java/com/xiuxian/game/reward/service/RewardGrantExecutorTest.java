package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.entity.RewardRecordTarget;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordTargetMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RewardGrantExecutorTest {

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private RewardRecordMapper rewardRecordMapper;
    private RewardRecordTargetMapper rewardRecordTargetMapper;
    private RankingService rankingService;
    private RealtimeEventService realtimeEventService;
    private RewardGrantExecutor executor;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        rewardRecordMapper = mock(RewardRecordMapper.class);
        rewardRecordTargetMapper = mock(RewardRecordTargetMapper.class);
        rankingService = mock(RankingService.class);
        realtimeEventService = mock(RealtimeEventService.class);
        executor = new RewardGrantExecutor(
                playerService,
                playerMapper,
                itemTemplateMapper,
                playerItemMapper,
                rewardRecordMapper,
                rewardRecordTargetMapper,
                objectMapper,
                rankingService,
                realtimeEventService
        );
    }

    @Test
    void grantsItemRewardToInventory() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(itemTemplateMapper.selectOne(any())).thenReturn(item(6101L, "IRONWOOD_SWORD", "铁木剑"));
        when(playerItemMapper.upsertQuantity(anyLong(), eq(42L), eq(6101L), eq(2), eq("BOUND"))).thenReturn(1);
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenReturn(1);

        RewardSummary summary = executor.grant(command(List.of(
                target("ITEM", 6101L, "IRONWOOD_SWORD", 2, "BOUND")
        )));

        verify(playerItemMapper).upsertQuantity(anyLong(), eq(42L), eq(6101L), eq(2), eq("BOUND"));
        assertThat(summary.items()).containsExactly("铁木剑 x2");
        assertThat(summary.messages()).containsExactly("获得物品 铁木剑 x2");
    }

    @Test
    void grantsSpiritStoneCurrencyReward() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(playerMapper.addRewardStats(42L, 0L, 30L)).thenReturn(1);
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenReturn(1);

        RewardSummary summary = executor.grant(command(List.of(
                target("CURRENCY", null, "SPIRIT_STONE", 30, null)
        )));

        verify(playerMapper).addRewardStats(42L, 0L, 30L);
        assertThat(summary.spiritStone()).isEqualTo(30L);
        assertThat(summary.messages()).containsExactly("获得灵石 30");
    }

    @Test
    void grantsExpStatReward() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(playerMapper.addRewardStats(42L, 90L, 0L)).thenReturn(1);
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenReturn(1);

        RewardSummary summary = executor.grant(command(List.of(
                target("STAT", null, "EXP", 90, null)
        )));

        verify(playerMapper).addRewardStats(42L, 90L, 0L);
        assertThat(summary.exp()).isEqualTo(90L);
        assertThat(summary.messages()).containsExactly("获得修为 90");
    }

    @Test
    void mergesExpAndSpiritStoneIntoOneStatsUpdate() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(playerMapper.addRewardStats(42L, 90L, 30L)).thenReturn(1);
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenReturn(1);

        RewardSummary summary = executor.grant(command(List.of(
                target("STAT", null, "EXP", 90, null),
                target("CURRENCY", null, "SPIRIT_STONE", 30, null)
        )));

        verify(playerMapper).addRewardStats(42L, 90L, 30L);
        assertThat(summary.exp()).isEqualTo(90L);
        assertThat(summary.spiritStone()).isEqualTo(30L);
        assertThat(summary.messages()).containsExactly("获得修为 90", "获得灵石 30");
    }

    @Test
    void mergesItemAndCurrencyIntoOneRewardSummaryAndOneRecord() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(itemTemplateMapper.selectOne(any())).thenReturn(item(6101L, "IRONWOOD_SWORD", "铁木剑"));
        when(playerItemMapper.upsertQuantity(anyLong(), eq(42L), eq(6101L), eq(1), eq("BOUND"))).thenReturn(1);
        when(playerMapper.addRewardStats(42L, 0L, 30L)).thenReturn(1);
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenReturn(1);

        RewardSummary summary = executor.grant(command(List.of(
                target("ITEM", 6101L, "IRONWOOD_SWORD", 1, null),
                target("CURRENCY", null, "SPIRIT_STONE", 30, null)
        )));

        assertThat(summary.items()).containsExactly("铁木剑 x1");
        assertThat(summary.spiritStone()).isEqualTo(30L);
        assertThat(summary.messages()).containsExactly("获得灵石 30", "获得物品 铁木剑 x1");
        verify(rewardRecordMapper).insert(any(RewardRecord.class));
    }

    @Test
    void writesRewardRecordWithSourceMetadata() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(itemTemplateMapper.selectOne(any())).thenReturn(item(6101L, "IRONWOOD_SWORD", "铁木剑"));
        when(playerItemMapper.upsertQuantity(anyLong(), eq(42L), eq(6101L), eq(1), eq("BOUND"))).thenReturn(1);
        when(playerMapper.addRewardStats(42L, 90L, 30L)).thenReturn(1);
        AtomicReference<RewardRecord> recordRef = new AtomicReference<>();
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenAnswer(invocation -> {
            recordRef.set(invocation.getArgument(0));
            return 1;
        });

        executor.grant(command(List.of(
                target("STAT", null, "EXP", 90, null),
                target("ITEM", 6101L, "IRONWOOD_SWORD", 1, "BOUND"),
                target("CURRENCY", null, "SPIRIT_STONE", 30, null)
        )));

        RewardRecord record = recordRef.get();
        assertThat(record.getPlayerId()).isEqualTo(42L);
        assertThat(record.getSourceType()).isEqualTo("DROP_RULE_PREVIEW_TEST");
        assertThat(record.getSourceId()).isEqualTo("npc:3001");
        assertThat(record.getCreatedAt()).isNotNull();
    }

    @Test
    void writesStructuredRewardRecordTargetsForItemCurrencyAndStat() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));
        when(itemTemplateMapper.selectOne(any())).thenReturn(item(6101L, "IRONWOOD_SWORD", "铁木剑"));
        when(playerItemMapper.upsertQuantity(anyLong(), eq(42L), eq(6101L), eq(1), eq("BOUND"))).thenReturn(1);
        when(playerMapper.addRewardStats(42L, 90L, 30L)).thenReturn(1);
        AtomicReference<RewardRecord> recordRef = new AtomicReference<>();
        when(rewardRecordMapper.insert(any(RewardRecord.class))).thenAnswer(invocation -> {
            recordRef.set(invocation.getArgument(0));
            return 1;
        });
        when(rewardRecordTargetMapper.insert(any(RewardRecordTarget.class))).thenReturn(1);

        executor.grant(command(List.of(
                target("STAT", null, "EXP", 90, null),
                target("ITEM", 6101L, "IRONWOOD_SWORD", 1, "BOUND"),
                target("CURRENCY", null, "SPIRIT_STONE", 30, null)
        )));

        ArgumentCaptor<RewardRecordTarget> targetCaptor = ArgumentCaptor.forClass(RewardRecordTarget.class);
        verify(rewardRecordTargetMapper, org.mockito.Mockito.times(3)).insert(targetCaptor.capture());
        assertThat(targetCaptor.getAllValues())
                .extracting(
                        RewardRecordTarget::getRewardRecordId,
                        RewardRecordTarget::getPlayerId,
                        RewardRecordTarget::getTargetType,
                        RewardRecordTarget::getTargetId,
                        RewardRecordTarget::getTargetCode,
                        RewardRecordTarget::getQuantity,
                        RewardRecordTarget::getBindType
                )
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(recordRef.get().getId(), 42L, "STAT", null, "EXP", 90, null),
                        org.assertj.core.groups.Tuple.tuple(recordRef.get().getId(), 42L, "ITEM", 6101L, "IRONWOOD_SWORD", 1, "BOUND"),
                        org.assertj.core.groups.Tuple.tuple(recordRef.get().getId(), 42L, "CURRENCY", null, "SPIRIT_STONE", 30, null)
                );
        RewardRecordTarget itemTarget = targetCaptor.getAllValues().get(1);
        assertThat(itemTarget.getSourceRuleId()).isEqualTo(6300000000000000001L);
        assertThat(itemTarget.getSourceRuleItemId()).isEqualTo(6310000000000000003L);
        assertThat(itemTarget.getSourceDropMode()).isEqualTo("INDEPENDENT");
        assertThat(itemTarget.getDropOwnerType()).isEqualTo("NPC");
        assertThat(itemTarget.getDropOwnerId()).isEqualTo(3001L);
        assertThat(itemTarget.getDropOwnerCode()).isEqualTo("WILD_WOLF_DEMON");
        assertThat(itemTarget.getCreatedAt()).isNotNull();
    }

    @Test
    void skipsUnknownTargetType() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));

        RewardSummary summary = executor.grant(command(List.of(
                target("RESOURCE", null, "WOOD", 1, null)
        )));

        assertThat(summary.items()).isEmpty();
        assertThat(summary.messages()).isEmpty();
        verify(playerItemMapper, never()).upsertQuantity(anyLong(), anyLong(), anyLong(), any(Integer.class), any());
        verify(playerMapper, never()).addRewardStats(anyLong(), anyLong(), anyLong());
        verify(rewardRecordMapper, never()).insert(any(RewardRecord.class));
        verify(rewardRecordTargetMapper, never()).insert(any(RewardRecordTarget.class));
    }

    @Test
    void skipsUnknownCurrencyCode() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));

        RewardSummary summary = executor.grant(command(List.of(
                target("CURRENCY", null, "GOLD_COIN", 1, null)
        )));

        assertThat(summary.messages()).isEmpty();
        verify(playerMapper, never()).addRewardStats(anyLong(), anyLong(), anyLong());
        verify(rewardRecordMapper, never()).insert(any(RewardRecord.class));
        verify(rewardRecordTargetMapper, never()).insert(any(RewardRecordTarget.class));
    }

    @Test
    void skipsUnknownStatCode() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));

        RewardSummary summary = executor.grant(command(List.of(
                target("STAT", null, "MERIT", 1, null)
        )));

        assertThat(summary.messages()).isEmpty();
        verify(playerMapper, never()).addRewardStats(anyLong(), anyLong(), anyLong());
        verify(rewardRecordMapper, never()).insert(any(RewardRecord.class));
        verify(rewardRecordTargetMapper, never()).insert(any(RewardRecordTarget.class));
    }

    @Test
    void skipsNonPositiveQuantity() {
        when(playerService.requirePlayer(42L)).thenReturn(player(42L));

        RewardSummary summary = executor.grant(command(List.of(
                target("ITEM", 6101L, "IRONWOOD_SWORD", 0, null),
                target("CURRENCY", null, "SPIRIT_STONE", -1, null)
        )));

        assertThat(summary.messages()).isEmpty();
        verify(playerItemMapper, never()).upsertQuantity(anyLong(), anyLong(), anyLong(), any(Integer.class), any());
        verify(playerMapper, never()).addRewardStats(anyLong(), anyLong(), anyLong());
        verify(rewardRecordMapper, never()).insert(any(RewardRecord.class));
        verify(rewardRecordTargetMapper, never()).insert(any(RewardRecordTarget.class));
    }

    @Test
    void emptyTargetsReturnEmptySummaryAndDoNotWriteRecord() {
        RewardSummary summary = executor.grant(command(List.of()));

        assertThat(summary.exp()).isZero();
        assertThat(summary.spiritStone()).isZero();
        assertThat(summary.items()).isEmpty();
        assertThat(summary.messages()).isEmpty();
        verify(rewardRecordMapper, never()).insert(any(RewardRecord.class));
        verify(rewardRecordTargetMapper, never()).insert(any(RewardRecordTarget.class));
        verify(realtimeEventService, never()).sendPlayerInventoryChanged(anyLong(), any());
        verify(rankingService, never()).evictAll();
    }

    private RewardGrantCommand command(List<RewardGrantTargetCommand> targets) {
        return new RewardGrantCommand(42L, "DROP_RULE_PREVIEW_TEST", "npc:3001", "test grant", targets);
    }

    private RewardGrantTargetCommand target(String targetType, Long targetId, String targetCode, Integer quantity, String bindType) {
        return new RewardGrantTargetCommand(
                "NPC",
                3001L,
                "WILD_WOLF_DEMON",
                targetType,
                targetId,
                targetCode,
                quantity,
                bindType,
                6300000000000000001L,
                6310000000000000003L,
                "INDEPENDENT"
        );
    }

    private ItemTemplate item(Long id, String code, String name) {
        ItemTemplate item = new ItemTemplate();
        item.setId(id);
        item.setCode(code);
        item.setName(name);
        item.setEnabled(1);
        return item;
    }

    private Player player(Long id) {
        Player player = new Player();
        player.setId(id);
        return player;
    }
}
