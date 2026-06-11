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
import com.xiuxian.game.world.entity.MapNodeNpcEncounter;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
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
    private final MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper;
    private final RewardRuleMapper rewardRuleMapper;
    private final RewardRuleItemMapper rewardRuleItemMapper;
    private final DropRuleMapper dropRuleMapper;
    private final DropRuleItemMapper dropRuleItemMapper;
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
            MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper,
            RewardRuleMapper rewardRuleMapper,
            RewardRuleItemMapper rewardRuleItemMapper,
            DropRuleMapper dropRuleMapper,
            DropRuleItemMapper dropRuleItemMapper,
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
        this.mapNodeNpcEncounterMapper = mapNodeNpcEncounterMapper;
        this.rewardRuleMapper = rewardRuleMapper;
        this.rewardRuleItemMapper = rewardRuleItemMapper;
        this.dropRuleMapper = dropRuleMapper;
        this.dropRuleItemMapper = dropRuleItemMapper;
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
        Set<String> enabledItemCodes = enabledItemCodes();
        Map<Long, List<NpcDropItem>> dropsByNpcId = npcDropItemsByNpcId();
        for (ReachableNpcSource npcSource : reachableNpcSources()) {
            for (NpcDropItem drop : dropsByNpcId.getOrDefault(npcSource.npc().getId(), List.of())) {
                if (!enabledItemCodes.contains(drop.code()) || "SPIRIT_STONE".equals(drop.code())) {
                    continue;
                }
                collector.add(drop.code(), "NPC_DROP", npcSource.npc().getName(),
                        npcSource.detailPrefix() + "，战胜后掉落，概率 " + drop.chance(), npcSource.routeTarget());
            }
        }
    }

    private Map<Long, List<NpcDropItem>> npcDropItemsByNpcId() {
        List<DropRule> rules = dropRuleMapper.selectList(new QueryWrapper<DropRule>()
                .eq("owner_type", "NPC")
                .eq("enabled", 1));
        if (rules.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> npcIdByRuleId = new LinkedHashMap<>();
        for (DropRule rule : rules) {
            npcIdByRuleId.put(rule.getId(), rule.getOwnerId());
        }
        Map<Long, List<NpcDropItem>> result = new LinkedHashMap<>();
        for (DropRuleItem item : dropRuleItemMapper.selectList(new QueryWrapper<DropRuleItem>()
                .in("drop_rule_id", npcIdByRuleId.keySet())
                .eq("target_type", "ITEM")
                .eq("enabled", 1))) {
            Long npcId = npcIdByRuleId.get(item.getDropRuleId());
            String code = item.getTargetCode();
            if (npcId == null || code == null || code.isBlank()) {
                continue;
            }
            String chance = item.getProbability() == null
                    ? "必定"
                    : Math.round(item.getProbability().doubleValue() * 100) + "%";
            result.computeIfAbsent(npcId, ignored -> new ArrayList<>())
                    .add(new NpcDropItem(code.toUpperCase(), chance));
        }
        return result;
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
        Map<String, List<RewardItem>> stepItemsByOwnerCode = rewardItemsByOwnerCode("SECRET_REALM_STEP");
        Map<String, List<RewardItem>> firstClearItemsByCode = rewardItemsByOwnerCode("SECRET_REALM_FIRST_CLEAR");
        for (SecretRealmTemplate realm : secretRealmTemplateMapper.selectList(enabledQuery(SecretRealmTemplate.class))) {
            String route = routeForSecretRealm(realm, nodes);
            Map<Integer, String> stepTitles = secretRealmStepTitles(realm);
            String prefix = realm.getCode() + ":";
            for (Map.Entry<String, List<RewardItem>> entry : stepItemsByOwnerCode.entrySet()) {
                if (!entry.getKey().startsWith(prefix)) {
                    continue;
                }
                int step = parseStepNumber(entry.getKey().substring(prefix.length()));
                String title = stepTitles.getOrDefault(step, step > 0 ? "第 " + step + " 层" : "秘境步骤");
                for (RewardItem item : entry.getValue()) {
                    collector.add(item.code(), "SECRET_REALM", realm.getName(), title + " x" + item.quantity(), route);
                }
            }
            for (RewardItem item : firstClearItemsByCode.getOrDefault(realm.getCode(), List.of())) {
                collector.add(item.code(), "SECRET_REALM_FIRST_CLEAR", realm.getName(), "首通奖励 x" + item.quantity(), route);
            }
        }
    }

    /** 步骤标题仍来自 drop_table_json 的步骤结构（秘境步骤结构化为独立大项）。 */
    private Map<Integer, String> secretRealmStepTitles(SecretRealmTemplate realm) {
        JsonNode steps = readTree(realm.getDropTableJson());
        if (!steps.isArray()) {
            return Map.of();
        }
        Map<Integer, String> titles = new LinkedHashMap<>();
        int index = 1;
        for (JsonNode step : steps) {
            int stepNumber = step.path("step").asInt(index);
            titles.put(stepNumber, step.path("title").asText("第 " + stepNumber + " 层"));
            index++;
        }
        return titles;
    }

    private int parseStepNumber(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception exception) {
            return 0;
        }
    }

    private void collectDailyTasks(SourceCollector collector) {
        Map<String, List<RewardItem>> itemsByTaskCode = rewardItemsByOwnerCode("DAILY_TASK");
        for (DailyTaskTemplate task : dailyTaskTemplateMapper.selectList(enabledQuery(DailyTaskTemplate.class))) {
            String route = task.getRouteTarget() == null || task.getRouteTarget().isBlank() ? "/" : task.getRouteTarget();
            for (RewardItem item : itemsByTaskCode.getOrDefault(task.getCode(), List.of())) {
                collector.add(item.code(), "DAILY_TASK", task.getName(), "每日目标奖励 x" + item.quantity(), route);
            }
        }
    }

    private void collectSectTasks(SourceCollector collector) {
        Map<String, List<RewardItem>> itemsByTaskCode = rewardItemsByOwnerCode("SECT_TASK");
        for (SectTaskTemplate task : sectTaskTemplateMapper.selectList(enabledQuery(SectTaskTemplate.class))) {
            for (RewardItem item : itemsByTaskCode.getOrDefault(task.getCode(), List.of())) {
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
        Map<String, List<RewardItem>> itemsByTaskCode = rewardItemsByOwnerCode("LONG_TASK");
        for (LongTaskTemplate task : longTaskTemplateMapper.selectList(enabledQuery(LongTaskTemplate.class))) {
            for (RewardItem item : itemsByTaskCode.getOrDefault(task.getCode(), List.of())) {
                collector.add(item.code(), "LONG_TASK", task.getName(), "派遣奖励 x" + item.quantity(), "/long-tasks");
            }
        }
    }

    /** 各 owner 的 ITEM 奖励项（与发放口径一致：每个 owner 取最高优先级规则，数量取 quantity_max）。 */
    private Map<String, List<RewardItem>> rewardItemsByOwnerCode(String ownerType) {
        List<RewardRule> rules = rewardRuleMapper.selectList(new QueryWrapper<RewardRule>()
                .eq("owner_type", ownerType)
                .eq("enabled", 1)
                .orderByAsc("priority")
                .orderByAsc("id"));
        if (rules.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> ownerCodeByRuleId = new LinkedHashMap<>();
        Set<String> seenOwnerCodes = new LinkedHashSet<>();
        for (RewardRule rule : rules) {
            if (rule.getOwnerCode() != null && seenOwnerCodes.add(rule.getOwnerCode())) {
                ownerCodeByRuleId.put(rule.getId(), rule.getOwnerCode());
            }
        }
        Map<String, List<RewardItem>> result = new LinkedHashMap<>();
        for (RewardRuleItem item : rewardRuleItemMapper.selectList(new QueryWrapper<RewardRuleItem>()
                .in("reward_rule_id", ownerCodeByRuleId.keySet())
                .eq("target_type", "ITEM")
                .eq("enabled", 1)
                .orderByAsc("priority")
                .orderByAsc("id"))) {
            String ownerCode = ownerCodeByRuleId.get(item.getRewardRuleId());
            String code = item.getTargetCode();
            if (ownerCode == null || code == null || code.isBlank()) {
                continue;
            }
            int min = item.getQuantityMin() == null ? 1 : item.getQuantityMin();
            int max = item.getQuantityMax() == null ? min : item.getQuantityMax();
            result.computeIfAbsent(ownerCode, ignored -> new ArrayList<>())
                    .add(new RewardItem(code, Math.max(min, max)));
        }
        return result;
    }

    private void collectMerchantOffers(SourceCollector collector) {
        for (MerchantOfferTemplate offer : merchantOfferTemplateMapper.selectEnabledOffersWithItemCode()) {
            String detail = "NORMAL".equals(offer.getOfferType()) ? "每日普通货物" : "每日特价货物池";
            collector.add(offer.getItemCode(), "MERCHANT", "系统商人", detail, "/merchant");
        }
    }

    private void collectWorldGatherNodes(SourceCollector collector) {
        Map<Long, MapNode> nodeById = enabledNodesById();
        Map<String, String> itemNamesByCode = enabledItemNamesByCode();
        List<DropRule> rules = dropRuleMapper.selectList(new QueryWrapper<DropRule>()
                .eq("owner_type", "MAP_NODE")
                .in("drop_channel", List.of("GATHER", "SKILL_MANUAL"))
                .eq("enabled", 1));
        if (rules.isEmpty()) {
            return;
        }
        Map<Long, Long> nodeIdByRuleId = new LinkedHashMap<>();
        for (DropRule rule : rules) {
            nodeIdByRuleId.put(rule.getId(), rule.getOwnerId());
        }
        for (DropRuleItem item : dropRuleItemMapper.selectList(new QueryWrapper<DropRuleItem>()
                .in("drop_rule_id", nodeIdByRuleId.keySet())
                .eq("target_type", "ITEM")
                .eq("enabled", 1))) {
            Long nodeId = nodeIdByRuleId.get(item.getDropRuleId());
            MapNode node = nodeId == null ? null : nodeById.get(nodeId);
            String code = item.getTargetCode();
            if (node == null || code == null || code.isBlank()) {
                continue;
            }
            String itemName = itemNamesByCode.getOrDefault(code, code);
            collector.add(code, "WORLD_NODE", node.getName(), "采集/探幽可获得 " + itemName, routeForWorldNode(nodeId, "RESOURCE"));
        }
    }

    private Map<String, String> enabledItemNamesByCode() {
        Map<String, String> result = new LinkedHashMap<>();
        for (ItemTemplate item : itemTemplateMapper.selectList(enabledQuery(ItemTemplate.class))) {
            if (item.getCode() != null && item.getName() != null) {
                result.put(item.getCode(), item.getName());
            }
        }
        return result;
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

    private record NpcDropItem(String code, String chance) {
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
