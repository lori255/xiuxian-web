package com.xiuxian.game.spiritroot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.mapper.BattleRoomStateMapper;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.SpiritRootEffectResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.player.service.SpiritRootProfile;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.spiritroot.dto.SpiritRootChangeResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootHistoryResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootOptionResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootOptionsResponse;
import com.xiuxian.game.spiritroot.dto.SpiritRootRequirementResponse;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeRecord;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeConfig;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeMaterial;
import com.xiuxian.game.spiritroot.mapper.SpiritRootChangeConfigMapper;
import com.xiuxian.game.spiritroot.mapper.SpiritRootChangeMaterialMapper;
import com.xiuxian.game.spiritroot.mapper.SpiritRootChangeRecordMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpiritRootChangeService {
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final SpiritRootChangeConfigMapper configMapper;
    private final SpiritRootChangeMaterialMapper materialMapper;
    private final SpiritRootChangeRecordMapper recordMapper;
    private final ObjectMapper objectMapper;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;
    private final GoalService goalService;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final BattleRoomStateMapper battleRoomStateMapper;
    private final com.xiuxian.game.realm.service.RealmService realmService;

    public SpiritRootChangeService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            SpiritRootChangeConfigMapper configMapper,
            SpiritRootChangeMaterialMapper materialMapper,
            SpiritRootChangeRecordMapper recordMapper,
            ObjectMapper objectMapper,
            RankingService rankingService,
            RealtimeEventService realtimeEventService,
            GoalService goalService,
            ItemCatalogSourceService itemCatalogSourceService,
            BattleRoomStateMapper battleRoomStateMapper,
            com.xiuxian.game.realm.service.RealmService realmService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.configMapper = configMapper;
        this.materialMapper = materialMapper;
        this.recordMapper = recordMapper;
        this.objectMapper = objectMapper;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
        this.goalService = goalService;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.battleRoomStateMapper = battleRoomStateMapper;
        this.realmService = realmService;
    }

    public SpiritRootOptionsResponse options(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<ChangeConfig> configs = configs();
        Map<String, ItemTemplate> templates = materialTemplates(configs);
        Map<Long, Integer> owned = ownedQuantities(playerId, templates.values().stream().map(ItemTemplate::getId).toList());
        SpiritRootChangeRecord latest = recordMapper.latestSuccess(playerId);
        List<SpiritRootOptionResponse> options = configs.stream()
                .map(config -> toOption(player, config, templates, owned, latest))
                .toList();
        SpiritRootProfile current = SpiritRootProfile.of(player.getSpiritRoot());
        return new SpiritRootOptionsResponse(current.code(), current.name(), options);
    }

    public List<SpiritRootHistoryResponse> history(Long playerId) {
        playerService.requirePlayer(playerId);
        return recordMapper.selectList(new LambdaQueryWrapper<SpiritRootChangeRecord>()
                        .eq(SpiritRootChangeRecord::getPlayerId, playerId)
                        .orderByDesc(SpiritRootChangeRecord::getCreatedAt))
                .stream()
                .map(record -> new SpiritRootHistoryResponse(
                        String.valueOf(record.getId()),
                        record.getFromRoot(),
                        playerService.spiritRootName(record.getFromRoot()),
                        record.getToRoot(),
                        playerService.spiritRootName(record.getToRoot()),
                        record.getCostJson(),
                        record.getStatus(),
                        record.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public SpiritRootChangeResponse change(Long playerId, String targetRoot) {
        ChangeConfig config = config(targetRoot);
        Player player = playerService.lockPlayerForUpdate(playerId);
        if (playerService.isInCultivation(player)) {
            throw new BusinessException("闭关中不能重塑灵根");
        }
        if (playerService.isResting(player)) {
            throw new BusinessException("打坐中不能重塑灵根");
        }
        if (battleRoomStateMapper.selectActiveByPlayer(playerId) != null) {
            throw new BusinessException("战斗中不能重塑灵根");
        }
        SpiritRootProfile fromRoot = SpiritRootProfile.of(player.getSpiritRoot());
        SpiritRootProfile toRoot = SpiritRootProfile.of(config.targetRoot());
        if (fromRoot.code().equals(toRoot.code())) {
            throw new BusinessException("当前已是" + toRoot.name());
        }
        SpiritRootChangeRecord latest = recordMapper.latestSuccess(playerId);
        LocalDateTime readyAt = cooldownReadyAt(latest, config);
        if (readyAt != null && readyAt.isAfter(LocalDateTime.now())) {
            throw new BusinessException("灵根重塑冷却中，需等到 " + readyAt);
        }
        if (!realmSufficient(player, config)) {
            throw new BusinessException("境界不足，需要" + realmName(config.minRealm()) + " " + config.minRealmLevel() + " 层");
        }
        if (player.getSpiritStone() == null || player.getSpiritStone() < config.spiritStoneCost()) {
            throw new BusinessException("灵石不足：" + (player.getSpiritStone() == null ? 0 : player.getSpiritStone()) + "/" + config.spiritStoneCost());
        }

        Map<String, ItemTemplate> templates = materialTemplates(List.of(config));
        Map<String, PlayerItem> ownedItems = ownedItems(playerId, templates);
        for (MaterialCost material : config.materials()) {
            ItemTemplate template = templates.get(material.code());
            PlayerItem owned = ownedItems.get(material.code());
            int ownedQuantity = owned == null || owned.getQuantity() == null ? 0 : owned.getQuantity();
            if (template == null || ownedQuantity < material.quantity()) {
                String name = template == null ? material.code() : template.getName();
                throw new BusinessException(name + "不足：" + ownedQuantity + "/" + material.quantity());
            }
        }

        for (MaterialCost material : config.materials()) {
            PlayerItem owned = ownedItems.get(material.code());
            int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, material.quantity());
            if (decremented != 1) {
                throw new BusinessException(templates.get(material.code()).getName() + "数量不足");
            }
        }
        if (config.spiritStoneCost() > 0 && playerMapper.spendSpiritStone(playerId, config.spiritStoneCost()) != 1) {
            throw new BusinessException("灵石不足，无法重塑灵根");
        }
        if (playerMapper.changeSpiritRoot(playerId, fromRoot.code(), toRoot.code()) != 1) {
            throw new BusinessException("角色状态已变化，请重试");
        }
        Player changedPlayer = new Player();
        changedPlayer.setId(playerId);
        changedPlayer.setSpiritRoot(toRoot.code());
        List<String> unequippedSkills = playerService.unequipIncompatibleSkills(playerId, changedPlayer);
        recordSuccess(playerId, fromRoot.code(), toRoot.code(), config, templates);
        goalService.recordAction(playerId, "SPIRIT_ROOT_CHANGE", 1,
                JsonText.of("fromRoot", fromRoot.code(), "toRoot", toRoot.code()));
        rankingService.evictAll();
        realtimeEventService.sendPlayerInventoryChanged(
                playerId,
                RealtimeEventService.RANKING_UPDATED
        );

        PlayerProfileResponse profile = playerService.profile(playerId);
        return new SpiritRootChangeResponse(
                fromRoot.code(),
                fromRoot.name(),
                toRoot.code(),
                toRoot.name(),
                changeMessage(toRoot.name(), unequippedSkills),
                consumedMessages(config, templates),
                profile
        );
    }

    private String changeMessage(String toRootName, List<String> unequippedSkills) {
        String base = "灵根已重塑为" + toRootName;
        if (unequippedSkills == null || unequippedSkills.isEmpty()) {
            return base;
        }
        return base + "；" + unequippedSkills.size() + " 门功法因灵根不合已卸下：" + String.join("、", unequippedSkills);
    }

    private SpiritRootOptionResponse toOption(
            Player player,
            ChangeConfig config,
            Map<String, ItemTemplate> templates,
            Map<Long, Integer> owned,
            SpiritRootChangeRecord latest
    ) {
        List<SpiritRootRequirementResponse> requirements = config.materials().stream()
                .map(material -> toRequirement(material, templates.get(material.code()), owned))
                .toList();
        boolean sameRoot = SpiritRootProfile.of(player.getSpiritRoot()).code().equals(config.targetRoot());
        boolean realmSufficient = realmSufficient(player, config);
        LocalDateTime readyAt = cooldownReadyAt(latest, config);
        boolean cooldownReady = readyAt == null || !readyAt.isAfter(LocalDateTime.now());
        boolean materialsReady = requirements.stream().allMatch(SpiritRootRequirementResponse::sufficient);
        boolean stoneReady = player.getSpiritStone() != null && player.getSpiritStone() >= config.spiritStoneCost();
        String disabledReason = disabledReason(sameRoot, realmSufficient, cooldownReady, materialsReady, stoneReady, config);
        return new SpiritRootOptionResponse(
                config.targetRoot(),
                SpiritRootProfile.of(config.targetRoot()).name(),
                effectPreview(player, config.targetRoot()),
                config.minRealm(),
                config.minRealmLevel(),
                config.spiritStoneCost(),
                config.cooldownHours(),
                readyAt,
                realmSufficient,
                cooldownReady,
                disabledReason.isBlank(),
                disabledReason,
                requirements
        );
    }

    private SpiritRootRequirementResponse toRequirement(MaterialCost material, ItemTemplate template, Map<Long, Integer> owned) {
        int ownedQuantity = template == null ? 0 : owned.getOrDefault(template.getId(), 0);
        return new SpiritRootRequirementResponse(
                material.code(),
                template == null ? material.code() : template.getName(),
                template == null ? "" : String.valueOf(template.getId()),
                material.quantity(),
                ownedQuantity,
                ownedQuantity >= material.quantity(),
                template == null ? java.util.List.of() : itemCatalogSourceService.sourcesForCode(template.getCode())
        );
    }

    private SpiritRootEffectResponse effectPreview(Player player, String targetRoot) {
        Player preview = new Player();
        preview.setSpiritRoot(targetRoot);
        preview.setRealm(player.getRealm());
        preview.setRealmLevel(player.getRealmLevel());
        return playerService.spiritRootEffectResponse(preview);
    }

    private String disabledReason(boolean sameRoot, boolean realmSufficient, boolean cooldownReady, boolean materialsReady, boolean stoneReady, ChangeConfig config) {
        if (sameRoot) {
            return "当前灵根相同";
        }
        if (!realmSufficient) {
            return "需要" + realmName(config.minRealm()) + " " + config.minRealmLevel() + " 层";
        }
        if (!cooldownReady) {
            return "重塑冷却中";
        }
        if (!materialsReady) {
            return "材料不足";
        }
        if (!stoneReady) {
            return "灵石不足";
        }
        return "";
    }

    private boolean realmSufficient(Player player, ChangeConfig config) {
        int playerRealmIndex = playerService.realmIndex(player.getRealm());
        int requiredRealmIndex = playerService.realmIndex(config.minRealm());
        if (playerRealmIndex != requiredRealmIndex) {
            return playerRealmIndex > requiredRealmIndex;
        }
        return Math.max(1, player.getRealmLevel() == null ? 1 : player.getRealmLevel()) >= config.minRealmLevel();
    }

    private LocalDateTime cooldownReadyAt(SpiritRootChangeRecord latest, ChangeConfig config) {
        if (latest == null || latest.getCreatedAt() == null) {
            return null;
        }
        return latest.getCreatedAt().plusHours(config.cooldownHours());
    }

    private ChangeConfig config(String targetRoot) {
        String normalized = targetRoot == null ? "" : targetRoot.trim().toUpperCase();
        return configs().stream()
                .filter(config -> config.targetRoot().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new BusinessException("该灵根暂不支持重塑"));
    }

    private List<ChangeConfig> configs() {
        List<SpiritRootChangeConfig> rows = configMapper.selectEnabledConfigs();
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        List<Long> configIds = rows.stream()
                .map(SpiritRootChangeConfig::getId)
                .filter(ignored -> ignored != null)
                .toList();
        List<SpiritRootChangeMaterial> materialRows = configIds.isEmpty() ? List.of() : materialMapper.selectEnabledByConfigIds(configIds);
        Map<Long, List<SpiritRootChangeMaterial>> materialsByConfigId = (materialRows == null ? List.<SpiritRootChangeMaterial>of() : materialRows)
                .stream()
                .collect(Collectors.groupingBy(SpiritRootChangeMaterial::getChangeConfigId, LinkedHashMap::new, Collectors.toList()));
        return rows.stream()
                .map(row -> new ChangeConfig(
                        row.getTargetRoot(),
                        row.getMinRealm(),
                        Math.max(1, row.getMinRealmLevel() == null ? 1 : row.getMinRealmLevel()),
                        Math.max(0L, row.getSpiritStoneCost() == null ? 0L : row.getSpiritStoneCost()),
                        Math.max(0, row.getCooldownHours() == null ? 0 : row.getCooldownHours()),
                        materialsByConfigId.getOrDefault(row.getId(), List.of()).stream()
                                .map(material -> new MaterialCost(material.getItemCode(), Math.max(1, material.getQuantity() == null ? 1 : material.getQuantity())))
                                .toList()
                ))
                .toList();
    }

    private Map<String, ItemTemplate> materialTemplates(List<ChangeConfig> configs) {
        List<String> codes = configs.stream()
                .flatMap(config -> config.materials().stream())
                .map(MaterialCost::code)
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            return Map.of();
        }
        return itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .in(ItemTemplate::getCode, codes)
                        .eq(ItemTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(ItemTemplate::getCode, Function.identity(), (left, right) -> left));
    }

    private Map<Long, Integer> ownedQuantities(Long playerId, List<Long> itemTemplateIds) {
        if (itemTemplateIds == null || itemTemplateIds.isEmpty()) {
            return Map.of();
        }
        return playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .in(PlayerItem::getItemTemplateId, itemTemplateIds)
                        .gt(PlayerItem::getQuantity, 0))
                .stream()
                .collect(Collectors.toMap(PlayerItem::getItemTemplateId, PlayerItem::getQuantity, Integer::sum));
    }

    private Map<String, PlayerItem> ownedItems(Long playerId, Map<String, ItemTemplate> templates) {
        if (templates.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> codeByTemplateId = templates.values().stream()
                .collect(Collectors.toMap(ItemTemplate::getId, ItemTemplate::getCode, (left, right) -> left));
        return playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .in(PlayerItem::getItemTemplateId, codeByTemplateId.keySet())
                        .gt(PlayerItem::getQuantity, 0))
                .stream()
                .collect(Collectors.toMap(item -> codeByTemplateId.get(item.getItemTemplateId()), Function.identity(), (left, right) -> left));
    }

    private void recordSuccess(Long playerId, String fromRoot, String toRoot, ChangeConfig config, Map<String, ItemTemplate> templates) {
        SpiritRootChangeRecord record = new SpiritRootChangeRecord();
        record.setId(IdWorker.getId());
        record.setPlayerId(playerId);
        record.setFromRoot(fromRoot);
        record.setToRoot(toRoot);
        record.setCostJson(costJson(config, templates));
        record.setStatus("SUCCESS");
        recordMapper.insert(record);
    }

    private String costJson(ChangeConfig config, Map<String, ItemTemplate> templates) {
        try {
            List<Map<String, Object>> items = new ArrayList<>();
            for (MaterialCost material : config.materials()) {
                ItemTemplate template = templates.get(material.code());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("code", material.code());
                item.put("name", template == null ? material.code() : template.getName());
                item.put("quantity", material.quantity());
                items.add(item);
            }
            Map<String, Object> cost = new LinkedHashMap<>();
            cost.put("spiritStone", config.spiritStoneCost());
            cost.put("items", items);
            return objectMapper.writeValueAsString(cost);
        } catch (Exception exception) {
            throw new BusinessException("灵根重塑记录写入失败");
        }
    }

    private List<String> consumedMessages(ChangeConfig config, Map<String, ItemTemplate> templates) {
        List<String> messages = new ArrayList<>();
        if (config.spiritStoneCost() > 0) {
            messages.add("灵石 x" + config.spiritStoneCost());
        }
        for (MaterialCost material : config.materials().stream().sorted(Comparator.comparing(MaterialCost::code)).toList()) {
            ItemTemplate template = templates.get(material.code());
            messages.add((template == null ? material.code() : template.getName()) + " x" + material.quantity());
        }
        return messages;
    }

    private String realmName(String realm) {
        if (realm == null) {
            return "";
        }
        return realmService.getRealmName(realm);
    }

    private record ChangeConfig(String targetRoot, String minRealm, int minRealmLevel, long spiritStoneCost, int cooldownHours, List<MaterialCost> materials) {
    }

    private record MaterialCost(String code, int quantity) {
    }
}
