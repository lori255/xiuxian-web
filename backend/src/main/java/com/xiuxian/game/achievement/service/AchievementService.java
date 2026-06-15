package com.xiuxian.game.achievement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.dto.AchievementResponse;
import com.xiuxian.game.achievement.dto.TitleResponse;
import com.xiuxian.game.achievement.entity.AchievementTemplate;
import com.xiuxian.game.achievement.entity.PlayerAchievement;
import com.xiuxian.game.achievement.entity.PlayerTitle;
import com.xiuxian.game.achievement.entity.TitleTemplate;
import com.xiuxian.game.achievement.mapper.AchievementTemplateMapper;
import com.xiuxian.game.achievement.mapper.PlayerAchievementMapper;
import com.xiuxian.game.achievement.mapper.PlayerTitleMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.world.service.WorldService;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AchievementService {

    private final AchievementTemplateMapper achievementTemplateMapper;
    private final PlayerAchievementMapper playerAchievementMapper;
    private final TitleTemplateMapper titleTemplateMapper;
    private final PlayerTitleMapper playerTitleMapper;
    private final PlayerService playerService;
    private final RewardRuleGrantService rewardRuleGrantService;
    private final RewardCostRulePreviewService rulePreviewService;
    private final WorldService worldService;
    private final ObjectMapper objectMapper;
    private final RealtimeEventService realtimeEventService;

    public AchievementService(
            AchievementTemplateMapper achievementTemplateMapper,
            PlayerAchievementMapper playerAchievementMapper,
            TitleTemplateMapper titleTemplateMapper,
            PlayerTitleMapper playerTitleMapper,
            PlayerService playerService,
            RewardRuleGrantService rewardRuleGrantService,
            RewardCostRulePreviewService rulePreviewService,
            WorldService worldService,
            ObjectMapper objectMapper,
            RealtimeEventService realtimeEventService
    ) {
        this.achievementTemplateMapper = achievementTemplateMapper;
        this.playerAchievementMapper = playerAchievementMapper;
        this.titleTemplateMapper = titleTemplateMapper;
        this.playerTitleMapper = playerTitleMapper;
        this.playerService = playerService;
        this.rewardRuleGrantService = rewardRuleGrantService;
        this.rulePreviewService = rulePreviewService;
        this.worldService = worldService;
        this.objectMapper = objectMapper;
        this.realtimeEventService = realtimeEventService;
    }

    public List<AchievementResponse> achievements(Long playerId) {
        playerService.requirePlayer(playerId);
        return achievementTemplateMapper.selectList(new LambdaQueryWrapper<AchievementTemplate>()
                        .eq(AchievementTemplate::getEnabled, 1)
                        .orderByAsc(AchievementTemplate::getId))
                .stream()
                .map(template -> toAchievementResponse(playerId, template))
                .toList();
    }

    public List<TitleResponse> titles(Long playerId) {
        playerService.requirePlayer(playerId);
        return titleTemplateMapper.selectList(new LambdaQueryWrapper<TitleTemplate>()
                        .eq(TitleTemplate::getEnabled, 1)
                        .orderByAsc(TitleTemplate::getId))
                .stream()
                .map(template -> toTitleResponse(playerId, template))
                .toList();
    }

    @Transactional
    public PlayerProfileResponse equipTitle(Long playerId, String titleCode) {
        TitleTemplate template = requireTitle(titleCode);
        PlayerTitle title = playerTitleMapper.selectOne(new LambdaQueryWrapper<PlayerTitle>()
                .eq(PlayerTitle::getPlayerId, playerId)
                .eq(PlayerTitle::getTitleCode, titleCode)
                .last("LIMIT 1"));
        if (title == null) {
            throw new BusinessException("尚未获得该称号");
        }
        int updated = playerTitleMapper.equipExclusive(playerId, template.getCode());
        if (updated < 1) {
            throw new BusinessException("称号装配失败");
        }
        notifyAchievementState(playerId);
        return playerService.profile(playerId);
    }

    @Transactional
    public void grantTitle(Long playerId, String titleCode, boolean equipped) {
        TitleTemplate template = requireTitle(titleCode);
        playerTitleMapper.grantTitle(IdWorker.getId(), playerId, template.getCode(), equipped ? 1 : 0, LocalDateTime.now());
        if (equipped) {
            playerTitleMapper.equipExclusive(playerId, template.getCode());
        }
        notifyAchievementState(playerId);
    }

    @Transactional
    public void recordAction(Long playerId, String actionType, int value, String detailJson) {
        Player player = playerService.requirePlayer(playerId);
        List<AchievementTemplate> templates = achievementTemplateMapper.selectList(new LambdaQueryWrapper<AchievementTemplate>()
                .eq(AchievementTemplate::getEnabled, 1));
        for (AchievementTemplate template : templates) {
            AchievementCondition condition = parseCondition(template.getConditionJson());
            if (!actionType.equals(condition.actionType()) || !matchesDetail(condition, detailJson)) {
                continue;
            }
            advanceAchievement(player, template, condition, Math.max(1, value));
        }
    }

    private boolean matchesDetail(AchievementCondition condition, String detailJson) {
        if (condition.detail().isEmpty()) {
            return true;
        }
        try {
            JsonNode root = objectMapper.readTree(detailJson == null || detailJson.isBlank() ? "{}" : detailJson);
            if (root == null || !root.isObject()) {
                return false;
            }
            for (Map.Entry<String, String> entry : condition.detail().entrySet()) {
                JsonNode actual = root.get(entry.getKey());
                if (actual == null || !entry.getValue().equals(actual.asText())) {
                    return false;
                }
            }
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private void advanceAchievement(Player player, AchievementTemplate template, AchievementCondition condition, int value) {
        PlayerAchievement existing = findAchievement(player.getId(), template.getCode());
        if (completed(existing)) {
            return;
        }
        int increment = Math.max(1, value);
        int targetCount = condition.targetCount();
        int nextProgress = Math.min(targetCount, (existing == null ? 0 : Math.max(0, existing.getProgress())) + increment);
        boolean completed = nextProgress >= condition.targetCount();
        LocalDateTime completedAt = completed ? LocalDateTime.now() : null;
        if (existing == null) {
            PlayerAchievement achievement = new PlayerAchievement();
            achievement.setId(IdWorker.getId());
            achievement.setPlayerId(player.getId());
            achievement.setAchievementCode(template.getCode());
            achievement.setProgress(nextProgress);
            achievement.setCompleted(completed ? 1 : 0);
            achievement.setCompletedAt(completedAt);
            try {
                playerAchievementMapper.insert(achievement);
                if (completed) {
                    completeAchievement(player, template);
                }
                return;
            } catch (DuplicateKeyException exception) {
                PlayerAchievement advanced = incrementExistingAchievement(player.getId(), template.getCode(), increment, targetCount);
                if (completed(advanced)) {
                    completeAchievement(player, template);
                }
                return;
            }
        }

        PlayerAchievement advanced = incrementExistingAchievement(player.getId(), template.getCode(), increment, targetCount);
        if (completed(advanced)) {
            completeAchievement(player, template);
        }
    }

    private PlayerAchievement incrementExistingAchievement(Long playerId, String achievementCode, int value, int targetCount) {
        int updated = playerAchievementMapper.incrementProgress(playerId, achievementCode, value, targetCount, LocalDateTime.now());
        if (updated != 1) {
            return null;
        }
        return findAchievement(playerId, achievementCode);
    }

    private PlayerAchievement findAchievement(Long playerId, String achievementCode) {
        return playerAchievementMapper.selectOne(new LambdaQueryWrapper<PlayerAchievement>()
                .eq(PlayerAchievement::getPlayerId, playerId)
                .eq(PlayerAchievement::getAchievementCode, achievementCode)
                .last("LIMIT 1"));
    }

    private boolean completed(PlayerAchievement achievement) {
        return achievement != null && Integer.valueOf(1).equals(achievement.getCompleted());
    }

    private void completeAchievement(Player player, AchievementTemplate template) {
        if (template.getTitleCode() != null && !template.getTitleCode().isBlank()) {
            playerTitleMapper.grantTitle(IdWorker.getId(), player.getId(), template.getTitleCode(), 0, LocalDateTime.now());
        }
        rewardRuleGrantService.grantAchievement(player.getId(), template);
        worldService.recordChronicle(
                player.getId(),
                "ACHIEVEMENT",
                player.getNickname() + "达成成就：" + template.getName(),
                player.getNickname() + "完成“" + template.getName() + "”，获得新的修行履历。",
                JsonText.of("achievement", template.getCode(), "title", template.getTitleCode() == null ? "" : template.getTitleCode())
        );
        notifyAchievementState(player.getId());
    }

    private void notifyAchievementState(Long playerId) {
        realtimeEventService.sendPlayerInventoryChanged(playerId, RealtimeEventService.ACHIEVEMENTS_UPDATED);
    }

    private AchievementResponse toAchievementResponse(Long playerId, AchievementTemplate template) {
        PlayerAchievement achievement = playerAchievementMapper.selectOne(new LambdaQueryWrapper<PlayerAchievement>()
                .eq(PlayerAchievement::getPlayerId, playerId)
                .eq(PlayerAchievement::getAchievementCode, template.getCode())
                .last("LIMIT 1"));
        AchievementCondition condition = parseCondition(template.getConditionJson());
        TitleResponse title = template.getTitleCode() == null || template.getTitleCode().isBlank()
                ? null
                : toTitleResponse(playerId, requireTitle(template.getTitleCode()));
        int progress = achievement == null ? 0 : Math.max(0, achievement.getProgress());
        return new AchievementResponse(
                template.getCode(),
                template.getName(),
                template.getAchievementType(),
                Math.min(progress, condition.targetCount()),
                condition.targetCount(),
                achievement != null && Integer.valueOf(1).equals(achievement.getCompleted()),
                rulePreviewService.rewardPreview("ACHIEVEMENT", template.getCode()),
                title,
                achievement == null ? null : achievement.getCompletedAt()
        );
    }

    private TitleResponse toTitleResponse(Long playerId, TitleTemplate template) {
        PlayerTitle title = playerTitleMapper.selectOne(new LambdaQueryWrapper<PlayerTitle>()
                .eq(PlayerTitle::getPlayerId, playerId)
                .eq(PlayerTitle::getTitleCode, template.getCode())
                .last("LIMIT 1"));
        return new TitleResponse(
                template.getCode(),
                template.getName(),
                template.getRarity(),
                template.getAttrJson(),
                titleSources(template.getCode()),
                title != null,
                title != null && Integer.valueOf(1).equals(title.getEquipped()),
                title == null ? null : title.getAcquiredAt()
        );
    }

    /** 称号来源动态推算：反查授予该称号的成就，生成结构化来源（无则空列表）。 */
    private List<ItemCatalogSourceResponse> titleSources(String titleCode) {
        List<AchievementTemplate> grantedBy = achievementTemplateMapper.selectList(new LambdaQueryWrapper<AchievementTemplate>()
                .eq(AchievementTemplate::getTitleCode, titleCode)
                .eq(AchievementTemplate::getEnabled, 1));
        List<ItemCatalogSourceResponse> sources = new ArrayList<>();
        for (AchievementTemplate achievement : grantedBy) {
            sources.add(new ItemCatalogSourceResponse(
                    "ACHIEVEMENT",
                    achievement.getName(),
                    "完成成就后授予",
                    "/achievements"));
        }
        return sources;
    }

    private TitleTemplate requireTitle(String titleCode) {
        TitleTemplate template = titleTemplateMapper.selectOne(new LambdaQueryWrapper<TitleTemplate>()
                .eq(TitleTemplate::getCode, titleCode)
                .eq(TitleTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("称号不存在");
        }
        return template;
    }

    private AchievementCondition parseCondition(String conditionJson) {
        try {
            JsonNode root = objectMapper.readTree(conditionJson);
            String actionType = root.path("actionType").asText("");
            int targetCount = root.path("targetCount").asInt(0);
            if (actionType.isBlank() || targetCount <= 0) {
                throw new BusinessException("成就条件配置错误");
            }
            Map<String, String> detail = new HashMap<>();
            JsonNode detailNode = root.path("detail");
            if (!detailNode.isMissingNode()) {
                if (!detailNode.isObject()) {
                    throw new BusinessException("成就 detail 条件必须是对象");
                }
                Iterator<Map.Entry<String, JsonNode>> fields = detailNode.fields();
                while (fields.hasNext()) {
                    Map.Entry<String, JsonNode> field = fields.next();
                    if (!field.getValue().isTextual()) {
                        throw new BusinessException("成就 detail 条件值必须是文本");
                    }
                    detail.put(field.getKey(), field.getValue().asText());
                }
            }
            return new AchievementCondition(actionType, targetCount, detail);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("成就条件解析失败");
        }
    }

    private record AchievementCondition(String actionType, int targetCount, Map<String, String> detail) {
    }
}
