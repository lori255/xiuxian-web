package com.xiuxian.game.world.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.drop.model.DropRollContext;
import com.xiuxian.game.drop.model.DropRollItemResult;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.drop.service.DropService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.reward.service.DropRewardAdapter;
import com.xiuxian.game.reward.service.RewardGrantExecutor;
import com.xiuxian.game.world.entity.MapNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 地图节点掉落唯一执行入口：drop_rule(MAP_NODE, channel) + 基础经验 -> RewardGrantExecutor。
 * 4.8 起无开关与旧 map_node_item_drop fallback：节点无对应通道规则时抛业务异常
 * （动作可用性判定应已在调用方拦截，此处为防御）。
 */
@Service
public class MapNodeDropRewardService {

    private static final String OWNER_TYPE_MAP_NODE = "MAP_NODE";
    private static final String SOURCE_TYPE_WORLD_NODE_ACTION = "WORLD_NODE_ACTION";
    private static final String TARGET_TYPE_STAT = "STAT";
    private static final String TARGET_CODE_EXP = "EXP";

    private final DropRuleMapper dropRuleMapper;
    private final DropService dropService;
    private final DropRewardAdapter dropRewardAdapter;
    private final RewardGrantExecutor rewardGrantExecutor;
    private final com.xiuxian.game.player.service.PlayerService playerService;

    public MapNodeDropRewardService(
            DropRuleMapper dropRuleMapper,
            DropService dropService,
            DropRewardAdapter dropRewardAdapter,
            RewardGrantExecutor rewardGrantExecutor,
            com.xiuxian.game.player.service.PlayerService playerService
    ) {
        this.dropRuleMapper = dropRuleMapper;
        this.dropService = dropService;
        this.dropRewardAdapter = dropRewardAdapter;
        this.rewardGrantExecutor = rewardGrantExecutor;
        this.playerService = playerService;
    }

    /** 安全取玩家当前境界（用于掉落境界过滤）；玩家缺失时返回 null（退化为不过滤）。 */
    private String playerRealm(Long playerId) {
        try {
            com.xiuxian.game.player.entity.Player player = playerService.requirePlayer(playerId);
            return player == null ? null : player.getRealm();
        } catch (RuntimeException e) {
            return null;
        }
    }

    public MapNodeDropRewardResult grantWithDropRules(
            Long playerId,
            MapNode node,
            String actionCode,
            String dropChannel,
            int baseExp
    ) {
        if (playerId == null || node == null || node.getId() == null) {
            throw new BusinessException("地图节点掉落参数缺失");
        }
        String normalizedChannel = normalize(dropChannel);
        if (normalizedChannel.isBlank()) {
            throw new BusinessException("地图节点掉落通道缺失");
        }
        int ruleCount = dropRuleMapper.countEnabledRulesByOwnerAndChannel(OWNER_TYPE_MAP_NODE, node.getId(), normalizedChannel);
        if (ruleCount < 1) {
            throw new BusinessException("此地暂未配置采集产物", "WORLD_GATHER_REWARD_MISSING");
        }
        DropRollResult rollResult = dropService.roll(
                OWNER_TYPE_MAP_NODE,
                node.getId(),
                new DropRollContext(playerId, playerRealm(playerId), normalizedChannel, null)
        );
        List<RewardGrantTargetCommand> targets = new ArrayList<>();
        if (baseExp > 0) {
            targets.add(new RewardGrantTargetCommand(
                    OWNER_TYPE_MAP_NODE,
                    node.getId(),
                    node.getCode(),
                    TARGET_TYPE_STAT,
                    null,
                    TARGET_CODE_EXP,
                    baseExp,
                    null,
                    null,
                    null,
                    null
            ));
        }
        targets.addAll(dropRewardAdapter.toRewardTargets(rollResult));
        RewardSummary summary = rewardGrantExecutor.grant(new RewardGrantCommand(
                playerId,
                SOURCE_TYPE_WORLD_NODE_ACTION,
                node.getId() + ":" + normalize(actionCode),
                "Map node drop",
                List.copyOf(targets)
        ));
        return new MapNodeDropRewardResult(summary);
    }

    /**
     * 探幽行动事件「采集/搜寻」专用:按掉落规则掷一次,但<strong>不</strong>立即落库,
     * 而是把掉落折算成奖励 JSON({@code {exp,spiritStone,items:[{code,quantity}]}})返回,
     * 由探幽会话并入暂存收获(haul),收手或进核心时再统一结算。这样行动产出也遵循
     * 探幽的「步步深入·见好就收」:中途遇挫会按比例折损。
     */
    public String previewDropRewards(Long playerId, MapNode node, String dropChannel, int baseExp) {
        if (playerId == null || node == null || node.getId() == null) {
            throw new BusinessException("地图节点掉落参数缺失");
        }
        String normalizedChannel = normalize(dropChannel);
        if (normalizedChannel.isBlank()) {
            throw new BusinessException("地图节点掉落通道缺失");
        }
        DropRollResult rollResult = dropService.roll(
                OWNER_TYPE_MAP_NODE,
                node.getId(),
                new DropRollContext(playerId, playerRealm(playerId), normalizedChannel, null)
        );
        long exp = Math.max(0, baseExp);
        long spiritStone = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        for (DropRollItemResult reward : rollResult.rewards()) {
            if (reward == null || reward.quantity() == null || reward.quantity() <= 0
                    || reward.targetCode() == null || reward.targetCode().isBlank()) {
                continue;
            }
            String type = reward.targetType() == null ? "" : reward.targetType().trim().toUpperCase();
            if ("ITEM".equals(type)) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("code", reward.targetCode());
                item.put("quantity", reward.quantity());
                items.add(item);
            } else if ("CURRENCY".equals(type) && "SPIRIT_STONE".equalsIgnoreCase(reward.targetCode())) {
                spiritStone += reward.quantity();
            } else if ("STAT".equals(type) && "EXP".equalsIgnoreCase(reward.targetCode())) {
                exp += reward.quantity();
            }
        }
        Map<String, Object> reward = new LinkedHashMap<>();
        reward.put("exp", exp);
        if (spiritStone > 0) {
            reward.put("spiritStone", spiritStone);
        }
        reward.put("items", items);
        try {
            return new ObjectMapper().writeValueAsString(reward);
        } catch (Exception exception) {
            throw new BusinessException("探幽采集预览生成失败");
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
