package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.world.entity.DelveEventTemplate;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.world.mapper.DelveEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.mapper.LongTaskTemplateMapper;
import com.xiuxian.game.merchant.entity.MerchantOfferTemplate;
import com.xiuxian.game.merchant.mapper.MerchantOfferTemplateMapper;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.profession.entity.RecipeTemplate;
import com.xiuxian.game.profession.mapper.RecipeTemplateMapper;
import com.xiuxian.game.profession.mapper.RecipeOutputMapper;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.progression.mapper.DailyTaskTemplateMapper;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapNodeItemDrop;
import com.xiuxian.game.world.entity.MapNodeNpcEncounter;
import com.xiuxian.game.world.mapper.MapNodeItemDropMapper;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapNodeNpcEncounterMapper;
import org.springframework.cache.annotation.Cacheable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ItemCatalogSourceService {

    private final ObjectMapper objectMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final NpcTemplateMapper npcTemplateMapper;
    private final RecipeTemplateMapper recipeTemplateMapper;
    private final RecipeOutputMapper recipeOutputMapper;
    private final DelveEventTemplateMapper delveEventTemplateMapper;
    private final SecretRealmTemplateMapper secretRealmTemplateMapper;
    private final DailyTaskTemplateMapper dailyTaskTemplateMapper;
    private final SectTaskTemplateMapper sectTaskTemplateMapper;
    private final SectShopItemMapper sectShopItemMapper;
    private final LongTaskTemplateMapper longTaskTemplateMapper;
    private final MapNodeItemDropMapper mapNodeItemDropMapper;
    private final MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper;
    private final MapNodeMapper mapNodeMapper;
    private final MerchantOfferTemplateMapper merchantOfferTemplateMapper;

    public ItemCatalogSourceService(
            ObjectMapper objectMapper,
            ItemTemplateMapper itemTemplateMapper,
            NpcTemplateMapper npcTemplateMapper,
            RecipeTemplateMapper recipeTemplateMapper,
            RecipeOutputMapper recipeOutputMapper,
            DelveEventTemplateMapper delveEventTemplateMapper,
            SecretRealmTemplateMapper secretRealmTemplateMapper,
            DailyTaskTemplateMapper dailyTaskTemplateMapper,
            SectTaskTemplateMapper sectTaskTemplateMapper,
            SectShopItemMapper sectShopItemMapper,
            LongTaskTemplateMapper longTaskTemplateMapper,
            MapNodeItemDropMapper mapNodeItemDropMapper,
            MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper,
            MapNodeMapper mapNodeMapper,
            MerchantOfferTemplateMapper merchantOfferTemplateMapper
    ) {
        this.objectMapper = objectMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.npcTemplateMapper = npcTemplateMapper;
        this.recipeTemplateMapper = recipeTemplateMapper;
        this.recipeOutputMapper = recipeOutputMapper;
        this.delveEventTemplateMapper = delveEventTemplateMapper;
        this.secretRealmTemplateMapper = secretRealmTemplateMapper;
        this.dailyTaskTemplateMapper = dailyTaskTemplateMapper;
        this.sectTaskTemplateMapper = sectTaskTemplateMapper;
        this.sectShopItemMapper = sectShopItemMapper;
        this.longTaskTemplateMapper = longTaskTemplateMapper;
        this.mapNodeItemDropMapper = mapNodeItemDropMapper;
        this.mapNodeNpcEncounterMapper = mapNodeNpcEncounterMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.merchantOfferTemplateMapper = merchantOfferTemplateMapper;
    }

    public Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode(Map<Long, String> itemCodeByTemplateId) {
        SourceCollector collector = new SourceCollector();
        collectNpcDrops(collector);
        collectRecipeOutputs(collector);
        collectExplorationEvents(collector);
        collectSecretRealms(collector);
        collectDailyTasks(collector);
        collectSectTasks(collector);
        collectSectShop(collector, itemCodeByTemplateId);
        collectLongTasks(collector);
        collectMerchantOffers(collector);
        collectWorldGatherNodes(collector);
        return collector.toMap();
    }

    /**
     * 只收集指定物品的来源。适合页面已经知道材料集合的场景，避免依赖全量来源缓存。
     */
    public Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode(Map<Long, String> itemCodeByTemplateId, Collection<String> itemCodes) {
        SourceCollector collector = new SourceCollector(itemCodes);
        if (!collector.hasTargets()) {
            return Map.of();
        }
        collectNpcDrops(collector);
        collectRecipeOutputs(collector);
        collectExplorationEvents(collector);
        collectSecretRealms(collector);
        collectDailyTasks(collector);
        collectSectTasks(collector);
        collectSectShop(collector, itemCodeByTemplateId);
        collectLongTasks(collector);
        collectMerchantOffers(collector);
        collectWorldGatherNodes(collector);
        return collector.toMap();
    }

    /**
     * 全量来源映射：自行构建 templateId→code 映射，调用方无需准备。
     * 一次计算，适合列表接口批量取来源（避免对每个物品重复扫表）。
     */
    @Cacheable(value = "itemSources", key = "'allByCode'")
    public Map<String, List<ItemCatalogSourceResponse>> allSourcesByCode() {
        Map<Long, String> itemCodeByTemplateId = new LinkedHashMap<>();
        for (ItemTemplate item : itemTemplateMapper.selectList(enabledQuery(ItemTemplate.class))) {
            if (item.getId() != null && item.getCode() != null) {
                itemCodeByTemplateId.put(item.getId(), item.getCode());
            }
        }
        return sourcesByItemCode(itemCodeByTemplateId);
    }

    /** 取单个物品 code 的结构化来源列表（无来源返回空列表）。 */
    public List<ItemCatalogSourceResponse> sourcesForCode(String code) {
        if (code == null || code.isBlank()) {
            return List.of();
        }
        return allSourcesByCode().getOrDefault(code, List.of());
    }

    /**
     * 由结构化来源列表生成一句中文来源摘要，如「青云坊采集 · 灰鬃狼妖掉落 · 可炼制」。
     * 供无法展开来源列表、只需一行文字的旧位置使用。无来源时返回兜底语。
     */
    public String summaryFrom(List<ItemCatalogSourceResponse> sources) {
        if (sources == null || sources.isEmpty()) {
            return "暂无固定产出，可留意坊市流通";
        }
        List<String> parts = new ArrayList<>();
        for (ItemCatalogSourceResponse source : sources) {
            String text = sourceSummaryText(source);
            if (!text.isBlank() && !parts.contains(text)) {
                parts.add(text);
            }
            if (parts.size() >= 3) {
                break;
            }
        }
        return String.join(" · ", parts);
    }

    /** 直接给一个 code 生成来源摘要。 */
    public String summaryForCode(String code) {
        return summaryFrom(sourcesForCode(code));
    }

    private String sourceSummaryText(ItemCatalogSourceResponse source) {
        String label = source.label() == null ? "" : source.label();
        return switch (source.sourceType()) {
            case "NPC_DROP" -> label + "掉落";
            case "RECIPE" -> label + "炼制";
            case "DELVE_EVENT" -> label + "探幽奇遇";
            case "SECRET_REALM", "SECRET_REALM_FIRST_CLEAR" -> label + "秘境";
            case "DAILY_TASK" -> "每日目标";
            case "SECT_TASK" -> "宗门任务";
            case "SECT_SHOP" -> "宗门商店兑换";
            case "LONG_TASK" -> "派遣回收";
            case "MERCHANT" -> "系统商人";
            case "WORLD_NODE" -> label + "采集";
            default -> label;
        };
    }

    private void collectNpcDrops(SourceCollector collector) {
        List<NpcDropSource> dropSources = new ArrayList<>();
        Set<String> enabledItemCodes = enabledItemCodes();
        for (ReachableNpcSource npcSource : reachableNpcSources()) {
            JsonNode drops = readTree(npcSource.npc().getDropTableJson());
            if (!drops.isArray()) {
                continue;
            }
            for (JsonNode drop : drops) {
                String rawCode = drop.path("item").asText("").trim();
                if (rawCode.isBlank()) {
                    continue;
                }
                String code = rawCode.toUpperCase();
                if (!enabledItemCodes.contains(code) || "SPIRIT_STONE".equals(code)) {
                    continue;
                }
                String chance = drop.has("chance") ? Math.round(drop.path("chance").asDouble() * 100) + "%" : "必定";
                dropSources.add(new NpcDropSource(code, npcSource.npc().getName(), npcSource.detailPrefix(), chance, npcSource.routeTarget()));
            }
        }
        for (NpcDropSource dropSource : dropSources) {
            collector.add(dropSource.code(), "NPC_DROP", dropSource.npcName(), dropSource.detailPrefix() + "，战胜后掉落，概率 " + dropSource.chance(), dropSource.routeTarget());
        }
    }

    private void collectRecipeOutputs(SourceCollector collector) {
        for (RecipeTemplate recipe : recipeTemplateMapper.selectList(enabledQuery(RecipeTemplate.class))) {
            for (var row : recipeOutputMapper.selectOutputsByRecipe(recipe.getId())) {
                collector.add(row.code(), "RECIPE", recipe.getName(), "副业产出 x" + row.quantity(), "/professions");
            }
        }
    }

    private void collectExplorationEvents(SourceCollector collector) {
        Map<Long, MapNode> nodeById = enabledNodesById();
        for (DelveEventTemplate event : delveEventTemplateMapper.selectList(enabledQuery(DelveEventTemplate.class))) {
            MapNode node = nodeById.get(event.getNodeId());
            if (node == null) {
                continue;
            }
            JsonNode choices = readTree(event.getChoicesJson());
            if (!choices.isArray()) {
                continue;
            }
            for (JsonNode choice : choices) {
                String choiceLabel = choice.path("label").asText("事件选择");
                for (RewardItem item : rewardItems(choice.path("reward"))) {
                    collector.add(item.code(), "DELVE_EVENT", event.getName(), node.getName() + "探幽事件 · " + choiceLabel + " x" + item.quantity(), routeForWorldNode(event.getNodeId(), "CLUE"));
                }
            }
        }
    }

    private void collectSecretRealms(SourceCollector collector) {
        Collection<MapNode> nodes = enabledNodesById().values();
        for (SecretRealmTemplate realm : secretRealmTemplateMapper.selectList(enabledQuery(SecretRealmTemplate.class))) {
            String route = routeForSecretRealm(realm, nodes);
            JsonNode steps = readTree(realm.getDropTableJson());
            if (steps.isArray()) {
                for (JsonNode step : steps) {
                    String title = step.path("title").asText("秘境步骤");
                    for (RewardItem item : rewardItems(step.path("reward"))) {
                        collector.add(item.code(), "SECRET_REALM", realm.getName(), title + " x" + item.quantity(), route);
                    }
                }
            }
            for (RewardItem item : rewardItems(realm.getFirstClearRewardJson())) {
                collector.add(item.code(), "SECRET_REALM_FIRST_CLEAR", realm.getName(), "首通奖励 x" + item.quantity(), route);
            }
        }
    }

    private void collectDailyTasks(SourceCollector collector) {
        for (DailyTaskTemplate task : dailyTaskTemplateMapper.selectList(enabledQuery(DailyTaskTemplate.class))) {
            String route = task.getRouteTarget() == null || task.getRouteTarget().isBlank() ? "/" : task.getRouteTarget();
            for (RewardItem item : rewardItems(task.getRewardJson())) {
                collector.add(item.code(), "DAILY_TASK", task.getName(), "每日目标奖励 x" + item.quantity(), route);
            }
        }
    }

    private void collectSectTasks(SourceCollector collector) {
        for (SectTaskTemplate task : sectTaskTemplateMapper.selectList(enabledQuery(SectTaskTemplate.class))) {
            for (RewardItem item : rewardItems(task.getRewardJson())) {
                collector.add(item.code(), "SECT_TASK", task.getName(), "宗门任务奖励 x" + item.quantity(), "/sect");
            }
        }
    }

    private void collectSectShop(SourceCollector collector, Map<Long, String> itemCodeByTemplateId) {
        for (SectShopItem item : sectShopItemMapper.selectList(enabledQuery(SectShopItem.class))) {
            String code = itemCodeByTemplateId.get(item.getItemTemplateId());
            collector.add(code, "SECT_SHOP", "宗门商店", "宗门 " + item.getSectLevelRequired() + " 级，贡献 " + item.getCostContribution(), "/sect");
        }
    }

    private void collectLongTasks(SourceCollector collector) {
        for (LongTaskTemplate task : longTaskTemplateMapper.selectList(enabledQuery(LongTaskTemplate.class))) {
            for (RewardItem item : rewardItems(task.getRewardJson())) {
                collector.add(item.code(), "LONG_TASK", task.getName(), "派遣奖励 x" + item.quantity(), "/long-tasks");
            }
        }
    }

    private void collectMerchantOffers(SourceCollector collector) {
        for (MerchantOfferTemplate offer : merchantOfferTemplateMapper.selectEnabledOffersWithItemCode()) {
            String detail = "NORMAL".equals(offer.getOfferType()) ? "每日普通货物" : "每日特价货物池";
            collector.add(offer.getItemCode(), "MERCHANT", "系统商人", detail, "/merchant");
        }
    }

    private void collectWorldGatherNodes(SourceCollector collector) {
        for (MapNodeItemDrop drop : mapNodeItemDropMapper.selectEnabledDropsWithNode()) {
            collector.add(drop.getItemCode(), "WORLD_NODE", drop.getNodeName(), "采集/探幽可获得 " + drop.getItemName(), routeForWorldNode(drop.getMapNodeId(), "RESOURCE"));
        }
    }

    private List<ReachableNpcSource> reachableNpcSources() {
        List<ReachableNpcSource> sources = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Map<Long, NpcTemplate> npcById = enabledNpcsById();
        Map<Long, MapNode> nodeById = enabledNodesById();
        for (MapNodeNpcEncounter encounter : mapNodeNpcEncounterMapper.selectList(enabledQuery(MapNodeNpcEncounter.class))) {
            NpcTemplate npc = npcById.get(encounter.getNpcTemplateId());
            MapNode node = nodeById.get(encounter.getMapNodeId());
            if (npc == null || node == null) {
                continue;
            }
            String sourceType = encounter.getSourceType() == null ? "" : encounter.getSourceType();
            boolean core = "WORLD_NODE_CORE".equals(sourceType);
            String detail = node.getName() + (core ? "核心守关" : "敌踪");
            String route = routeForWorldNode(node.getId(), core ? "SECRET_REALM" : "ENCOUNTER");
            addReachableNpcSource(sources, seen, npc, detail, route);
        }
        for (SecretRealmTemplate realm : secretRealmTemplateMapper.selectList(enabledQuery(SecretRealmTemplate.class))) {
            String route = routeForSecretRealm(realm, nodeById.values());
            addSecretRealmNpcSource(sources, seen, npcById, realm.getDefaultNpcTemplateId(), realm.getName() + "守关战", route);
            addSecretRealmNpcSource(sources, seen, npcById, realm.getBossNpcTemplateId(), realm.getName() + "最终守关", route);
        }
        return sources;
    }

    private void addSecretRealmNpcSource(List<ReachableNpcSource> sources, Set<String> seen, Map<Long, NpcTemplate> npcById, Long npcId, String detail, String route) {
        if (npcId == null) {
            return;
        }
        NpcTemplate npc = npcById.get(npcId);
        if (npc != null) {
            addReachableNpcSource(sources, seen, npc, detail, route);
        }
    }

    private void addReachableNpcSource(List<ReachableNpcSource> sources, Set<String> seen, NpcTemplate npc, String detail, String route) {
        String key = npc.getId() + "|" + detail + "|" + route;
        if (seen.add(key)) {
            sources.add(new ReachableNpcSource(npc, detail, route));
        }
    }

    private Map<Long, NpcTemplate> enabledNpcsById() {
        Map<Long, NpcTemplate> result = new LinkedHashMap<>();
        for (NpcTemplate npc : npcTemplateMapper.selectList(null)) {
            if (npc.getId() != null) {
                result.put(npc.getId(), npc);
            }
        }
        return result;
    }

    private Set<String> enabledItemCodes() {
        Set<String> result = new LinkedHashSet<>();
        for (ItemTemplate item : itemTemplateMapper.selectList(enabledQuery(ItemTemplate.class))) {
            if (item.getCode() != null && !item.getCode().isBlank()) {
                result.add(item.getCode().toUpperCase());
            }
        }
        return result;
    }

    private Map<Long, MapNode> enabledNodesById() {
        Map<Long, MapNode> result = new LinkedHashMap<>();
        for (MapNode node : mapNodeMapper.selectList(enabledQuery(MapNode.class))) {
            if (node.getId() != null) {
                result.put(node.getId(), node);
            }
        }
        return result;
    }

    private String routeForWorldNode(Long nodeId, String intent) {
        String normalizedIntent = intent == null || intent.isBlank() ? "CLUE" : intent;
        return nodeId == null
                ? "/world?intent=" + normalizedIntent
                : "/world?nodeId=" + nodeId + "&intent=" + normalizedIntent;
    }

    private String routeForSecretRealm(SecretRealmTemplate realm, Collection<MapNode> nodes) {
        for (MapNode node : nodes) {
            if (secretRealmEntranceMatches(realm, node)) {
                return routeForWorldNode(node.getId(), "SECRET_REALM");
            }
        }
        return "/world?intent=SECRET_REALM";
    }

    private boolean secretRealmEntranceMatches(SecretRealmTemplate realm, MapNode node) {
        JsonNode rule = readTree(realm.getEntranceRuleJson());
        String terrain = rule.path("terrain").asText("");
        if (!terrain.isBlank() && !terrainMatches(terrain, node)) {
            return false;
        }
        String specialLocation = rule.path("specialLocation").asText("");
        return specialLocation.isBlank() || specialMatches(specialLocation, node);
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

    private List<RewardItem> rewardItems(String json) {
        return rewardItems(readTree(json));
    }

    private List<RewardItem> rewardItems(JsonNode reward) {
        if (!reward.isObject()) {
            return List.of();
        }
        JsonNode items = reward.path("items");
        if (!items.isArray()) {
            return List.of();
        }
        List<RewardItem> rewards = new ArrayList<>();
        for (JsonNode item : items) {
            String code = item.path("code").asText("");
            int quantity = Math.max(1, item.path("quantity").asInt(1));
            if (!code.isBlank()) {
                rewards.add(new RewardItem(code, quantity));
            }
        }
        return rewards;
    }

    private JsonNode readTree(String json) {
        try {
            return objectMapper.readTree(json == null || json.isBlank() ? "{}" : json);
        } catch (Exception exception) {
            return objectMapper.createObjectNode();
        }
    }

    private static <T> QueryWrapper<T> enabledQuery(Class<T> ignored) {
        return new QueryWrapper<T>().eq("enabled", 1);
    }

    private record RewardItem(String code, int quantity) {
    }

    private record ReachableNpcSource(NpcTemplate npc, String detailPrefix, String routeTarget) {
    }

    private record NpcDropSource(String code, String npcName, String detailPrefix, String chance, String routeTarget) {
    }

    private static class SourceCollector {
        private final Map<String, LinkedHashMap<String, ItemCatalogSourceResponse>> sources = new LinkedHashMap<>();
        private final Set<String> targetCodes;

        SourceCollector() {
            this.targetCodes = null;
        }

        SourceCollector(Collection<String> targetCodes) {
            this.targetCodes = new LinkedHashSet<>();
            if (targetCodes == null) {
                return;
            }
            for (String code : targetCodes) {
                if (code != null && !code.isBlank() && !"SPIRIT_STONE".equals(code)) {
                    this.targetCodes.add(code);
                }
            }
        }

        boolean hasTargets() {
            return targetCodes == null || !targetCodes.isEmpty();
        }

        void add(String code, String sourceType, String label, String detail, String routeTarget) {
            if (code == null || code.isBlank() || "SPIRIT_STONE".equals(code)) {
                return;
            }
            if (targetCodes != null && !targetCodes.contains(code)) {
                return;
            }
            ItemCatalogSourceResponse source = new ItemCatalogSourceResponse(sourceType, label, detail, routeTarget);
            sources.computeIfAbsent(code, ignored -> new LinkedHashMap<>())
                    .put(sourceType + "|" + label + "|" + detail, source);
        }

        Map<String, List<ItemCatalogSourceResponse>> toMap() {
            Map<String, List<ItemCatalogSourceResponse>> result = new LinkedHashMap<>();
            for (Map.Entry<String, LinkedHashMap<String, ItemCatalogSourceResponse>> entry : sources.entrySet()) {
                result.put(entry.getKey(), List.copyOf(entry.getValue().values()));
            }
            return result;
        }
    }
}
