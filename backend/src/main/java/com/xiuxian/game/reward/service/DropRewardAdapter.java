package com.xiuxian.game.reward.service;

import com.xiuxian.game.drop.model.DropRollItemResult;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DropRewardAdapter {

    private static final Logger log = LoggerFactory.getLogger(DropRewardAdapter.class);
    private static final String TARGET_TYPE_ITEM = "ITEM";
    private static final String TARGET_TYPE_CURRENCY = "CURRENCY";

    public List<RewardGrantTargetCommand> toRewardTargets(DropRollResult result) {
        if (result == null || result.rewards() == null || result.rewards().isEmpty()) {
            return List.of();
        }

        List<RewardGrantTargetCommand> commands = new ArrayList<>();
        for (DropRollItemResult reward : result.rewards()) {
            if (!valid(reward)) {
                continue;
            }
            commands.add(new RewardGrantTargetCommand(
                    result.ownerType(),
                    result.ownerId(),
                    result.ownerCode(),
                    normalize(reward.targetType()),
                    reward.targetId(),
                    reward.targetCode(),
                    reward.quantity(),
                    reward.bindType(),
                    reward.sourceRuleId(),
                    reward.sourceRuleItemId(),
                    reward.sourceDropMode()
            ));
        }
        return List.copyOf(commands);
    }

    private boolean valid(DropRollItemResult reward) {
        if (reward == null) {
            log.warn("Skipping null drop reward target");
            return false;
        }
        if (reward.quantity() == null || reward.quantity() <= 0) {
            log.warn("Skipping drop reward target with invalid quantity: targetType={}, targetCode={}, quantity={}",
                    reward.targetType(), reward.targetCode(), reward.quantity());
            return false;
        }
        if (reward.targetCode() == null || reward.targetCode().isBlank()) {
            log.warn("Skipping drop reward target with blank targetCode: targetType={}, sourceRuleId={}, sourceRuleItemId={}",
                    reward.targetType(), reward.sourceRuleId(), reward.sourceRuleItemId());
            return false;
        }
        String targetType = normalize(reward.targetType());
        if (!TARGET_TYPE_ITEM.equals(targetType) && !TARGET_TYPE_CURRENCY.equals(targetType)) {
            log.warn("Skipping drop reward target with unsupported targetType: targetType={}, targetCode={}",
                    reward.targetType(), reward.targetCode());
            return false;
        }
        return true;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
