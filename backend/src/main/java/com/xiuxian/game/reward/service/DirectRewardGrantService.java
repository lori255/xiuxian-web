package com.xiuxian.game.reward.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 动态奖励直接发放入口：奖励数值在运行时计算（事件链选项、地图动作、探幽收获），
 * 不存在规则表归属，直接构造 targets 走 RewardGrantExecutor。
 */
@Service
public class DirectRewardGrantService {

    private static final String TARGET_TYPE_ITEM = "ITEM";
    private static final String TARGET_TYPE_CURRENCY = "CURRENCY";
    private static final String TARGET_TYPE_STAT = "STAT";
    private static final String CURRENCY_SPIRIT_STONE = "SPIRIT_STONE";
    private static final String STAT_EXP = "EXP";

    private final RewardGrantExecutor rewardGrantExecutor;
    private final ObjectMapper objectMapper;

    public DirectRewardGrantService(RewardGrantExecutor rewardGrantExecutor, ObjectMapper objectMapper) {
        this.rewardGrantExecutor = rewardGrantExecutor;
        this.objectMapper = objectMapper;
    }

    public record DirectItemGrant(String itemCode, int quantity) {
    }

    public RewardSummary grant(
            Long playerId,
            String sourceType,
            String sourceId,
            String reason,
            long exp,
            long spiritStone,
            List<DirectItemGrant> items
    ) {
        List<RewardGrantTargetCommand> targets = new ArrayList<>();
        if (exp > 0) {
            targets.add(target(TARGET_TYPE_STAT, STAT_EXP, Math.toIntExact(exp)));
        }
        if (spiritStone > 0) {
            targets.add(target(TARGET_TYPE_CURRENCY, CURRENCY_SPIRIT_STONE, Math.toIntExact(spiritStone)));
        }
        if (items != null) {
            for (DirectItemGrant item : items) {
                if (item == null || item.itemCode() == null || item.itemCode().isBlank() || item.quantity() <= 0) {
                    continue;
                }
                targets.add(target(TARGET_TYPE_ITEM, item.itemCode(), item.quantity()));
            }
        }
        if (targets.isEmpty()) {
            return new RewardSummary(0L, 0L, List.of(), List.of());
        }
        return rewardGrantExecutor.grant(new RewardGrantCommand(playerId, sourceType, sourceId, reason, targets));
    }

    /**
     * 兼容运行时配置里 {exp, spiritStone, items:[{code, quantity}]} 形式的奖励节点
     * （事件链 choice.reward、地图动作 outcome）。
     */
    public RewardSummary grantRewardNode(Long playerId, String sourceType, String sourceId, String reason, JsonNode rewardNode) {
        if (rewardNode == null || !rewardNode.isObject()) {
            return new RewardSummary(0L, 0L, List.of(), List.of());
        }
        long exp = Math.max(0L, rewardNode.path("exp").asLong(0));
        long spiritStone = Math.max(0L, rewardNode.path("spiritStone").asLong(0));
        List<DirectItemGrant> items = new ArrayList<>();
        JsonNode itemNodes = rewardNode.path("items");
        if (itemNodes.isArray()) {
            for (JsonNode item : itemNodes) {
                String code = item.path("code").asText("");
                int quantity = item.path("quantity").asInt(0);
                if (!code.isBlank() && quantity > 0) {
                    items.add(new DirectItemGrant(code, quantity));
                }
            }
        }
        return grant(playerId, sourceType, sourceId, reason, exp, spiritStone, items);
    }

    public RewardSummary grantRewardJson(Long playerId, String sourceType, String sourceId, String reason, String rewardJson) {
        if (rewardJson == null || rewardJson.isBlank()) {
            return new RewardSummary(0L, 0L, List.of(), List.of());
        }
        try {
            return grantRewardNode(playerId, sourceType, sourceId, reason, objectMapper.readTree(rewardJson));
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("奖励配置格式错误");
        }
    }

    private RewardGrantTargetCommand target(String targetType, String targetCode, int quantity) {
        return new RewardGrantTargetCommand(
                null,
                null,
                null,
                targetType,
                null,
                targetCode,
                quantity,
                null,
                null,
                null,
                null
        );
    }
}
