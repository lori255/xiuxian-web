package com.xiuxian.game.meta.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.achievement.entity.AchievementTemplate;
import com.xiuxian.game.achievement.entity.TitleTemplate;
import com.xiuxian.game.achievement.mapper.AchievementTemplateMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.facility.entity.FacilityTemplate;
import com.xiuxian.game.facility.mapper.FacilityTemplateMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.mapper.LongTaskTemplateMapper;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.progression.mapper.DailyTaskTemplateMapper;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.WorldStateTemplate;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.WorldStateTemplateMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DisplayNameService {
    private static final Logger log = LoggerFactory.getLogger(DisplayNameService.class);
    private static final long CACHE_MILLIS = 60_000L;

    private final ItemTemplateMapper itemTemplateMapper;
    private final LongTaskTemplateMapper longTaskTemplateMapper;
    private final DailyTaskTemplateMapper dailyTaskTemplateMapper;
    private final SectTaskTemplateMapper sectTaskTemplateMapper;
    private final FacilityTemplateMapper facilityTemplateMapper;
    private final WorldStateTemplateMapper worldStateTemplateMapper;
    private final AchievementTemplateMapper achievementTemplateMapper;
    private final TitleTemplateMapper titleTemplateMapper;
    private final ExplorationEventTemplateMapper explorationEventTemplateMapper;
    private final MapRegionMapper mapRegionMapper;
    private final SkillMapper skillMapper;
    private final NpcTemplateMapper npcTemplateMapper;
    private volatile Map<String, String> cachedLabels = Map.of();
    private volatile long cachedAtMillis = 0L;

    public DisplayNameService(
            ItemTemplateMapper itemTemplateMapper,
            LongTaskTemplateMapper longTaskTemplateMapper,
            DailyTaskTemplateMapper dailyTaskTemplateMapper,
            SectTaskTemplateMapper sectTaskTemplateMapper,
            FacilityTemplateMapper facilityTemplateMapper,
            WorldStateTemplateMapper worldStateTemplateMapper,
            AchievementTemplateMapper achievementTemplateMapper,
            TitleTemplateMapper titleTemplateMapper,
            ExplorationEventTemplateMapper explorationEventTemplateMapper,
            MapRegionMapper mapRegionMapper,
            SkillMapper skillMapper,
            NpcTemplateMapper npcTemplateMapper
    ) {
        this.itemTemplateMapper = itemTemplateMapper;
        this.longTaskTemplateMapper = longTaskTemplateMapper;
        this.dailyTaskTemplateMapper = dailyTaskTemplateMapper;
        this.sectTaskTemplateMapper = sectTaskTemplateMapper;
        this.facilityTemplateMapper = facilityTemplateMapper;
        this.worldStateTemplateMapper = worldStateTemplateMapper;
        this.achievementTemplateMapper = achievementTemplateMapper;
        this.titleTemplateMapper = titleTemplateMapper;
        this.explorationEventTemplateMapper = explorationEventTemplateMapper;
        this.mapRegionMapper = mapRegionMapper;
        this.skillMapper = skillMapper;
        this.npcTemplateMapper = npcTemplateMapper;
    }

    public Map<String, String> codeLabels() {
        long now = System.currentTimeMillis();
        Map<String, String> current = cachedLabels;
        if (!current.isEmpty() && now - cachedAtMillis < CACHE_MILLIS) {
            return current;
        }
        synchronized (this) {
            now = System.currentTimeMillis();
            current = cachedLabels;
            if (!current.isEmpty() && now - cachedAtMillis < CACHE_MILLIS) {
                return current;
            }
            Map<String, String> refreshed = loadCodeLabels();
            cachedLabels = refreshed;
            cachedAtMillis = now;
            return refreshed;
        }
    }

    private Map<String, String> loadCodeLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        appendSafely("item_template", () -> appendItems(labels));
        appendSafely("long_task_template", () -> appendLongTasks(labels));
        appendSafely("daily_task_template", () -> appendDailyTasks(labels));
        appendSafely("sect_task_template", () -> appendSectTasks(labels));
        appendSafely("facility_template", () -> appendFacilities(labels));
        appendSafely("world_state_template", () -> appendWorldStates(labels));
        appendSafely("achievement_template", () -> appendAchievements(labels));
        appendSafely("title_template", () -> appendTitles(labels));
        appendSafely("exploration_event_template", () -> appendExplorationEvents(labels));
        appendSafely("map_region", () -> appendRegions(labels));
        appendSafely("skill", () -> appendSkills(labels));
        appendSafely("npc_template", () -> appendNpcs(labels));
        return Map.copyOf(labels);
    }

    private void appendSafely(String source, Runnable append) {
        try {
            append.run();
        } catch (RuntimeException exception) {
            log.warn("跳过显示名字典来源 {}：{}", source, exception.getMessage());
        }
    }

    public String label(String code) {
        if (code == null || code.isBlank()) {
            return "系统记录";
        }
        return codeLabels().getOrDefault(code, code);
    }

    public String sourceLabel(String sourceType, String sourceId) {
        if (sourceId == null || sourceId.isBlank() || sourceId.matches("\\d+")) {
            return "系统记录";
        }
        String label = label(sourceId);
        if (!label.equals(sourceId)) {
            return label;
        }
        return sourceId.contains("_") ? sourceTypeLabel(sourceType) : sourceId;
    }

    public String sourceTypeLabel(String sourceType) {
        return switch (sourceType == null ? "" : sourceType) {
            case "BATTLE" -> "战斗";
            case "EXPLORE" -> "探索";
            case "ITEM_USE" -> "服丹";
            case "DAILY_TASK" -> "今日目标";
            case "SECT_TASK" -> "宗门任务";
            case "LONG_TASK" -> "长期派遣";
            case "ACHIEVEMENT" -> "成就";
            case "MARKET" -> "坊市";
            default -> "奖励";
        };
    }

    public String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "ACTIVE", "RUNNING" -> "进行中";
            case "RESOLVING" -> "结算中";
            case "RESOLVED", "FINISHED" -> "已结算";
            case "EXPIRED" -> "已过期";
            case "READY" -> "可领取";
            case "CLAIMED" -> "已领取";
            case "CANCELED" -> "已取消";
            case "SUCCESS" -> "成功";
            case "FAILED" -> "失败";
            case "WIN" -> "胜利";
            case "LOSE" -> "失败";
            default -> "已记录";
        };
    }

    public String actionTypeLabel(String actionType) {
        return switch (actionType == null ? "" : actionType) {
            case "EXPLORE" -> "探索";
            case "BATTLE" -> "战斗";
            case "USE_PILL", "ITEM_USE" -> "服丹";
            case "LEARN_SKILL" -> "功法";
            case "BREAKTHROUGH" -> "突破";
            case "EQUIP_ITEM" -> "装备";
            case "UPGRADE_EQUIPMENT" -> "淬器";
            case "SECT_CONTRIBUTION" -> "宗门贡献";
            case "SECT_SHOP_PURCHASE" -> "宗门兑换";
            case "CULTIVATION" -> "闭关";
            case "SECT" -> "宗门";
            default -> "行为";
        };
    }

    private void appendItems(Map<String, String> labels) {
        itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>().eq(ItemTemplate::getEnabled, 1))
                .forEach(item -> put(labels, item.getCode(), item.getName()));
    }

    private void appendLongTasks(Map<String, String> labels) {
        longTaskTemplateMapper.selectList(new LambdaQueryWrapper<LongTaskTemplate>().eq(LongTaskTemplate::getEnabled, 1))
                .forEach(task -> put(labels, task.getCode(), task.getName()));
    }

    private void appendDailyTasks(Map<String, String> labels) {
        dailyTaskTemplateMapper.selectList(new LambdaQueryWrapper<DailyTaskTemplate>().eq(DailyTaskTemplate::getEnabled, 1))
                .forEach(task -> put(labels, task.getCode(), task.getName()));
    }

    private void appendSectTasks(Map<String, String> labels) {
        sectTaskTemplateMapper.selectList(new LambdaQueryWrapper<SectTaskTemplate>().eq(SectTaskTemplate::getEnabled, 1))
                .forEach(task -> put(labels, task.getCode(), task.getName()));
    }

    private void appendFacilities(Map<String, String> labels) {
        facilityTemplateMapper.selectList(new LambdaQueryWrapper<FacilityTemplate>().eq(FacilityTemplate::getEnabled, 1))
                .forEach(facility -> put(labels, facility.getCode(), facility.getName()));
    }

    private void appendWorldStates(Map<String, String> labels) {
        worldStateTemplateMapper.selectList(new LambdaQueryWrapper<WorldStateTemplate>().eq(WorldStateTemplate::getEnabled, 1))
                .forEach(state -> put(labels, state.getCode(), state.getName()));
    }

    private void appendAchievements(Map<String, String> labels) {
        achievementTemplateMapper.selectList(new LambdaQueryWrapper<AchievementTemplate>().eq(AchievementTemplate::getEnabled, 1))
                .forEach(achievement -> put(labels, achievement.getCode(), achievement.getName()));
    }

    private void appendTitles(Map<String, String> labels) {
        titleTemplateMapper.selectList(new LambdaQueryWrapper<TitleTemplate>().eq(TitleTemplate::getEnabled, 1))
                .forEach(title -> put(labels, title.getCode(), title.getName()));
    }

    private void appendExplorationEvents(Map<String, String> labels) {
        explorationEventTemplateMapper.selectList(new LambdaQueryWrapper<ExplorationEventTemplate>().eq(ExplorationEventTemplate::getEnabled, 1))
                .forEach(event -> put(labels, event.getCode(), event.getName()));
    }

    private void appendRegions(Map<String, String> labels) {
        mapRegionMapper.selectList(new LambdaQueryWrapper<MapRegion>())
                .forEach(region -> put(labels, region.getCode(), region.getName()));
    }

    private void appendSkills(Map<String, String> labels) {
        skillMapper.selectList(new LambdaQueryWrapper<Skill>().eq(Skill::getEnabled, 1))
                .forEach(skill -> put(labels, skill.getCode(), skill.getName()));
    }

    private void appendNpcs(Map<String, String> labels) {
        npcTemplateMapper.selectList(new LambdaQueryWrapper<NpcTemplate>())
                .forEach(npc -> put(labels, npc.getCode(), npc.getName()));
    }

    private void put(Map<String, String> labels, String code, String name) {
        if (code != null && !code.isBlank() && name != null && !name.isBlank()) {
            labels.put(code, name);
        }
    }
}
