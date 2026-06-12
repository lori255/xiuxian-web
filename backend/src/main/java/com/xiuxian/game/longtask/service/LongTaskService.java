package com.xiuxian.game.longtask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cost.service.CostRuleConsumeService;
import com.xiuxian.game.facility.service.FacilityService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.longtask.dto.LongTaskActionResponse;
import com.xiuxian.game.longtask.dto.LongTaskDurationOptionResponse;
import com.xiuxian.game.longtask.dto.LongTaskListResponse;
import com.xiuxian.game.longtask.dto.LongTaskTemplateResponse;
import com.xiuxian.game.longtask.dto.PlayerLongTaskResponse;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import com.xiuxian.game.longtask.mapper.LongTaskTemplateMapper;
import com.xiuxian.game.longtask.mapper.PlayerLongTaskMapper;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.model.RulePreviewItem;
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LongTaskService {

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final LongTaskTemplateMapper templateMapper;
    private final PlayerLongTaskMapper playerLongTaskMapper;
    private final CostRuleConsumeService costRuleConsumeService;
    private final RewardRuleGrantService rewardRuleGrantService;
    private final RewardCostRulePreviewService rulePreviewService;
    private final FacilityService facilityService;
    private final GoalService goalService;
    private final RealtimeEventService realtimeEventService;

    public LongTaskService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            LongTaskTemplateMapper templateMapper,
            PlayerLongTaskMapper playerLongTaskMapper,
            CostRuleConsumeService costRuleConsumeService,
            RewardRuleGrantService rewardRuleGrantService,
            RewardCostRulePreviewService rulePreviewService,
            FacilityService facilityService,
            GoalService goalService,
            RealtimeEventService realtimeEventService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.templateMapper = templateMapper;
        this.playerLongTaskMapper = playerLongTaskMapper;
        this.costRuleConsumeService = costRuleConsumeService;
        this.rewardRuleGrantService = rewardRuleGrantService;
        this.rulePreviewService = rulePreviewService;
        this.facilityService = facilityService;
        this.goalService = goalService;
        this.realtimeEventService = realtimeEventService;
    }

    public LongTaskListResponse list(Long playerId) {
        playerService.requirePlayer(playerId);
        List<LongTaskTemplate> templates = enabledTemplates();
        Map<String, LongTaskTemplate> templateByCode = templateMapper.selectList(new LambdaQueryWrapper<LongTaskTemplate>()).stream()
                .collect(Collectors.toMap(LongTaskTemplate::getCode, Function.identity()));
        BasePreviews previews = basePreviews(templateByCode.keySet());
        LocalDateTime now = LocalDateTime.now();
        List<PlayerLongTaskResponse> tasks = playerLongTaskMapper.selectList(new LambdaQueryWrapper<PlayerLongTask>()
                        .eq(PlayerLongTask::getPlayerId, playerId)
                        .orderByDesc(PlayerLongTask::getStartedAt)
                        .last("LIMIT 50"))
                .stream()
                .map(task -> toTaskResponse(task, templateByCode.get(task.getTemplateCode()), now, previews))
                .toList();
        return new LongTaskListResponse(
                templates.stream().map(template -> toTemplateResponse(playerId, template, previews)).toList(),
                tasks
        );
    }

    @Transactional
    public LongTaskActionResponse start(Long playerId, String templateCode) {
        return start(playerId, templateCode, null);
    }

    @Transactional
    public LongTaskActionResponse start(Long playerId, String templateCode, String durationTier) {
        if (templateCode == null || templateCode.isBlank()) {
            throw new BusinessException("请选择长期任务");
        }
        LongTaskTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<LongTaskTemplate>()
                .eq(LongTaskTemplate::getCode, templateCode)
                .eq(LongTaskTemplate::getEnabled, 1));
        if (template == null) {
            throw new BusinessException("长期任务不存在或未开放");
        }
        if (template.getDurationMinutes() == null || template.getDurationMinutes() <= 0) {
            throw new BusinessException("长期任务时长配置错误");
        }
        playerService.lockPlayerForUpdate(playerId);
        if (!facilityService.hasTaskAccess(playerId, template.getCode())) {
            throw new BusinessException("请先解锁对应设施");
        }
        ensureSlotAvailable(playerId, template.getSlotType());
        LongTaskDurationTier tier = LongTaskDurationTier.from(durationTier);
        int durationMinutes = scalePositiveInt(template.getDurationMinutes(), tier.durationNumerator(), tier.durationDenominator());
        consumeTaskCost(playerId, template, tier);

        LocalDateTime now = LocalDateTime.now();
        PlayerLongTask task = new PlayerLongTask();
        task.setId(IdWorker.getId());
        task.setPlayerId(playerId);
        task.setTemplateCode(template.getCode());
        task.setStatus("RUNNING");
        task.setSlotType(template.getSlotType());
        task.setDurationTier(tier.code());
        task.setStartedAt(now);
        task.setFinishAt(now.plusMinutes(durationMinutes));
        playerLongTaskMapper.insert(task);

        PlayerProfileResponse player = playerService.toProfile(playerService.requirePlayer(playerId));
        PlayerLongTaskResponse taskResponse = toTaskResponse(task, template, now, basePreviews(List.of(template.getCode())));
        notifyPlayerState(playerId);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.LONG_TASK_UPDATED);
        return new LongTaskActionResponse(taskResponse, null, player, List.of("已开始" + template.getName() + "（" + tier.label() + "）"));
    }

    @Transactional
    public LongTaskActionResponse claim(Long playerId, Long taskId) {
        PlayerLongTask task = requireTask(playerId, taskId);
        LongTaskTemplate template = templateByCode(task.getTemplateCode());
        LocalDateTime now = LocalDateTime.now();
        if (!"RUNNING".equals(task.getStatus())) {
            throw new BusinessException("该长期任务不能领取");
        }
        if (task.getFinishAt().isAfter(now)) {
            throw new BusinessException("长期任务尚未完成");
        }
        int marked = playerLongTaskMapper.markClaimed(taskId, playerId, now);
        if (marked != 1) {
            throw new BusinessException("长期任务奖励已领取或状态变化");
        }
        RewardSummary reward = grantTaskReward(playerId, template, task);
        goalService.recordAction(playerId, "LONG_TASK", 1, JsonText.of("taskCode", template.getCode()));
        PlayerLongTask claimedTask = requireTask(playerId, taskId);
        PlayerProfileResponse player = playerService.toProfile(playerService.requirePlayer(playerId));
        List<String> messages = reward.messages().isEmpty()
                ? List.of("领取完成")
                : reward.messages();
        notifyPlayerState(playerId);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.LONG_TASK_UPDATED);
        return new LongTaskActionResponse(toTaskResponse(claimedTask, template, now, basePreviews(List.of(template.getCode()))), reward, player, messages);
    }

    @Transactional
    public LongTaskActionResponse cancel(Long playerId, Long taskId) {
        PlayerLongTask task = requireTask(playerId, taskId);
        LongTaskTemplate template = templateByCode(task.getTemplateCode());
        if (!"RUNNING".equals(task.getStatus())) {
            throw new BusinessException("该长期任务不能取消");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!task.getFinishAt().isAfter(now)) {
            throw new BusinessException("长期任务已完成，请领取奖励");
        }
        int canceled = playerLongTaskMapper.markCanceled(taskId, playerId, now);
        if (canceled != 1) {
            throw new BusinessException("长期任务状态已变化");
        }
        PlayerLongTask canceledTask = requireTask(playerId, taskId);
        PlayerProfileResponse player = playerService.toProfile(playerService.requirePlayer(playerId));
        notifyPlayerState(playerId);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.LONG_TASK_UPDATED);
        return new LongTaskActionResponse(toTaskResponse(canceledTask, template, now, basePreviews(List.of(template.getCode()))), null, player, List.of("已取消" + template.getName()));
    }

    private void notifyPlayerState(Long playerId) {
        realtimeEventService.sendPlayerInventoryChanged(playerId,
                RealtimeEventService.GOALS_UPDATED);
    }

    private List<LongTaskTemplate> enabledTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<LongTaskTemplate>()
                .eq(LongTaskTemplate::getEnabled, 1)
                .orderByAsc(LongTaskTemplate::getTaskType)
                .orderByAsc(LongTaskTemplate::getDurationMinutes));
    }

    private void ensureSlotAvailable(Long playerId, String slotType) {
        Long running = playerLongTaskMapper.selectCount(new LambdaQueryWrapper<PlayerLongTask>()
                .eq(PlayerLongTask::getPlayerId, playerId)
                .eq(PlayerLongTask::getStatus, "RUNNING")
                .eq(PlayerLongTask::getSlotType, slotType));
        if (running != null && running > 0) {
            throw new BusinessException("该槽位已有长期任务进行中");
        }
    }

    private PlayerLongTask requireTask(Long playerId, Long taskId) {
        if (taskId == null) {
            throw new BusinessException("长期任务不存在");
        }
        PlayerLongTask task = playerLongTaskMapper.selectOne(new LambdaQueryWrapper<PlayerLongTask>()
                .eq(PlayerLongTask::getId, taskId)
                .eq(PlayerLongTask::getPlayerId, playerId));
        if (task == null) {
            throw new BusinessException("长期任务不存在");
        }
        return task;
    }

    private LongTaskTemplate templateByCode(String templateCode) {
        LongTaskTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<LongTaskTemplate>()
                .eq(LongTaskTemplate::getCode, templateCode));
        if (template == null) {
            throw new BusinessException("长期任务模板不存在");
        }
        return template;
    }

    private void consumeTaskCost(Long playerId, LongTaskTemplate template, LongTaskDurationTier tier) {
        costRuleConsumeService.consumeLongTask(playerId, template, tier.costNumerator(), tier.costDenominator());
    }

    private RewardSummary grantTaskReward(Long playerId, LongTaskTemplate template, PlayerLongTask task) {
        LongTaskDurationTier tier = LongTaskDurationTier.from(task.getDurationTier());
        return rewardRuleGrantService.grantLongTask(playerId, template, task, tier.rewardNumerator(), tier.rewardDenominator());
    }

    private LongTaskTemplateResponse toTemplateResponse(Long playerId, LongTaskTemplate template, BasePreviews previews) {
        boolean available = facilityService.hasTaskAccess(playerId, template.getCode());
        List<RulePreviewItem> baseCost = previews.costFor(template.getCode());
        List<RulePreviewItem> baseReward = previews.rewardFor(template.getCode());
        return new LongTaskTemplateResponse(
                template.getCode(),
                template.getName(),
                template.getTaskType(),
                template.getDurationMinutes(),
                baseCost,
                baseReward,
                template.getSlotType(),
                Arrays.stream(LongTaskDurationTier.values())
                        .map(tier -> toDurationOption(template, tier, baseCost, baseReward))
                        .toList(),
                available,
                available ? "" : "请先解锁对应设施"
        );
    }

    private LongTaskDurationOptionResponse toDurationOption(LongTaskTemplate template, LongTaskDurationTier tier, List<RulePreviewItem> baseCost, List<RulePreviewItem> baseReward) {
        return new LongTaskDurationOptionResponse(
                tier.code(),
                tier.label(),
                tier.description(),
                scalePositiveInt(template.getDurationMinutes(), tier.durationNumerator(), tier.durationDenominator()),
                rulePreviewService.scaled(baseCost, tier.costNumerator(), tier.costDenominator(), true),
                rulePreviewService.scaled(baseReward, tier.rewardNumerator(), tier.rewardDenominator(), false)
        );
    }

    private PlayerLongTaskResponse toTaskResponse(PlayerLongTask task, LongTaskTemplate template, LocalDateTime now, BasePreviews previews) {
        String status = displayStatus(task, now);
        long remainingSeconds = "RUNNING".equals(status)
                ? Math.max(0, Duration.between(now, task.getFinishAt()).toSeconds())
                : 0;
        LongTaskDurationTier tier = LongTaskDurationTier.from(
                task.getDurationTier() == null || task.getDurationTier().isBlank() ? null : task.getDurationTier());
        String templateCode = task.getTemplateCode();
        return new PlayerLongTaskResponse(
                String.valueOf(task.getId()),
                templateCode,
                template == null ? templateCode : template.getName(),
                template == null ? "UNKNOWN" : template.getTaskType(),
                status,
                task.getSlotType(),
                tier.code(),
                rulePreviewService.scaled(previews.costFor(templateCode), tier.costNumerator(), tier.costDenominator(), true),
                rulePreviewService.scaled(previews.rewardFor(templateCode), tier.rewardNumerator(), tier.rewardDenominator(), false),
                task.getStartedAt(),
                task.getFinishAt(),
                task.getClaimedAt(),
                task.getCanceledAt(),
                remainingSeconds
        );
    }

    private BasePreviews basePreviews(java.util.Collection<String> templateCodes) {
        return new BasePreviews(
                rulePreviewService.costPreviewByOwnerCodes("LONG_TASK", templateCodes),
                rulePreviewService.rewardPreviewByOwnerCodes("LONG_TASK", templateCodes)
        );
    }

    private record BasePreviews(
            Map<String, List<RulePreviewItem>> costByCode,
            Map<String, List<RulePreviewItem>> rewardByCode
    ) {
        List<RulePreviewItem> costFor(String code) {
            return costByCode.getOrDefault(code, List.of());
        }

        List<RulePreviewItem> rewardFor(String code) {
            return rewardByCode.getOrDefault(code, List.of());
        }
    }

    private String displayStatus(PlayerLongTask task, LocalDateTime now) {
        if ("RUNNING".equals(task.getStatus()) && !task.getFinishAt().isAfter(now)) {
            return "READY";
        }
        return task.getStatus();
    }

    private int scalePositiveInt(int value, int numerator, int denominator) {
        return Math.max(1, (int) scaleLong(value, numerator, denominator));
    }

    private long scaleLong(long value, int numerator, int denominator) {
        if (value == 0) {
            return 0L;
        }
        return Math.round(value * (double) numerator / denominator);
    }

    private enum LongTaskDurationTier {
        BASIC("BASIC", "本程", "按当前派遣时长执行，收益与消耗保持原配置。", 1, 1, 1, 1, 1, 1),
        GARRISON("GARRISON", "驻守", "延长为本程 2 倍，收益略高于线性回报。", 2, 1, 2, 1, 215, 100),
        EXPEDITION("EXPEDITION", "远行", "延长为本程 4 倍，适合长时间离线并获得更高总收益。", 4, 1, 4, 1, 460, 100);

        private final String code;
        private final String label;
        private final String description;
        private final int durationNumerator;
        private final int durationDenominator;
        private final int costNumerator;
        private final int costDenominator;
        private final int rewardNumerator;
        private final int rewardDenominator;

        LongTaskDurationTier(String code, String label, String description, int durationNumerator, int durationDenominator, int costNumerator, int costDenominator, int rewardNumerator, int rewardDenominator) {
            this.code = code;
            this.label = label;
            this.description = description;
            this.durationNumerator = durationNumerator;
            this.durationDenominator = durationDenominator;
            this.costNumerator = costNumerator;
            this.costDenominator = costDenominator;
            this.rewardNumerator = rewardNumerator;
            this.rewardDenominator = rewardDenominator;
        }

        static LongTaskDurationTier from(String code) {
            if (code == null || code.isBlank()) {
                return BASIC;
            }
            for (LongTaskDurationTier tier : values()) {
                if (tier.code.equalsIgnoreCase(code.trim())) {
                    return tier;
                }
            }
            throw new BusinessException("派遣时长档位不存在");
        }

        String code() { return code; }
        String label() { return label; }
        String description() { return description; }
        int durationNumerator() { return durationNumerator; }
        int durationDenominator() { return durationDenominator; }
        int costNumerator() { return costNumerator; }
        int costDenominator() { return costDenominator; }
        int rewardNumerator() { return rewardNumerator; }
        int rewardDenominator() { return rewardDenominator; }
    }
}
