package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.mapper.LongTaskTemplateMapper;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.profession.entity.RecipeTemplate;
import com.xiuxian.game.profession.mapper.RecipeTemplateMapper;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.progression.mapper.DailyTaskTemplateMapper;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ItemCatalogSourceService {

    private final ObjectMapper objectMapper;
    private final NpcTemplateMapper npcTemplateMapper;
    private final RecipeTemplateMapper recipeTemplateMapper;
    private final ExplorationEventTemplateMapper explorationEventTemplateMapper;
    private final SecretRealmTemplateMapper secretRealmTemplateMapper;
    private final DailyTaskTemplateMapper dailyTaskTemplateMapper;
    private final SectTaskTemplateMapper sectTaskTemplateMapper;
    private final SectShopItemMapper sectShopItemMapper;
    private final LongTaskTemplateMapper longTaskTemplateMapper;
    private final MapNodeMapper mapNodeMapper;

    public ItemCatalogSourceService(
            ObjectMapper objectMapper,
            NpcTemplateMapper npcTemplateMapper,
            RecipeTemplateMapper recipeTemplateMapper,
            ExplorationEventTemplateMapper explorationEventTemplateMapper,
            SecretRealmTemplateMapper secretRealmTemplateMapper,
            DailyTaskTemplateMapper dailyTaskTemplateMapper,
            SectTaskTemplateMapper sectTaskTemplateMapper,
            SectShopItemMapper sectShopItemMapper,
            LongTaskTemplateMapper longTaskTemplateMapper,
            MapNodeMapper mapNodeMapper
    ) {
        this.objectMapper = objectMapper;
        this.npcTemplateMapper = npcTemplateMapper;
        this.recipeTemplateMapper = recipeTemplateMapper;
        this.explorationEventTemplateMapper = explorationEventTemplateMapper;
        this.secretRealmTemplateMapper = secretRealmTemplateMapper;
        this.dailyTaskTemplateMapper = dailyTaskTemplateMapper;
        this.sectTaskTemplateMapper = sectTaskTemplateMapper;
        this.sectShopItemMapper = sectShopItemMapper;
        this.longTaskTemplateMapper = longTaskTemplateMapper;
        this.mapNodeMapper = mapNodeMapper;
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

    private void collectNpcDrops(SourceCollector collector) {
        for (NpcTemplate npc : npcTemplateMapper.selectList(null)) {
            JsonNode drops = readTree(npc.getDropTableJson());
            if (!drops.isArray()) {
                continue;
            }
            for (JsonNode drop : drops) {
                String code = normalizeDropItem(drop.path("item").asText(""));
                if ("SPIRIT_STONE".equals(code)) {
                    continue;
                }
                String chance = drop.has("chance") ? Math.round(drop.path("chance").asDouble() * 100) + "%" : "必定";
                collector.add(code, "NPC_DROP", npc.getName(), "战胜后掉落，概率 " + chance, "/battle");
            }
        }
    }

    private void collectRecipeOutputs(SourceCollector collector) {
        for (RecipeTemplate recipe : recipeTemplateMapper.selectList(enabledQuery(RecipeTemplate.class))) {
            for (RewardItem item : rewardItems(recipe.getOutputJson())) {
                collector.add(item.code(), "RECIPE", recipe.getName(), "副业产出 x" + item.quantity(), "/professions");
            }
        }
    }

    private void collectExplorationEvents(SourceCollector collector) {
        for (ExplorationEventTemplate event : explorationEventTemplateMapper.selectList(enabledQuery(ExplorationEventTemplate.class))) {
            JsonNode choices = readTree(event.getChoicesJson());
            if (!choices.isArray()) {
                continue;
            }
            for (JsonNode choice : choices) {
                String choiceLabel = choice.path("label").asText("事件选择");
                for (RewardItem item : rewardItems(choice.path("reward"))) {
                    collector.add(item.code(), "EXPLORATION_EVENT", event.getName(), choiceLabel + " x" + item.quantity(), "/world?intent=CLUE");
                }
            }
        }
    }

    private void collectSecretRealms(SourceCollector collector) {
        for (SecretRealmTemplate realm : secretRealmTemplateMapper.selectList(enabledQuery(SecretRealmTemplate.class))) {
            JsonNode steps = readTree(realm.getDropTableJson());
            if (steps.isArray()) {
                for (JsonNode step : steps) {
                    String title = step.path("title").asText("秘境步骤");
                    for (RewardItem item : rewardItems(step.path("reward"))) {
                        collector.add(item.code(), "SECRET_REALM", realm.getName(), title + " x" + item.quantity(), "/secret-realm");
                    }
                }
            }
            for (RewardItem item : rewardItems(realm.getFirstClearRewardJson())) {
                collector.add(item.code(), "SECRET_REALM_FIRST_CLEAR", realm.getName(), "首通奖励 x" + item.quantity(), "/secret-realm");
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
        for (String code : merchantOfferItemCodes()) {
            collector.add(code, "MERCHANT", "系统商人", "每日普通/特价货物池", "/merchant");
        }
    }

    private void collectWorldGatherNodes(SourceCollector collector) {
        for (MapNode node : mapNodeMapper.selectList(enabledQuery(MapNode.class))) {
            GatherReward reward = nodeGatherReward(node);
            collector.add(reward.itemCode(), "WORLD_NODE", node.getName(), "采集/探幽可获得 " + reward.itemName(), "/world");
        }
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

    private static String normalizeDropItem(String item) {
        return switch (item) {
            case "spirit_stone" -> "SPIRIT_STONE";
            case "wolf_fang" -> "WOLF_FANG";
            case "spirit_herb" -> "SPIRIT_HERB";
            case "foundation_manual_page" -> "BREAKTHROUGH_PILL";
            default -> item == null ? "" : item.toUpperCase();
        };
    }

    private static List<String> merchantOfferItemCodes() {
        return List.of(
                "LOW_HEAL_PILL",
                "LOW_QI_PILL",
                "CLEAR_TOXIN_PILL",
                "SPIRIT_HERB",
                "WARM_JADE_DEW",
                "WOLF_FANG",
                "WATER_SPIRIT_SHELL",
                "SMALL_SPIRIT_STONE_POUCH",
                "MINOR_MERIDIAN_PILL",
                "ASH_GUARD_POWDER",
                "BLACK_IRON_ORE",
                "MYSTIC_ICE_CORE",
                "LIGHTNING_MARROW",
                "PURE_JADE_MARROW",
                "FIVE_ELEMENT_ORIGIN",
                "HEAVEN_MARROW_CRYSTAL",
                "CHAOS_SOURCE_CORE"
        );
    }

    private GatherReward nodeGatherReward(MapNode node) {
        List<String> resourceTags = parseTags(node.getResourceTagsJson());
        String type = node.getNodeType() == null ? "" : node.getNodeType();
        int bonusQuantity = ("HERB_FIELD".equals(type) || "MINE".equals(type)) ? 2 : 1;
        if ("HERB_FIELD".equals(type) || "FOREST".equals(type) || hasResourceTag(resourceTags, "灵草", "木", "药")) return new GatherReward("SPIRIT_HERB", "凝露草");
        if ("MINE".equals(type) || hasResourceTag(resourceTags, "矿", "炼器")) return new GatherReward("BLACK_IRON_ORE", "黑铁矿");
        if ("FERRY".equals(type) || "REEF".equals(type) || hasResourceTag(resourceTags, "水系", "灵贝")) return new GatherReward("WATER_SPIRIT_SHELL", "水灵贝");
        if ("RUINS".equals(type) || hasResourceTag(resourceTags, "残页", "遗迹", "剑片")) return new GatherReward("RUIN_SWORD_FRAGMENT", "遗迹剑片");
        if ("WASTELAND".equals(type) || "VOLCANO".equals(type) || hasResourceTag(resourceTags, "火系", "兽骨", "炎")) return new GatherReward("FIRE_BONE_CHIP", "炎骨片");
        if (hasResourceTag(resourceTags, "行商", "墨", "符")) return new GatherReward("BRINE_SPIRIT_INK", "咸灵墨");
        return new GatherReward("SPIRIT_HERB", bonusQuantity > 1 ? "凝露草" : "凝露草");
    }

    private static List<String> parseTags(String tagsJson) {
        try {
            JsonNode root = new ObjectMapper().readTree(tagsJson == null || tagsJson.isBlank() ? "[]" : tagsJson);
            if (!root.isArray()) {
                return List.of();
            }
            List<String> tags = new ArrayList<>();
            for (JsonNode node : root) {
                tags.add(node.asText(""));
            }
            return tags;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private static boolean hasResourceTag(List<String> tags, String... keywords) {
        for (String tag : tags) {
            for (String keyword : keywords) {
                if (tag.contains(keyword)) {
                    return true;
                }
            }
        }
        return false;
    }

    private record RewardItem(String code, int quantity) {
    }

    private record GatherReward(String itemCode, String itemName) {
    }

    private static class SourceCollector {
        private final Map<String, LinkedHashMap<String, ItemCatalogSourceResponse>> sources = new LinkedHashMap<>();

        void add(String code, String sourceType, String label, String detail, String routeTarget) {
            if (code == null || code.isBlank() || "SPIRIT_STONE".equals(code)) {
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
