package com.xiuxian.game.natal.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.natal.entity.NatalArtifactTemplate;
import com.xiuxian.game.natal.entity.PlayerNatalArtifact;
import com.xiuxian.game.natal.mapper.NatalArtifactTemplateMapper;
import com.xiuxian.game.natal.mapper.PlayerNatalArtifactMapper;
import java.util.Iterator;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 本命法宝属性聚合（只读，仅依赖 mapper），供 {@code PlayerService.effectiveStats} 调用，避免与
 * {@link NatalArtifactService} 形成循环依赖。dormant=1（换路线休眠）或 stage<=0 时返回空效果。
 *
 * <p>固定值加成 = 每阶固定值 × 当前阶数。里程碑百分比按 {@code milestone_percent_json} 累加（如 4 阶 +2、
 * 7 阶 +3、10 阶 +5，到 10 阶累计 +10），并入百分比通道（与灵根百分比相加）。</p>
 */
@Service
public class NatalArtifactEffectService {

    private final PlayerNatalArtifactMapper playerNatalArtifactMapper;
    private final NatalArtifactTemplateMapper templateMapper;
    private final ObjectMapper objectMapper;

    public NatalArtifactEffectService(
            PlayerNatalArtifactMapper playerNatalArtifactMapper,
            NatalArtifactTemplateMapper templateMapper,
            ObjectMapper objectMapper
    ) {
        this.playerNatalArtifactMapper = playerNatalArtifactMapper;
        this.templateMapper = templateMapper;
        this.objectMapper = objectMapper;
    }

    public NatalArtifactEffect effect(Long playerId) {
        if (playerId == null) {
            return NatalArtifactEffect.empty();
        }
        PlayerNatalArtifact owned = playerNatalArtifactMapper.selectById(playerId);
        if (owned == null) {
            return NatalArtifactEffect.empty();
        }
        if (Integer.valueOf(1).equals(owned.getDormant())) {
            return NatalArtifactEffect.empty();
        }
        int stage = owned.getStage() == null ? 0 : owned.getStage();
        if (stage <= 0) {
            return NatalArtifactEffect.empty();
        }
        NatalArtifactTemplate template = templateMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<NatalArtifactTemplate>()
                        .eq(NatalArtifactTemplate::getCode, owned.getArtifactCode())
                        .last("LIMIT 1"));
        if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
            return NatalArtifactEffect.empty();
        }
        Bonus perStage = parseBonus(template.getPerStageBonusJson());
        int percent = accumulatedMilestonePercent(template.getMilestonePercentJson(), stage);
        return new NatalArtifactEffect(
                perStage.hp() * stage,
                perStage.mp() * stage,
                perStage.attack() * stage,
                perStage.defense() * stage,
                percent,
                percent,
                percent,
                percent
        );
    }

    /** 累计里程碑百分比：把所有「阶数阈值 <= 当前阶」的百分比加总。 */
    int accumulatedMilestonePercent(String milestoneJson, int stage) {
        if (milestoneJson == null || milestoneJson.isBlank()) {
            return 0;
        }
        try {
            JsonNode root = objectMapper.readTree(milestoneJson);
            if (root == null || !root.isObject()) {
                return 0;
            }
            int sum = 0;
            for (Iterator<Map.Entry<String, JsonNode>> it = root.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> entry = it.next();
                int threshold;
                try {
                    threshold = Integer.parseInt(entry.getKey().trim());
                } catch (NumberFormatException ex) {
                    continue;
                }
                if (stage >= threshold) {
                    sum += entry.getValue().asInt(0);
                }
            }
            return Math.max(0, sum);
        } catch (Exception ex) {
            return 0;
        }
    }

    Bonus parseBonus(String bonusJson) {
        if (bonusJson == null || bonusJson.isBlank()) {
            return new Bonus(0, 0, 0, 0);
        }
        try {
            JsonNode root = objectMapper.readTree(bonusJson);
            if (root == null || !root.isObject()) {
                return new Bonus(0, 0, 0, 0);
            }
            return new Bonus(
                    root.path("hp").asInt(0),
                    root.path("mp").asInt(0),
                    root.path("attack").asInt(0),
                    root.path("defense").asInt(0)
            );
        } catch (Exception ex) {
            return new Bonus(0, 0, 0, 0);
        }
    }

    record Bonus(int hp, int mp, int attack, int defense) {
    }
}
