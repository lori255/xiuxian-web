package com.xiuxian.game.cost.service;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cost.model.CostConsumeSummary;
import com.xiuxian.game.cost.model.CostConsumeTargetCommand;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 规则化成本扣除唯一入口：cost_rule / cost_rule_item。
 * 4.8 起不再有开关与旧 JSON fallback：无规则即零成本（返回空 CostConsumeSummary），
 * 余额不足直接抛业务异常。
 */
@Service
public class CostRuleConsumeService {

    private static final Logger log = LoggerFactory.getLogger(CostRuleConsumeService.class);
    private static final String TARGET_TYPE_CURRENCY = "CURRENCY";
    private static final String CURRENCY_SPIRIT_STONE = "SPIRIT_STONE";

    private final SecretRealmEntryCostRuleProvider secretRealmEntryCostRuleProvider;
    private final SectTaskCostRuleProvider sectTaskCostRuleProvider;
    private final LongTaskCostRuleProvider longTaskCostRuleProvider;
    private final PlayerMapper playerMapper;

    public CostRuleConsumeService(
            SecretRealmEntryCostRuleProvider secretRealmEntryCostRuleProvider,
            SectTaskCostRuleProvider sectTaskCostRuleProvider,
            LongTaskCostRuleProvider longTaskCostRuleProvider,
            PlayerMapper playerMapper
    ) {
        this.secretRealmEntryCostRuleProvider = secretRealmEntryCostRuleProvider;
        this.sectTaskCostRuleProvider = sectTaskCostRuleProvider;
        this.longTaskCostRuleProvider = longTaskCostRuleProvider;
        this.playerMapper = playerMapper;
    }

    @Transactional
    public CostConsumeSummary consumeSecretRealmEntry(Long playerId, SecretRealmTemplate template) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return consumeTargets(playerId, secretRealmEntryCostRuleProvider.targetsForEntry(template), "灵石不足，无法进入秘境");
    }

    @Transactional
    public CostConsumeSummary consumeSectTask(Long playerId, SectTaskTemplate template) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return consumeTargets(playerId, sectTaskCostRuleProvider.targetsForTask(template), "灵石不足，无法完成供奉");
    }

    @Transactional
    public CostConsumeSummary consumeLongTask(Long playerId, LongTaskTemplate template, int costNumerator, int costDenominator) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return consumeTargets(playerId, longTaskCostRuleProvider.targetsForLongTask(template, costNumerator, costDenominator), "灵石不足，无法开始长期任务");
    }

    private CostConsumeSummary consumeTargets(Long playerId, List<CostConsumeTargetCommand> targets, String insufficientMessage) {
        if (targets == null || targets.isEmpty()) {
            return emptySummary();
        }
        long spiritStone = 0L;
        for (CostConsumeTargetCommand target : targets) {
            if (!validTarget(target)) {
                continue;
            }
            String targetType = normalize(target.targetType());
            String targetCode = normalize(target.targetCode());
            if (TARGET_TYPE_CURRENCY.equals(targetType) && CURRENCY_SPIRIT_STONE.equals(targetCode)) {
                spiritStone += target.quantity();
            } else if (TARGET_TYPE_CURRENCY.equals(targetType)) {
                log.warn("Skipping unsupported cost currency: targetCode={}", target.targetCode());
            } else {
                log.warn("Skipping unsupported cost target type: targetType={}, targetCode={}", target.targetType(), target.targetCode());
            }
        }
        if (spiritStone <= 0) {
            return emptySummary();
        }
        if (playerMapper.spendSpiritStone(playerId, spiritStone) != 1) {
            throw new BusinessException(insufficientMessage);
        }
        List<String> messages = new ArrayList<>();
        messages.add("消耗灵石 " + spiritStone);
        return new CostConsumeSummary(messages);
    }

    private boolean validTarget(CostConsumeTargetCommand target) {
        if (target == null) {
            log.warn("Skipping null cost target");
            return false;
        }
        if (target.quantity() == null || target.quantity() <= 0) {
            log.warn("Skipping cost target with invalid quantity: targetType={}, targetCode={}, quantity={}",
                    target.targetType(), target.targetCode(), target.quantity());
            return false;
        }
        if (target.targetCode() == null || target.targetCode().isBlank()) {
            log.warn("Skipping cost target with blank targetCode: targetType={}, sourceRuleId={}, sourceRuleItemId={}",
                    target.targetType(), target.sourceRuleId(), target.sourceRuleItemId());
            return false;
        }
        return true;
    }

    private CostConsumeSummary emptySummary() {
        return new CostConsumeSummary(List.of());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
