package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RewardService {

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final ObjectMapper objectMapper;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;

    public RewardService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            RewardRecordMapper rewardRecordMapper,
            ObjectMapper objectMapper,
            RankingService rankingService,
            RealtimeEventService realtimeEventService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.objectMapper = objectMapper;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
    }

    @Transactional
    public RewardSummary grant(Long playerId, String rewardJson, String sourceType, String sourceId) {
        return grant(playerId, rewardJson, sourceType, sourceId, BigDecimal.ONE);
    }

    @Transactional
    public RewardSummary grant(Long playerId, String rewardJson, String sourceType, String sourceId, BigDecimal rewardMultiplier) {
        RewardSpec reward = applyMultiplier(parseRewardSpec(rewardJson), rewardMultiplier);
        playerService.requirePlayer(playerId);
        List<String> itemMessages = new ArrayList<>();
        List<String> messages = new ArrayList<>();

        if (reward.exp() != 0) {
            messages.add("获得修为 " + reward.exp());
        }
        if (reward.spiritStone() != 0) {
            messages.add("获得灵石 " + reward.spiritStone());
        }
        if (reward.exp() != 0 || reward.spiritStone() != 0) {
            int updated = playerMapper.addRewardStats(playerId, reward.exp(), reward.spiritStone());
            if (updated != 1) {
                throw new BusinessException("玩家奖励发放失败");
            }
        }

        for (RewardItemSpec item : reward.items()) {
            ItemTemplate template = requireRewardItem(item.code());
            addItem(playerId, template, item.quantity());
            String message = template.getName() + " x" + item.quantity();
            itemMessages.add(message);
            messages.add("获得物品 " + message);
        }

        RewardRecord record = new RewardRecord();
        record.setId(IdWorker.getId());
        record.setPlayerId(playerId);
        record.setSourceType(sourceType);
        record.setSourceId(sourceId);
        record.setRewardJson(toRewardJson(reward));
        record.setCreatedAt(LocalDateTime.now());
        rewardRecordMapper.insert(record);
        rankingService.evictAll();
        realtimeEventService.sendPlayerInventoryChanged(playerId, RealtimeEventService.RANKING_UPDATED);

        return new RewardSummary(reward.exp(), reward.spiritStone(), itemMessages, messages);
    }

    private RewardSpec applyMultiplier(RewardSpec reward, BigDecimal rewardMultiplier) {
        BigDecimal multiplier = rewardMultiplier == null ? BigDecimal.ONE : rewardMultiplier;
        if (multiplier.compareTo(BigDecimal.ZERO) <= 0 || multiplier.compareTo(BigDecimal.valueOf(3)) > 0) {
            throw new BusinessException("奖励倍率超出范围");
        }
        long exp = scaleReward(reward.exp(), multiplier);
        long spiritStone = scaleReward(reward.spiritStone(), multiplier);
        return new RewardSpec(exp, spiritStone, reward.items());
    }

    private long scaleReward(long value, BigDecimal multiplier) {
        if (value == 0) {
            return 0;
        }
        return BigDecimal.valueOf(value)
                .multiply(multiplier)
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
    }

    public void addItem(Long playerId, ItemTemplate template, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("奖励物品数量必须大于 0");
        }
        int updated = playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
        if (updated < 1) {
            throw new BusinessException("奖励物品发放失败");
        }
        rankingService.evict("power");
    }

    public JsonNode parseReward(String rewardJson) {
        try {
            if (rewardJson == null || rewardJson.isBlank()) {
                return objectMapper.createObjectNode();
            }
            return objectMapper.readTree(rewardJson);
        } catch (Exception exception) {
            throw new BusinessException("奖励配置格式错误");
        }
    }

    RewardSpec parseRewardSpec(String rewardJson) {
        JsonNode reward = parseReward(rewardJson);
        if (!reward.isObject()) {
            throw new BusinessException("奖励配置必须是对象");
        }
        validateRewardFields(reward);
        long exp = readNonNegativeLong(reward, "exp");
        long spiritStone = readNonNegativeLong(reward, "spiritStone");

        List<RewardItemSpec> items = new ArrayList<>();
        JsonNode itemNodes = reward.path("items");
        if (!itemNodes.isMissingNode() && !itemNodes.isArray()) {
            throw new BusinessException("奖励物品配置必须是数组");
        }
        if (itemNodes.isArray()) {
            for (JsonNode item : itemNodes) {
                if (!item.isObject()) {
                    throw new BusinessException("奖励物品配置必须是对象");
                }
                validateRewardItemFields(item);
                JsonNode codeNode = item.path("code");
                if (!codeNode.isTextual()) {
                    throw new BusinessException("奖励物品 code 必须是文本");
                }
                String code = codeNode.asText("");
                int quantity = readPositiveInt(item, "quantity");
                if (code.isBlank()) {
                    throw new BusinessException("奖励物品缺少 code");
                }
                requireRewardItem(code);
                items.add(new RewardItemSpec(code, quantity));
            }
        }
        return new RewardSpec(exp, spiritStone, items);
    }

    private void validateRewardFields(JsonNode reward) {
        Set<String> allowedFields = Set.of("exp", "spiritStone", "items");
        Iterator<String> fields = reward.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowedFields.contains(field)) {
                throw new BusinessException("未知奖励字段：" + field);
            }
        }
    }

    private void validateRewardItemFields(JsonNode item) {
        Set<String> allowedFields = Set.of("code", "quantity");
        Iterator<String> fields = item.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowedFields.contains(field)) {
                throw new BusinessException("未知奖励物品字段：" + field);
            }
        }
    }

    private long readNonNegativeLong(JsonNode reward, String field) {
        JsonNode value = reward.path(field);
        if (value.isMissingNode()) {
            return 0L;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new BusinessException("奖励字段 " + field + " 必须是整数");
        }
        long number = value.longValue();
        if (number < 0) {
            throw new BusinessException("奖励字段 " + field + " 不能为负数");
        }
        return number;
    }

    private int readPositiveInt(JsonNode item, String field) {
        JsonNode value = item.path(field);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new BusinessException("奖励物品数量必须是整数");
        }
        int number = value.intValue();
        if (number <= 0) {
            throw new BusinessException("奖励物品数量必须大于 0");
        }
        return number;
    }

    private ItemTemplate requireRewardItem(String code) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .eq(ItemTemplate::getEnabled, 1));
        if (template == null) {
            throw new BusinessException("奖励物品不存在：" + code);
        }
        return template;
    }

    private String toRewardJson(RewardSpec reward) {
        try {
            return objectMapper.writeValueAsString(reward);
        } catch (Exception exception) {
            throw new BusinessException("奖励记录保存失败");
        }
    }

}

record RewardSpec(long exp, long spiritStone, List<RewardItemSpec> items) {
}

record RewardItemSpec(String code, int quantity) {
}
