package com.xiuxian.game.auction.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.auction.entity.AuctionBidLog;
import com.xiuxian.game.auction.entity.AuctionLot;
import com.xiuxian.game.auction.entity.AuctionPoolItem;
import com.xiuxian.game.auction.mapper.AuctionBidLogMapper;
import com.xiuxian.game.auction.mapper.AuctionLotMapper;
import com.xiuxian.game.auction.mapper.AuctionPoolItemMapper;
import com.xiuxian.game.auction.service.dto.AuctionLotView;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.world.service.WorldService;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 拍卖行：每周一次的全服英式拍卖，第二大灵石回收器。
 *
 * <p>规则（见 docs/superpowers/specs/2026-06-12-phase5-seasonal-ops-design.md）：</p>
 * <ul>
 *   <li>每周从拍品池按权重抽 {@code auction.weekly_lot_count} 件，开拍 {@code auction.preview_hours} 小时；</li>
 *   <li>出价 ≥ 当前价 ×(1+{@code auction.bid_step_percent}%)（向上取整），出价即冻结灵石、被超价立即退回；</li>
 *   <li>防狙击：截拍前 {@code auction.anti_snipe_minutes} 分钟内有出价则顺延，最长累计 {@code auction.anti_snipe_cap_minutes}；</li>
 *   <li>截拍：成交灵石销毁（回收），物品发给领先者；流拍回池；竞价/截拍广播聊天 + 世界纪事。</li>
 * </ul>
 *
 * <p>本期为懒触发版：调用 current/bid 时按需开本与结算到期 lot（无独立定时器）。出价加每件 Redis 锁。</p>
 */
@Service
public class AuctionService {

    private final AuctionLotMapper lotMapper;
    private final AuctionBidLogMapper bidLogMapper;
    private final AuctionPoolItemMapper poolMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final GameConfigService gameConfigService;
    private final ChatService chatService;
    private final WorldService worldService;
    private final StringRedisTemplate redisTemplate;

    public AuctionService(
            AuctionLotMapper lotMapper,
            AuctionBidLogMapper bidLogMapper,
            AuctionPoolItemMapper poolMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            GameConfigService gameConfigService,
            ChatService chatService,
            WorldService worldService,
            StringRedisTemplate redisTemplate
    ) {
        this.lotMapper = lotMapper;
        this.bidLogMapper = bidLogMapper;
        this.poolMapper = poolMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.gameConfigService = gameConfigService;
        this.chatService = chatService;
        this.worldService = worldService;
        this.redisTemplate = redisTemplate;
    }

    // ===== 查询当前拍卖会 =====

    @Transactional
    public List<AuctionLotView> current(Long playerId) {
        playerService.requirePlayer(playerId);
        ensureWeeklyLots();
        settleExpiredLots();
        List<AuctionLot> lots = lotMapper.selectList(new LambdaQueryWrapper<AuctionLot>()
                .eq(AuctionLot::getWeekKey, currentWeekKey())
                .orderByAsc(AuctionLot::getEndsAt));
        List<AuctionLotView> views = new ArrayList<>();
        for (AuctionLot lot : lots) {
            views.add(toView(lot, playerId));
        }
        return views;
    }

    // ===== 出价 =====

    @Transactional
    public AuctionLotView bid(Long playerId, Long lotId, int amount) {
        Player player = playerService.requirePlayer(playerId);
        if (lotId == null) {
            throw new BusinessException("缺少拍品");
        }
        String lockKey = "auction:bid:" + lotId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException("出价处理中，请稍候再试");
        }
        try {
            settleExpiredLots();
            AuctionLot lot = lotMapper.selectById(lotId);
            if (lot == null || !"BIDDING".equals(lot.getStatus())) {
                throw new BusinessException("该拍品已不可竞价");
            }
            if (LocalDateTime.now().isAfter(lot.getEndsAt())) {
                throw new BusinessException("该拍品已截拍");
            }
            int minBid = minNextBid(lot);
            if (amount < minBid) {
                throw new BusinessException("出价需不低于 " + minBid + " 灵石");
            }
            if (playerId.equals(lot.getCurrentBidderId())) {
                throw new BusinessException("你已是当前领先者，无需追加");
            }
            // 冻结新出价者灵石。
            int spent = playerMapper.spendSpiritStone(playerId, amount);
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法出价");
            }
            // 退回前一领先者的冻结灵石。
            if (lot.getCurrentBidderId() != null && lot.getCurrentBid() != null) {
                playerMapper.addRewardStats(lot.getCurrentBidderId(), 0L, lot.getCurrentBid());
            }
            lot.setCurrentBid(amount);
            lot.setCurrentBidderId(playerId);

