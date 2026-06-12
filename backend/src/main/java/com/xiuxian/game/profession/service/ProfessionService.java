package com.xiuxian.game.profession.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.InventoryItemResponse;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.InventoryService;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.player.service.SpiritRootProfile;
import com.xiuxian.game.sky.service.SkyPhenomenonEffect;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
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
import com.xiuxian.game.profession.mapper.RecipeInputMapper;
import com.xiuxian.game.profession.mapper.RecipeOutputMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfessionService {
    private static final String PROFESSION_UNLOCK_TEXT = "筑基 1 层后可选择";

    private final ProfessionTemplateMapper professionTemplateMapper;
    private final PlayerProfessionMapper playerProfessionMapper;
    private final RecipeTemplateMapper recipeTemplateMapper;
    private final RecipeInputMapper recipeInputMapper;
    private final RecipeOutputMapper recipeOutputMapper;
    private final CraftSessionMapper craftSessionMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final PlayerService playerService;
    private final InventoryService inventoryService;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final ObjectMapper objectMapper;
    private final GoalService goalService;
    private final RealtimeEventService realtimeEventService;
    private final GameConfigService gameConfigService;
    private final SkyPhenomenonService skyPhenomenonService;

    public ProfessionService(
            ProfessionTemplateMapper professionTemplateMapper,
            PlayerProfessionMapper playerProfessionMapper,
            RecipeTemplateMapper recipeTemplateMapper,
            RecipeInputMapper recipeInputMapper,
            RecipeOutputMapper recipeOutputMapper,
            CraftSessionMapper craftSessionMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            ItemCatalogSourceService itemCatalogSourceService,
            ObjectMapper objectMapper,
            GoalService goalService,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService
    ) {
        this(professionTemplateMapper, playerProfessionMapper, recipeTemplateMapper, recipeInputMapper, recipeOutputMapper,
                craftSessionMapper, itemTemplateMapper, playerItemMapper, playerService, inventoryService,
                itemCatalogSourceService, objectMapper, goalService, realtimeEventService, gameConfigService, null);
    }

    @Autowired
    public ProfessionService(
            ProfessionTemplateMapper professionTemplateMapper,
            PlayerProfessionMapper playerProfessionMapper,
            RecipeTemplateMapper recipeTemplateMapper,
            RecipeInputMapper recipeInputMapper,
            RecipeOutputMapper recipeOutputMapper,
            CraftSessionMapper craftSessionMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            PlayerService playerService,
            InventoryService inventoryService,
            ItemCatalogSourceService itemCatalogSourceService,
            ObjectMapper objectMapper,
            GoalService goalService,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService,
            SkyPhenomenonService skyPhenomenonService
    ) {
        this.professionTemplateMapper = professionTemplateMapper;
        this.playerProfessionMapper = playerProfessionMapper;
        this.recipeTemplateMapper = recipeTemplateMapper;
        this.recipeInputMapper = recipeInputMapper;
        this.recipeOutputMapper = recipeOutputMapper;
        this.craftSessionMapper = craftSessionMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.playerService = playerService;
        this.inventoryService = inventoryService;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.objectMapper = objectMapper;
        this.goalService = goalService;
        this.realtimeEventService = realtimeEventService;
        this.gameConfigService = gameConfigService;
        this.skyPhenomenonService = skyPhenomenonService;
    }

    public ProfessionOverviewResponse overview(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<ProfessionTemplate> templates = professionTemplateMapper.selectList(new LambdaQueryWrapper<ProfessionTemplate>()
                .eq(ProfessionTemplate::getEnabled, 1)
                .orderByAsc(ProfessionTemplate::getId));
        Map<String, ProfessionTemplate> templateByCode = templates.stream()
                .collect(Collectors.toMap(ProfessionTemplate::getCode, Function.identity()));
        Map<String, PlayerProfession> playerProfessionByCode = playerProfessionMapper.selectList(new LambdaQueryWrapper<PlayerProfession>()
                        .eq(PlayerProfession::getPlayerId, playerId))
                .stream()
                .collect(Collectors.toMap(PlayerProfession::getProfessionCode, Function.identity(), (left, right) -> left));
        PlayerProfession selectedProfession = selectedProfession(playerId);
        String selectedProfessionCode = selectedProfession == null ? "" : selectedProfession.getProfessionCode();
        boolean canSelectProfession = canSelectProfession(player);
        List<PlayerItem> playerItems = playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .gt(PlayerItem::getQuantity, 0));
        Map<Long, Integer> ownedByTemplateId = playerItems.stream()
                .collect(Collectors.toMap(PlayerItem::getItemTemplateId, PlayerItem::getQuantity, Integer::sum));
        Map<String, ItemTemplate> itemByCode = itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .eq(ItemTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(ItemTemplate::getCode, Function.identity(), (left, right) -> left));
        List<RecipeTemplate> recipeTemplates = recipeTemplateMapper.selectList(new LambdaQueryWrapper<RecipeTemplate>()
                .eq(RecipeTemplate::getEnabled, 1)
                .orderByAsc(RecipeTemplate::getProfessionCode)
                .orderByAsc(RecipeTemplate::getId));
        Map<Long, String> materialCodeByTemplateId = recipeMaterialCodeByTemplateId(recipeTemplates, templateByCode, itemByCode);
        Map<String, List<ItemCatalogSourceResponse>> loadedSourcesByItemCode = itemCatalogSourceService.sourcesByItemCode(
                materialCodeByTemplateId,
                materialCodeByTemplateId.values()
        );
        Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode = loadedSourcesByItemCode == null
                ? Map.of()
                : loadedSourcesByItemCode;

        List<ProfessionResponse> professions = templates.stream()
                .map(template -> toProfessionResponse(template, playerProfessionByCode.get(template.getCode()), selectedProfessionCode, canSelectProfession))
                .toList();
        List<RecipeResponse> recipes = recipeTemplates.stream()
                .filter(recipe -> templateByCode.containsKey(recipe.getProfessionCode()))
                .map(recipe -> toRecipeResponse(
                        recipe,
                        templateByCode.get(recipe.getProfessionCode()),
                        playerProfessionByCode.get(recipe.getProfessionCode()),
                        selectedProfessionCode,
                        itemByCode,
                        ownedByTemplateId,
                        sourcesByItemCode
                ))
                .toList();
        return new ProfessionOverviewResponse(professions, recipes);
    }

    private Map<Long, String> recipeMaterialCodeByTemplateId(
            List<RecipeTemplate> recipes,
            Map<String, ProfessionTemplate> templateByCode,
            Map<String, ItemTemplate> itemByCode
    ) {
        Map<Long, String> codeByTemplateId = new LinkedHashMap<>();
        for (RecipeTemplate recipe : recipes) {
            if (!templateByCode.containsKey(recipe.getProfessionCode())) {
                continue;
            }
            for (ItemQuantity material : parseItemArray(recipe)) {
                ItemTemplate template = itemByCode.get(material.code());
                if (template != null && template.getId() != null && template.getCode() != null) {
                    codeByTemplateId.putIfAbsent(template.getId(), template.getCode());
                }
            }
        }
        return codeByTemplateId;
    }

    @Transactional
    public ProfessionOverviewResponse select(Long playerId, String professionCode) {
        if (professionCode == null || professionCode.isBlank()) {
            throw new BusinessException("请选择副业");
        }
        Player player = playerService.lockPlayerForUpdate(playerId);
        if (!canSelectProfession(player)) {
            throw new BusinessException("筑基 1 层后才能选择副业");
        }
        ProfessionTemplate profession = professionTemplateMapper.selectOne(new LambdaQueryWrapper<ProfessionTemplate>()
                .eq(ProfessionTemplate::getCode, professionCode)
                .eq(ProfessionTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (profession == null) {
            throw new BusinessException("副业不存在或尚未开放");
        }
        PlayerProfession selected = selectedProfession(playerId);
        if (selected != null) {
            if (professionCode.equals(selected.getProfessionCode())) {
                return overview(playerId);
            }
            throw new BusinessException("已选择副业，不能更改");
        }
        playerProfessionMapper.upsertSelected(IdWorker.getId(), playerId, professionCode);
        notifyPlayer(playerId);
        return overview(playerId);
    }

    @Transactional
    public CraftResponse craft(Long playerId, String recipeCode) {
        if (recipeCode == null || recipeCode.isBlank()) {
            throw new BusinessException("请选择要炼制的配方");
        }
        Player player = playerService.lockPlayerForUpdate(playerId);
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
        PlayerProfession selected = selectedProfession(playerId);
        if (selected == null) {
            throw new BusinessException("请先选择副业");
        }
        if (!recipe.getProfessionCode().equals(selected.getProfessionCode())) {
            throw new BusinessException("只能完成已选择的副业");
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

        List<ItemQuantity> requirements = parseItemArray(recipe);
        List<ItemQuantity> outputs = parseOutputItems(recipe);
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
        int skyOutputBonus = craftOutputBonus(recipe.getProfessionCode());
        for (ItemQuantity output : outputs) {
            ItemTemplate template = itemByCode.get(output.code());
            playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), output.quantity() + skyOutputBonus, "BOUND");
        }
        long baseProfessionExp = professionExp(recipe);
        long rootProfessionExp = spiritRootProfessionExpBonus(player, baseProfessionExp);
        long professionExp = baseProfessionExp + rootProfessionExp;
        ProfessionLevelResult levelResult = ProfessionLevelResult.noChange(level, normalizeExp(playerProfession == null ? null : playerProfession.getExp()));
        if (professionExp > 0) {
            levelResult = applyProfessionExpAndLevel(playerId, recipe.getProfessionCode(), level, normalizeExp(playerProfession == null ? null : playerProfession.getExp()), professionExp);
        }
        List<ItemQuantity> actualOutputs = skyOutputBonus <= 0 ? outputs : outputs.stream()
                .map(output -> new ItemQuantity(output.code(), output.quantity() + skyOutputBonus))
                .toList();
        recordCraftSession(playerId, recipe, requirements, actualOutputs, professionExp);
        goalService.recordAction(playerId, "PROFESSION_CRAFT", 1, JsonText.of("recipeCode", recipe.getCode()));
        notifyPlayer(playerId);

        List<String> messages = craftMessages(recipe, actualOutputs, baseProfessionExp, rootProfessionExp, itemByCode, profession.getName(), levelResult);
        if (skyOutputBonus > 0) {
            messages.add("天象灵潮助炉：每种产物额外 +" + skyOutputBonus);
        }
        List<InventoryItemResponse> inventory = inventoryService.list(playerId);
        return new CraftResponse(overview(playerId), inventory, messages);
    }

    private ProfessionResponse toProfessionResponse(ProfessionTemplate template, PlayerProfession progress, String selectedProfessionCode, boolean canSelectProfession) {
        boolean selected = template.getCode().equals(selectedProfessionCode);
        boolean anySelected = selectedProfessionCode != null && !selectedProfessionCode.isBlank();
        String lockedReason = "";
        if (!canSelectProfession) {
            lockedReason = PROFESSION_UNLOCK_TEXT;
        } else if (anySelected && !selected) {
            lockedReason = "已选择其他副业";
        }
        int level = normalizeLevel(progress == null ? null : progress.getLevel());
        long exp = normalizeExp(progress == null ? null : progress.getExp());
        int maxLevel = professionMaxLevel();
        long nextLevelExp = level >= maxLevel ? 0L : professionNextLevelExp(level);
        int progressPercent = level >= maxLevel || nextLevelExp <= 0
                ? 100
                : (int) Math.max(0, Math.min(100, exp * 100 / nextLevelExp));
        return new ProfessionResponse(
                template.getCode(),
                template.getName(),
                template.getDescription(),
                level,
                exp,
                Integer.valueOf(1).equals(template.getEnabled()),
                selected,
                canSelectProfession && !anySelected,
                lockedReason,
                maxLevel,
                exp,
                nextLevelExp,
                progressPercent
        );
    }

    private RecipeResponse toRecipeResponse(
            RecipeTemplate recipe,
            ProfessionTemplate profession,
            PlayerProfession playerProfession,
            String selectedProfessionCode,
            Map<String, ItemTemplate> itemByCode,
            Map<Long, Integer> ownedByTemplateId,
            Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode
    ) {
        int level = playerProfession == null || playerProfession.getLevel() == null ? 1 : playerProfession.getLevel();
        boolean professionSelected = recipe.getProfessionCode().equals(selectedProfessionCode);
        boolean unlocked = professionSelected && level >= recipe.getMinLevel();
        List<RecipeMaterialResponse> requirements = parseItemArray(recipe).stream()
                .map(item -> toRequirement(item, itemByCode.get(item.code()), ownedByTemplateId, sourcesByItemCode))
                .toList();
        List<RecipeOutputResponse> outputs = parseOutputItems(recipe).stream()
                .map(item -> toOutput(item, itemByCode.get(item.code())))
                .toList();
        boolean hasMaterials = requirements.stream().allMatch(RecipeMaterialResponse::sufficient);
        String disabledReason = disabledReason(professionSelected, unlocked, hasMaterials, recipe.getMinLevel());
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

    private RecipeMaterialResponse toRequirement(
            ItemQuantity item,
            ItemTemplate template,
            Map<Long, Integer> ownedByTemplateId,
            Map<String, List<ItemCatalogSourceResponse>> sourcesByItemCode
    ) {
        int owned = template == null ? 0 : ownedByTemplateId.getOrDefault(template.getId(), 0);
        return new RecipeMaterialResponse(
                item.code(),
                template == null ? item.code() : template.getName(),
                template == null ? "UNKNOWN" : template.getItemType(),
                template == null ? "COMMON" : template.getRarity(),
                item.quantity(),
                owned,
                owned >= item.quantity(),
                template == null ? List.of() : sourcesByItemCode.getOrDefault(template.getCode(), List.of())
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

    private String disabledReason(boolean professionSelected, boolean unlocked, boolean hasMaterials, int minLevel) {
        if (!professionSelected) {
            return "只能完成已选择的副业";
        }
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

    private PlayerProfession selectedProfession(Long playerId) {
        return playerProfessionMapper.selectOne(new LambdaQueryWrapper<PlayerProfession>()
                .eq(PlayerProfession::getPlayerId, playerId)
                .eq(PlayerProfession::getSelected, 1)
                .last("LIMIT 1"));
    }

    private boolean canSelectProfession(Player player) {
        int realmIndex = playerService.realmIndex(player.getRealm());
        return realmIndex > playerService.realmIndex("QI_REFINING");
    }

    private void validateRecipeItems(List<ItemQuantity> requirements, List<ItemQuantity> outputs) {
        if (requirements.isEmpty()) {
            throw new BusinessException("配方材料配置为空");
        }
        if (outputs.isEmpty()) {
            throw new BusinessException("配方产物配置为空");
        }
        validatePositiveQuantities(requirements, "配方材料");
        validatePositiveQuantities(outputs, "配方产物");
    }

    private void validatePositiveQuantities(List<ItemQuantity> items, String label) {
        for (ItemQuantity item : items) {
            String code = item.code() == null || item.code().isBlank() ? "UNKNOWN" : item.code();
            if (item.quantity() <= 0) {
                throw new BusinessException(label + "数量必须为正数：" + code);
            }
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
        realtimeEventService.sendToPlayer(playerId,
                RealtimeEventService.INVENTORY_UPDATED,
                RealtimeEventService.GOALS_UPDATED);
    }

    private ProfessionLevelResult applyProfessionExpAndLevel(Long playerId, String professionCode, int previousLevel, long previousExp, long gainedExp) {
        playerProfessionMapper.addExp(playerId, professionCode, gainedExp);
        PlayerProfession refreshed = playerProfessionMapper.selectOne(new LambdaQueryWrapper<PlayerProfession>()
                .eq(PlayerProfession::getPlayerId, playerId)
                .eq(PlayerProfession::getProfessionCode, professionCode)
                .last("LIMIT 1"));
        int level = normalizeLevel(refreshed == null ? previousLevel : refreshed.getLevel());
        long exp = normalizeExp(refreshed == null ? previousExp + gainedExp : refreshed.getExp());
        int maxLevel = professionMaxLevel();
        boolean leveled = false;
        while (level < maxLevel) {
            long required = professionNextLevelExp(level);
            if (exp < required) {
                break;
            }
            exp -= required;
            level += 1;
            leveled = true;
        }
        if (level >= maxLevel) {
            level = maxLevel;
        }
        if (leveled) {
            playerProfessionMapper.updateProgress(playerId, professionCode, level, exp);
        }
        return new ProfessionLevelResult(previousLevel, level, exp, leveled);
    }

    private int professionMaxLevel() {
        return gameConfigService.requiredPositiveInt("profession.max_level");
    }

    private long professionNextLevelExp(int currentLevel) {
        long base = gameConfigService.requiredLong("profession.level_exp_base");
        if (base <= 0) {
            throw new BusinessException("副业升级经验配置非法");
        }
        long level = Math.max(1L, currentLevel);
        return base * level * level;
    }

    private int normalizeLevel(Integer level) {
        return Math.max(1, level == null ? 1 : level);
    }

    private long normalizeExp(Long exp) {
        return Math.max(0L, exp == null ? 0L : exp);
    }

    private List<String> craftMessages(
            RecipeTemplate recipe,
            List<ItemQuantity> outputs,
            long baseProfessionExp,
            long rootProfessionExp,
            Map<String, ItemTemplate> itemByCode,
            String professionName,
            ProfessionLevelResult levelResult
    ) {
        String outputText = outputs.stream()
                .map(item -> {
                    ItemTemplate template = itemByCode.get(item.code());
                    return (template == null ? item.code() : template.getName()) + " x" + item.quantity();
                })
                .collect(Collectors.joining("、"));
        long professionExp = baseProfessionExp + rootProfessionExp;
        String expText = professionExp > 0 ? "，副业经验 +" + professionExp : "";
        String rootText = rootProfessionExp > 0 ? "（灵根亲和 +" + rootProfessionExp + "）" : "";
        List<String> messages = new ArrayList<>();
        messages.add(recipe.getName() + "成功：获得 " + outputText + expText + rootText);
        if (levelResult.leveled()) {
            messages.add(professionName + "提升至 Lv." + levelResult.currentLevel());
        }
        return messages;
    }

    private long spiritRootProfessionExpBonus(Player player, long baseProfessionExp) {
        if (baseProfessionExp <= 0) {
            return 0L;
        }
        if (player == null || player.getSpiritRoot() == null || player.getSpiritRoot().isBlank()) {
            return 0L;
        }
        SpiritRootProfile root = SpiritRootProfile.of(player == null ? null : player.getSpiritRoot());
        int bonusPercent = Math.max(0, root.professionBonusPercent());
        if (bonusPercent <= 0) {
            return 0L;
        }
        return Math.max(1L, Math.round(baseProfessionExp * bonusPercent / 100.0));
    }

    private List<ItemQuantity> parseItemArray(RecipeTemplate recipe) {
        return recipeInputMapper.selectInputsByRecipe(recipe.getId()).stream()
                .map(row -> new ItemQuantity(row.code(), row.quantity()))
                .toList();
    }

    private List<ItemQuantity> parseOutputItems(RecipeTemplate recipe) {
        return recipeOutputMapper.selectOutputsByRecipe(recipe.getId()).stream()
                .map(row -> new ItemQuantity(row.code(), row.quantity()))
                .toList();
    }

    private long professionExp(RecipeTemplate recipe) {
        return Math.max(0L, recipe.getProfessionExp() == null ? 0L : recipe.getProfessionExp());
    }

    private int craftOutputBonus(String professionCode) {
        if (skyPhenomenonService == null) {
            return 0;
        }
        int bonus = 0;
        for (SkyPhenomenonEffect effect : skyPhenomenonService.activeEffects("CRAFT_OUTPUT_BONUS")) {
            if (effect.professionCode() == null || effect.professionCode().isBlank()
                    || effect.professionCode().equalsIgnoreCase(professionCode)) {
                bonus += effect.extraCount() == null ? 0 : Math.max(0, effect.extraCount());
            }
        }
        return Math.min(1, bonus);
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

    private record ProfessionLevelResult(int previousLevel, int currentLevel, long currentExp, boolean leveled) {
        static ProfessionLevelResult noChange(int level, long exp) {
            return new ProfessionLevelResult(level, level, exp, false);
        }
    }
}
