package com.xiuxian.game.progression.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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
    private final ObjectMapper objectMapper = new ObjectMapper();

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
        Player player = playerService.requirePlayer(playerId);
        List<DailyTaskTemplate> templates = taskTemplateMapper.selectList(new LambdaQueryWrapper<DailyTaskTemplate>()
                .eq(DailyTaskTemplate::getEnabled, 1)
                .orderByAsc(DailyTaskTemplate::getId))
                .stream()
                .filter(template -> realmAccessible(player, template))
                .toList();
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
        if (inventoryService.hasUsablePill(player.getId())) {
            return new RecommendationResponse("USE_PILL", "使用背包丹药", "背包中有可用丹药，适合出战或突破前整理状态。", "/inventory");
        }
        for (DailyTaskResponse task : tasks) {
            if ("EXPLORE".equals(task.taskType()) && !task.completed()) {
                if ("DAILY_MARKET_PATTERN_LEDGER".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "追踪青云墨账", "今日目标需要完成青云墨账，去青云坊核对丹纹墨价，把潮墨价目、残拓和墨样归入坊市小册。", "/explore?chainCode=MARKET_PATTERN_LEDGER");
                }
                if ("DAILY_MARKET_PATTERN_LEDGER_REVIEW".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "复核青云墨账", "今日目标需要完成墨账复核，去青云坊按新归档的丹纹墨账取一份潮墨样本，接回坊市与制符循环。", "/explore?event=MARKET_PATTERN_LEDGER_REVIEW");
                }
                if ("DAILY_FERRY_TIDEWARD_STOCK".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "备好避潮丹", "今日目标需要完成避潮备药，去清溪渡口按潮位价购入一枚避潮丹，把水路补给接回炼丹和探索循环。", "/explore?event=FERRY_TIDEWARD_STOCK");
                }
                if ("DAILY_MINE_BRACER_CACHE".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "整理护脉残匣", "今日目标需要处理护脉残匣，去黑石矿脉撬取铁脉心，补上护脉腕甲与矿脉炼器材料循环。", "/explore?event=MINE_BRACER_CACHE");
                }
                if ("DAILY_MINE_SWORD_BLANK".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "撬取剑坯锋意", "今日目标需要处理剑坯矿槽，去黑石矿脉撬出锋意碎片，把黑铁矿气与遗迹剑片接回丹光小剑前置循环。", "/explore?event=MINE_SWORD_BLANK_SLOT");
                }
                if ("DAILY_MINE_SWORD_SIGIL_RETURN_SLOT".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "复测矿槽回印", "今日目标需要完成矿槽回印复测，佩印复校后回黑石矿脉沉定剑印回痕，把旧槽样本接回宗门登记与定槽派遣。", "/explore?event=MINE_SWORD_SIGIL_RETURN_SLOT");
                }
                if ("DAILY_WASTE_BONE_CACHE".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "破开焦骨藏匣", "今日目标需要处理焦骨藏匣，去炎荒外缘破开旧匣取焦骨板，再把灰骨粉接回筑基火行炼制循环。", "/explore?event=WASTE_BONE_CACHE");
                }
                if ("DAILY_CORE_LIGHT_CLUE".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "追索丹光线索", "今日目标需要完成丹光照影线索，去断碑遗迹追索丹纹初照、试压石阶和照影台门的金丹线索。", "/explore?chainCode=CORE_LIGHT_CLUE");
                }
                if ("DAILY_RUINS_CORE_LIGHT_FILAMENT".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "收拢丹光细缕", "今日目标需要在断碑遗迹收拢丹光细缕，稳住金丹气机后带回丹光碎片，接上照影台材料循环。", "/explore?event=RUINS_CORE_LIGHT_FILAMENT");
                }
                if ("DAILY_RUINS_DAIS_SWORD_MARK".equals(task.code())) {
                    return new RecommendationResponse("EXPLORE", "追摹台边剑痕", "今日目标需要循剑痕引光，去断碑遗迹追摹台边剑痕，把遗迹剑片与丹光炼器路线接回丹光小剑。", "/explore?event=RUINS_DAIS_SWORD_MARK");
                }
                return new RecommendationResponse("EXPLORE", "前往当前地块", "查看脚下地块的资源、敌踪和风险，再选择采集、搜索或挑战。", "/world");
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("LONG_TASK".equals(task.taskType()) && !task.completed()) {
                if ("DAILY_ASH_BELL_TUNING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排灰响调炉", "今日目标需要完成灰响调炉，去炼器台温养灰响铃余韵，把炉心灰晶与焦骨板接回筑基符器循环。", "/long-tasks");
                }
                if ("DAILY_ASH_HEARTH_STILLNESS".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排熔窟定息", "今日目标需要完成熔窟定息，去洞府稳住炉心灰晶与火息，把补给炼制和洞府调息接回筑基中段循环。", "/long-tasks");
                }
                if ("DAILY_MINE_SWORD_BLANK_TEMPERING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排剑坯温养", "今日目标需要完成剑坯温养，去炼器台把黑石矿脉带回的剑坯锋意温稳，为后续丹光小剑准备遗迹剑片。", "/long-tasks");
                }
                if ("DAILY_MINE_SWORD_TRIAL_REFORGE".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排试剑回炉", "今日目标需要完成试剑回炉，去炼器台复核矿槽试剑影留下的剑痕，把黑铁矿气和遗迹剑片循环接稳。", "/long-tasks");
                }
                if ("DAILY_MINE_SWORD_DOSSIER_PROOFING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排卷宗校样", "今日目标需要完成试剑卷宗校样，去炼器台复核宗门抄录的黑铁矿账和遗迹剑片残注，把卷宗样本整理成可重复校验的筑基材料循环。", "/long-tasks");
                }
                if ("DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排剑印复校", "今日目标需要完成试剑剑印复校，去炼器台把佩印后的黑铁矿账、咸灵墨痕和剑印余意重新对齐。", "/long-tasks");
                }
                if ("DAILY_MINE_SWORD_SIGIL_ANCHOR".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排回印定槽", "今日目标需要完成回印定槽，去炼器台把矿槽回印样本、咸灵墨和遗迹剑片压成可佩戴的筑基定槽钉。", "/long-tasks");
                }
                if ("DAILY_CORE_LIGHT_TEMPERING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排照影温养", "今日目标需要完成金丹照影温养，去洞府收束初成金丹的外放灵压，把熔窟定息丹和丹光碎片循环接稳。", "/long-tasks");
                }
                if ("DAILY_CORE_LIGHT_EDGE_TUNING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排丹光试锋", "今日目标需要完成丹光试锋，去炼器台温养丹光小剑，把遗迹剑片与丹光碎片接回金丹初期炼器循环。", "/long-tasks");
                }
                if ("DAILY_CORE_PATTERN_TUNING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排回廊调纹", "今日目标需要完成回廊调纹，先去炼器台把丹纹回廊余痕调成可重复派遣的稳纹路线。", "/long-tasks");
                }
                if ("DAILY_CORE_PATTERN_CHARM_TEMPERING".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排定佩温养", "今日目标需要完成定佩温养，去炼器台把丹纹定佩、潮灵墨和丹光碎片接成稳定的金丹期护身循环。", "/long-tasks");
                }
                if ("DAILY_CORE_PATTERN_CHARM_PATROL".equals(task.code())) {
                    return new RecommendationResponse("LONG_TASK", "安排定佩巡纹", "今日目标需要完成定佩巡纹，去炼器台复核丹纹定佩的回压痕路，维持潮灵墨与丹光碎片的后续循环。", "/long-tasks");
                }
                return new RecommendationResponse("LONG_TASK", "安排长期派遣", "今日目标需要完成长期派遣，优先查看洞府、灵田或炼器台已解锁的任务。", "/long-tasks");
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("SECT_CONTRIBUTION".equals(task.taskType()) && !task.completed()) {
                if ("DAILY_SECT_MINE_SWORD_BLANK".equals(task.code())) {
                    return new RecommendationResponse("SECT_CONTRIBUTION", "校验矿槽剑坯", "今日目标需要完成矿槽剑坯宗门校验，去宗门领取校验差事，把剑坯样本接回宗门贡献与丹光小剑前置循环。", "/sect");
                }
                if ("DAILY_SECT_MINE_SWORD_TRIAL_REVIEW".equals(task.code())) {
                    return new RecommendationResponse("SECT_CONTRIBUTION", "复核矿槽试剑", "今日目标需要完成矿槽试剑宗门复核，去宗门提交试剑回炉记录，把温锋剑的筑基试剑结果归档。", "/sect");
                }
                if ("DAILY_SECT_MINE_SWORD_DOSSIER_COPY".equals(task.code())) {
                    return new RecommendationResponse("SECT_CONTRIBUTION", "抄录试剑卷宗", "今日目标需要完成试剑卷宗抄录，去宗门把矿槽试剑卷宗备份成册，接稳黑铁矿和遗迹剑片的后续材料循环。", "/sect");
                }
                if ("DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE".equals(task.code())) {
                    return new RecommendationResponse("SECT_CONTRIBUTION", "登记回印样本", "今日目标需要完成回印样本登记，去宗门把矿槽回印旧路写入卷宗，给后续回印定槽派遣留下样本。", "/sect");
                }
                return new RecommendationResponse("SECT_CONTRIBUTION", "处理宗门事务", "今日目标需要获得宗门贡献，优先查看宗门任务、资源点或可提交的巡查差事。", "/sect");
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("BATTLE".equals(task.taskType()) && !task.completed()) {
                if ("DAILY_MINE_SWORD_TRIAL_SHADE".equals(task.code())) {
                    return new RecommendationResponse("BATTLE", "试剑矿槽残影", "今日目标需要击破矿槽试剑影，去斗法页挑战黑石矿脉旧剑槽残影，把温锋初淬后的筑基战力校验完。", "/battle?npc=3015&sourceType=DAILY_TASK&sourceName=%E7%9F%BF%E6%A7%BD%E8%AF%95%E5%89%91");
                }
                return new RecommendationResponse("BATTLE", "挑战低阶 NPC", "通过战斗获取掉落并推进每日战斗目标。", "/battle");
            }
        }
        for (DailyTaskResponse task : tasks) {
            if ("PROFESSION_CRAFT".equals(task.taskType()) && !task.completed()) {
                if ("DAILY_CORE_SEED_PILL".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "炼制凝丹引", "今日目标需要炼制凝丹引，先确认炉心灰晶、熔窟定息丹和遗迹剑片是否齐备。", "/professions");
                }
                if ("DAILY_CORE_PRESSURE_PILL".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "炼制丹压丸", "今日目标需要炼制丹压丸，先确认丹光碎片、熔窟定息丹和咸灵墨是否齐备。", "/professions");
                }
                if ("DAILY_CORE_LIGHT_SWORD".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "锻造丹光小剑", "今日目标需要锻造丹光小剑，先确认丹光碎片、遗迹剑片和炉心灰晶是否齐备。", "/professions");
                }
                if ("DAILY_MINE_SWORD_BLANK_EDGE".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "锻造矿槽温锋剑", "今日目标需要锻造矿槽温锋剑，先确认遗迹剑片、黑铁矿和铁脉心是否齐备，把剑坯温养接成筑基过渡武器。", "/professions");
                }
                if ("DAILY_MINE_SWORD_DOSSIER_SIGIL".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "锻造试剑校样剑印", "今日目标需要锻造试剑校样剑印，先确认黑铁矿、遗迹剑片和咸灵墨是否齐备，把卷宗校样接成筑基护符循环。", "/professions");
                }
                if ("DAILY_CORE_PATTERN_TALISMAN".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "绘制丹纹护符", "今日目标需要绘制丹纹护符，先确认丹光碎片、咸灵墨和灰响铃是否齐备。", "/professions");
                }
                if ("DAILY_CORE_PATTERN_SETTLED_CHARM".equals(task.code())) {
                    return new RecommendationResponse("PROFESSION_CRAFT", "重调丹纹定佩", "今日目标需要重调丹纹定佩，先确认丹纹护符、丹光碎片和潮灵墨是否齐备。", "/professions");
                }
                return new RecommendationResponse("PROFESSION_CRAFT", "处理副业炼制", "今日目标需要完成副业炼制，先检查配方材料和成功率。", "/professions");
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

    private record DailyTaskCondition(Map<String, String> detail) {
    }
}
