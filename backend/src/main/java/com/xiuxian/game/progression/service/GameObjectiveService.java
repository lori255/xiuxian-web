package com.xiuxian.game.progression.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xiuxian.game.achievement.entity.PlayerAchievement;
import com.xiuxian.game.achievement.mapper.PlayerAchievementMapper;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.entity.PlayerSecretRun;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.exploration.mapper.PlayerSecretRunMapper;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import com.xiuxian.game.longtask.mapper.PlayerLongTaskMapper;
import com.xiuxian.game.market.entity.MarketBuyOrder;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.mapper.MarketBuyOrderMapper;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.player.dto.CultivationPathResponse;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.CultivationPathService;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.profession.dto.ProfessionOverviewResponse;
import com.xiuxian.game.profession.dto.RecipeMaterialResponse;
import com.xiuxian.game.profession.dto.RecipeOutputResponse;
import com.xiuxian.game.profession.dto.RecipeResponse;
import com.xiuxian.game.profession.service.ProfessionService;
import com.xiuxian.game.progression.dto.GameObjectiveResponse;
import com.xiuxian.game.progression.dto.RecommendationResponse;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class GameObjectiveService {

    private static final long MARKET_SUPPLY_FLOOR = 2L;

    private final PlayerService playerService;
    private final GoalService goalService;
    private final PlayerIntelService playerIntelService;
    private final PlayerEventChainMapper playerEventChainMapper;
    private final PlayerSecretRunMapper playerSecretRunMapper;
    private final PlayerPositionMapper playerPositionMapper;
    private final MapNodeMapper mapNodeMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final MarketListingMapper marketListingMapper;
    private final MarketBuyOrderMapper marketBuyOrderMapper;
    private final BattleRecordMapper battleRecordMapper;
    private final PlayerLongTaskMapper playerLongTaskMapper;
    private final PlayerAchievementMapper playerAchievementMapper;
    private final CultivationPathService cultivationPathService;
    private final ProfessionService professionService;

    public GameObjectiveService(
            PlayerService playerService,
            GoalService goalService,
            PlayerIntelService playerIntelService,
            PlayerEventChainMapper playerEventChainMapper,
            PlayerSecretRunMapper playerSecretRunMapper,
            PlayerPositionMapper playerPositionMapper,
            MapNodeMapper mapNodeMapper,
            ItemTemplateMapper itemTemplateMapper,
            MarketListingMapper marketListingMapper,
            MarketBuyOrderMapper marketBuyOrderMapper,
            BattleRecordMapper battleRecordMapper,
            PlayerLongTaskMapper playerLongTaskMapper,
            PlayerAchievementMapper playerAchievementMapper,
            CultivationPathService cultivationPathService,
            ProfessionService professionService
    ) {
        this.playerService = playerService;
        this.goalService = goalService;
        this.playerIntelService = playerIntelService;
        this.playerEventChainMapper = playerEventChainMapper;
        this.playerSecretRunMapper = playerSecretRunMapper;
        this.playerPositionMapper = playerPositionMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.marketListingMapper = marketListingMapper;
        this.marketBuyOrderMapper = marketBuyOrderMapper;
        this.battleRecordMapper = battleRecordMapper;
        this.playerLongTaskMapper = playerLongTaskMapper;
        this.playerAchievementMapper = playerAchievementMapper;
        this.cultivationPathService = cultivationPathService;
        this.professionService = professionService;
    }

    public List<GameObjectiveResponse> list(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<GameObjectiveResponse> objectives = new ArrayList<>();
        appendPrimaryRecommendation(playerId, player, objectives);
        appendPathObjectives(player, objectives);
        appendWorldObjective(playerId, objectives);
        appendSecretRealmObjective(playerId, objectives);
        appendRealmStageObjectives(player, objectives);
        appendEventChainObjectives(playerId, objectives);
        appendIntelObjectives(playerId, objectives);
        appendBattleRecoveryObjectives(playerId, objectives);
        appendSkillObjectives(playerId, objectives);
        appendMineSwordBlankTemperingObjective(playerId, objectives);
        appendMineSwordBlankEdgeObjective(playerId, objectives);
        appendMineSwordTrialShadeObjective(playerId, objectives);
        appendMineSwordTrialReforgeObjective(playerId, objectives);
        appendMineSwordTrialSectReviewObjective(playerId, objectives);
        appendMineSwordTrialDossierObjective(playerId, objectives);
        appendMineSwordDossierSectCopyObjective(playerId, objectives);
        appendMineSwordDossierProofingObjective(playerId, objectives);
        appendMineSwordDossierSigilObjective(playerId, objectives);
        appendMineSwordDossierSigilReviewObjective(playerId, objectives);
        appendMineSwordSigilReturnSlotObjective(playerId, objectives);
        appendMineSwordSigilFieldNoteObjective(playerId, objectives);
        appendMineSwordSigilAnchorObjective(playerId, objectives);
        appendCorePatternBattleObjective(playerId, objectives);
        appendCorePatternWardingObjective(playerId, objectives);
        appendCorePatternCorridorObjective(playerId, objectives);
        appendCorePatternCorridorTuningObjective(playerId, objectives);
        appendCorePatternSettledCharmTemperingObjective(playerId, objectives);
        appendCorePatternSettledCharmPatrolObjective(playerId, objectives);
        appendProfessionObjectives(playerId, objectives);
        appendBuyOrderObjectives(playerId, objectives);
        appendMarketDemandObjectives(objectives);
        return objectives.stream()
                .sorted(Comparator.comparing(GameObjectiveResponse::priority).reversed())
                .limit(10)
                .toList();
    }

    private void appendPathObjectives(Player player, List<GameObjectiveResponse> objectives) {
        cultivationPathService.current(player.getId()).ifPresentOrElse(path -> objectives.add(new GameObjectiveResponse(
                "PATH_GROWTH",
                "路线目标",
                "CULTIVATION_PATH",
                path.pathCode(),
                path.pathName(),
                "路线修行：" + path.pathName(),
                path.nextNode(),
                "来自当前修行路线",
                path.explorationBonuses().isEmpty() ? "按路线偏好行动" : path.explorationBonuses().get(0),
                "/world",
                83
        )), () -> {
            if (!cultivationPathService.canSelectPath(player)) {
                return;
            }
            objectives.add(new GameObjectiveResponse(
                    "SELECT_PATH",
                    "路线目标",
                    "CULTIVATION_PATH",
                    "",
                    "修行路线",
                    "选择修行路线",
                    "已达到练气 3 层，可以在角色页选择剑修、体修、丹修或法修。",
                    "来自境界成长",
                    "选择后暂不开放重修",
                    "/character",
                    88
            ));
        });
    }

    private void appendPrimaryRecommendation(Long playerId, Player player, List<GameObjectiveResponse> objectives) {
        RecommendationResponse recommendation = goalService.recommendations(playerId);
        objectives.add(new GameObjectiveResponse(
                recommendation.type(),
                objectiveTypeName(recommendation.type()),
                "GOAL",
                recommendation.type(),
                "今日目标",
                recommendation.title(),
                recommendation.description(),
                "来自今日目标和角色状态",
                "按当前状态推荐",
                recommendation.route(),
                100
        ));
        if (player.getExp() >= playerService.nextBreakthroughExp(player)) {
            objectives.add(new GameObjectiveResponse(
                    "BREAKTHROUGH",
                    "破境目标",
                    "PLAYER",
                    String.valueOf(player.getId()),
                    player.getNickname() == null ? "角色" : player.getNickname(),
                    "准备破境",
                    "修为已达到当前境界要求，先检查材料和状态。",
                    "来自角色修为",
                    "失败可能损耗状态",
                    "/",
                    95
            ));
        }
    }

    private void appendWorldObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        PlayerPosition position = playerPositionMapper.selectById(playerId);
        if (position == null) {
            objectives.add(new GameObjectiveResponse(
                    "WORLD",
                    "世界目标",
                    "WORLD_NODE",
                    "",
                    "当前地标",
                    "定位世界地图",
                    "进入世界地图后可查看当前地标资源、敌踪和特殊地点。",
                    "来自世界位置",
                    "未知",
                    "/world",
                    80
            ));
            return;
        }
        MapNode node = position.getCurrentNodeId() == null ? null : mapNodeMapper.selectById(position.getCurrentNodeId());
        if (node == null) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "WORLD_NODE",
                "世界目标",
                "WORLD_NODE",
                String.valueOf(node.getId()),
                node.getName() == null || node.getName().isBlank() ? "当前地标" : node.getName(),
                "处理当前地标",
                "侦查、采集、搜索或挑战当前地标，把发现沉淀成情报和后续入口。",
                node.getNodeType() == null || node.getNodeType().isBlank() ? "来自当前位置" : "当前位置：" + node.getNodeType(),
                riskText(node.getDangerLevel()),
                "/world",
                82
        ));
    }

    private void appendEventChainObjectives(Long playerId, List<GameObjectiveResponse> objectives) {
        playerEventChainMapper.selectList(new LambdaQueryWrapper<PlayerEventChain>()
                        .eq(PlayerEventChain::getPlayerId, playerId)
                        .eq(PlayerEventChain::getStatus, "ACTIVE")
                        .gt(PlayerEventChain::getExpiresAt, LocalDateTime.now())
                        .orderByDesc(PlayerEventChain::getCreatedAt)
                        .last("LIMIT 2"))
                .forEach(chain -> objectives.add(new GameObjectiveResponse(
                        "EVENT_CHAIN",
                        "事件链",
                        "EVENT_CHAIN",
                        String.valueOf(chain.getId()),
                        "连续线索",
                        "继续追踪事件链",
                        "当前事件链停在第 " + chain.getCurrentStep() + " 步，继续选择会生成战斗、市场、秘境或材料后续。",
                        "来自进行中的事件链",
                        "限时：" + chain.getExpiresAt().toLocalTime().withNano(0),
                        "/world?intent=CLUE",
                        90
                )));
    }

    private void appendSecretRealmObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        PlayerSecretRun run = playerSecretRunMapper.selectOne(new LambdaQueryWrapper<PlayerSecretRun>()
                .eq(PlayerSecretRun::getPlayerId, playerId)
                .in(PlayerSecretRun::getStatus, List.of("ACTIVE", "READY_TO_CLAIM"))
                .and(wrapper -> wrapper.eq(PlayerSecretRun::getStatus, "READY_TO_CLAIM")
                        .or()
                        .gt(PlayerSecretRun::getExpiresAt, LocalDateTime.now()))
                .orderByDesc(PlayerSecretRun::getCreatedAt)
                .last("LIMIT 1"));
        if (run == null) {
            return;
        }
        boolean claim = "READY_TO_CLAIM".equals(run.getStatus());
        objectives.add(new GameObjectiveResponse(
                "SECRET_REALM",
                "秘境目标",
                "SECRET_REALM",
                String.valueOf(run.getId()),
                realmName(run.getRealmCode()),
                claim ? "结算秘境：" + realmName(run.getRealmCode()) : "继续秘境：" + realmName(run.getRealmCode()),
                claim ? "当前秘境已经贯通，先结算首通和最终奖励。" : "秘境推进到第 " + Math.max(0, run.getCurrentStep() == null ? 0 : run.getCurrentStep()) + " 层，继续深入可获得分层奖励。",
                "来自进行中的秘境",
                claim ? "待结算" : "限时至 " + run.getExpiresAt().toLocalTime().withNano(0),
                "/world?intent=SECRET_REALM",
                claim ? 94 : 89
        ));
    }

    private void appendRealmStageObjectives(Player player, List<GameObjectiveResponse> objectives) {
        if (!"GOLDEN_CORE".equals(player.getRealm())) {
            return;
        }
        boolean hasSecretRealmObjective = objectives.stream()
                .anyMatch(objective -> "SECRET_REALM".equals(objective.objectiveType()));
        if (hasSecretRealmObjective) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "REALM_STAGE",
                "境界阶段",
                "PLAYER",
                String.valueOf(player.getId()),
                "金丹初期",
                "开启金丹照影台",
                "金丹初成后可前往古遗迹寻找照影台入口，收拢丹光碎片，再接入丹压丸、洞府温养和宗门兑换。",
                "来自当前境界",
                "推荐地点：古遗迹",
                "/world",
                87
        ));
    }

    private void appendIntelObjectives(Long playerId, List<GameObjectiveResponse> objectives) {
        List<PlayerIntelResponse> intelRecords = playerIntelService.recent(playerId, 3);
        int priority = 78;
        for (PlayerIntelResponse intel : intelRecords) {
            if (intel.routeTarget() == null || intel.routeTarget().isBlank()) {
                continue;
            }
            objectives.add(new GameObjectiveResponse(
                    intel.intelType(),
                    intel.intelTypeName(),
                    intel.sourceType(),
                    intel.sourceId(),
                    intel.sourceName(),
                    intel.title(),
                    intel.summary(),
                    "来自近期情报",
                    intel.expiresAt() == null ? "未设时限" : "有效至 " + intel.expiresAt().toLocalDate(),
                    worldCenteredRoute(intel.routeTarget()),
                    priority--
            ));
        }
    }

    private void appendMarketDemandObjectives(List<GameObjectiveResponse> objectives) {
        List<ItemTemplate> materials = itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getEnabled, 1)
                .eq(ItemTemplate::getItemType, "MATERIAL")
                .orderByDesc(ItemTemplate::getRarity)
                .orderByAsc(ItemTemplate::getId)
                .last("LIMIT 5"));
        int priority = 74;
        for (ItemTemplate material : materials) {
            long activeListings = marketListingMapper.selectCount(new LambdaQueryWrapper<MarketListing>()
                    .eq(MarketListing::getItemTemplateId, material.getId())
                    .eq(MarketListing::getStatus, "LISTED"));
            if (activeListings >= MARKET_SUPPLY_FLOOR) {
                continue;
            }
            boolean coreLight = "CORE_LIGHT_FRAGMENT".equals(material.getCode());
            boolean brineInk = "BRINE_SPIRIT_INK".equals(material.getCode());
            objectives.add(new GameObjectiveResponse(
                    "MARKET_DEMAND",
                    "坊市需求",
                    "MARKET_DEMAND",
                    String.valueOf(material.getId()),
                    material.getName(),
                    "补充坊市：" + material.getName(),
                    coreLight
                            ? "丹光碎片是丹压丸、洞府温养和宗门兑换的金丹初期关键材料；当前坊市供给偏少，可先去金丹照影台补货，或在坊市观察求购。"
                            : brineInk
                            ? "潮灵墨可承载照影丹纹，也是丹纹护符和丹纹复描的主要消耗；当前坊市供给偏少，可通过清溪渡口、宗门任务或丹纹线索补货。"
                            : "当前坊市可售数量偏少，可前往世界寻找" + material.getName() + "，或查看已有卖单判断行情。",
                    coreLight || brineInk ? "来自金丹材料缺口" : "来自坊市供给缺口",
                    material.getSourceText() == null || material.getSourceText().isBlank() ? "推荐探索产地" : "产地：" + material.getSourceText(),
                    coreLight ? "/world?intent=SECRET_REALM" : "/world",
                    coreLight ? 79 : brineInk ? 78 : priority--
            ));
        }
    }

    private void appendBuyOrderObjectives(Long playerId, List<GameObjectiveResponse> objectives) {
        List<MarketBuyOrder> orders = marketBuyOrderMapper.selectList(new LambdaQueryWrapper<MarketBuyOrder>()
                .eq(MarketBuyOrder::getStatus, "OPEN")
                .ne(MarketBuyOrder::getBuyerPlayerId, playerId)
                .orderByDesc(MarketBuyOrder::getUnitPrice)
                .orderByDesc(MarketBuyOrder::getCreatedAt)
                .last("LIMIT 3"));
        int priority = 77;
        for (MarketBuyOrder order : orders) {
            ItemTemplate template = itemTemplateMapper.selectById(order.getItemTemplateId());
            if (template == null) {
                continue;
            }
            objectives.add(new GameObjectiveResponse(
                    "MARKET_BUY_ORDER",
                    "坊市求购",
                    "MARKET_BUY_ORDER",
                    String.valueOf(order.getId()),
                    template.getName(),
                    "响应求购：" + template.getName(),
                    "坊市有人求购 " + template.getName() + " x" + order.getQuantity() + "，总价 " + (order.getUnitPrice() * order.getQuantity()) + " 灵石。",
                    order.getIntentText() == null || order.getIntentText().isBlank() ? "来自玩家求购" : "求购意图：" + order.getIntentText(),
                    template.getSourceText() == null || template.getSourceText().isBlank() ? "可查看坊市交付" : "产地：" + template.getSourceText(),
                    "/market",
                    priority--
            ));
        }
    }

    private void appendProfessionObjectives(Long playerId, List<GameObjectiveResponse> objectives) {
        ProfessionOverviewResponse overview = professionService.overview(playerId);
        int added = 0;
        List<RecipeResponse> recipes = overview.recipes().stream()
                .sorted(Comparator.comparingInt(this::professionObjectivePriority).reversed())
                .toList();
        for (RecipeResponse recipe : recipes) {
            if (added >= 2) {
                return;
            }
            int priority = professionObjectivePriority(recipe);
            if (Boolean.TRUE.equals(recipe.canCraft())) {
                RecipeOutputResponse output = recipe.outputs().isEmpty() ? null : recipe.outputs().get(0);
                objectives.add(new GameObjectiveResponse(
                        "PROFESSION_CRAFT",
                        "副业目标",
                        "PROFESSION_RECIPE",
                        recipe.code(),
                        recipe.name(),
                        professionCraftTitle(recipe),
                        output == null
                                ? "材料已备齐，可前往副业页完成炼制。"
                                : "材料已备齐，可" + professionActionVerb(recipe) + " " + output.name() + " x" + output.quantity() + "，产物可自用或进入坊市。",
                        "来自副业可制作配方",
                        recipe.usageTags().isEmpty() ? "可转化材料价值" : "用途：" + recipe.usageTags().get(0),
                        "/professions",
                        priority
                ));
                added++;
                continue;
            }
            RecipeMaterialResponse missing = recipe.requirements().stream()
                    .filter(requirement -> !Boolean.TRUE.equals(requirement.sufficient()))
                    .findFirst()
                    .orElse(null);
            if (missing == null) {
                continue;
            }
            int lack = Math.max(0, missing.requiredQuantity() - missing.ownedQuantity());
            objectives.add(new GameObjectiveResponse(
                    "PROFESSION_MATERIAL",
                    "副业目标",
                    "PROFESSION_RECIPE",
                    recipe.code(),
                    recipe.name(),
                    "补齐材料：" + missing.name(),
                    recipe.name() + " 还缺 " + missing.name() + " x" + lack + "，先去产地或坊市补足材料。",
                    "来自副业配方缺口",
                    missing.sourceText() == null || missing.sourceText().isBlank() ? "缺口：" + lack : "产地：" + missing.sourceText(),
                    professionMaterialRoute(missing),
                    priority
            ));
            added++;
        }
    }

    private void appendSkillObjectives(Long playerId, List<GameObjectiveResponse> objectives) {
        playerService.skillCatalog(playerId).stream()
                .filter(skill -> !skill.learned())
                .sorted(Comparator.comparingInt(this::skillObjectivePriority).reversed())
                .filter(skill -> skillObjectivePriority(skill) >= 80)
                .limit(1)
                .forEach(skill -> objectives.add(new GameObjectiveResponse(
                        "LEARN_SKILL",
                        "功法目标",
                        "SKILL",
                        skill.code(),
                        skill.name(),
                        "参悟功法：" + skill.name(),
                        skillObjectiveDescription(skill),
                        "来自当前可学功法",
                        "消耗：" + skill.upgradeExpCost() + " 修为 / " + skill.upgradeSpiritStoneCost() + " 灵石",
                        "/skills",
                        skillObjectivePriority(skill)
                )));
    }

    private int skillObjectivePriority(SkillResponse skill) {
        if (skill == null || skill.learned()) {
            return 0;
        }
        if ("CORE_PATTERN_GUARD".equals(skill.code())) {
            return 88;
        }
        if ("CORE_PATTERN_REFLOW".equals(skill.code())) {
            return 86;
        }
        if (skill.code() != null && skill.code().startsWith("CORE_")) {
            return 85;
        }
        if ("FOUNDATION".equals(skill.realmRequired())) {
            return 80;
        }
        return 72;
    }

    private String skillObjectiveDescription(SkillResponse skill) {
        if ("CORE_PATTERN_GUARD".equals(skill.code())) {
            return "丹纹护身能把丹纹护符、丹纹复描和金丹期斗法串起来；学会后可在构筑页装配，用于抵住金丹照影类高压回合。";
        }
        if ("CORE_PATTERN_REFLOW".equals(skill.code())) {
            return "丹纹回息承接定佩巡纹后的回压痕路，装配后提升灵力、防御，并小幅降低探索风险，适合继续深入金丹照影台周边。";
        }
        return "当前已有可学习功法：" + skill.name() + "，学习后可装配进战斗构筑或作为后续成就目标。";
    }

    private void appendCorePatternBattleObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        boolean corePatternGuardLearned = playerService.skillCatalog(playerId).stream()
                .anyMatch(skill -> "CORE_PATTERN_GUARD".equals(skill.code()) && skill.learned());
        if (!corePatternGuardLearned) {
            return;
        }
        if (hasBattleVictory(playerId, 3014L)) {
            return;
        }
        String sourceType = "CULTIVATION_PATH";
        String sourceName = "丹纹护身后续";
        objectives.add(new GameObjectiveResponse(
                "CORE_PATTERN_WARDEN",
                "战斗目标",
                "NPC",
                "3014",
                "丹纹守影",
                "挑战丹纹守影",
                "已掌握丹纹护身后，可以回世界地标处理敌踪；守影类目标会从世界来源带入斗法准备，用来检验金丹构筑。",
                "来自丹纹护身后续",
                "推荐先备丹并检查护符",
                battleRoute(3014L, sourceType, sourceName),
                86
        ));
    }

    private void appendMineSwordBlankTemperingObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_BLANK_FRAGMENT_PRIED")) {
            return;
        }
        if (hasAchievement(playerId, "MINE_SWORD_BLANK_TEMPERED")) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "MINE_SWORD_BLANK_TEMPERING_150M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排剑坯温养"
                : ready
                ? "领取剑坯温养"
                : "等待剑坯温养";
        String riskText = task == null
                ? "需要炼器台 3 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 84 : ready ? 89 : 81;
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_BLANK_TEMPERING",
                "长期派遣",
                "LONG_TASK",
                "MINE_SWORD_BLANK_TEMPERING_150M",
                "剑坯温养",
                title,
                task == null
                        ? "矿槽引锋后，可以把黑石矿脉带回的锋意碎片放入炼器台温养，提前稳住遗迹剑片来源，为后续丹光小剑和金丹炼器作准备。"
                        : ready
                        ? "剑坯温养已经完成，领取后会推进今日目标、剑坯温炉成就，并回补遗迹剑片。"
                        : "剑坯温养正在炼器台内收束矿槽锋意，完成后可领取遗迹剑片并推进对应日常。",
                "来自矿槽引锋后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendMineSwordBlankEdgeObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_BLANK_TEMPERED")) {
            return;
        }
        if (hasAchievement(playerId, "MINE_SWORD_BLANK_EDGE_CRAFTED")) {
            if (!hasAchievement(playerId, "MINE_SWORD_BLANK_EDGE_EQUIPPED")) {
                objectives.add(new GameObjectiveResponse(
                        "MINE_SWORD_BLANK_EDGE_EQUIP",
                        "装备目标",
                        "ITEM",
                        "MINE_SWORD_BLANK_EDGE",
                        "矿槽温锋剑",
                        "装备矿槽温锋剑",
                        "矿槽温锋剑已经锻好，先到背包装备到武器位，承接温锋执剑成就，再把筑基中段战力接稳。",
                        "来自矿槽温锋后续",
                        "需要背包中持有该装备",
                        "/inventory",
                        82
                ));
                return;
            }
            if (!hasAchievement(playerId, "MINE_SWORD_BLANK_EDGE_UPGRADED")) {
                objectives.add(new GameObjectiveResponse(
                        "MINE_SWORD_BLANK_EDGE_UPGRADE",
                        "装备目标",
                        "ITEM",
                        "MINE_SWORD_BLANK_EDGE",
                        "矿槽温锋剑",
                        "初淬矿槽温锋剑",
                        "矿槽温锋剑已经上手，可以在背包装备面板完成一次强化，触发温锋初淬并把这把筑基过渡剑的锋意打磨稳定。",
                        "来自温锋执剑后续",
                        "需要狼妖牙和灵石",
                        "/inventory",
                        81
                ));
            }
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_BLANK_EDGE",
                "副业目标",
                "PROFESSION_RECIPE",
                "MINE_SWORD_BLANK_EDGE_RECIPE",
                "矿槽温锋剑",
                "锻造矿槽温锋剑",
                "剑坯温养完成后，可以把遗迹剑片、黑铁矿和铁脉心锻成筑基中段过渡剑器，再把矿槽锋意自然接向后续丹光小剑路线。",
                "来自剑坯温养后续",
                "需要炼器 3 级",
                "/professions",
                83
        ));
    }

    private void appendMineSwordTrialShadeObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_BLANK_EDGE_UPGRADED")) {
            return;
        }
        if (hasBattleVictory(playerId, 3015L)) {
            return;
        }
        String sourceType = "CULTIVATION_PATH";
        String sourceName = "温锋初淬后续";
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_TRIAL_SHADE",
                "战斗目标",
                "NPC",
                "3015",
                "矿槽试剑影",
                "挑战矿槽试剑影",
                "矿槽温锋剑完成初淬后，可以回黑石矿脉挑战矿槽试剑影；它以矿气和残留剑痕检验这把筑基过渡剑是否稳住锋意。",
                "来自温锋初淬后续",
                "推荐先备丹并检查武器耐久",
                battleRoute(3015L, sourceType, sourceName),
                80
        ));
    }

    private void appendMineSwordTrialReforgeObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasBattleVictory(playerId, 3015L)) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "MINE_SWORD_TRIAL_REFORGE_120M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排试剑回炉"
                : ready
                ? "领取试剑回炉"
                : "等待试剑回炉";
        String riskText = task == null
                ? "需要炼器台 3 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 79 : ready ? 86 : 78;
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_TRIAL_REFORGE",
                "长期派遣",
                "LONG_TASK",
                "MINE_SWORD_TRIAL_REFORGE_120M",
                "试剑回炉",
                title,
                task == null
                        ? "击破矿槽试剑影后，可以把温锋剑与残留矿气送回炼器台复核，回收黑铁矿气并稳住遗迹剑片循环。"
                        : ready
                        ? "试剑回炉已经完成，领取后会推进今日目标、试剑回炉成就，并回补遗迹剑片。"
                        : "试剑回炉正在炼器台内复核矿槽残影留下的剑痕，完成后可领取黑铁矿和遗迹剑片。",
                "来自矿槽试剑后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendMineSwordTrialSectReviewObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_TRIAL_REFORGED")) {
            return;
        }
        if (hasAchievement(playerId, "SECT_MINE_SWORD_TRIAL_REVIEW_DONE")) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "SECT_MINE_SWORD_TRIAL_REVIEW",
                "宗门目标",
                "SECT_TASK",
                "SECT_MINE_SWORD_TRIAL_REVIEW",
                "复核矿槽试剑",
                "回宗复核矿槽试剑",
                "试剑回炉完成后，可以把回炉记录交给宗门复核；这会把矿槽温锋剑的筑基试剑结果归档，并回补黑铁矿材料。",
                "来自试剑回炉后续",
                "贡献 58",
                "/sect",
                78
        ));
    }

    private void appendMineSwordTrialDossierObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "SECT_MINE_SWORD_TRIAL_REVIEW_DONE")) {
            return;
        }
        PlayerEventChain active = eventChain(playerId, "MINE_SWORD_TRIAL_DOSSIER", "ACTIVE");
        if (active != null) {
            return;
        }
        PlayerEventChain completed = eventChain(playerId, "MINE_SWORD_TRIAL_DOSSIER", "COMPLETED");
        if (completed != null) {
            return;
        }
        String sourceType = "CULTIVATION_PATH";
        String sourceName = "试剑归宗后续";
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_TRIAL_DOSSIER",
                "事件链",
                "EVENT_CHAIN",
                "MINE_SWORD_TRIAL_DOSSIER",
                "矿槽试剑卷宗",
                "整理矿槽试剑卷宗",
                "宗门复核完成后，可以去青云坊把回炉记录、黑铁矿气和遗迹剑片行情整理成卷宗；这是矿槽温锋剑路线的收束节点，主要回补筑基材料与坊市线索。",
                "来自试剑归宗后续",
                "推荐地点：青云坊",
                eventChainRoute("MINE_SWORD_TRIAL_DOSSIER", sourceType, sourceName),
                82
        ));
    }

    private void appendMineSwordDossierSectCopyObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (hasAchievement(playerId, "SECT_MINE_SWORD_DOSSIER_COPIED")) {
            return;
        }
        PlayerEventChain completed = eventChain(playerId, "MINE_SWORD_TRIAL_DOSSIER", "COMPLETED");
        if (completed == null) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "SECT_MINE_SWORD_DOSSIER_COPY",
                "宗门目标",
                "SECT_TASK",
                "SECT_MINE_SWORD_DOSSIER_COPY",
                "抄录试剑卷宗",
                "宗门抄录试剑卷宗",
                "矿槽试剑卷宗完成后，可以回宗门抄录一份试剑卷宗；这会把坊市整理出的黑铁矿账和遗迹剑片残注留作后续弟子的校验样本。",
                "来自矿槽试剑卷宗后续",
                "贡献 60",
                "/sect",
                80
        ));
    }

    private void appendMineSwordDossierProofingObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "SECT_MINE_SWORD_DOSSIER_COPIED")) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "MINE_SWORD_DOSSIER_PROOFING_180M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排试剑卷宗校样"
                : ready
                ? "领取试剑卷宗校样"
                : "等待试剑卷宗校样";
        String riskText = task == null
                ? "需要炼器台 4 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 79 : ready ? 87 : 78;
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_DOSSIER_PROOFING",
                "长期派遣",
                "LONG_TASK",
                "MINE_SWORD_DOSSIER_PROOFING_180M",
                "试剑卷宗校样",
                title,
                task == null
                        ? "宗门抄录完成后，可以把试剑卷宗送入炼器台校样，对照黑铁矿账、遗迹剑片残注和温锋剑回炉记录，把一次性卷宗变成后续可复用的筑基材料样本。"
                        : ready
                        ? "试剑卷宗校样已经完成，领取后会推进今日目标、卷宗校样成就，并回补黑铁矿与遗迹剑片循环。"
                        : "试剑卷宗正在炼器台校样，完成后可领取黑铁矿、遗迹剑片并推进对应日常。",
                "来自卷宗抄录后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendMineSwordDossierSigilObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_DOSSIER_PROOFED")) {
            return;
        }
        if (hasAchievement(playerId, "MINE_SWORD_DOSSIER_SIGIL_CRAFTED")) {
            if (!hasAchievement(playerId, "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED")) {
                objectives.add(new GameObjectiveResponse(
                        "MINE_SWORD_DOSSIER_SIGIL_EQUIP",
                        "装备目标",
                        "ITEM",
                        "MINE_SWORD_DOSSIER_SIGIL",
                        "试剑校样剑印",
                        "佩戴试剑校样剑印",
                        "试剑校样剑印已经锻好，先到背包装备到护符位，触发佩印稳卷成就，把卷宗校样后的剑意收成稳定的筑基护符收益。",
                        "来自校样成印后续",
                        "需要背包中持有该装备",
                        "/inventory",
                        77
                ));
            }
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_DOSSIER_SIGIL",
                "副业目标",
                "PROFESSION_RECIPE",
                "MINE_SWORD_DOSSIER_SIGIL_RECIPE",
                "锻造试剑校样剑印",
                "锻造试剑校样剑印",
                "卷宗校样完成后，可以把校定的黑铁矿账、遗迹剑片残注和咸灵墨封成筑基剑印；它不会越过金丹装备，但能把试剑卷宗产出的材料接回炼器与护符循环。",
                "来自卷宗校样后续",
                "需要炼器 4 级",
                "/professions",
                78
        ));
    }

    private void appendMineSwordDossierSigilReviewObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED")) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排试剑剑印复校"
                : ready
                ? "领取试剑剑印复校"
                : "等待试剑剑印复校";
        String riskText = task == null
                ? "需要炼器台 4 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 76 : ready ? 84 : 75;
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_DOSSIER_SIGIL_REVIEW",
                "长期派遣",
                "LONG_TASK",
                "MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M",
                "试剑剑印复校",
                title,
                task == null
                        ? "佩戴试剑校样剑印后，可以把剑印放回炼器台复校，用咸灵墨重新对齐黑铁矿账和佩印剑意，形成可重复的筑基材料循环。"
                        : ready
                        ? "试剑剑印复校已经完成，领取后会推进今日目标、剑印复校成就，并回补咸灵墨与黑铁矿。"
                        : "试剑剑印正在炼器台复校，完成后可领取咸灵墨、黑铁矿并推进对应日常。",
                "来自佩印稳卷后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendMineSwordSigilReturnSlotObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_DOSSIER_SIGIL_REVIEWED")) {
            return;
        }
        if (hasAchievement(playerId, "MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED")) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_SIGIL_RETURN_SLOT",
                "探索目标",
                "EXPLORE_EVENT",
                "MINE_SWORD_SIGIL_RETURN_SLOT",
                "矿槽回印旧路",
                "复测矿槽回印旧路",
                "剑印复校完成后，可以带着试剑校样剑印回黑石矿脉旧槽复测。这里主要沉定剑印回痕，产出咸灵墨和遗迹剑片，并把后续宗门样本登记打开。",
                "来自剑印复校后续",
                "推荐地点：黑石矿脉",
                "/explore?event=MINE_SWORD_SIGIL_RETURN_SLOT",
                74
        ));
    }

    private void appendMineSwordSigilFieldNoteObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED")) {
            return;
        }
        if (hasAchievement(playerId, "SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE")) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "SECT_MINE_SWORD_SIGIL_FIELD_NOTE",
                "宗门目标",
                "SECT_TASK",
                "SECT_MINE_SWORD_SIGIL_FIELD_NOTE",
                "登记矿槽回印样本",
                "宗门登记回印样本",
                "矿槽回印复测后，可以回宗门把旧槽样本登记入卷宗。它不会直接拔高战力，但会把探索结果沉淀成后续回印定槽派遣的前置记录。",
                "来自矿槽回印复测后续",
                "贡献 62",
                "/sect",
                73
        ));
    }

    private void appendMineSwordSigilAnchorObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasAchievement(playerId, "SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE")) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "MINE_SWORD_SIGIL_ANCHOR_240M");
        boolean anchorClaimed = task != null && "CLAIMED".equals(task.getStatus());
        if (anchorClaimed) {
            if (!hasAchievement(playerId, "MINE_SWORD_SIGIL_ANCHOR_EQUIPPED")) {
                objectives.add(new GameObjectiveResponse(
                        "MINE_SWORD_SIGIL_ANCHOR_EQUIP",
                        "装备目标",
                        "ITEM",
                        "MINE_SWORD_SIGIL_ANCHOR",
                        "回印定槽钉",
                        "佩戴回印定槽钉",
                        "回印定槽钉已经成形，先到背包装备到护符位，触发定槽佩钉成就，把矿槽旧路的稳定收益收进筑基护符位。",
                        "来自回印定槽后续",
                        "需要背包中持有该装备",
                        "/inventory",
                        72
                ));
            }
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排回印定槽"
                : ready
                ? "领取回印定槽"
                : "等待回印定槽";
        String riskText = task == null
                ? "需要炼器台 4 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 72 : ready ? 82 : 71;
        objectives.add(new GameObjectiveResponse(
                "MINE_SWORD_SIGIL_ANCHOR",
                "长期派遣",
                "LONG_TASK",
                "MINE_SWORD_SIGIL_ANCHOR_240M",
                "回印定槽",
                title,
                task == null
                        ? "宗门登记回印样本后，可以在炼器台把旧槽气机、咸灵墨和遗迹剑片压成回印定槽钉。这是矿槽试剑卷宗线的筑基收束装备，不会越级进入金丹。"
                        : ready
                        ? "回印定槽已经完成，领取后会推进今日目标、回印定槽成就，并获得回印定槽钉。"
                        : "回印定槽正在炼器台内沉定，完成后可领取定槽钉并推进对应日常。",
                "来自回印样本登记后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private boolean hasAchievement(Long playerId, String achievementCode) {
        PlayerAchievement achievement = playerAchievementMapper.selectOne(new QueryWrapper<PlayerAchievement>()
                .eq("player_id", playerId)
                .eq("achievement_code", achievementCode)
                .eq("completed", 1)
                .last("LIMIT 1"));
        return achievement != null
                && playerId.equals(achievement.getPlayerId())
                && achievementCode.equals(achievement.getAchievementCode())
                && Integer.valueOf(1).equals(achievement.getCompleted());
    }

    private boolean hasBattleVictory(Long playerId, Long npcTemplateId) {
        BattleRecord record = battleRecordMapper.selectOne(new LambdaQueryWrapper<BattleRecord>()
                .eq(BattleRecord::getAttackerId, playerId)
                .eq(BattleRecord::getDefenderNpcTemplateId, npcTemplateId)
                .eq(BattleRecord::getWinnerId, playerId)
                .last("LIMIT 1"));
        return record != null
                && playerId.equals(record.getAttackerId())
                && npcTemplateId.equals(record.getDefenderNpcTemplateId())
                && playerId.equals(record.getWinnerId());
    }

    private void appendCorePatternWardingObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        if (!hasBattleVictory(playerId, 3014L)) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "CORE_PATTERN_WARDING_240M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排守影定纹"
                : ready
                ? "领取守影定纹"
                : "等待守影定纹";
        String riskText = task == null
                ? "需要炼器台 5 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 85 : ready ? 90 : 82;
        objectives.add(new GameObjectiveResponse(
                "CORE_PATTERN_WARDING",
                "长期派遣",
                "LONG_TASK",
                "CORE_PATTERN_WARDING_240M",
                "守影定纹",
                title,
                task == null
                        ? "击败丹纹守影后，可以让炼器台沿残留守纹复核护符纹路，把一次斗法收束成稳定的金丹期日课材料。"
                        : ready
                        ? "守影定纹已经完成，先领取长期派遣奖励，再让成就、日常和材料流转继续推进。"
                        : "守影定纹正在炼器台复核护符纹路，完成后可领取丹纹护符与对应成就进度。",
                "来自破纹定影后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendCorePatternCorridorObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        PlayerLongTask wardingTask = latestLongTask(playerId, "CORE_PATTERN_WARDING_240M");
        if (wardingTask == null || !"CLAIMED".equals(wardingTask.getStatus())) {
            return;
        }
        PlayerEventChain active = eventChain(playerId, "CORE_PATTERN_CORRIDOR", "ACTIVE");
        if (active != null) {
            return;
        }
        PlayerEventChain completed = eventChain(playerId, "CORE_PATTERN_CORRIDOR", "COMPLETED");
        if (completed != null) {
            return;
        }
        String sourceType = "CULTIVATION_PATH";
        String sourceName = "守影定纹后续";
        objectives.add(new GameObjectiveResponse(
                "CORE_PATTERN_CORRIDOR",
                "事件链",
                "EVENT_CHAIN",
                "CORE_PATTERN_CORRIDOR",
                "丹纹回廊",
                "追踪丹纹回廊",
                "守影定纹完成后，金丹照影台外侧会残留可复核的丹纹余痕；追踪回廊可补充潮灵墨、丹光碎片，并把护符路线接到长期派遣和副业。",
                "来自守影定纹后续",
                "推荐地点：金丹照影台",
                eventChainRoute("CORE_PATTERN_CORRIDOR", sourceType, sourceName),
                84
        ));
    }

    private void appendCorePatternCorridorTuningObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        PlayerEventChain completed = eventChain(playerId, "CORE_PATTERN_CORRIDOR", "COMPLETED");
        if (completed == null) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "CORE_PATTERN_CORRIDOR_TUNING_240M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排回廊调纹"
                : ready
                ? "领取回廊调纹"
                : "等待回廊调纹";
        String riskText = task == null
                ? "需要炼器台 5 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 83 : ready ? 89 : 81;
        objectives.add(new GameObjectiveResponse(
                "CORE_PATTERN_CORRIDOR_TUNING",
                "长期派遣",
                "LONG_TASK",
                "CORE_PATTERN_CORRIDOR_TUNING_240M",
                "回廊调纹",
                title,
                task == null
                        ? "丹纹回廊已经闭合，可以让炼器台把回廊余痕调成可重复派遣的稳纹路线，继续产出潮灵墨与丹光碎片。"
                        : ready
                        ? "回廊调纹已经完成，领取后会同步推进金丹期日常、回廊调纹成就和稳纹材料循环。"
                        : "回廊调纹正在炼器台校准丹纹余痕，完成后可领取潮灵墨、丹光碎片与对应进度。",
                "来自丹纹回廊后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendCorePatternSettledCharmTemperingObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        PlayerLongTask corridorTuning = latestLongTask(playerId, "CORE_PATTERN_CORRIDOR_TUNING_240M");
        if (corridorTuning == null || !"CLAIMED".equals(corridorTuning.getStatus())) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排定佩温养"
                : ready
                ? "领取定佩温养"
                : "等待定佩温养";
        String riskText = task == null
                ? "需要炼器台 5 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 82 : ready ? 88 : 80;
        objectives.add(new GameObjectiveResponse(
                "CORE_PATTERN_CHARM_TEMPERING",
                "长期派遣",
                "LONG_TASK",
                "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M",
                "定佩温养",
                title,
                task == null
                        ? "回廊调纹完成后，可以把丹纹定佩放入炼器台温养，让潮灵墨与丹光碎片维持成可重复的金丹护身循环。"
                        : ready
                        ? "定佩温养已经完成，领取后会推进金丹期日常、定佩温养成就，并回补丹光碎片。"
                        : "定佩温养正在炼器台稳定丹纹定佩，完成后可领取潮灵墨、丹光碎片与对应进度。",
                "来自回廊调纹后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private void appendCorePatternSettledCharmPatrolObjective(Long playerId, List<GameObjectiveResponse> objectives) {
        PlayerLongTask tempering = latestLongTask(playerId, "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M");
        if (tempering == null || !"CLAIMED".equals(tempering.getStatus())) {
            return;
        }
        PlayerLongTask task = latestLongTask(playerId, "CORE_PATTERN_SETTLED_CHARM_PATROL_360M");
        if (task != null && "CLAIMED".equals(task.getStatus())) {
            return;
        }
        String status = task == null ? "" : task.getStatus();
        boolean ready = task != null && "RUNNING".equals(status) && task.getFinishAt() != null && !task.getFinishAt().isAfter(LocalDateTime.now());
        String title = task == null
                ? "安排定佩巡纹"
                : ready
                ? "领取定佩巡纹"
                : "等待定佩巡纹";
        String riskText = task == null
                ? "需要炼器台 5 级"
                : ready
                ? "奖励可领取"
                : "派遣进行中";
        int priority = task == null ? 81 : ready ? 87 : 79;
        objectives.add(new GameObjectiveResponse(
                "CORE_PATTERN_CHARM_PATROL",
                "长期派遣",
                "LONG_TASK",
                "CORE_PATTERN_SETTLED_CHARM_PATROL_360M",
                "定佩巡纹",
                title,
                task == null
                        ? "定佩温养完成后，可以让炼器台沿照影台拓痕复核丹纹定佩，把护身回压沉淀成更稳定的潮灵墨与丹光碎片循环。"
                        : ready
                        ? "定佩巡纹已经完成，领取后会推进金丹期日常、定佩巡纹成就，并回补潮灵墨。"
                        : "定佩巡纹正在炼器台复核护符回压痕路，完成后可领取潮灵墨、丹光碎片与对应进度。",
                "来自定佩温养后续",
                riskText,
                "/long-tasks",
                priority
        ));
    }

    private PlayerEventChain eventChain(Long playerId, String chainCode, String status) {
        return playerEventChainMapper.selectOne(new LambdaQueryWrapper<PlayerEventChain>()
                .eq(PlayerEventChain::getPlayerId, playerId)
                .eq(PlayerEventChain::getChainCode, chainCode)
                .eq(PlayerEventChain::getStatus, status)
                .orderByDesc(PlayerEventChain::getCreatedAt)
                .last("LIMIT 1"));
    }

    private PlayerLongTask latestLongTask(Long playerId, String templateCode) {
        PlayerLongTask task = playerLongTaskMapper.selectOne(new LambdaQueryWrapper<PlayerLongTask>()
                .eq(PlayerLongTask::getPlayerId, playerId)
                .eq(PlayerLongTask::getTemplateCode, templateCode)
                .orderByDesc(PlayerLongTask::getStartedAt)
                .last("LIMIT 1"));
        if (task == null
                || !playerId.equals(task.getPlayerId())
                || !templateCode.equals(task.getTemplateCode())) {
            return null;
        }
        return task;
    }

    private String battleRoute(Long npcTemplateId, String sourceType, String sourceName) {
        return "/world?intent=ENCOUNTER";
    }

    private String worldCenteredRoute(String route) {
        if (route == null || route.isBlank()) return route;
        if (route.equals("/battle") || route.startsWith("/battle?npc=")) return "/world?intent=ENCOUNTER";
        if (route.equals("/explore")) return "/world?intent=CLUE";
        if (route.equals("/secret-realm")) return "/world?intent=SECRET_REALM";
        return route;
    }

    private String eventChainRoute(String chainCode, String sourceType, String sourceName) {
        return "/explore?chainCode=" + encodeRouteParam(chainCode)
                + "&sourceType=" + encodeRouteParam(sourceType)
                + "&sourceName=" + encodeRouteParam(sourceName);
    }

    private String encodeRouteParam(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private int professionObjectivePriority(RecipeResponse recipe) {
        if (recipe == null) {
            return 70;
        }
        if ("CORE_PATTERN_SETTLED_CHARM_RECIPE".equals(recipe.code())) {
            return 88;
        }
        if ("CORE_PATTERN_TALISMAN_RECIPE".equals(recipe.code())) {
            return 87;
        }
        if ("CORE_LIGHT_SWORD_RECIPE".equals(recipe.code())) {
            return 86;
        }
        if (recipe.code() != null && recipe.code().startsWith("CORE_")) {
            return 84;
        }
        if ("ARTIFACT".equals(recipe.professionCode())) {
            return 78;
        }
        return 75;
    }

    private String professionCraftTitle(RecipeResponse recipe) {
        if ("ARTIFACT".equals(recipe.professionCode())) {
            return "锻造装备：" + recipe.name();
        }
        if ("TALISMAN".equals(recipe.professionCode())) {
            return "绘制符箓：" + recipe.name();
        }
        return "炼制补给：" + recipe.name();
    }

    private String professionActionVerb(RecipeResponse recipe) {
        if ("ARTIFACT".equals(recipe.professionCode())) {
            return "锻造";
        }
        if ("TALISMAN".equals(recipe.professionCode())) {
            return "绘制";
        }
        return "炼制";
    }

    private String professionMaterialRoute(RecipeMaterialResponse missing) {
        if ("CORE_LIGHT_FRAGMENT".equals(missing.code())) {
            return "/world?intent=SECRET_REALM";
        }
        if ("BRINE_SPIRIT_INK".equals(missing.code())) {
            return "/sect";
        }
        if ("CORE_PATTERN_TALISMAN".equals(missing.code())) {
            return "/professions";
        }
        return "/world";
    }

    private void appendBattleRecoveryObjectives(Long playerId, List<GameObjectiveResponse> objectives) {
        BattleRecord recentLoss = battleRecordMapper.selectOne(new LambdaQueryWrapper<BattleRecord>()
                .eq(BattleRecord::getAttackerId, playerId)
                .and(wrapper -> wrapper.isNull(BattleRecord::getWinnerId)
                        .or()
                        .ne(BattleRecord::getWinnerId, playerId))
                .orderByDesc(BattleRecord::getCreatedAt)
                .last("LIMIT 1"));
        if (recentLoss == null) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "BATTLE_HELP",
                "求援目标",
                "BATTLE",
                String.valueOf(recentLoss.getId()),
                "最近战败",
                "先回宗门或洞府处理战伤",
                "最近一场斗法失利，先恢复伤势、整理补给，再决定是否重新备战。",
                "来自最近战报",
                "伤势与耐久可能受损",
                "/sect",
                76
        ));
    }

    private String objectiveTypeName(String type) {
        return switch (type == null ? "" : type) {
            case "CLAIM" -> "领奖目标";
            case "BREAKTHROUGH" -> "破境目标";
            case "USE_PILL" -> "补给目标";
            case "EXPLORE", "WORLD_TILE", "WORLD" -> "探索目标";
            case "BATTLE", "ENCOUNTER" -> "战斗目标";
            case "BATTLE_HELP" -> "求援目标";
            case "EVENT_CHAIN" -> "事件链";
            case "SELECT_PATH", "PATH_GROWTH" -> "路线目标";
            case "LEARN_SKILL" -> "功法目标";
            case "RESOURCE", "MARKET_DEMAND", "MARKET_BUY_ORDER" -> "资源目标";
            case "PROFESSION_CRAFT", "PROFESSION_MATERIAL" -> "副业目标";
            case "SECRET_REALM" -> "秘境目标";
            case "REALM_STAGE" -> "境界阶段";
            default -> "修行目标";
        };
    }

    private String terrainName(String terrain) {
        return switch (terrain == null ? "" : terrain) {
            case "forest" -> "青木林";
            case "mountain" -> "金锋山";
            case "water" -> "碧水泽";
            case "wasteland" -> "炎荒地";
            case "ruins" -> "古遗迹";
            case "plain" -> "厚土原";
            default -> "未知";
        };
    }

    private String riskText(Integer riskLevel) {
        int risk = riskLevel == null ? 0 : riskLevel;
        if (risk >= 6) {
            return "高风险 " + risk;
        }
        if (risk >= 3) {
            return "有风险 " + risk;
        }
        return "低风险 " + risk;
    }

    private String realmName(String realmCode) {
        return switch (realmCode == null ? "" : realmCode) {
            case "HERB_GARDEN_REALM" -> "灵圃小境";
            case "RUIN_SWORD_REALM" -> "断碑剑境";
            case "MINE_HEART_REALM" -> "灵矿心窟";
            case "QINGXI_WATER_REALM" -> "清溪水府";
            case "FLAME_BONE_CRYPT" -> "炎骨窟";
            case "ASH_REFINING_VAULT" -> "灰烬熔窟";
            case "CORE_LIGHT_DAIS" -> "金丹照影台";
            default -> "未知秘境";
        };
    }
}
