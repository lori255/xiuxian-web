package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.dto.RewardRecordResponse;
import com.xiuxian.game.inventory.dto.UseItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.entity.PlayerItemUseLog;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemUseLogMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerStatusEffect;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerItemUseLogMapper playerItemUseLogMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final PlayerStatusEffectMapper statusEffectMapper;
    private final ObjectMapper objectMapper;
    private final ItemEffectParser itemEffectParser;
    private final GoalService goalService;

    public InventoryService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerItemMapper playerItemMapper,
            PlayerItemUseLogMapper playerItemUseLogMapper,
            ItemTemplateMapper itemTemplateMapper,
            RewardRecordMapper rewardRecordMapper,
            PlayerStatusEffectMapper statusEffectMapper,
            ObjectMapper objectMapper,
            ItemEffectParser itemEffectParser,
            @Lazy GoalService goalService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerItemUseLogMapper = playerItemUseLogMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.statusEffectMapper = statusEffectMapper;
        this.objectMapper = objectMapper;
        this.itemEffectParser = itemEffectParser;
        this.goalService = goalService;
    }

    public List<InventoryItemResponse> list(Long playerId) {
        playerService.requirePlayer(playerId);
        return playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .gt(PlayerItem::getQuantity, 0))
                .stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(InventoryItemResponse::itemType).thenComparing(InventoryItemResponse::name))
                .toList();
    }

    @Transactional
    public UseItemResponse useItem(Long playerId, Long itemId, int quantity) {
        int useQuantity = Math.max(1, quantity);
        playerService.requireNotInCultivation(playerId);
        PlayerItem playerItem = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, itemId)
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (playerItem == null || playerItem.getQuantity() < useQuantity) {
            throw new BusinessException("物品数量不足");
        }
        ItemTemplate template = itemTemplateMapper.selectById(playerItem.getItemTemplateId());
        if (template == null || !"PILL".equals(template.getItemType())) {
            throw new BusinessException("该物品暂不能使用");
        }

        Player player = playerService.requirePlayer(playerId);
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(template.getRealmRequired())) {
            throw new BusinessException("境界不足，暂不能服用该丹药");
        }
        int decremented = playerItemMapper.decrementQuantity(playerItem.getId(), playerId, useQuantity);
        if (decremented != 1) {
            throw new BusinessException("物品数量不足");
        }
        List<ItemEffectSpec> effects = itemEffectParser.parse(template.getEffectJson());
        List<String> messages = applyEffects(player, template, effects, useQuantity);

        if (shouldAddPillToxin(effects)) {
            addPillToxin(playerId, useQuantity, template);
            messages.add("丹毒累积 " + useQuantity + " 层，24 小时后缓慢消散");
        }
        logItemUse(playerId, template, useQuantity, messages);
        goalService.recordAction(playerId, "USE_PILL", useQuantity, "{\"itemCode\":\"" + template.getCode() + "\"}");

        return new UseItemResponse(playerService.toProfile(playerService.requirePlayer(playerId)), list(playerId), messages);
    }

    public List<RewardRecordResponse> recentRewards(Long playerId) {
        playerService.requirePlayer(playerId);
        Page<RewardRecord> page = rewardRecordMapper.selectPage(
                Page.of(1, 10),
                new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getPlayerId, playerId)
                        .orderByDesc(RewardRecord::getCreatedAt)
        );
        return page.getRecords().stream()
                .map(record -> new RewardRecordResponse(record.getId(), record.getSourceType(), record.getSourceId(), record.getRewardJson(), record.getCreatedAt()))
                .toList();
    }

    public boolean hasUsablePill(Long playerId) {
        return list(playerId).stream().anyMatch(item -> "PILL".equals(item.itemType()) && item.quantity() > 0);
    }

    private List<String> applyEffects(Player player, ItemTemplate template, List<ItemEffectSpec> effects, int quantity) {
        List<String> messages = new ArrayList<>();
        int healHp = 0;
        int restoreMp = 0;
        long exp = 0L;
        for (ItemEffectSpec effect : effects) {
            int value = effect.value() * quantity;
            switch (effect.type()) {
                case HEAL_HP -> {
                    healHp += value;
                    messages.add("恢复气血 " + Math.min(value, Math.max(0, player.getMaxHp() - player.getHp())));
                }
                case RESTORE_MP -> {
                    restoreMp += value;
                    messages.add("恢复灵力 " + Math.min(value, Math.max(0, player.getMaxMp() - player.getMp())));
                }
                case ADD_EXP -> {
                    exp += value;
                    messages.add("获得修为 " + value);
                }
                case CLEAR_PILL_TOXIN -> messages.add(clearPillToxin(player.getId()));
                case REDUCE_PILL_TOXIN -> messages.add(reducePillToxin(player.getId(), value));
            }
        }
        if (healHp > 0 || restoreMp > 0 || exp > 0) {
            int updated = playerMapper.applyItemEffectStats(player.getId(), healHp, restoreMp, exp);
            if (updated != 1) {
                throw new BusinessException("丹药效果保存失败");
            }
        }
        if (messages.isEmpty()) {
            messages.add(template.getName() + " 暂无可触发效果");
        }
        return messages;
    }

    private boolean shouldAddPillToxin(List<ItemEffectSpec> effects) {
        for (ItemEffectSpec effect : effects) {
            if (effect.type() == ItemEffectType.CLEAR_PILL_TOXIN || effect.type() == ItemEffectType.REDUCE_PILL_TOXIN) {
                return false;
            }
        }
        return true;
    }

    private String clearPillToxin(Long playerId) {
        PlayerStatusEffect existing = findPillToxin(playerId);
        if (existing == null) {
            return "丹田清明，当前没有丹毒";
        }
        statusEffectMapper.deleteById(existing.getId());
        return "清除丹毒 " + existing.getStackCount() + " 层";
    }

    private String reducePillToxin(Long playerId, int quantity) {
        PlayerStatusEffect existing = findPillToxin(playerId);
        if (existing == null) {
            return "丹田清明，当前没有丹毒";
        }
        int reduced = Math.max(1, quantity);
        int remaining = Math.max(0, existing.getStackCount() - reduced);
        if (remaining == 0) {
            statusEffectMapper.deleteById(existing.getId());
            return "化解丹毒 " + existing.getStackCount() + " 层";
        }
        statusEffectMapper.update(null, new LambdaUpdateWrapper<PlayerStatusEffect>()
                .eq(PlayerStatusEffect::getId, existing.getId())
                .set(PlayerStatusEffect::getStackCount, remaining)
                .set(PlayerStatusEffect::getEffectValue, remaining));
        return "化解丹毒 " + reduced + " 层，剩余 " + remaining + " 层";
    }

    private PlayerStatusEffect findPillToxin(Long playerId) {
        return statusEffectMapper.selectOne(new LambdaQueryWrapper<PlayerStatusEffect>()
                .eq(PlayerStatusEffect::getPlayerId, playerId)
                .eq(PlayerStatusEffect::getEffectCode, "PILL_TOXIN")
                .and(wrapper -> wrapper.isNull(PlayerStatusEffect::getExpiresAt)
                        .or()
                        .gt(PlayerStatusEffect::getExpiresAt, LocalDateTime.now())));
    }

    private void addPillToxin(Long playerId, int quantity, ItemTemplate template) {
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);
        int updated = statusEffectMapper.upsertStatusEffect(
                IdWorker.getId(),
                playerId,
                "PILL_TOXIN",
                "丹毒",
                "DEBUFF",
                quantity,
                quantity,
                "ITEM",
                template.getCode(),
                expiresAt
        );
        if (updated < 1) {
            throw new BusinessException("丹毒状态保存失败");
        }
    }

    private void logItemUse(Long playerId, ItemTemplate template, int quantity, List<String> messages) {
        try {
            PlayerItemUseLog log = new PlayerItemUseLog();
            log.setId(IdWorker.getId());
            log.setPlayerId(playerId);
            log.setItemTemplateId(template.getId());
            log.setQuantity(quantity);
            log.setEffectResultJson(objectMapper.writeValueAsString(messages));
            playerItemUseLogMapper.insert(log);
        } catch (Exception exception) {
            throw new BusinessException("物品使用记录保存失败");
        }
    }

    private InventoryItemResponse toResponse(PlayerItem playerItem) {
        ItemTemplate template = itemTemplateMapper.selectById(playerItem.getItemTemplateId());
        if (template == null) {
            return new InventoryItemResponse(playerItem.getId(), playerItem.getItemTemplateId(), "UNKNOWN", "未知物品", "UNKNOWN", "COMMON", "QI_REFINING", "", "", "{}", playerItem.getQuantity());
        }
        return new InventoryItemResponse(
                playerItem.getId(),
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                template.getSourceText(),
                template.getDescription(),
                template.getEffectJson(),
                playerItem.getQuantity()
        );
    }
}
