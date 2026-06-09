package com.xiuxian.game.sect.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sect.dto.CreateSectRequest;
import com.xiuxian.game.sect.dto.SectMemberResponse;
import com.xiuxian.game.sect.dto.SectOverviewResponse;
import com.xiuxian.game.sect.dto.SectResponse;
import com.xiuxian.game.sect.dto.SectShopBuyResponse;
import com.xiuxian.game.sect.dto.SectShopItemResponse;
import com.xiuxian.game.sect.dto.SectTaskCompleteResponse;
import com.xiuxian.game.sect.dto.SectTaskResponse;
import com.xiuxian.game.sect.entity.PlayerSectTask;
import com.xiuxian.game.sect.entity.Sect;
import com.xiuxian.game.sect.entity.SectMember;
import com.xiuxian.game.sect.entity.PlayerSectShopPurchase;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.PlayerSectShopPurchaseMapper;
import com.xiuxian.game.sect.mapper.PlayerSectTaskMapper;
import com.xiuxian.game.sect.mapper.SectMapper;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.time.temporal.TemporalAdjusters;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SectService {


    private final SectMapper sectMapper;
    private final SectMemberMapper sectMemberMapper;
    private final SectTaskTemplateMapper taskTemplateMapper;
    private final PlayerSectTaskMapper playerSectTaskMapper;
    private final PlayerSectShopPurchaseMapper playerSectShopPurchaseMapper;
    private final SectShopItemMapper shopItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final ItemPresentationService itemPresentationService;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final RewardService rewardService;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final ObjectMapper objectMapper;
    private final RealtimeEventService realtimeEventService;
    private final GameConfigService gameConfigService;

    public SectService(
            SectMapper sectMapper,
            SectMemberMapper sectMemberMapper,
            SectTaskTemplateMapper taskTemplateMapper,
            PlayerSectTaskMapper playerSectTaskMapper,
            PlayerSectShopPurchaseMapper playerSectShopPurchaseMapper,
            SectShopItemMapper shopItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            ItemCatalogSourceService itemCatalogSourceService,
            ItemPresentationService itemPresentationService,
            PlayerMapper playerMapper,
            PlayerService playerService,
            RewardService rewardService,
            GoalService goalService,
            RankingService rankingService,
            ObjectMapper objectMapper,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService
    ) {
        this.sectMapper = sectMapper;
        this.sectMemberMapper = sectMemberMapper;
        this.taskTemplateMapper = taskTemplateMapper;
        this.playerSectTaskMapper = playerSectTaskMapper;
        this.playerSectShopPurchaseMapper = playerSectShopPurchaseMapper;
        this.shopItemMapper = shopItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.itemPresentationService = itemPresentationService;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.rewardService = rewardService;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.objectMapper = objectMapper;
        this.realtimeEventService = realtimeEventService;
        this.gameConfigService = gameConfigService;
    }

    public List<SectResponse> list(Long playerId) {
        SectMember joined = currentMember(playerId);
        return sectMapper.selectList(new LambdaQueryWrapper<Sect>().orderByDesc(Sect::getFund).orderByAsc(Sect::getCreatedAt))
                .stream()
                .map(sect -> toSectResponse(sect, joined != null && joined.getSectId().equals(sect.getId())))
                .toList();
    }

    public SectOverviewResponse mine(Long playerId) {
        SectMember member = currentMember(playerId);
        if (member == null) {
            return new SectOverviewResponse(null, null, List.of(), dailySectTaskLimit());
        }
        Sect sect = requireSect(member.getSectId());
        return overview(sect, member);
    }

    @Transactional
    public SectOverviewResponse create(Long playerId, CreateSectRequest request) {
        playerService.requirePlayer(playerId);
        if (currentMember(playerId) != null) {
            throw new BusinessException("已加入宗门，不能重复创建");
        }
        String name = request == null ? "" : safeTrim(request.name());
        if (name.length() < 2 || name.length() > 16) {
            throw new BusinessException("宗门名称需为 2 到 16 字");
        }
        Sect sect = new Sect();
        sect.setId(IdWorker.getId());
        sect.setName(name);
        sect.setLevel(1);
        sect.setFund(0L);
        sect.setNotice(normalizeNotice(request == null ? null : request.notice()));
        sect.setOwnerPlayerId(playerId);
        sectMapper.insert(sect);
        SectMember member = new SectMember();
        member.setId(IdWorker.getId());
        member.setSectId(sect.getId());
        member.setPlayerId(playerId);
        member.setRole("OWNER");
        member.setContribution(0L);
        member.setJoinedAt(LocalDateTime.now());
        sectMemberMapper.insert(member);
        notifySectState(playerId);
        realtimeEventService.broadcast(RealtimeEventService.SECT_UPDATED, "sect", "created");
        return overview(sect, member);
    }

    private String normalizeNotice(String notice) {
        String normalized = safeTrim(notice);
        if (normalized.isBlank()) {
            return "同道互助，稳步修行。";
        }
        int maxNoticeLength = gameConfigService.requiredPositiveInt("sect.max_notice_length");
        if (normalized.length() > maxNoticeLength) {
            throw new BusinessException("宗门通告不能超过 " + maxNoticeLength + " 字");
        }
        return normalized;
    }

    @Transactional
    public SectOverviewResponse join(Long playerId, Long sectId) {
        playerService.requirePlayer(playerId);
        if (currentMember(playerId) != null) {
            throw new BusinessException("已加入宗门");
        }
        Sect sect = requireSect(sectId);
        SectMember member = new SectMember();
        member.setId(IdWorker.getId());
        member.setSectId(sectId);
        member.setPlayerId(playerId);
        member.setRole("MEMBER");
        member.setContribution(0L);
        member.setJoinedAt(LocalDateTime.now());
        sectMemberMapper.insert(member);
        notifySectState(playerId);
        realtimeEventService.broadcast(RealtimeEventService.SECT_UPDATED, "sect", "joined");
        return overview(sect, member);
    }

    @Transactional
    public SectOverviewResponse leave(Long playerId) {
        SectMember member = requireMember(playerId);
        if ("OWNER".equals(member.getRole())) {
            long memberCount = sectMemberMapper.selectCount(new LambdaQueryWrapper<SectMember>().eq(SectMember::getSectId, member.getSectId()));
            if (memberCount > 1) {
                throw new BusinessException("宗主需先移交宗门后才能退出");
            }
        }
        sectMemberMapper.deleteById(member.getId());
        notifySectState(playerId);
        realtimeEventService.broadcast(RealtimeEventService.SECT_UPDATED, "sect", "left");
        return new SectOverviewResponse(null, null, List.of(), dailySectTaskLimit());
    }

    public List<SectTaskResponse> tasks(Long playerId) {
        requireMember(playerId);
        List<SectTaskTemplate> templates = taskTemplateMapper.selectList(new LambdaQueryWrapper<SectTaskTemplate>()
                        .eq(SectTaskTemplate::getEnabled, 1)
                        .orderByAsc(SectTaskTemplate::getId));
        Set<String> completedCodes = completedTaskCodes(playerId, LocalDate.now());
        return templates.stream()
                .map(task -> toTaskResponse(task, completedCodes.contains(task.getCode())))
                .toList();
    }

    @Transactional
    public SectTaskCompleteResponse completeTask(Long playerId, String taskCode) {
        SectMember member = requireMember(playerId);
        SectTaskTemplate task = taskTemplateMapper.selectOne(new LambdaQueryWrapper<SectTaskTemplate>()
                .eq(SectTaskTemplate::getCode, taskCode)
                .eq(SectTaskTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (task == null) {
            throw new BusinessException("宗门任务不存在");
        }
        markTaskCompleted(playerId, member.getSectId(), task.getCode());
        spendTaskCost(playerId, task.getCostJson());
        RewardSummary reward = rewardService.grant(playerId, task.getRewardJson(), "SECT_TASK", task.getCode());
        int contribution = Math.max(0, task.getContribution() == null ? 0 : task.getContribution());
        if (contribution > 0) {
            sectMemberMapper.addContribution(member.getId(), contribution);
            sectMapper.addFund(member.getSectId(), contribution);
            goalService.recordAction(playerId, "SECT_CONTRIBUTION", contribution, JsonText.of("taskCode", task.getCode()));
            rankingService.evict("sect");
        }
        SectMember refreshed = sectMemberMapper.selectById(member.getId());
        Sect sect = requireSect(member.getSectId());
        notifySectState(playerId);
        realtimeEventService.broadcast(RealtimeEventService.SECT_UPDATED, "sect", "task");
        return new SectTaskCompleteResponse(toTaskResponse(task, true), reward, toMemberResponse(refreshed), toSectResponse(sect, true));
    }

    public List<SectShopItemResponse> shop(Long playerId) {
        SectMember member = requireMember(playerId);
        Sect sect = requireSect(member.getSectId());
        Map<Long, PlayerSectShopPurchase> purchaseMap = shopPurchaseMap(playerId, currentWeekStart());
        List<SectShopItem> items = shopItemMapper.selectList(new LambdaQueryWrapper<SectShopItem>()
                        .eq(SectShopItem::getEnabled, 1)
                        .orderByAsc(SectShopItem::getSectLevelRequired)
                        .orderByAsc(SectShopItem::getCostContribution));
        Map<Long, ItemTemplate> templateMap = shopItemTemplates(items);
        return items
                .stream()
                .map(item -> toShopItemListResponse(item, templateMap.get(item.getItemTemplateId()), sect, member, purchasedQuantity(purchaseMap, item.getId())))
                .toList();
    }

    public SectShopItemResponse shopItem(Long playerId, Long shopItemId) {
        SectMember member = requireMember(playerId);
        Sect sect = requireSect(member.getSectId());
        SectShopItem item = shopItemMapper.selectById(shopItemId);
        if (item == null || !Integer.valueOf(1).equals(item.getEnabled())) {
            throw new BusinessException("宗门商店物品不存在");
        }
        Map<Long, PlayerSectShopPurchase> purchaseMap = shopPurchaseMap(playerId, currentWeekStart());
        return toShopItemDetailResponse(item, sect, member, purchasedQuantity(purchaseMap, item.getId()));
    }

    @Transactional
    public SectShopBuyResponse buyShopItem(Long playerId, Long shopItemId) {
        SectMember member = requireMember(playerId);
        Sect sect = requireSect(member.getSectId());
        SectShopItem item = shopItemMapper.selectById(shopItemId);
        if (item == null || !Integer.valueOf(1).equals(item.getEnabled())) {
            throw new BusinessException("宗门商店物品不存在");
        }
        if (sect.getLevel() < item.getSectLevelRequired()) {
            throw new BusinessException("宗门等级不足");
        }
        claimWeeklyShopQuota(playerId, member.getSectId(), item);
        int spent = sectMemberMapper.spendContribution(member.getId(), item.getCostContribution());
        if (spent != 1) {
            throw new BusinessException("宗门贡献不足");
        }
        rankingService.evict("sect");
        ItemTemplate template = requireItem(item.getItemTemplateId());
        rewardService.addItem(playerId, template, 1);
        goalService.recordAction(playerId, "SECT_SHOP_PURCHASE", 1,
                JsonText.of("shopItemId", String.valueOf(item.getId()), "itemCode", template.getCode(),
                        "costContribution", String.valueOf(item.getCostContribution())));
        SectMember refreshed = sectMemberMapper.selectById(member.getId());
        notifySectState(playerId);
        Map<Long, PlayerSectShopPurchase> purchaseMap = shopPurchaseMap(playerId, currentWeekStart());
        return new SectShopBuyResponse(
                toShopItemDetailResponse(item, sect, refreshed, purchasedQuantity(purchaseMap, item.getId())),
                toMemberResponse(refreshed),
                toSectResponse(sect, true),
                List.of("兑换 " + template.getName() + " x1，消耗贡献 " + item.getCostContribution())
        );
    }

    private void notifySectState(Long playerId) {
        realtimeEventService.sendPlayerInventoryChanged(playerId,
                RealtimeEventService.GOALS_UPDATED,
                RealtimeEventService.SECT_UPDATED,
                RealtimeEventService.RANKING_UPDATED);
    }

    private SectOverviewResponse overview(Sect sect, SectMember member) {
        List<SectMemberResponse> members = sectMemberMapper.selectList(new LambdaQueryWrapper<SectMember>()
                        .eq(SectMember::getSectId, sect.getId())
                        .orderByDesc(SectMember::getContribution)
                        .orderByAsc(SectMember::getJoinedAt))
                .stream()
                .map(this::toMemberResponse)
                .toList();
        return new SectOverviewResponse(toSectResponse(sect, true), toMemberResponse(member), members, dailySectTaskLimit());
    }

    private SectResponse toSectResponse(Sect sect, boolean joined) {
        long memberCount = sectMemberMapper.selectCount(new LambdaQueryWrapper<SectMember>().eq(SectMember::getSectId, sect.getId()));
        return new SectResponse(String.valueOf(sect.getId()), sect.getName(), sect.getLevel(), sect.getFund(), sect.getNotice(), String.valueOf(sect.getOwnerPlayerId()), memberCount, joined);
    }

    private SectMemberResponse toMemberResponse(SectMember member) {
        Player player = playerMapper.selectById(member.getPlayerId());
        return new SectMemberResponse(
                member.getPlayerId(),
                player == null ? "未知修士" : player.getNickname(),
                member.getRole(),
                member.getContribution(),
                member.getJoinedAt()
        );
    }

    private SectTaskResponse toTaskResponse(SectTaskTemplate task, boolean completedToday) {
        return new SectTaskResponse(task.getCode(), task.getName(), task.getTaskType(), task.getCostJson(), task.getRewardJson(), task.getContribution(), completedToday);
    }

    private Set<String> completedTaskCodes(Long playerId, LocalDate today) {
        List<PlayerSectTask> completed = playerSectTaskMapper.selectList(new LambdaQueryWrapper<PlayerSectTask>()
                .eq(PlayerSectTask::getPlayerId, playerId)
                .eq(PlayerSectTask::getTaskDate, today));
        if (CollectionUtils.isEmpty(completed)) {
            return Set.of();
        }
        return completed.stream().map(PlayerSectTask::getTaskCode).collect(Collectors.toSet());
    }

    private void markTaskCompleted(Long playerId, Long sectId, String taskCode) {
        Set<String> completedCodes = completedTaskCodes(playerId, LocalDate.now());
        if (completedCodes.contains(taskCode)) {
            throw new BusinessException("今日已完成该宗门任务");
        }
        int dailyTaskLimit = dailySectTaskLimit();
        if (completedCodes.size() >= dailyTaskLimit) {
            throw new BusinessException("今日宗门任务已完成 " + dailyTaskLimit + " 项");
        }
        PlayerSectTask record = new PlayerSectTask();
        record.setId(IdWorker.getId());
        record.setPlayerId(playerId);
        record.setSectId(sectId);
        record.setTaskCode(taskCode);
        record.setTaskDate(LocalDate.now());
        record.setCompletedAt(LocalDateTime.now());
        try {
            playerSectTaskMapper.insert(record);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("今日已完成该宗门任务");
        }
    }

    private int dailySectTaskLimit() {
        return gameConfigService.requiredPositiveInt("sect.daily_task_limit");
    }

    private SectShopItemResponse toShopItemListResponse(SectShopItem item, ItemTemplate template, Sect sect, SectMember member, int purchasedThisWeek) {
        ItemTemplate availableTemplate = requireLoadedItem(template);
        return toShopItemResponse(item, availableTemplate, sect, member, purchasedThisWeek, false);
    }

    private SectShopItemResponse toShopItemDetailResponse(SectShopItem item, Sect sect, SectMember member, int purchasedThisWeek) {
        return toShopItemResponse(item, requireItem(item.getItemTemplateId()), sect, member, purchasedThisWeek, true);
    }

    private SectShopItemResponse toShopItemResponse(SectShopItem item, ItemTemplate template, Sect sect, SectMember member, int purchasedThisWeek, boolean includeDetail) {
        int weeklyLimit = normalizedWeeklyLimit(item);
        Integer remainingThisWeek = weeklyLimit <= 0 ? null : Math.max(0, weeklyLimit - purchasedThisWeek);
        boolean withinWeeklyLimit = remainingThisWeek == null || remainingThisWeek > 0;
        boolean available = withinWeeklyLimit
                && sect.getLevel() >= item.getSectLevelRequired()
                && member.getContribution() >= item.getCostContribution();
        String unavailableReason = shopUnavailableReason(item, sect, member, remainingThisWeek);
        return new SectShopItemResponse(
                item.getId(),
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getItemType(),
                template.getRarity(),
                template.getRealmRequired(),
                includeDetail ? itemCatalogSourceService.sourcesForCode(template.getCode()) : List.of(),
                includeDetail ? template.getDescription() : "",
                includeDetail ? template.getEffectJson() : "",
                includeDetail ? itemPresentationService.pillToxinPerUse(template) : 0,
                item.getSectLevelRequired(),
                item.getCostContribution(),
                item.getWeeklyLimit(),
                Math.max(0, purchasedThisWeek),
                remainingThisWeek,
                available,
                unavailableReason
        );
    }

    private Map<Long, ItemTemplate> shopItemTemplates(List<SectShopItem> items) {
        if (CollectionUtils.isEmpty(items)) {
            return Map.of();
        }
        Set<Long> templateIds = items.stream()
                .map(SectShopItem::getItemTemplateId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        return itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                        .in(ItemTemplate::getId, templateIds)
                        .eq(ItemTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(ItemTemplate::getId, Function.identity(), (left, right) -> left));
    }

    private String shopUnavailableReason(SectShopItem item, Sect sect, SectMember member, Integer remainingThisWeek) {
        if (remainingThisWeek != null && remainingThisWeek <= 0) {
            return "本周兑换次数已用完";
        }
        if (sect.getLevel() < item.getSectLevelRequired()) {
            return "宗门等级不足，需要 Lv." + item.getSectLevelRequired();
        }
        if (member.getContribution() < item.getCostContribution()) {
            return "贡献不足，还差 " + (item.getCostContribution() - member.getContribution()) + " 贡献";
        }
        return "";
    }

    private void claimWeeklyShopQuota(Long playerId, Long sectId, SectShopItem item) {
        int weeklyLimit = normalizedWeeklyLimit(item);
        if (weeklyLimit <= 0) {
            return;
        }
        LocalDate weekStart = currentWeekStart();
        int updated = playerSectShopPurchaseMapper.incrementExistingWithinWeeklyLimit(
                playerId,
                item.getId(),
                weekStart,
                1,
                weeklyLimit
        );
        if (updated == 1) {
            return;
        }

        PlayerSectShopPurchase record = new PlayerSectShopPurchase();
        record.setId(IdWorker.getId());
        record.setPlayerId(playerId);
        record.setSectId(sectId);
        record.setShopItemId(item.getId());
        record.setWeekStart(weekStart);
        record.setQuantity(1);
        try {
            int inserted = playerSectShopPurchaseMapper.insert(record);
            if (inserted == 1) {
                return;
            }
        } catch (DuplicateKeyException exception) {
            int retried = playerSectShopPurchaseMapper.incrementExistingWithinWeeklyLimit(
                    playerId,
                    item.getId(),
                    weekStart,
                    1,
                    weeklyLimit
            );
            if (retried == 1) {
                return;
            }
        }
        if (updated < 1) {
            throw new BusinessException("本周兑换次数已用完");
        }
    }

    private Map<Long, PlayerSectShopPurchase> shopPurchaseMap(Long playerId, LocalDate weekStart) {
        List<PlayerSectShopPurchase> purchases = playerSectShopPurchaseMapper.selectList(new LambdaQueryWrapper<PlayerSectShopPurchase>()
                .eq(PlayerSectShopPurchase::getPlayerId, playerId)
                .eq(PlayerSectShopPurchase::getWeekStart, weekStart));
        if (CollectionUtils.isEmpty(purchases)) {
            return Map.of();
        }
        return purchases.stream().collect(Collectors.toMap(PlayerSectShopPurchase::getShopItemId, Function.identity(), (left, right) -> left));
    }

    private int purchasedQuantity(Map<Long, PlayerSectShopPurchase> purchaseMap, Long shopItemId) {
        PlayerSectShopPurchase purchase = purchaseMap.get(shopItemId);
        return purchase == null || purchase.getQuantity() == null ? 0 : Math.max(0, purchase.getQuantity());
    }

    private int normalizedWeeklyLimit(SectShopItem item) {
        return Math.max(0, item.getWeeklyLimit() == null ? 0 : item.getWeeklyLimit());
    }

    private LocalDate currentWeekStart() {
        return LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void spendTaskCost(Long playerId, String costJson) {
        try {
            JsonNode root = costJson == null || costJson.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(costJson);
            long spiritStone = root.path("spiritStone").asLong(0);
            if (spiritStone > 0 && playerMapper.spendSpiritStone(playerId, spiritStone) != 1) {
                throw new BusinessException("灵石不足，无法完成供奉");
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("宗门任务消耗配置错误");
        }
    }

    private SectMember currentMember(Long playerId) {
        return sectMemberMapper.selectOne(new LambdaQueryWrapper<SectMember>()
                .eq(SectMember::getPlayerId, playerId)
                .last("LIMIT 1"));
    }

    private SectMember requireMember(Long playerId) {
        SectMember member = currentMember(playerId);
        if (member == null) {
            throw new BusinessException("尚未加入宗门");
        }
        return member;
    }

    private Sect requireSect(Long sectId) {
        Sect sect = sectMapper.selectById(sectId);
        if (sect == null) {
            throw new BusinessException("宗门不存在");
        }
        return sect;
    }

    private ItemTemplate requireItem(Long itemTemplateId) {
        ItemTemplate template = itemTemplateMapper.selectById(itemTemplateId);
        return requireLoadedItem(template);
    }

    private ItemTemplate requireLoadedItem(ItemTemplate template) {
        if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
            throw new BusinessException("宗门商店物品不存在");
        }
        return template;
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
