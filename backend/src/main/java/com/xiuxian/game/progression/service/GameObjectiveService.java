package com.xiuxian.game.progression.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.market.entity.MarketBuyOrder;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.mapper.MarketBuyOrderMapper;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.player.dto.CultivationPathResponse;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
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
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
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
    private final PlayerPositionMapper playerPositionMapper;
    private final WorldTileMapper worldTileMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final MarketListingMapper marketListingMapper;
    private final MarketBuyOrderMapper marketBuyOrderMapper;
    private final BattleRecordMapper battleRecordMapper;
    private final CultivationPathService cultivationPathService;
    private final ProfessionService professionService;

    public GameObjectiveService(
            PlayerService playerService,
            GoalService goalService,
            PlayerIntelService playerIntelService,
            PlayerEventChainMapper playerEventChainMapper,
            PlayerPositionMapper playerPositionMapper,
            WorldTileMapper worldTileMapper,
            ItemTemplateMapper itemTemplateMapper,
            MarketListingMapper marketListingMapper,
            MarketBuyOrderMapper marketBuyOrderMapper,
            BattleRecordMapper battleRecordMapper,
            CultivationPathService cultivationPathService,
            ProfessionService professionService
    ) {
        this.playerService = playerService;
        this.goalService = goalService;
        this.playerIntelService = playerIntelService;
        this.playerEventChainMapper = playerEventChainMapper;
        this.playerPositionMapper = playerPositionMapper;
        this.worldTileMapper = worldTileMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.marketListingMapper = marketListingMapper;
        this.marketBuyOrderMapper = marketBuyOrderMapper;
        this.battleRecordMapper = battleRecordMapper;
        this.cultivationPathService = cultivationPathService;
        this.professionService = professionService;
    }

    public List<GameObjectiveResponse> list(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<GameObjectiveResponse> objectives = new ArrayList<>();
        appendPrimaryRecommendation(playerId, player, objectives);
        appendPathObjectives(player, objectives);
        appendWorldObjective(playerId, objectives);
        appendEventChainObjectives(playerId, objectives);
        appendIntelObjectives(playerId, objectives);
        appendBattleRecoveryObjectives(playerId, objectives);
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
                    "WORLD_TILE",
                    "",
                    "当前地块",
                    "定位世界地图",
                    "进入世界地图后可查看脚下地块资源、敌踪和特殊地点。",
                    "来自世界位置",
                    "未知",
                    "/world",
                    80
            ));
            return;
        }
        WorldTile tile = worldTileMapper.selectById(position.getTileId());
        if (tile == null) {
            return;
        }
        objectives.add(new GameObjectiveResponse(
                "WORLD_TILE",
                "世界目标",
                "WORLD_TILE",
                String.valueOf(tile.getId()),
                terrainName(tile.getTerrainType()) + "地块",
                "处理当前地块",
                "侦查、采集、搜索或挑战当前地块，把发现沉淀成情报和后续入口。",
                tile.getSpecialLocationType() == null || tile.getSpecialLocationType().isBlank() ? "来自当前位置" : "当前位置有特殊地点",
                riskText(tile.getRiskLevel()),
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
                        "/explore",
                        90
                )));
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
                    intel.routeTarget(),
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
            objectives.add(new GameObjectiveResponse(
                    "MARKET_DEMAND",
                    "坊市需求",
                    "MARKET_DEMAND",
                    String.valueOf(material.getId()),
                    material.getName(),
                    "补充坊市：" + material.getName(),
                    "当前坊市可售数量偏少，可前往世界寻找" + material.getName() + "，或查看已有卖单判断行情。",
                    "来自坊市供给缺口",
                    material.getSourceText() == null || material.getSourceText().isBlank() ? "推荐探索产地" : "产地：" + material.getSourceText(),
                    "/world",
                    priority--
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
        int priority = 75;
        int added = 0;
        for (RecipeResponse recipe : overview.recipes()) {
            if (added >= 2) {
                return;
            }
            if (Boolean.TRUE.equals(recipe.canCraft())) {
                RecipeOutputResponse output = recipe.outputs().isEmpty() ? null : recipe.outputs().get(0);
                objectives.add(new GameObjectiveResponse(
                        "PROFESSION_CRAFT",
                        "副业目标",
                        "PROFESSION_RECIPE",
                        recipe.code(),
                        recipe.name(),
                        "炼制补给：" + recipe.name(),
                        output == null
                                ? "材料已备齐，可前往副业页完成炼制。"
                                : "材料已备齐，可炼制 " + output.name() + " x" + output.quantity() + "，产物可自用或进入坊市。",
                        "来自副业可制作配方",
                        recipe.usageTags().isEmpty() ? "可转化材料价值" : "用途：" + recipe.usageTags().get(0),
                        "/professions",
                        priority--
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
                    "/world",
                    priority--
            ));
            added++;
        }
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
            case "RESOURCE", "MARKET_DEMAND", "MARKET_BUY_ORDER" -> "资源目标";
            case "PROFESSION_CRAFT", "PROFESSION_MATERIAL" -> "副业目标";
            case "SECRET_REALM" -> "秘境目标";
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
}
