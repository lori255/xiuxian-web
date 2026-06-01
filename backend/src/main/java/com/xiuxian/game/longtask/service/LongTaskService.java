package com.xiuxian.game.longtask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.facility.service.FacilityService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.longtask.dto.LongTaskActionResponse;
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
import java.time.Duration;
import java.time.LocalDateTime;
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
    private final RewardService rewardService;
    private final LongTaskCostParser costParser;
    private final FacilityService facilityService;
    private final GoalService goalService;
    private final RealtimeEventService realtimeEventService;

    public LongTaskService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            LongTaskTemplateMapper templateMapper,
            PlayerLongTaskMapper playerLongTaskMapper,
            RewardService rewardService,
            LongTaskCostParser costParser,
            FacilityService facilityService,
            GoalService goalService,
            RealtimeEventService realtimeEventService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.templateMapper = templateMapper;
        this.playerLongTaskMapper = playerLongTaskMapper;
        this.rewardService = rewardService;
        this.costParser = costParser;
        this.facilityService = facilityService;
        this.goalService = goalService;
        this.realtimeEventService = realtimeEventService;
    }

    public LongTaskListResponse list(Long playerId) {
        playerService.requirePlayer(playerId);
        List<LongTaskTemplate> templates = enabledTemplates();
        Map<String, LongTaskTemplate> templateByCode = templateMapper.selectList(new LambdaQueryWrapper<LongTaskTemplate>()).stream()
                .collect(Collectors.toMap(LongTaskTemplate::getCode, Function.identity()));
        LocalDateTime now = LocalDateTime.now();
        List<PlayerLongTaskResponse> tasks = playerLongTaskMapper.selectList(new LambdaQueryWrapper<PlayerLongTask>()
                        .eq(PlayerLongTask::getPlayerId, playerId)
                        .orderByDesc(PlayerLongTask::getStartedAt)
                        .last("LIMIT 50"))
                .stream()
                .map(task -> toTaskResponse(task, templateByCode.get(task.getTemplateCode()), now))
                .toList();
        return new LongTaskListResponse(
                templates.stream().map(template -> toTemplateResponse(playerId, template)).toList(),
                tasks
        );
    }

    @Transactional
    public LongTaskActionResponse start(Long playerId, String templateCode) {
        playerService.requireNotInCultivation(playerId);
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
        if (!facilityService.hasTaskAccess(playerId, template.getCode())) {
            throw new BusinessException("请先解锁对应设施");
        }
        ensureSlotAvailable(playerId, template.getSlotType());
        LongTaskCost cost = costParser.parse(template.getCostJson());
        if (cost.spiritStone() > 0) {
            int updated = playerMapper.spendSpiritStone(playerId, cost.spiritStone());
            if (updated != 1) {
                throw new BusinessException("灵石不足，无法开始长期任务");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        PlayerLongTask task = new PlayerLongTask();
        task.setId(IdWorker.getId());
        task.setPlayerId(playerId);
        task.setTemplateCode(template.getCode());
        task.setStatus("RUNNING");
        task.setSlotType(template.getSlotType());
        task.setCostJson(template.getCostJson());
        task.setRewardJson(template.getRewardJson());
        task.setStartedAt(now);
        task.setFinishAt(now.plusMinutes(template.getDurationMinutes()));
        playerLongTaskMapper.insert(task);

        PlayerProfileResponse player = playerService.toProfile(playerService.requirePlayer(playerId));
        PlayerLongTaskResponse taskResponse = toTaskResponse(task, template, now);
        notifyPlayerState(playerId);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.LONG_TASK_UPDATED);
        return new LongTaskActionResponse(taskResponse, null, player, List.of("已开始" + template.getName()));
    }

    @Transactional
    public LongTaskActionResponse claim(Long playerId, Long taskId) {
        playerService.requireNotInCultivation(playerId);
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
        RewardSummary reward = rewardService.grant(playerId, task.getRewardJson(), "LONG_TASK", String.valueOf(taskId));
        goalService.recordAction(playerId, "LONG_TASK", 1, "{\"taskCode\":\"" + template.getCode() + "\"}");
        PlayerLongTask claimedTask = requireTask(playerId, taskId);
        PlayerProfileResponse player = playerService.toProfile(playerService.requirePlayer(playerId));
        List<String> messages = reward.messages().isEmpty()
                ? List.of("领取完成")
                : reward.messages();
        notifyPlayerState(playerId);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.LONG_TASK_UPDATED);
        return new LongTaskActionResponse(toTaskResponse(claimedTask, template, now), reward, player, messages);
    }

    @Transactional
    public LongTaskActionResponse cancel(Long playerId, Long taskId) {
        playerService.requireNotInCultivation(playerId);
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
        return new LongTaskActionResponse(toTaskResponse(canceledTask, template, now), null, player, List.of("已取消" + template.getName()));
    }

    private void notifyPlayerState(Long playerId) {
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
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

    private LongTaskTemplateResponse toTemplateResponse(Long playerId, LongTaskTemplate template) {
        boolean available = facilityService.hasTaskAccess(playerId, template.getCode());
        return new LongTaskTemplateResponse(
                template.getCode(),
                template.getName(),
                template.getTaskType(),
                template.getDurationMinutes(),
                template.getCostJson(),
                template.getRewardJson(),
                template.getSlotType(),
                available,
                available ? "" : "请先解锁对应设施"
        );
    }

    private PlayerLongTaskResponse toTaskResponse(PlayerLongTask task, LongTaskTemplate template, LocalDateTime now) {
        String status = displayStatus(task, now);
        long remainingSeconds = "RUNNING".equals(status)
                ? Math.max(0, Duration.between(now, task.getFinishAt()).toSeconds())
                : 0;
        return new PlayerLongTaskResponse(
                String.valueOf(task.getId()),
                task.getTemplateCode(),
                template == null ? task.getTemplateCode() : template.getName(),
                template == null ? "UNKNOWN" : template.getTaskType(),
                status,
                task.getSlotType(),
                task.getCostJson(),
                task.getRewardJson(),
                task.getStartedAt(),
                task.getFinishAt(),
                task.getClaimedAt(),
                task.getCanceledAt(),
                remainingSeconds
        );
    }

    private String displayStatus(PlayerLongTask task, LocalDateTime now) {
        if ("RUNNING".equals(task.getStatus()) && !task.getFinishAt().isAfter(now)) {
            return "READY";
        }
        return task.getStatus();
    }
}
