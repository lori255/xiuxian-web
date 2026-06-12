package com.xiuxian.game.exploration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.battle.event.SecretRealmBattleFinishedEvent;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cost.model.CostConsumeSummary;
import com.xiuxian.game.cost.service.CostRuleConsumeService;
import com.xiuxian.game.exploration.dto.SecretRealmResponse;
import com.xiuxian.game.exploration.entity.PlayerSecretRun;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.mapper.PlayerSecretRunMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecretRealmService {
    private final SecretRealmTemplateMapper templateMapper;
    private final PlayerSecretRunMapper runMapper;
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerPositionMapper playerPositionMapper;
    private final MapNodeMapper mapNodeMapper;
    private final RewardRuleGrantService rewardRuleGrantService;
    private final CostRuleConsumeService costRuleConsumeService;
    private final GoalService goalService;
    private final WorldService worldService;
    private final WorldMapService worldMapService;
    private final BattleService battleService;
    private final ExplorationAttemptService explorationAttemptService;
    private final ObjectMapper objectMapper;
    private final RealtimeEventService realtimeEventService;

    public SecretRealmService(
            SecretRealmTemplateMapper templateMapper,
            PlayerSecretRunMapper runMapper,
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerPositionMapper playerPositionMapper,
            MapNodeMapper mapNodeMapper,
            RewardRuleGrantService rewardRuleGrantService,
            CostRuleConsumeService costRuleConsumeService,
            GoalService goalService,
            WorldService worldService,
            WorldMapService worldMapService,
            BattleService battleService,
            ExplorationAttemptService explorationAttemptService,
            ObjectMapper objectMapper,
            RealtimeEventService realtimeEventService
    ) {
        this.templateMapper = templateMapper;
        this.runMapper = runMapper;
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerPositionMapper = playerPositionMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.rewardRuleGrantService = rewardRuleGrantService;
        this.costRuleConsumeService = costRuleConsumeService;
        this.goalService = goalService;
        this.worldService = worldService;
        this.worldMapService = worldMapService;
        this.battleService = battleService;
        this.explorationAttemptService = explorationAttemptService;
        this.objectMapper = objectMapper;
        this.realtimeEventService = realtimeEventService;
    }

    public SecretRealmResponse active(Long playerId) {
        playerService.requirePlayer(playerId);
        expireOldRuns(playerId);
        PlayerSecretRun run = runMapper.selectOne(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .in(PlayerSecretRun::getStatus, List.of("ACTIVE", "WAITING_BATTLE", "READY_TO_CLAIM"))
                .and(wrapper -> wrapper.eq(PlayerSecretRun::getStatus, "READY_TO_CLAIM")
                        .or()
                        .gt(PlayerSecretRun::getExpiresAt, LocalDateTime.now()))
                .orderByDesc(PlayerSecretRun::getCreatedAt)
                .last("LIMIT 1"));
        return run == null ? null : toResponse(run, List.of());
    }

    @Transactional
    public SecretRealmResponse start(Long playerId, String requestedCode) {
        Player player = playerService.requirePlayer(playerId);        ensureNoActiveRun(playerId);
        MapNode node = requireCurrentNode(playerId);
        SecretRealmTemplate template = requestedCode == null || requestedCode.isBlank()
                ? matchTemplate(node, player)
                : requireTemplate(requestedCode);
        if (!entranceMatches(template, node)) {
            throw new BusinessException("当前地标暂无该秘境入口");
        }
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(template.getMinRealm())) {
            throw new BusinessException("境界不足，暂不能进入该秘境");
        }
        PlayerExplorationState state = explorationAttemptService.ensureTodayState(playerId);
        explorationAttemptService.validateAvailable(playerId, state);
        CostConsumeSummary entryCost = consumeEntryCost(playerId, template);
        if (!entryCost.messages().isEmpty()) {
            realtimeEventService.sendPlayerChanged(playerId);
        }
        explorationAttemptService.consumeAttempt(state);
        PlayerSecretRun run = new PlayerSecretRun();
        run.setId(IdWorker.getId());
        run.setPlayerId(playerId);
        run.setRealmCode(template.getCode());
        run.setNodeId(node.getId());
        run.setCurrentStep(0);
        run.setStatus("ACTIVE");
        run.setRewardsJson("[]");
        run.setExpiresAt(LocalDateTime.now().plusHours(2));
        runMapper.insert(run);
        List<String> messages = new ArrayList<>();
        messages.addAll(entryCost.messages());
        messages.add("从" + entranceText(node) + "进入秘境：" + template.getName());
        return toResponse(run, messages);
    }

    @Transactional
    public SecretRealmResponse advance(Long playerId) {
        PlayerSecretRun run = requireActiveRun(playerId);
        SecretRealmTemplate template = requireTemplate(run.getRealmCode());
        int nextStep = run.getCurrentStep() + 1;
        if (nextStep > template.getStepCount()) {
            throw new BusinessException("秘境已抵达尽头，请结算");
        }
        JsonNode step = stepSpec(template, nextStep);
        if (isBattleStep(step)) {
            MapNode entranceNode = mapNodeMapper.selectById(run.getNodeId());
            NpcTemplate guardian = worldMapService.scaledNpcTemplate(stepNpcTemplateId(template, step), entranceNode);
            BattleRoom battleRoom = battleService.startNpcBattle(
                    playerId,
                    guardian,
                    "SECRET_REALM",
                    run.getId() + ":" + nextStep,
                    template.getName() + "·" + step.path("title").asText("守关战"));
            try {
                int updated = runMapper.update(null, new UpdateWrapper<PlayerSecretRun>()
                        .eq("id", run.getId())
                        .eq("player_id", playerId)
                        .eq("status", "ACTIVE")
                        .set("pending_step", nextStep)
                        .set("battle_room_id", battleRoom.roomId())
                        .set("status", "WAITING_BATTLE"));
                if (updated != 1) {
                    throw new BusinessException("秘境状态已变化，请重试");
                }
            } catch (RuntimeException exception) {
                battleService.discardStartedBattle(playerId, battleRoom.roomId());
                throw exception;
            }
            run.setPendingStep(nextStep);
            run.setBattleRoomId(battleRoom.roomId());
            run.setStatus("WAITING_BATTLE");
            return toResponse(run, List.of("遭遇守关战：" + step.path("title").asText("未知层"), "已开启真实战斗房间，胜利后继续推进秘境。"));
        }
        List<String> rewards = parseRewards(run.getRewardsJson());
        List<String> messages = new ArrayList<>();
        RewardSummary reward = grantStepReward(playerId, template, nextStep);
        rewards.addAll(reward.messages());
        messages.addAll(reward.messages());
        boolean finished = nextStep >= template.getStepCount();
        int updated = runMapper.update(null, new UpdateWrapper<PlayerSecretRun>()
                .eq("id", run.getId())
                .eq("player_id", playerId)
                .eq("status", "ACTIVE")
                .set("current_step", nextStep)
                .set("rewards_json", writeRewards(rewards))
                .set("status", finished ? "READY_TO_CLAIM" : "ACTIVE")
                .set("completed_at", finished ? LocalDateTime.now() : null));
        if (updated != 1) {
            throw new BusinessException("秘境状态已变化，请重试");
        }
        run.setCurrentStep(nextStep);
        run.setRewardsJson(writeRewards(rewards));
        if (finished) {
            run.setStatus("READY_TO_CLAIM");
            run.setCompletedAt(LocalDateTime.now());
            messages.add("秘境已贯通，可结算首通与最终奖励");
        } else {
            messages.add("推进至第 " + nextStep + " 层：" + step.path("title").asText("未知层"));
        }
        goalService.recordAction(playerId, "SECRET_REALM", 1, actionDetail(run, template, "ADVANCE"));
        return toResponse(run, messages);
    }

    @Transactional
    public SecretRealmResponse retreat(Long playerId) {
        PlayerSecretRun run = requireOpenRun(playerId);
        if ("WAITING_BATTLE".equals(run.getStatus())) {
            throw new BusinessException("守关战进行中，请先完成战斗");
        }
        SecretRealmTemplate template = requireTemplate(run.getRealmCode());
        runMapper.update(null, new UpdateWrapper<PlayerSecretRun>()
                .eq("id", run.getId())
                .eq("player_id", playerId)
                .in("status", List.of("ACTIVE", "WAITING_BATTLE"))
                .set("status", "RETIRED")
                .set("pending_step", null)
                .set("battle_room_id", null)
                .set("completed_at", LocalDateTime.now()));
        run.setStatus("RETIRED");
        run.setPendingStep(null);
        run.setBattleRoomId(null);
        run.setCompletedAt(LocalDateTime.now());
        goalService.recordAction(playerId, "SECRET_REALM", 1, actionDetail(run, template, "RETREAT"));
        return toResponse(run, List.of("撤出秘境：" + template.getName()));
    }

    @EventListener
    @Transactional
    public void onSecretRealmBattleFinished(SecretRealmBattleFinishedEvent event) {
        BattleSource source = parseBattleSource(event.sourceId());
        if (source == null) {
            return;
        }
        PlayerSecretRun run = runMapper.selectById(source.runId());
        if (run == null
                || !event.playerId().equals(run.getPlayerId())
                || !"WAITING_BATTLE".equals(run.getStatus())
                || !source.step().equals(run.getPendingStep())
                || !event.roomId().equals(run.getBattleRoomId())) {
            return;
        }
        SecretRealmTemplate template = requireTemplate(run.getRealmCode());
        JsonNode step = stepSpec(template, source.step());

        if (event.victory()) {
            completeStep(run, template, step, source.step(), List.of("守关战胜利：" + step.path("title").asText("未知层")));
        } else {
            // 战败：重置为ACTIVE状态，保持当前进度不前进，允许重试或退出
            int updated = runMapper.update(null, new UpdateWrapper<PlayerSecretRun>()
                    .eq("id", run.getId())
                    .eq("player_id", run.getPlayerId())
                    .eq("status", "WAITING_BATTLE")
                    .set("status", "ACTIVE")
                    .set("pending_step", null)
                    .set("battle_room_id", null));
            if (updated == 1) {
                run.setStatus("ACTIVE");
                run.setPendingStep(null);
                run.setBattleRoomId(null);
            }
        }
    }

    @Transactional
    public SecretRealmResponse claim(Long playerId) {
        PlayerSecretRun run = runMapper.selectOne(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .eq(PlayerSecretRun::getStatus, "READY_TO_CLAIM")
                .orderByDesc(PlayerSecretRun::getCompletedAt)
                .last("LIMIT 1"));
        if (run == null) {
            throw new BusinessException("暂无可结算秘境");
        }
        SecretRealmTemplate template = requireTemplate(run.getRealmCode());
        boolean firstClear = !hasCompletedBefore(playerId, template.getCode(), run.getId());
        List<String> rewards = parseRewards(run.getRewardsJson());
        List<String> messages = new ArrayList<>();
        if (firstClear) {
            RewardSummary reward = grantFirstClearReward(playerId, template);
            rewards.addAll(reward.messages());
            messages.addAll(reward.messages());
        }
        int updated = runMapper.update(null, new UpdateWrapper<PlayerSecretRun>()
                .eq("id", run.getId())
                .eq("player_id", playerId)
                .eq("status", "READY_TO_CLAIM")
                .set("status", "CLAIMED")
                .set("rewards_json", writeRewards(rewards)));
        if (updated != 1) {
            throw new BusinessException("秘境奖励已结算");
        }
        run.setStatus("CLAIMED");
        run.setRewardsJson(writeRewards(rewards));
        messages.add("秘境结算完成：" + template.getName());
        messages.addAll(worldMapService.applyNodeSecretCleared(playerId, run.getNodeId()));
        worldService.recordChronicle(playerId, "SECRET_REALM_CLEAR", "通关" + template.getName(), "有修士贯通了" + template.getName() + "。", actionDetail(run, template, "CLAIM"));
        goalService.recordAction(playerId, "SECRET_REALM", 1, actionDetail(run, template, "CLAIM"));
        return toResponse(run, messages);
    }

    private void expireOldRuns(Long playerId) {
        runMapper.selectList(new LambdaQueryWrapper<PlayerSecretRun>()
                        .eq(PlayerSecretRun::getPlayerId, playerId)
                        .in(PlayerSecretRun::getStatus, List.of("ACTIVE", "WAITING_BATTLE"))
                        .le(PlayerSecretRun::getExpiresAt, LocalDateTime.now()))
                .forEach(run -> {
                    run.setStatus("EXPIRED");
                    runMapper.updateById(run);
                });
    }

    private void ensureNoActiveRun(Long playerId) {
        Long count = runMapper.selectCount(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .and(wrapper -> wrapper.eq(PlayerSecretRun::getStatus, "READY_TO_CLAIM")
                        .or()
                        .eq(PlayerSecretRun::getStatus, "WAITING_BATTLE")
                        .or()
                        .eq(PlayerSecretRun::getStatus, "ACTIVE")
                        .gt(PlayerSecretRun::getExpiresAt, LocalDateTime.now())));
        if (count != null && count > 0) {
            throw new BusinessException("已有进行中的秘境");
        }
    }

    private PlayerSecretRun requireActiveRun(Long playerId) {
        PlayerSecretRun run = runMapper.selectOne(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .eq(PlayerSecretRun::getStatus, "ACTIVE")
                .gt(PlayerSecretRun::getExpiresAt, LocalDateTime.now())
                .last("LIMIT 1"));
        if (run == null) {
            throw new BusinessException("暂无进行中的秘境");
        }
        return run;
    }

    private PlayerSecretRun requireOpenRun(Long playerId) {
        PlayerSecretRun run = runMapper.selectOne(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .in(PlayerSecretRun::getStatus, List.of("ACTIVE", "WAITING_BATTLE"))
                .gt(PlayerSecretRun::getExpiresAt, LocalDateTime.now())
                .last("LIMIT 1"));
        if (run == null) {
            throw new BusinessException("暂无进行中的秘境");
        }
        return run;
    }

    private SecretRealmTemplate matchTemplate(MapNode node, Player player) {
        if (!isSecretNode(node)) {
            throw new BusinessException("当前地标暂无可进入秘境");
        }
        List<SecretRealmTemplate> templates = new ArrayList<>(templateMapper.selectList(new LambdaQueryWrapper<SecretRealmTemplate>()
                .eq(SecretRealmTemplate::getEnabled, 1)));
        // 按境界从高到低排序，让高境界玩家匹配到高境界秘境
        templates.sort((a, b) -> Integer.compare(
                playerService.realmIndex(b.getMinRealm()),
                playerService.realmIndex(a.getMinRealm())
        ));
        for (SecretRealmTemplate template : templates) {
            if (playerService.realmIndex(player.getRealm()) >= playerService.realmIndex(template.getMinRealm()) && entranceMatches(template, node)) {
                return template;
            }
        }
        throw new BusinessException("当前地标暂无可进入秘境");
    }

    private SecretRealmTemplate requireTemplate(String code) {
        SecretRealmTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<SecretRealmTemplate>()
                .eq(SecretRealmTemplate::getCode, code)
                .eq(SecretRealmTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("秘境模板不存在");
        }
        return template;
    }

    private JsonNode stepSpec(SecretRealmTemplate template, int step) {
        try {
            // 迁移期残留：drop_table_json 的奖励已迁移到 SECRET_REALM_STEP reward_rule，
            // 但步骤结构仍在旧 JSON；删除前需要 secret_realm_step 等结构化模型替代。
            JsonNode nodes = objectMapper.readTree(template.getDropTableJson());
            for (JsonNode node : nodes) {
                if (node.path("step").asInt() == step) {
                    return node;
                }
            }
        } catch (Exception exception) {
            throw new BusinessException("秘境掉落配置错误");
        }
        throw new BusinessException("秘境层数配置不存在");
    }

    private SecretRealmResponse toResponse(PlayerSecretRun run, List<String> messages) {
        SecretRealmTemplate template = requireTemplate(run.getRealmCode());
        MapNode node = run.getNodeId() == null ? null : mapNodeMapper.selectById(run.getNodeId());
        int displayStep = "WAITING_BATTLE".equals(run.getStatus()) && run.getPendingStep() != null ? run.getPendingStep() : run.getCurrentStep();
        JsonNode current = displayStep <= 0 || displayStep > template.getStepCount()
                ? objectMapper.createObjectNode()
                : stepSpec(template, displayStep);
        return new SecretRealmResponse(
                run.getId(),
                template.getCode(),
                template.getName(),
                run.getNodeId(),
                node == null ? "" : node.getName(),
                node == null ? "未知入口" : entranceText(node),
                run.getCurrentStep(),
                template.getStepCount(),
                run.getStatus(),
                current.path("title").asText(displayStep <= 0 ? "入口" : "秘境尽头"),
                current.path("type").asText(displayStep <= 0 ? "ENTRY" : ""),
                run.getPendingStep(),
                run.getBattleRoomId(),
                run.getRewardsJson(),
                !"CLAIMED".equals(run.getStatus()) && !hasCompletedBefore(run.getPlayerId(), template.getCode(), run.getId()),
                "ACTIVE".equals(run.getStatus()),
                "ACTIVE".equals(run.getStatus()),
                "READY_TO_CLAIM".equals(run.getStatus()),
                run.getExpiresAt(),
                messages
        );
    }

    private boolean isBattleStep(JsonNode step) {
        String type = step.path("type").asText("");
        return "BATTLE".equals(type) || "BOSS".equals(type);
    }

    private void completeStep(PlayerSecretRun run, SecretRealmTemplate template, JsonNode step, int stepNumber, List<String> prefixMessages) {
        List<String> rewards = parseRewards(run.getRewardsJson());
        List<String> messages = new ArrayList<>(prefixMessages);
        RewardSummary reward = grantStepReward(run.getPlayerId(), template, stepNumber);
        rewards.addAll(reward.messages());
        messages.addAll(reward.messages());
        boolean finished = stepNumber >= template.getStepCount();
        int updated = runMapper.update(null, new UpdateWrapper<PlayerSecretRun>()
                .eq("id", run.getId())
                .eq("player_id", run.getPlayerId())
                .in("status", List.of("ACTIVE", "WAITING_BATTLE"))
                .set("current_step", stepNumber)
                .set("rewards_json", writeRewards(rewards))
                .set("pending_step", null)
                .set("battle_room_id", null)
                .set("status", finished ? "READY_TO_CLAIM" : "ACTIVE")
                .set("completed_at", finished ? LocalDateTime.now() : null));
        if (updated != 1) {
            throw new BusinessException("秘境状态已变化，请重试");
        }
        run.setCurrentStep(stepNumber);
        run.setRewardsJson(writeRewards(rewards));
        run.setPendingStep(null);
        run.setBattleRoomId(null);
        run.setStatus(finished ? "READY_TO_CLAIM" : "ACTIVE");
        if (finished) {
            run.setCompletedAt(LocalDateTime.now());
            messages.add("秘境已贯通，可结算首通与最终奖励");
        } else {
            messages.add("推进至第 " + stepNumber + " 层：" + step.path("title").asText("未知层"));
        }
        goalService.recordAction(run.getPlayerId(), "SECRET_REALM", 1, actionDetail(run, template, "ADVANCE"));
    }

    private RewardSummary grantStepReward(Long playerId, SecretRealmTemplate template, int stepNumber) {
        return rewardRuleGrantService.grantSecretRealmStep(playerId, template, stepNumber);
    }

    private RewardSummary grantFirstClearReward(Long playerId, SecretRealmTemplate template) {
        return rewardRuleGrantService.grantSecretRealmFirstClear(playerId, template);
    }

    private CostConsumeSummary consumeEntryCost(Long playerId, SecretRealmTemplate template) {
        return costRuleConsumeService.consumeSecretRealmEntry(playerId, template);
    }

    /**
     * 获取步骤对应的 NPC 模板 ID
     * 优先级：步骤配置 > 秘境配置 > 默认兜底
     */
    private Long stepNpcTemplateId(SecretRealmTemplate template, JsonNode step) {
        // 1. 优先使用步骤自己配置的 NPC ID
        long configured = step.path("npcTemplateId").asLong(0);
        if (configured > 0) {
            return configured;
        }

        // 2. 判断是否为 BOSS 战
        boolean isBoss = "BOSS".equals(step.path("type").asText(""));

        // 3. 使用秘境模板配置的默认 NPC
        Long templateId = isBoss ? template.getBossNpcTemplateId() : template.getDefaultNpcTemplateId();
        if (templateId != null && templateId > 0) {
            return templateId;
        }

        // 4. 最后的兜底：普通战斗用灰鬃狼妖，BOSS战用森林妖王
        return isBoss ? 3002L : 3001L;
    }

    private BattleSource parseBattleSource(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) {
            return null;
        }
        String[] parts = sourceId.split(":", 2);
        if (parts.length != 2) {
            return null;
        }
        try {
            return new BattleSource(Long.parseLong(parts[0]), Integer.parseInt(parts[1]));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean hasCompletedBefore(Long playerId, String realmCode, Long currentRunId) {
        SecretRealmTemplate template = requireTemplate(realmCode);
        Long count = runMapper.selectCount(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .eq(PlayerSecretRun::getRealmCode, realmCode)
                .in(PlayerSecretRun::getStatus, List.of("CLAIMED", "READY_TO_CLAIM"))
                .ge(PlayerSecretRun::getCurrentStep, template.getStepCount())
                .ne(currentRunId != null, PlayerSecretRun::getId, currentRunId));
        return count != null && count > 0;
    }

    private MapNode requireCurrentNode(Long playerId) {
        PlayerPosition position = playerPositionMapper.selectById(playerId);
        if (position == null || position.getCurrentNodeId() == null) {
            throw new BusinessException("尚未定位地图地标，请先进入世界地图");
        }
        MapNode node = mapNodeMapper.selectById(position.getCurrentNodeId());
        if (node == null) {
            throw new BusinessException("当前地图地标不存在");
        }
        return node;
    }

    private boolean entranceMatches(SecretRealmTemplate template, MapNode node) {
        if (!isSecretNode(node)) {
            return false;
        }
        try {
            JsonNode rule = objectMapper.readTree(template.getEntranceRuleJson());
            String terrain = rule.path("terrain").asText("");
            if (!terrain.isBlank() && !terrainMatches(terrain, node)) {
                return false;
            }
            String specialLocation = rule.path("specialLocation").asText("");
            return specialLocation.isBlank() || specialMatches(specialLocation, node);
        } catch (Exception exception) {
            return false;
        }
    }

    private boolean terrainMatches(String terrain, MapNode node) {
        String nodeType = node.getNodeType() == null ? "" : node.getNodeType();
        return switch (terrain) {
            case "ruins" -> "RUINS".equals(nodeType);
            case "forest" -> "FOREST".equals(nodeType) || "HERB_FIELD".equals(nodeType);
            case "mountain" -> "MINE".equals(nodeType);
            case "water" -> "FERRY".equals(nodeType) || "PORT".equals(nodeType) || "MARSH".equals(nodeType) || "REEF".equals(nodeType);
            case "wasteland" -> "WASTELAND".equals(nodeType) || "VOLCANO".equals(nodeType);
            case "town" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "plain" -> "FIELD".equals(nodeType) || "CAVE".equals(nodeType);
            default -> false;
        };
    }

    private boolean specialMatches(String specialLocation, MapNode node) {
        String nodeType = node.getNodeType() == null ? "" : node.getNodeType();
        return switch (specialLocation) {
            case "HERB_FIELD" -> "HERB_FIELD".equals(nodeType);
            case "RUINS" -> "RUINS".equals(nodeType);
            case "CAVE" -> "CAVE".equals(nodeType);
            case "MINE" -> "MINE".equals(nodeType);
            case "TOWN", "MARKET_TOWN" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "SECRET_REALM" -> "RUINS".equals(nodeType) || "CAVE".equals(nodeType) || "VOLCANO".equals(nodeType);
            default -> specialLocation.equals(nodeType);
        };
    }

    private boolean isSecretNode(MapNode node) {
        return node != null && node.getCapabilities() != null && (node.getCapabilities() & 4) != 0;
    }

    private String entranceText(MapNode node) {
        return node.getName() == null || node.getName().isBlank() ? "当前地标" : node.getName();
    }

    private List<String> parseRewards(String rewardsJson) {
        if (rewardsJson == null || rewardsJson.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<String> rewards = new ArrayList<>();
            objectMapper.readTree(rewardsJson).forEach(node -> rewards.add(node.asText()));
            return rewards;
        } catch (Exception exception) {
            return new ArrayList<>();
        }
    }

    private String writeRewards(List<String> rewards) {
        try {
            return objectMapper.writeValueAsString(rewards);
        } catch (Exception exception) {
            throw new BusinessException("秘境奖励记录失败");
        }
    }

    private String actionDetail(PlayerSecretRun run, SecretRealmTemplate template, String action) {
        try {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("realmCode", template.getCode());
            detail.put("realmName", template.getName());
            detail.put("runId", run.getId());
            detail.put("nodeId", run.getNodeId() == null ? "" : run.getNodeId());
            detail.put("step", run.getCurrentStep());
            detail.put("pendingStep", run.getPendingStep() == null ? "" : run.getPendingStep());
            detail.put("battleRoomId", run.getBattleRoomId() == null ? "" : run.getBattleRoomId());
            detail.put("status", run.getStatus());
            detail.put("action", action);
            return objectMapper.writeValueAsString(detail);
        } catch (Exception exception) {
            return "{}";
        }
    }

    private record BattleSource(Long runId, Integer step) {
    }
}
