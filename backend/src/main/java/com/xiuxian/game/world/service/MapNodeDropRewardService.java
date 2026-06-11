package com.xiuxian.game.world.service;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.drop.model.DropRollContext;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.drop.service.DropService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.reward.service.DropRewardAdapter;
import com.xiuxian.game.reward.service.RewardGrantExecutor;
import com.xiuxian.game.world.entity.MapNode;
import java.util.ArrayList;
import java.util.List;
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

    public MapNodeDropRewardService(
            DropRuleMapper dropRuleMapper,
            DropService dropService,
            DropRewardAdapter dropRewardAdapter,
            RewardGrantExecutor rewardGrantExecutor
    ) {
        this.dropRuleMapper = dropRuleMapper;
        this.dropService = dropService;
        this.dropRewardAdapter = dropRewardAdapter;
        this.rewardGrantExecutor = rewardGrantExecutor;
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
                new DropRollContext(playerId, null, normalizedChannel, null)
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

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