            // 防狙击顺延。
            int snipeMin = Math.max(0, gameConfigService.intValue("auction.anti_snipe_minutes", 5));
            int capMin = Math.max(0, gameConfigService.intValue("auction.anti_snipe_cap_minutes", 30));
            LocalDateTime now = LocalDateTime.now();
            if (snipeMin > 0 && Duration.between(now, lot.getEndsAt()).toMinutes() < snipeMin) {
                LocalDateTime extended = lot.getEndsAt().plusMinutes(snipeMin);
                // 顺延上限：以本周开拍 preview_hours + cap 为硬上限。
                LocalDateTime hardCap = lot.getPreviewAt().plusHours(
                        gameConfigService.intValue("auction.preview_hours", 48)).plusMinutes(capMin);
                if (extended.isAfter(hardCap)) {
                    extended = hardCap;
                }
                lot.setEndsAt(extended);
            }
            lotMapper.updateById(lot);

            AuctionBidLog log = new AuctionBidLog();
            log.setId(IdWorker.getId());
            log.setLotId(lotId);
            log.setPlayerId(playerId);
            log.setBidAmount(amount);
            log.setCreatedAt(now);
            bidLogMapper.insert(log);

            ItemTemplate item = itemTemplateMapper.selectById(lot.getItemTemplateId());
            String itemName = item == null ? "拍品" : item.getName();
            chatService.broadcastSystem("【拍卖行】" + player.getNickname() + " 以 " + amount
                    + " 灵石竞得领先《" + itemName + " ×" + lot.getQuantity() + "》！");
            return toView(lot, playerId);
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    // ===== 开本与结算 =====

    /** 懒触发：本周尚无拍品则从拍品池抽取开本。 */
    private void ensureWeeklyLots() {
        String weekKey = currentWeekKey();
        Long existing = lotMapper.selectCount(new LambdaQueryWrapper<AuctionLot>()
                .eq(AuctionLot::getWeekKey, weekKey));
        if (existing != null && existing > 0) {
            return;
        }
        List<AuctionPoolItem> pool = poolMapper.selectList(new LambdaQueryWrapper<AuctionPoolItem>()
                .eq(AuctionPoolItem::getEnabled, 1));
        if (pool.isEmpty()) {
            return;
        }
        int count = Math.max(1, gameConfigService.intValue("auction.weekly_lot_count", 4));
        int previewHours = Math.max(1, gameConfigService.intValue("auction.preview_hours", 48));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endsAt = now.plusHours(previewHours);
        List<AuctionPoolItem> picks = weightedSample(pool, count);
        for (AuctionPoolItem p : picks) {
            AuctionLot lot = new AuctionLot();
            lot.setId(IdWorker.getId());
            lot.setWeekKey(weekKey);
            lot.setItemTemplateId(p.getItemTemplateId());
            lot.setQuantity(Math.max(1, p.getQuantity()));
            lot.setStartPrice(Math.max(1, p.getStartPrice()));
            lot.setCurrentBid(null);
            lot.setCurrentBidderId(null);
            lot.setPreviewAt(now);
            lot.setEndsAt(endsAt);
            lot.setStatus("BIDDING");
            lotMapper.insert(lot);
        }
        chatService.broadcastSystem("【拍卖行】本周拍卖会已开启，" + picks.size() + " 件珍品上架，"
                + previewHours + " 时辰后截拍，价高者得！");
    }

    /** 结算所有已到期仍在竞价的 lot。 */
    @Transactional
    public void settleExpiredLots() {
        List<AuctionLot> due = lotMapper.selectList(new LambdaQueryWrapper<AuctionLot>()
                .eq(AuctionLot::getStatus, "BIDDING")
                .le(AuctionLot::getEndsAt, LocalDateTime.now()));
        for (AuctionLot lot : due) {
            settle(lot);
        }
    }

