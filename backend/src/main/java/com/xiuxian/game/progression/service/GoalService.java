package com.xiuxian.game.progression.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.dto.ClaimTaskResponse;
import com.xiuxian.game.progression.dto.DailyTaskResponse;
import com.xiuxian.game.progression.dto.RecommendationResponse;
import com.xiuxian.game.progression.dto.TodayGoalsResponse;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.entity.PlayerDailyTask;
import com.xiuxian.game.progression.mapper.DailyTaskTemplateMapper;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.mapper.PlayerDailyTaskMapper;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoalService {

    private final PlayerService playerService;
    private final DailyTaskTemplateMapper taskTemplateMapper;
    private final PlayerDailyTaskMapper playerDailyTaskMapper;
    private final PlayerActionLogMapper actionLogMapper;
    private final RewardService rewardService;
    private final InventoryService inventoryService;
    private final WorldService worldService;
    private final AchievementService achievementService;
    private final RealtimeEventService realtimeEventService;

    public GoalService(
            PlayerService playerService,
            DailyTaskTemplateMapper taskTemplateMapper,
            PlayerDailyTaskMapper playerDailyTaskMapper,
            PlayerActionLogMapper actionLogMapper,
            RewardService rewardService,
            @Lazy InventoryService inventoryService,
            WorldService worldService,
            @Lazy AchievementService achievementService,
            RealtimeEventService realtimeEventService
    ) {
        this.playerService = playerService;
        this.taskTemplateMapper = taskTemplateMapper;
        this.playerDailyTaskMapper = playerDailyTaskMapper;
        this.actionLogMapper = actionLogMapper;
        this.rewardService = rewardService;
        this.inventoryService = inventoryService;
        this.worldService = worldService;
        this.achievementService = achievementService;
        this.realtimeEventService = realtimeEventService;
    }

    @Transactional
    public TodayGoalsResponse today(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<DailyTaskResponse> tasks = ensureTodayTasks(playerId);
        WorldStateResponse worldState = worldService.today();
        return new TodayGoalsResponse(tasks, recommendation(player, tasks), worldState.name() + "：" + worldState.summary());
    }

    @Transactional
    public ClaimTaskResponse claim(Long playerId, String taskCode) {
        playerService.requireNotInCultivation(playerId);
        List<DailyTaskResponse> tasks = ensureTodayTasks(playerId);
        PlayerDailyTask task = requireTodayTask(playerId, taskCode);
        DailyTaskTemplate template = requireTemplate(taskCode);
        if (task.getProgress() < template.getTargetCount()) {
            throw new BusinessException("目标尚未完成");
        }
        if (Integer.valueOf(1).equals(task.getClaimed())) {
            throw new BusinessException("奖励已领取");
        }
        int claimed = playerDailyTaskMapper.update(null, new UpdateWrapper<PlayerDailyTask>()
                .eq("id", task.getId())
                .eq("player_id", playerId)
                .eq("task_code", taskCode)
                .eq("task_date", LocalDate.now())
                .eq("claimed", 0)
                .ge("progress", template.getTargetCount())
                .set("claimed", 1));
        if (claimed != 1) {
            throw new BusinessException("奖励已领取");
        }
        task.setClaimed(1);
        RewardSummary reward = rewardService.grant(playerId, template.getRewardJson(), "DAILY_TASK", taskCode);
        DailyTaskResponse response = toResponse(template, task);
        notifyGoalState(playerId);
        return new ClaimTaskResponse(response, reward, playerService.profile(playerId));
    }

    @Transactional
    public void recordAction(Long playerId, String actionType, int value, String detailJson) {
        playerService.requirePlayer(playerId);
        ensureTodayTasks(playerId);
        PlayerActionLog log = new PlayerActionLog();
        log.setId(IdWorker.getId());
        log.setPlayerId(playerId);
        log.setActionType(actionType);
        log.setActionValue(Math.max(1, value));
        log.setDetailJson(detailJson);
        log.setCreatedAt(LocalDateTime.now());
        actionLogMapper.insert(log);

        List<PlayerDailyTask> tasks = playerDailyTaskMapper.selectList(new LambdaQueryWrapper<PlayerDailyTask>()
                .eq(PlayerDailyTask::getPlayerId, playerId)
                .eq(PlayerDailyTask::getTaskDate, LocalDate.now()));
        for (PlayerDailyTask task : tasks) {
            DailyTaskTemplate template = taskTemplateMapper.selectOne(new LambdaQueryWrapper<DailyTaskTemplate>()
                    .eq(DailyTaskTemplate::getCode, task.getTaskCode())
                    .eq(DailyTaskTemplate::getTaskType, actionType)
                    .eq(DailyTaskTemplate::getEnabled, 1));
            if (template == null) {
                continue;
            }
            if (task.getProgress() < template.getTargetCount()) {
                playerDailyTaskMapper.incrementProgress(
                        task.getId(),
                        playerId,
                        task.getTaskCode(),
                        task.getTaskDate(),
                        Math.max(1, value),
                        template.getTargetCount()
                );
            }
        }
        achievementService.recordAction(playerId, actionType, Math.max(1, value), detailJson);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
    }

    private void notifyGoalState(Long playerId) {
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
    }

    public RecommendationResponse recommendations(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        return recommendation(player, ensureTodayTasks(playerId));
    }

    private List<DailyTaskResponse> ensureTodayTasks(Long playerId) {
        LocalDate today = LocalDate.now();
        List<DailyTaskTemplate> templates = taskTemplateMapper.selectList(new LambdaQueryWrapper<DailyTaskTemplate>()
                .eq(DailyTaskTemplate::getEnabled, 1)
                .orderByAsc(DailyTaskTemplate::getId));
        for (DailyTaskTemplate template : templates) {
            PlayerDailyTask existing = playerDailyTaskMapper.selectOne(new LambdaQueryWrapper<PlayerDailyTask>()
                    .eq(PlayerDailyTask::getPlayerId, playerId)
                    .eq(PlayerDailyTask::getTaskCode, template.getCode())
                    .eq(PlayerDailyTask::getTaskDate, today));
            if (existing != null) {
                continue;
            }
            PlayerDailyTask task = new PlayerDailyTask();
            task.setId(IdWorker.getId());
            task.setPlayerId(playerId);
            task.setTaskCode(template.getCode());
            task.setProgress(0);
            task.setClaimed(0);
            task.setTaskDate(today);
            playerDailyTaskMapper.insert(task);
        }
        return templates.stream()
                .map(template -> toResponse(template, requireTodayTask(playerId, template.getCode())))
                .toList();
    }

    private RecommendationResponse recommendation(Player player, List<DailyTaskResponse> tasks) {
        for (DailyTaskResponse task : tasks) {
            if (task.completed() && !task.claimed()) {
                return new RecommendationResponse("CLAIM", "领取今日目标奖励", "已有目标完成，先领取奖励扩大资源优势。", "/");
            }
        }
        if (player.getExp() >= playerService.nextBreakthroughExp(player)) {
            return new RecommendationResponse("BREAKTHROUGH", "准备突破", "修为已经达到当前境界要求，可以尝试突破。", "/");
        }
        if (inventoryService.hasUsablePill(player.getId())) {
            return new RecommendationResponse("USE_PILL", "使用背包丹药", "背包中有可用丹药，适合出战或突破前整理状态。", "/inventory");
        }
        for (DailyTaskResponse task : tasks) {
            if ("EXPLORE".equals(task.taskType()) && !task.completed()) {
                return new RecommendationResponse("EXPLORE", "前往当前地块", "查看脚下地块的资源、敌踪和风险，再选择采集、搜索或挑战。", "/world");
            }
        }
        return new RecommendationResponse("BATTLE", "挑战低阶 NPC", "通过战斗获取掉落并推进每日战斗目标。", "/battle");
    }

    private PlayerDailyTask requireTodayTask(Long playerId, String taskCode) {
        PlayerDailyTask task = playerDailyTaskMapper.selectOne(new LambdaQueryWrapper<PlayerDailyTask>()
                .eq(PlayerDailyTask::getPlayerId, playerId)
                .eq(PlayerDailyTask::getTaskCode, taskCode)
                .eq(PlayerDailyTask::getTaskDate, LocalDate.now()));
        if (task == null) {
            throw new BusinessException("今日目标不存在");
        }
        return task;
    }

    private DailyTaskTemplate requireTemplate(String taskCode) {
        DailyTaskTemplate template = taskTemplateMapper.selectOne(new LambdaQueryWrapper<DailyTaskTemplate>()
                .eq(DailyTaskTemplate::getCode, taskCode)
                .eq(DailyTaskTemplate::getEnabled, 1));
        if (template == null) {
            throw new BusinessException("目标模板不存在");
        }
        return template;
    }

    private DailyTaskResponse toResponse(DailyTaskTemplate template, PlayerDailyTask task) {
        int progress = Math.min(task.getProgress(), template.getTargetCount());
        return new DailyTaskResponse(
                template.getCode(),
                template.getName(),
                template.getTaskType(),
                progress,
                template.getTargetCount(),
                progress >= template.getTargetCount(),
                Integer.valueOf(1).equals(task.getClaimed()),
                template.getRewardJson()
        );
    }
}
