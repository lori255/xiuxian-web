package com.xiuxian.game.profession.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.profession.dto.CraftResponse;
import com.xiuxian.game.profession.dto.ProfessionOverviewResponse;
import com.xiuxian.game.profession.dto.ProfessionResponse;
import com.xiuxian.game.profession.dto.RecipeMaterialResponse;
import com.xiuxian.game.profession.dto.RecipeOutputResponse;
import com.xiuxian.game.profession.dto.RecipeResponse;
import com.xiuxian.game.profession.entity.CraftSession;
import com.xiuxian.game.profession.entity.PlayerProfession;
import com.xiuxian.game.profession.entity.ProfessionTemplate;
import com.xiuxian.game.profession.entity.RecipeTemplate;
import com.xiuxian.game.profession.mapper.CraftSessionMapper;
import com.xiuxian.game.profession.mapper.PlayerProfessionMapper;
import com.xiuxian.game.profession.mapper.ProfessionTemplateMapper;
import com.xiuxian.game.profession.mapper.RecipeTemplateMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfessionService {

    private final ProfessionTemplateMapper professionTemplateMapper;
    private final PlayerProfessionMapper playerProfessionMapper;
    private final RecipeTemplateMapper recipeTemplateMapper;
    private final CraftSessionMapper craftSessionMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerService playerService;
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;
    private final GoalService goalService;
    private final RealtimeEventService realtimeEventService;

    public ProfessionService(
            ProfessionTemplateMapper professionTemplateMapper,
            PlayerProfessionMapper playerProfessionMapper,
            RecipeTemplateMapper recipeTemplateMapper,
            CraftSessionMapper craftSessionMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            PlayerService playerService,
            @Lazy InventoryService inventoryService,
            ObjectMapper objectMapper,
            @Lazy GoalService goalService,
            RealtimeEventService realtimeEventService
    ) {
        this.professionTemplateMapper = professionTemplateMapper;
        this.playerProfessionMapper = playerProfessionMapper;
        this.recipeTemplateMapper = recipeTemplateMapper;
        this.craftSessionMapper = craftSessionMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerService = playerService;
        this.inventoryService = inventoryService;
        this.objectMapper = objectMapper;
        this.goalService = goalService;
        this.realtimeEventService = realtimeEventService;
    }

    public ProfessionOverviewResponse overview(Long playerId) {
        playerService.requirePlayer(playerId);
        List<ProfessionTemplate> templates = professionTemplateMapper.selectList(new LambdaQueryWrapper<ProfessionTemplate>()
                .eq(ProfessionTemplate::getEnabled, 1)
                .orderByAsc(ProfessionTemplate::getId));
        Map<String, ProfessionTemplate> templateByCode = templates.stream()
                .collect(Collectors.toMap(ProfessionTemplate::getCode, Function.identity()));
        Map<String, PlayerProfession> playerProfessionByCode = playerProfessionMapper.selectList(new LambdaQueryWrapper<PlayerProfession>()
                        .eq(PlayerProfession::getPlayerId, playerId))
                .stream()
                .collect(Collectors.toMap(PlayerProfession::getProfessionCode, Function.identity(), (left, right) -> left));
        List<PlayerItem> playerItems = playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .gt(PlayerItem::getQuantity, 0));
        Map<Long, Integer> ownedByTemplateId = playerItems.stream()
                .collect(Collectors.toMap(PlayerItem::getItemTemplateId, PlayerItem::getQuantity, Integer::sum));
        Map<String, ItemTemplate> itemByCode = itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .eq(ItemTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(ItemTemplate::getCode, Function.identity(), (left, right) -> left));

        List<ProfessionResponse> professions = templates.stream()
                .map(template -> toProfessionResponse(template, playerProfessionByCode.get(template.getCode())))
                .toList();
        List<RecipeResponse> recipes = recipeTemplateMapper.selectList(new LambdaQueryWrapper<RecipeTemplate>()
                        .eq(RecipeTemplate::getEnabled, 1)
                        .orderByAsc(RecipeTemplate::getProfessionCode)
                        .orderByAsc(RecipeTemplate::getId))
                .stream()
                .filter(recipe -> templateByCode.containsKey(recipe.getProfessionCode()))
                .map(recipe -> toRecipeResponse(
                        recipe,
                        templateByCode.get(recipe.getProfessionCode()),
                        playerProfessionByCode.get(recipe.getProfessionCode()),
                        itemByCode,
                        ownedByTemplateId
                ))
                .toList();
        return new ProfessionOverviewResponse(professions, recipes);
    }

    @Transactional
    public CraftResponse craft(Long playerId, String recipeCode) {
        if (recipeCode == null || recipeCode.isBlank()) {
            throw new BusinessException("请选择要炼制的配方");
        }
        playerService.requireNotInCultivation(playerId);
        RecipeTemplate recipe = recipeTemplateMapper.selectOne(new LambdaQueryWrapper<RecipeTemplate>()
                .eq(RecipeTemplate::getCode, recipeCode)
                .eq(RecipeTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (recipe == null) {
            throw new BusinessException("配方不存在或已停用");
        }
        ProfessionTemplate profession = professionTemplateMapper.selectOne(new LambdaQueryWrapper<ProfessionTemplate>()
                .eq(ProfessionTemplate::getCode, recipe.getProfessionCode())
                .eq(ProfessionTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (profession == null) {
            throw new BusinessException("副业尚未开放");
        }
        ensureProfession(playerId, recipe.getProfessionCode());
        PlayerProfession playerProfession = playerProfessionMapper.selectOne(new LambdaQueryWrapper<PlayerProfession>()
                .eq(PlayerProfession::getPlayerId, playerId)
                .eq(PlayerProfession::getProfessionCode, recipe.getProfessionCode())
                .last("LIMIT 1"));
        int level = playerProfession == null || playerProfession.getLevel() == null ? 1 : playerProfession.getLevel();
        if (level < recipe.getMinLevel()) {
            throw new BusinessException(profession.getName() + "等级不足，需要 Lv." + recipe.getMinLevel());
        }

        List<ItemQuantity> requirements = parseItemArray(recipe.getInputJson());
        List<ItemQuantity> outputs = parseOutputItems(recipe.getOutputJson());
        validateRecipeItems(requirements, outputs);
        Map<String, ItemTemplate> itemByCode = loadTemplates(requirements, outputs);
        Map<String, PlayerItem> ownedByCode = loadOwnedItems(playerId, requirements, itemByCode);
        for (ItemQuantity requirement : requirements) {
            PlayerItem owned = ownedByCode.get(requirement.code());
            if (owned == null || owned.getQuantity() == null || owned.getQuantity() < requirement.quantity()) {
                ItemTemplate template = itemByCode.get(requirement.code());
                int ownedQuantity = owned == null || owned.getQuantity() == null ? 0 : owned.getQuantity();
                String name = template == null ? requirement.code() : template.getName();
                throw new BusinessException(name + "不足：" + ownedQuantity + "/" + requirement.quantity());
            }
        }

        for (ItemQuantity requirement : requirements) {
            PlayerItem owned = ownedByCode.get(requirement.code());
            int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, requirement.quantity());
            if (decremented != 1) {
                ItemTemplate template = itemByCode.get(requirement.code());
                throw new BusinessException((template == null ? requirement.code() : template.getName()) + "数量不足");
            }
        }
        for (ItemQuantity output : outputs) {
            ItemTemplate template = itemByCode.get(output.code());
            playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), output.quantity(), "BOUND");
        }
        long professionExp = professionExp(recipe.getOutputJson());
        if (professionExp > 0) {
            playerProfessionMapper.addExp(playerId, recipe.getProfessionCode(), professionExp);
        }
        recordCraftSession(playerId, recipe, requirements, outputs, professionExp);
        goalService.recordAction(playerId, "PROFESSION_CRAFT", 1, "{\"recipeCode\":\"" + recipe.getCode() + "\"}");
        notifyPlayer(playerId);

        List<String> messages = craftMessages(recipe, outputs, professionExp, itemByCode);
        List<InventoryItemResponse> inventory = inventoryService.list(playerId);
        return new CraftResponse(overview(playerId), inventory, messages);
    }

    private ProfessionResponse toProfessionResponse(ProfessionTemplate template, PlayerProfession progress) {
        return new ProfessionResponse(
                template.getCode(),
                template.getName(),
                template.getDescription(),
                progress == null || progress.getLevel() == null ? 1 : progress.getLevel(),
                progress == null || progress.getExp() == null ? 0L : progress.getExp(),
                Integer.valueOf(1).equals(template.getEnabled())
        );
    }

    private RecipeResponse toRecipeResponse(
            RecipeTemplate recipe,
            ProfessionTemplate profession,
            PlayerProfession playerProfession,
            Map<String, ItemTemplate> itemByCode,
            Map<Long, Integer> ownedByTemplateId
    ) {
        int level = playerProfession == null || playerProfession.getLevel() == null ? 1 : playerProfession.getLevel();
        boolean unlocked = level >= recipe.getMinLevel();
        List<RecipeMaterialResponse> requirements = parseItemArray(recipe.getInputJson()).stream()
                .map(item -> toRequirement(item, itemByCode.get(item.code()), ownedByTemplateId))
                .toList();
        List<RecipeOutputResponse> outputs = parseOutputItems(recipe.getOutputJson()).stream()
                .map(item -> toOutput(item, itemByCode.get(item.code())))
                .toList();
        boolean hasMaterials = requirements.stream().allMatch(RecipeMaterialResponse::sufficient);
        String disabledReason = disabledReason(unlocked, hasMaterials, recipe.getMinLevel());
        return new RecipeResponse(
                recipe.getCode(),
                recipe.getProfessionCode(),
                profession.getName(),
                recipe.getName(),
                recipe.getMinLevel(),
                unlocked,
                unlocked && hasMaterials,
                disabledReason,
                requirements,
                outputs,
                parseTags(recipe.getUsageTagsJson()),
                successRate(recipe.getSuccessRateJson())
        );
    }

    private RecipeMaterialResponse toRequirement(ItemQuantity item, ItemTemplate template, Map<Long, Integer> ownedByTemplateId) {
        int owned = template == null ? 0 : ownedByTemplateId.getOrDefault(template.getId(), 0);
        return new RecipeMaterialResponse(
                item.code(),
                template == null ? item.code() : template.getName(),
                template == null ? "UNKNOWN" : template.getItemType(),
                template == null ? "COMMON" : template.getRarity(),
                item.quantity(),
                owned,
                owned >= item.quantity(),
                template == null ? "资源目录缺少该材料" : template.getSourceText()
        );
    }

    private RecipeOutputResponse toOutput(ItemQuantity item, ItemTemplate template) {
        return new RecipeOutputResponse(
                item.code(),
                template == null ? item.code() : template.getName(),
                template == null ? "UNKNOWN" : template.getItemType(),
                template == null ? "COMMON" : template.getRarity(),
                item.quantity(),
                template == null ? "" : template.getDescription()
        );
    }

    private String disabledReason(boolean unlocked, boolean hasMaterials, int minLevel) {
        if (!unlocked) {
            return "副业等级不足，需要 Lv." + minLevel;
        }
        if (!hasMaterials) {
            return "材料不足";
        }
        return "";
    }

    private void ensureProfession(Long playerId, String professionCode) {
        playerProfessionMapper.upsertInitial(IdWorker.getId(), playerId, professionCode);
    }

    private void validateRecipeItems(List<ItemQuantity> requirements, List<ItemQuantity> outputs) {
        if (requirements.isEmpty()) {
            throw new BusinessException("配方材料配置为空");
        }
        if (outputs.isEmpty()) {
            throw new BusinessException("配方产物配置为空");
        }
    }

    private Map<String, ItemTemplate> loadTemplates(List<ItemQuantity> requirements, List<ItemQuantity> outputs) {
        List<String> codes = new ArrayList<>();
        requirements.forEach(item -> codes.add(item.code()));
        outputs.forEach(item -> codes.add(item.code()));
        Map<String, ItemTemplate> templates = itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .in(ItemTemplate::getCode, codes)
                        .eq(ItemTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(ItemTemplate::getCode, Function.identity(), (left, right) -> left));
        for (String code : codes) {
            if (!templates.containsKey(code)) {
                throw new BusinessException("资源目录缺少物品：" + code);
            }
        }
        return templates;
    }

    private Map<String, PlayerItem> loadOwnedItems(Long playerId, List<ItemQuantity> requirements, Map<String, ItemTemplate> itemByCode) {
        Map<String, PlayerItem> ownedByCode = new HashMap<>();
        for (ItemQuantity requirement : requirements) {
            ItemTemplate template = itemByCode.get(requirement.code());
            PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                    .eq(PlayerItem::getPlayerId, playerId)
                    .eq(PlayerItem::getItemTemplateId, template.getId())
                    .gt(PlayerItem::getQuantity, 0)
                    .last("LIMIT 1"));
            if (owned != null) {
                ownedByCode.put(requirement.code(), owned);
            }
        }
        return ownedByCode;
    }

    private void recordCraftSession(Long playerId, RecipeTemplate recipe, List<ItemQuantity> requirements, List<ItemQuantity> outputs, long professionExp) {
        CraftSession session = new CraftSession();
        LocalDateTime now = LocalDateTime.now();
        session.setId(IdWorker.getId());
        session.setPlayerId(playerId);
        session.setRecipeCode(recipe.getCode());
        session.setStatus("SUCCESS");
        session.setInputSnapshotJson(toJson(requirements));
        session.setResultJson(toJson(Map.of("items", outputs, "professionExp", professionExp)));
        session.setStartedAt(now);
        session.setFinishedAt(now);
        craftSessionMapper.insert(session);
    }

    private void notifyPlayer(Long playerId) {
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
    }

    private List<String> craftMessages(RecipeTemplate recipe, List<ItemQuantity> outputs, long professionExp, Map<String, ItemTemplate> itemByCode) {
        String outputText = outputs.stream()
                .map(item -> {
                    ItemTemplate template = itemByCode.get(item.code());
                    return (template == null ? item.code() : template.getName()) + " x" + item.quantity();
                })
                .collect(Collectors.joining("、"));
        String expText = professionExp > 0 ? "，副业经验 +" + professionExp : "";
        return List.of(recipe.getName() + "成功：获得 " + outputText + expText);
    }

    private List<ItemQuantity> parseItemArray(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isArray()) {
                return List.of();
            }
            List<ItemQuantity> items = new ArrayList<>();
            for (JsonNode node : root) {
                String code = node.path("code").asText("");
                int quantity = node.path("quantity").asInt(0);
                if (!code.isBlank() && quantity > 0) {
                    items.add(new ItemQuantity(code, quantity));
                }
            }
            return items;
        } catch (Exception exception) {
            throw new BusinessException("配方材料配置错误");
        }
    }

    private List<ItemQuantity> parseOutputItems(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode itemsNode = root.path("items");
            if (!itemsNode.isArray()) {
                return List.of();
            }
            List<ItemQuantity> items = new ArrayList<>();
            for (JsonNode node : itemsNode) {
                String code = node.path("code").asText("");
                int quantity = node.path("quantity").asInt(0);
                if (!code.isBlank() && quantity > 0) {
                    items.add(new ItemQuantity(code, quantity));
                }
            }
            return items;
        } catch (Exception exception) {
            throw new BusinessException("配方产物配置错误");
        }
    }

    private long professionExp(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            return Math.max(0L, root.path("professionExp").asLong(0L));
        } catch (Exception exception) {
            throw new BusinessException("配方经验配置错误");
        }
    }

    private List<String> parseTags(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isArray()) {
                return List.of();
            }
            List<String> tags = new ArrayList<>();
            for (JsonNode node : root) {
                String value = node.asText("");
                if (!value.isBlank()) {
                    tags.add(value);
                }
            }
            return tags;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private Integer successRate(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            return Math.max(0, Math.min(100, root.path("base").asInt(100)));
        } catch (Exception exception) {
            return 100;
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new BusinessException("炼制记录写入失败");
        }
    }

    private record ItemQuantity(String code, int quantity) {
    }
}
