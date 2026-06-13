package com.xiuxian.game.reward.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.entity.RewardRecordTarget;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordTargetMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RewardGrantExecutor {

    private static final Logger log = LoggerFactory.getLogger(RewardGrantExecutor.class);
    private static final String TARGET_TYPE_ITEM = "ITEM";
    private static final String TARGET_TYPE_CURRENCY = "CURRENCY";
    private static final String TARGET_TYPE_STAT = "STAT";
    private static final String CURRENCY_SPIRIT_STONE = "SPIRIT_STONE";
    private static final String STAT_EXP = "EXP";
    private static final String DEFAULT_BIND_TYPE = "BOUND";

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final RewardRecordTargetMapper rewardRecordTargetMapper;
    private final ObjectMapper objectMapper;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;
    // 万物志埋点：可空字段注入，避免改 RewardGrantExecutor 构造器签名（及其测试桩）。
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.xiuxian.game.spiritcodex.service.SpiritCodexService spiritCodexService;

    public RewardGrantExecutor(
            PlayerService playerService,
            PlayerMapper playerMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            RewardRecordMapper rewardRecordMapper,
            RewardRecordTargetMapper rewardRecordTargetMapper,
            ObjectMapper objectMapper,
            RankingService rankingService,
            RealtimeEventService realtimeEventService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.rewardRecordTargetMapper = rewardRecordTargetMapper;
        this.objectMapper = objectMapper;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
    }

    @Transactional
    public RewardSummary grant(RewardGrantCommand command) {
        if (command == null) {
            return emptySummary();
        }
        if (command.targets().isEmpty()) {
            return emptySummary();
        }
        if (command.playerId() == null) {
            throw new BusinessException("奖励接收玩家不能为空");
        }
        playerService.requirePlayer(command.playerId());

        List<String> itemMessages = new ArrayList<>();
        List<String> messages = new ArrayList<>();
        List<GrantedItem> grantedItems = new ArrayList<>();
        List<GrantedCurrency> grantedCurrencies = new ArrayList<>();
        List<GrantedStat> grantedStats = new ArrayList<>();
        long exp = 0L;
        long spiritStone = 0L;

        for (RewardGrantTargetCommand target : command.targets()) {
            if (!validTarget(target)) {
                continue;
            }
            String targetType = normalize(target.targetType());
            if (TARGET_TYPE_ITEM.equals(targetType)) {
                GrantedItem granted = grantItem(command.playerId(), target);
                if (granted != null) {
                    grantedItems.add(granted);
                    itemMessages.add(granted.itemName() + " x" + granted.quantity());
                    messages.add("获得物品 " + granted.itemName() + " x" + granted.quantity());
                }
            } else if (TARGET_TYPE_CURRENCY.equals(targetType)) {
                if (CURRENCY_SPIRIT_STONE.equals(normalize(target.targetCode()))) {
                    spiritStone += target.quantity();
                    grantedCurrencies.add(new GrantedCurrency(target.targetCode(), target.quantity(), target));
                } else {
                    log.warn("Skipping unsupported reward currency: targetCode={}", target.targetCode());
                }
            } else if (TARGET_TYPE_STAT.equals(targetType)) {
                if (STAT_EXP.equals(normalize(target.targetCode()))) {
                    exp += target.quantity();
                    grantedStats.add(new GrantedStat(STAT_EXP, target.quantity(), target));
                } else {
                    log.warn("Skipping unsupported reward stat: targetCode={}", target.targetCode());
                }
            } else {
                log.warn("Skipping unsupported reward target type: targetType={}, targetCode={}", target.targetType(), target.targetCode());
            }
        }

        if (exp > 0 || spiritStone > 0) {
            int updated = playerMapper.addRewardStats(command.playerId(), exp, spiritStone);
            if (updated != 1) {
                throw new BusinessException("玩家数值奖励发放失败");
            }
            int insertIndex = 0;
            if (exp > 0) {
                messages.add(insertIndex++, "获得修为 " + exp);
            }
            if (spiritStone > 0) {
                messages.add(insertIndex, "获得灵石 " + spiritStone);
            }
        }

        if (exp <= 0 && spiritStone <= 0 && grantedItems.isEmpty()) {
            return emptySummary();
        }

        RewardRecord record = insertRewardRecord(command);
        insertRewardRecordTargets(record, command.playerId(), grantedItems, grantedCurrencies, grantedStats);
        rankingService.evictAll();
        realtimeEventService.sendPlayerInventoryChanged(command.playerId(), RealtimeEventService.RANKING_UPDATED);
        return new RewardSummary(exp, spiritStone, List.copyOf(itemMessages), List.copyOf(messages));
    }

    private GrantedItem grantItem(Long playerId, RewardGrantTargetCommand target) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, target.targetCode())
                .eq(ItemTemplate::getEnabled, 1));
        if (template == null) {
            log.warn("Skipping unknown reward item: targetCode={}", target.targetCode());
            return null;
        }
        String bindType = target.bindType() == null || target.bindType().isBlank() ? DEFAULT_BIND_TYPE : target.bindType();
        int updated = playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), target.quantity(), bindType);
        if (updated < 1) {
            throw new BusinessException("奖励物品发放失败");
        }
        // 万物志埋点：首次获得物品解锁该物品图鉴条目（幂等，已解锁忽略）。
        if (spiritCodexService != null) {
            spiritCodexService.unlock(playerId, "ITEM", template.getCode());
        }
        return new GrantedItem(template.getCode(), template.getId(), template.getName(), target.quantity(), bindType, target);
    }

    private boolean validTarget(RewardGrantTargetCommand target) {
        if (target == null) {
            log.warn("Skipping null reward target");
            return false;
        }
        if (target.quantity() == null || target.quantity() <= 0) {
            log.warn("Skipping reward target with invalid quantity: targetType={}, targetCode={}, quantity={}",
                    target.targetType(), target.targetCode(), target.quantity());
            return false;
        }
        if (target.targetCode() == null || target.targetCode().isBlank()) {
            log.warn("Skipping reward target with blank targetCode: targetType={}, sourceRuleId={}, sourceRuleItemId={}",
                    target.targetType(), target.sourceRuleId(), target.sourceRuleItemId());
            return false;
        }
        return true;
    }

    private RewardRecord insertRewardRecord(RewardGrantCommand command) {
        RewardRecord record = new RewardRecord();
        record.setId(IdWorker.getId());
        record.setPlayerId(command.playerId());
        record.setSourceType(command.sourceType());
        record.setSourceId(command.sourceId());
        record.setCreatedAt(LocalDateTime.now());
        rewardRecordMapper.insert(record);
        return record;
    }

    private void insertRewardRecordTargets(
            RewardRecord record,
            Long playerId,
            List<GrantedItem> items,
            List<GrantedCurrency> currencies,
            List<GrantedStat> stats
    ) {
        LocalDateTime now = LocalDateTime.now();
        for (GrantedStat stat : stats) {
            rewardRecordTargetMapper.insert(toTarget(record, playerId, TARGET_TYPE_STAT, null, stat.code(), stat.quantity(), null, stat.source(), now));
        }
        for (GrantedItem item : items) {
            rewardRecordTargetMapper.insert(toTarget(record, playerId, TARGET_TYPE_ITEM, item.targetId(), item.itemCode(), item.quantity(), item.bindType(), item.source(), now));
        }
        for (GrantedCurrency currency : currencies) {
            rewardRecordTargetMapper.insert(toTarget(record, playerId, TARGET_TYPE_CURRENCY, null, currency.code(), currency.quantity(), null, currency.source(), now));
        }
    }

    private RewardRecordTarget toTarget(
            RewardRecord record,
            Long playerId,
            String targetType,
            Long targetId,
            String targetCode,
            Integer quantity,
            String bindType,
            RewardGrantTargetCommand source,
            LocalDateTime createdAt
    ) {
        RewardRecordTarget target = new RewardRecordTarget();
        target.setId(IdWorker.getId());
        target.setRewardRecordId(record.getId());
        target.setPlayerId(playerId);
        target.setTargetType(targetType);
        target.setTargetId(targetId);
        target.setTargetCode(targetCode);
        target.setQuantity(quantity);
        target.setBindType(bindType);
        target.setSourceRuleId(source.sourceRuleId());
        target.setSourceRuleItemId(source.sourceRuleItemId());
        target.setSourceDropMode(source.sourceDropMode());
        target.setDropOwnerType(source.dropOwnerType());
        target.setDropOwnerId(source.dropOwnerId());
        target.setDropOwnerCode(source.dropOwnerCode());
        target.setCreatedAt(createdAt);
        return target;
    }

    private RewardSummary emptySummary() {
        return new RewardSummary(0L, 0L, List.of(), List.of());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private record GrantedItem(
            String itemCode,
            Long targetId,
            String itemName,
            Integer quantity,
            String bindType,
            RewardGrantTargetCommand source
    ) {
    }

    private record GrantedCurrency(
            String code,
            Integer quantity,
            RewardGrantTargetCommand source
    ) {
    }

    private record GrantedStat(
            String code,
            Integer quantity,
            RewardGrantTargetCommand source
    ) {
    }
}