    private void settle(AuctionLot lot) {
        AuctionLot fresh = lotMapper.selectById(lot.getId());
        if (fresh == null || !"BIDDING".equals(fresh.getStatus())) {
            return;
        }
        ItemTemplate item = itemTemplateMapper.selectById(fresh.getItemTemplateId());
        String itemName = item == null ? "拍品" : item.getName();
        if (fresh.getCurrentBidderId() != null && fresh.getCurrentBid() != null) {
            // 成交：物品发给领先者；冻结的灵石销毁（回收，不退）。
            // 先用 CAS 更新状态，仅成功者发放奖励，防止并发重复发奖。
            LocalDateTime settledAt = LocalDateTime.now();
            int updated = lotMapper.markSettledIfBidding(fresh.getId(), settledAt);
            if (updated != 1) {
                // 已被其他事务结算，跳过。
                return;
            }
            // CAS 成功，本事务独占发奖权。
            if (item != null) {
                playerItemMapper.upsertQuantity(IdWorker.getId(), fresh.getCurrentBidderId(),
                        item.getId(), Math.max(1, fresh.getQuantity()), "BOUND");
            }
            Player winner = playerMapper.selectById(fresh.getCurrentBidderId());
            String nickname = winner == null ? "一位修士" : winner.getNickname();
            chatService.broadcastSystem("【拍卖落槌】" + nickname + " 以 " + fresh.getCurrentBid()
                    + " 灵石竞得《" + itemName + " ×" + fresh.getQuantity() + "》！");
            safeChronicle(fresh.getCurrentBidderId(), "AUCTION_WON", "拍卖落槌",
                    nickname + " 以 " + fresh.getCurrentBid() + " 灵石竞得 " + itemName + " ×" + fresh.getQuantity());
        } else {
            // 流拍：回池下周重抽。
            fresh.setStatus("PASSED");
            fresh.setSettledAt(LocalDateTime.now());
            lotMapper.updateById(fresh);
        }
    }

    // ===== 辅助 =====

    private int minNextBid(AuctionLot lot) {
        if (lot.getCurrentBid() == null) {
            return lot.getStartPrice();
        }
        int stepPercent = Math.max(0, gameConfigService.intValue("auction.bid_step_percent", 5));
        return (int) Math.ceil(lot.getCurrentBid() * (100 + stepPercent) / 100.0);
    }

    private AuctionLotView toView(AuctionLot lot, Long viewerId) {
        ItemTemplate item = itemTemplateMapper.selectById(lot.getItemTemplateId());
        return new AuctionLotView(
                lot.getId(),
                item == null ? "未知拍品" : item.getName(),
                item == null ? null : item.getRarity(),
                lot.getQuantity(),
                lot.getStartPrice(),
                lot.getCurrentBid(),
                lot.getCurrentBidderId(),
                bidderNickname(lot.getCurrentBidderId()),
                viewerId != null && viewerId.equals(lot.getCurrentBidderId()),
                minNextBid(lot),
                lot.getEndsAt(),
                lot.getStatus());
    }

    private String bidderNickname(Long bidderId) {
        if (bidderId == null) {
            return null;
        }
        Player p = playerMapper.selectById(bidderId);
        return p == null ? "未知修士" : p.getNickname();
    }

    private List<AuctionPoolItem> weightedSample(List<AuctionPoolItem> pool, int count) {
        List<AuctionPoolItem> remaining = new ArrayList<>(pool);
        List<AuctionPoolItem> picks = new ArrayList<>();
        for (int i = 0; i < count && !remaining.isEmpty(); i++) {
            int total = remaining.stream().mapToInt(p -> Math.max(1, p.getWeight() == null ? 1 : p.getWeight())).sum();
            int r = ThreadLocalRandom.current().nextInt(Math.max(1, total));
            int acc = 0;
            AuctionPoolItem chosen = remaining.get(remaining.size() - 1);
            for (AuctionPoolItem p : remaining) {
                acc += Math.max(1, p.getWeight() == null ? 1 : p.getWeight());
                if (r < acc) {
                    chosen = p;
                    break;
                }
            }
            picks.add(chosen);
            remaining.remove(chosen);
        }
        return picks;
    }

    private void safeChronicle(Long playerId, String type, String title, String content) {
        try {
            worldService.recordChronicle(playerId, type, title, content, "{}");
        } catch (Exception ignored) {
            // 纪事失败不阻断结算
        }
    }

    /** 拍卖按 UTC ISO 周（周一起）。 */
    private String currentWeekKey() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        WeekFields fields = WeekFields.of(Locale.UK);
        int year = today.get(fields.weekBasedYear());
        int week = today.get(fields.weekOfWeekBasedYear());
        return "%04d-W%02d".formatted(year, week);
    }
}
