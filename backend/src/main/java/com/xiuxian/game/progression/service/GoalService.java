package com.xiuxian.game.progression.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.common.util.GameTime;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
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
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.common.constant.GameRoutes;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoalService {

    private final PlayerService playerService;
    private final DailyTaskTemplateMapper taskTemplateMapper;
    private final PlayerDailyTaskMapper playerDailyTaskMapper;
    private final PlayerActionLogMapper actionLogMapper;
    private final RewardRuleGrantService rewardRuleGrantService;
    private final RewardCostRulePreviewService rulePreviewService;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final WorldService worldService;
    private final AchievementService achievementService;
    private final RealtimeEventService realtimeEventService;
    private final ObjectMapper objectMapper;

    @Autowired
    public GoalService(
            PlayerService playerService,
            DailyTaskTemplateMapper taskTemplateMapper,
            PlayerDailyTaskMapper playerDailyTaskMapper,
            PlayerActionLogMapper actionLogMapper,
            RewardRuleGrantService rewardRuleGrantService,
            RewardCostRulePreviewService rulePreviewService,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            WorldService worldService,
            AchievementService achievementService,
            RealtimeEventService realtimeEventService,
            ObjectMapper objectMapper
    ) {
        this.playerService = playerService;
        this.taskTemplateMapper = taskTemplateMapper;
        this.playerDailyTaskMapper = playerDailyTaskMapper;
        this.actionLogMapper = actionLogMapper;
        this.rewardRuleGrantService = rewardRuleGrantService;
        this.rulePreviewService = rulePreviewService;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.worldService = worldService;
        this.achievementService = achievementService;
        this.realtimeEventService = realtimeEventService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public TodayGoalsResponse today(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<DailyTaskResponse> tasks = ensureTodayTasks(player);
        WorldStateResponse worldState = worldService.today();
        return new TodayGoalsResponse(tasks, recommendation(player, tasks), worldState.name() + "：" + worldState.summary());
    }

    @Transactional
    public ClaimTaskResponse claim(Long playerId, String taskCode) {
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
                .eq("task_date", GameTime.today())
                .eq("claimed", 0)
                .ge("progress", template.getTargetCount())
                .set("claimed", 1));
        if (claimed != 1) {
            throw new BusinessException("奖励已领取");
        }
        task.setClaimed(1);
        RewardSummary reward = rewardRuleGrantService.grantDailyTask(playerId, template);
        DailyTaskResponse response = toResponse(template, task);
        notifyGoalState(playerId);
        return new ClaimTaskResponse(response, reward, playerService.profile(playerId));
    }

    @Transactional
    public void recordAction(Long playerId, String actionType, int value, String detailJson) {
        Player player = playerService.requirePlayer(playerId);
        ensureTodayTasks(player);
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
                .eq(PlayerDailyTask::getTaskDate, GameTime.today()));
        if (tasks == null || tasks.isEmpty()) {
            achievementService.recordAction(playerId, actionType, Math.max(1, value), detailJson);
            realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
            return;
        }
        Map<String, DailyTaskTemplate> templateByCode = matchingTemplates(tasks, actionType);
        for (PlayerDailyTask task : tasks) {
            DailyTaskTemplate template = templateByCode.get(task.getTaskCode());
            if (template == null || !matchesCondition(template, detailJson)) {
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

    private boolean matchesCondition(DailyTaskTemplate template, String detailJson) {
        DailyTaskCondition condition = parseCondition(template.getConditionJson());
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

    private DailyTaskCondition parseCondition(String conditionJson) {
        if (conditionJson == null || conditionJson.isBlank() || "{}".equals(conditionJson)) {
            return new DailyTaskCondition(Map.of());
        }
        try {
            JsonNode root = objectMapper.readTree(conditionJson);
            if (root == null || !root.isObject()) {
                throw new BusinessException("每日目标条件配置错误");
            }
            Map<String, String> detail = new HashMap<>();
            JsonNode detailNode = root.path("detail");
            if (!detailNode.isMissingNode()) {
                if (!detailNode.isObject()) {
                    throw new BusinessException("每日目标 detail 条件必须是对象");
                }
                Iterator<Map.Entry<String, JsonNode>> fields = detailNode.fields();
                while (fields.hasNext()) {
                    Map.Entry<String, JsonNode> field = fields.next();
                    if (!field.getValue().isTextual()) {
                        throw new BusinessException("每日目标 detail 条件值必须是文本");
                    }
                    detail.put(field.getKey(), field.getValue().asText());
                }
            }
            return new DailyTaskCondition(detail);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("每日目标条件解析失败");
        }
    }

    private void notifyGoalState(Long playerId) {
        realtimeEventService.sendPlayerInventoryChanged(playerId,
                RealtimeEventService.GOALS_UPDATED);
    }

    public RecommendationResponse recommendations(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        return recommendation(player, ensureTodayTasks(player));
    }

    private List<DailyTaskResponse> ensureTodayTasks(Long playerId) {
        return ensureTodayTasks(playerService.requirePlayer(playerId));
    }

    private List<DailyTaskResponse> ensureTodayTasks(Player player) {
        LocalDate today = GameTime.today();
        Long playerId = player.getId();
        List<DailyTaskTemplate> templates = taskTemplateMapper.selectList(new LambdaQueryWrapper<DailyTaskTemplate>()
                .eq(DailyTaskTemplate::getEnabled, 1)
                .orderByAsc(DailyTaskTemplate::getId))
                .stream()
                .filter(template -> realmAccessible(player, template))
                .toList();
        Set<String> taskCodes = templates.stream()
                .map(DailyTaskTemplate::getCode)
                .collect(Collectors.toSet());
        Map<String, PlayerDailyTask> taskByCode = existingTodayTasks(playerId, today, taskCodes);
        List<PlayerDailyTask> missingTasks = new ArrayList<>();
        for (DailyTaskTemplate template : templates) {
            if (taskByCode.containsKey(template.getCode())) {
                continue;
            }
            PlayerDailyTask task = new PlayerDailyTask();
            task.setId(IdWorker.getId());
            task.setPlayerId(playerId);
            task.setTaskCode(template.getCode());
            task.setProgress(0);
            task.setClaimed(0);
            task.setTaskDate(today);
            missingTasks.add(task);
        }
        if (!missingTasks.isEmpty()) {
            taskByCode = createMissingTodayTasks(playerId, today, taskCodes, templates);
        }
        Map<String, PlayerDailyTask> responseTaskByCode = taskByCode;
        return templates.stream()
                .map(template -> toResponse(template, responseTaskByCode.get(template.getCode())))
                .toList();
    }

    private Map<String, PlayerDailyTask> createMissingTodayTasks(Long playerId, LocalDate today, Set<String> taskCodes, List<DailyTaskTemplate> templates) {
        playerService.lockPlayerForUpdate(playerId);
        Map<String, PlayerDailyTask> taskByCode = existingTodayTasks(playerId, today, taskCodes);
        List<PlayerDailyTask> missingTasks = new ArrayList<>();
        for (DailyTaskTemplate template : templates) {
            if (taskByCode.containsKey(template.getCode())) {
                continue;
            }
            PlayerDailyTask task = new PlayerDailyTask();
            task.setId(IdWorker.getId());
            task.setPlayerId(playerId);
            task.setTaskCode(template.getCode());
            task.setProgress(0);
            task.setClaimed(0);
            task.setTaskDate(today);
            missingTasks.add(task);
        }
        if (!missingTasks.isEmpty()) {
            playerDailyTaskMapper.insertIgnoreBatch(missingTasks);
            taskByCode = existingTodayTasks(playerId, today, taskCodes);
            for (PlayerDailyTask task : missingTasks) {
                taskByCode.putIfAbsent(task.getTaskCode(), task);
            }
        }
        return taskByCode;
    }

    private Map<String, PlayerDailyTask> existingTodayTasks(Long playerId, LocalDate today, Set<String> taskCodes) {
        if (taskCodes.isEmpty()) {
            return new HashMap<>();
        }
        List<PlayerDailyTask> existingTasks = playerDailyTaskMapper.selectList(new LambdaQueryWrapper<PlayerDailyTask>()
                .eq(PlayerDailyTask::getPlayerId, playerId)
                .eq(PlayerDailyTask::getTaskDate, today)
                .in(PlayerDailyTask::getTaskCode, taskCodes));
        if (existingTasks == null || existingTasks.isEmpty()) {
            return new HashMap<>();
        }
        return existingTasks.stream()
                .collect(Collectors.toMap(PlayerDailyTask::getTaskCode, Function.identity(), (left, right) -> left, HashMap::new));
    }

    private Map<String, DailyTaskTemplate> matchingTemplates(List<PlayerDailyTask> tasks, String actionType) {
        if (tasks == null || tasks.isEmpty()) {
            return Map.of();
        }
        Set<String> taskCodes = tasks.stream()
                .map(PlayerDailyTask::getTaskCode)
                .filter(code -> code != null && !code.isBlank())
                .collect(Collectors.toSet());
        if (taskCodes.isEmpty()) {
            return Map.of();
        }
        List<DailyTaskTemplate> templates = taskTemplateMapper.selectList(new LambdaQueryWrapper<DailyTaskTemplate>()
                .in(DailyTaskTemplate::getCode, taskCodes)
                .eq(DailyTaskTemplate::getTaskType, actionType)
                .eq(DailyTaskTemplate::getEnabled, 1));
        if (templates == null || templates.isEmpty()) {
            return Map.of();
        }
        return templates.stream()
                .collect(Collectors.toMap(DailyTaskTemplate::getCode, Function.identity(), (left, right) -> left));
    }

    private boolean realmAccessible(Player player, DailyTaskTemplate template) {
        String requiredRealm = template.getRealmRequired() == null || template.getRealmRequired().isBlank()
                ? "QI_REFINING"
                : template.getRealmRequired();
        return playerService.realmIndex(player.getRealm()) >= playerService.realmIndex(requiredRealm);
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
        if (hasUsablePill(player.getId())) {
            return new RecommendationResponse("USE_PILL", "使用背包丹药", "背包中有可用丹药，适合出战或突破前整理状态。", GameRoutes.INVENTORY);
        }
        for (DailyTaskResponse task : tasks) {
            if ("EXPLORE".equals(task.taskType()) && !task.completed()) {
                return taskRecommendation(task, "EXPLORE", "前往当前地块", "查看脚下地块的资源、敌踪和风险，再选择采集、搜索或挑战。", GameRoutes.WORLD);
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("LONG_TASK".equals(task.taskType()) && !task.completed()) {
                return taskRecommendation(task, "LONG_TASK", "安排长期派遣", "今日目标需要完成长期派遣，优先查看洞府、灵田或炼器台已解锁的任务。", GameRoutes.LONG_TASKS);
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("SECT_CONTRIBUTION".equals(task.taskType()) && !task.completed()) {
                return taskRecommendation(task, "SECT_CONTRIBUTION", "处理宗门事务", "今日目标需要获得宗门贡献，优先查看宗门任务、资源点或可提交的巡查差事。", GameRoutes.SECT);
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("BATTLE".equals(task.taskType()) && !task.completed()) {
                return taskRecommendation(task, "BATTLE", "处理世界敌踪", "回到世界地标，从敌踪或核心守关进入斗法并推进每日战斗目标。", GameRoutes.WORLD_ENCOUNTER);
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("PROFESSION_CRAFT".equals(task.taskType()) && !task.completed()) {
                return taskRecommendation(task, "PROFESSION_CRAFT", "处理副业炼制", "今日目标需要完成副业炼制，先检查配方材料和成功率。", GameRoutes.PROFESSIONS);
            }
        }
        return new RecommendationResponse("BATTLE", "处理世界敌踪", "回到世界地标，从敌踪或核心守关进入斗法并推进每日战斗目标。", GameRoutes.WORLD_ENCOUNTER);
    }

    private RecommendationResponse taskRecommendation(DailyTaskResponse task, String action, String fallbackTitle, String fallbackDescription, String fallbackRoute) {
        String title = task.recommendationTitle() == null || task.recommendationTitle().isBlank() ? fallbackTitle : task.recommendationTitle();
        String description = task.shortDesc() == null || task.shortDesc().isBlank() ? fallbackDescription : task.shortDesc();
        String route = worldCenteredRoute(task.routeTarget() == null || task.routeTarget().isBlank() ? fallbackRoute : task.routeTarget());
        return new RecommendationResponse(action, title, description, route);
    }

    private String worldCenteredRoute(String route) {
        if (route == null || route.isBlank()) return route;
        if (route.equals(GameRoutes.BATTLE)) return GameRoutes.WORLD_ENCOUNTER;
        if (route.equals("/explore")) return GameRoutes.WORLD_CLUE;
        if (route.equals(GameRoutes.SECRET_REALM)) return GameRoutes.WORLD_SECRET_REALM;
        if (route.startsWith("/battle?npc=")) return GameRoutes.WORLD_ENCOUNTER;
        return route;
    }

    private boolean hasUsablePill(Long playerId) {
        List<PlayerItem> items = playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .gt(PlayerItem::getQuantity, 0));
        if (items == null || items.isEmpty()) {
            return false;
        }
        Set<Long> templateIds = items.stream()
                .map(PlayerItem::getItemTemplateId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (templateIds.isEmpty()) {
            return false;
        }
        Long count = itemTemplateMapper.selectCount(new LambdaQueryWrapper<ItemTemplate>()
                .in(ItemTemplate::getId, templateIds)
                .eq(ItemTemplate::getItemType, "PILL")
                .eq(ItemTemplate::getEnabled, 1));
        return count != null && count > 0;
    }

    private PlayerDailyTask requireTodayTask(Long playerId, String taskCode) {
        PlayerDailyTask task = playerDailyTaskMapper.selectOne(new LambdaQueryWrapper<PlayerDailyTask>()
                .eq(PlayerDailyTask::getPlayerId, playerId)
                .eq(PlayerDailyTask::getTaskCode, taskCode)
                .eq(PlayerDailyTask::getTaskDate, GameTime.today()));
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
                rulePreviewService.rewardPreview("DAILY_TASK", template.getCode()),
                template.getRecommendationTitle(),
                template.getRouteTarget(),
                template.getShortDesc()
        );
    }

    private record DailyTaskCondition(Map<String, String> detail) {
    }
}
