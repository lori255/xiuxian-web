package com.xiuxian.game.admin.service;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.entity.AchievementTemplate;
import com.xiuxian.game.achievement.entity.TitleTemplate;
import com.xiuxian.game.achievement.mapper.AchievementTemplateMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.admin.dto.AdminResourceResponse;
import com.xiuxian.game.admin.dto.AdminResourceTypeResponse;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.facility.entity.FacilityTask;
import com.xiuxian.game.facility.entity.FacilityTemplate;
import com.xiuxian.game.facility.mapper.FacilityTaskMapper;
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
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import com.xiuxian.game.sect.mapper.SectTaskTemplateMapper;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.WorldStateTemplate;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.WorldStateTemplateMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.stereotype.Service;

@Service
public class AdminResourceService {

    private final Map<String, ResourceCatalog<?>> catalogs;
    private final ObjectMapper objectMapper;

    public AdminResourceService(
            ItemTemplateMapper itemTemplateMapper,
            SkillMapper skillMapper,
            MapRegionMapper mapRegionMapper,
            ExplorationEventTemplateMapper explorationEventTemplateMapper,
            NpcTemplateMapper npcTemplateMapper,
            DailyTaskTemplateMapper dailyTaskTemplateMapper,
            WorldStateTemplateMapper worldStateTemplateMapper,
            AchievementTemplateMapper achievementTemplateMapper,
            TitleTemplateMapper titleTemplateMapper,
            SectTaskTemplateMapper sectTaskTemplateMapper,
            SectShopItemMapper sectShopItemMapper,
            LongTaskTemplateMapper longTaskTemplateMapper,
            FacilityTemplateMapper facilityTemplateMapper,
            FacilityTaskMapper facilityTaskMapper,
            ObjectMapper objectMapper
    ) {
        this.objectMapper = objectMapper;
        this.catalogs = new LinkedHashMap<>();
        register("items", "物品", itemTemplateMapper, ItemTemplate.class, true, ItemTemplate::getId, ItemTemplate::getCode, ItemTemplate::getName, ItemTemplate::getEnabled,
                item -> summary("type", item.getItemType(), "rarity", item.getRarity(), "realm", item.getRealmRequired()));
        register("skills", "功法", skillMapper, Skill.class, true, Skill::getId, Skill::getCode, Skill::getName, Skill::getEnabled,
                skill -> summary("type", skill.getType(), "element", skill.getElement(), "realm", skill.getRealmRequired()));
        register("regions", "区域", mapRegionMapper, MapRegion.class, true, MapRegion::getId, MapRegion::getCode, MapRegion::getName, ignored -> 1,
                region -> summary("type", region.getRegionType(), "minRealm", region.getMinRealm(), "risk", region.getRiskLevel()));
        register("explorationEvents", "探索事件", explorationEventTemplateMapper, ExplorationEventTemplate.class, true, ExplorationEventTemplate::getId, ExplorationEventTemplate::getCode, ExplorationEventTemplate::getName, ExplorationEventTemplate::getEnabled,
                event -> summary("regionId", event.getRegionId(), "type", event.getEventType(), "weight", event.getWeight()));
        register("npcTemplates", "NPC 模板", npcTemplateMapper, NpcTemplate.class, true, NpcTemplate::getId, NpcTemplate::getCode, NpcTemplate::getName, ignored -> 1,
                npc -> summary("type", npc.getNpcType(), "realm", npc.getRealm(), "level", npc.getRealmLevel()));
        register("dailyTasks", "每日目标", dailyTaskTemplateMapper, DailyTaskTemplate.class, true, DailyTaskTemplate::getId, DailyTaskTemplate::getCode, DailyTaskTemplate::getName, DailyTaskTemplate::getEnabled,
                task -> summary("type", task.getTaskType(), "target", task.getTargetCount()));
        register("worldStates", "天象", worldStateTemplateMapper, WorldStateTemplate.class, true, WorldStateTemplate::getId, WorldStateTemplate::getCode, WorldStateTemplate::getName, WorldStateTemplate::getEnabled,
                state -> summary("weight", state.getWeight(), "summary", state.getSummary()));
        register("achievements", "成就", achievementTemplateMapper, AchievementTemplate.class, true, AchievementTemplate::getId, AchievementTemplate::getCode, AchievementTemplate::getName, AchievementTemplate::getEnabled,
                achievement -> summary("type", achievement.getAchievementType(), "title", achievement.getTitleCode()));
        register("titles", "称号", titleTemplateMapper, TitleTemplate.class, true, TitleTemplate::getId, TitleTemplate::getCode, TitleTemplate::getName, TitleTemplate::getEnabled,
                title -> summary("rarity", title.getRarity(), "source", title.getSourceText()));
        register("sectTasks", "宗门任务", sectTaskTemplateMapper, SectTaskTemplate.class, true, SectTaskTemplate::getId, SectTaskTemplate::getCode, SectTaskTemplate::getName, SectTaskTemplate::getEnabled,
                task -> summary("type", task.getTaskType(), "contribution", task.getContribution()));
        register("shopItems", "宗门商店", sectShopItemMapper, SectShopItem.class, false, SectShopItem::getId, item -> String.valueOf(item.getId()), item -> "商店物品 " + item.getId(), SectShopItem::getEnabled,
                item -> summary("itemTemplateId", item.getItemTemplateId(), "cost", item.getCostContribution(), "sectLevel", item.getSectLevelRequired()));
        register("longTasks", "长期派遣", longTaskTemplateMapper, LongTaskTemplate.class, true, LongTaskTemplate::getId, LongTaskTemplate::getCode, LongTaskTemplate::getName, LongTaskTemplate::getEnabled,
                task -> summary("type", task.getTaskType(), "durationMinutes", task.getDurationMinutes(), "slot", task.getSlotType()));
        register("facilities", "设施", facilityTemplateMapper, FacilityTemplate.class, true, FacilityTemplate::getId, FacilityTemplate::getCode, FacilityTemplate::getName, FacilityTemplate::getEnabled,
                facility -> summary("type", facility.getFacilityType(), "maxLevel", facility.getMaxLevel(), "slots", facility.getBaseSlotCount()));
        register("facilityTasks", "设施派遣", facilityTaskMapper, FacilityTask.class, false, FacilityTask::getId, task -> task.getFacilityCode() + ":" + task.getLongTaskTemplateCode(), FacilityTask::getLongTaskTemplateCode, FacilityTask::getEnabled,
                task -> summary("facility", task.getFacilityCode(), "requiredLevel", task.getRequiredLevel()));
    }

    public List<AdminResourceTypeResponse> types() {
        return catalogs.values().stream()
                .map(ResourceCatalog::typeResponse)
                .toList();
    }

    public List<AdminResourceResponse> resources(String type) {
        ResourceCatalog<?> catalog = catalogs.get(type);
        if (catalog == null) {
            throw new BusinessException("未知资源类型", "ADMIN_RESOURCE_TYPE_UNKNOWN");
        }
        return catalog.resources();
    }

    public AdminResourceResponse create(String type, Map<String, Object> payload) {
        return catalog(type).create(payload, objectMapper);
    }

    public AdminResourceResponse update(String type, String code, Map<String, Object> payload) {
        return catalog(type).update(code, payload, objectMapper);
    }

    public List<AdminResourceTypeResponse> reload() {
        return types();
    }

    private ResourceCatalog<?> catalog(String type) {
        ResourceCatalog<?> catalog = catalogs.get(type);
        if (catalog == null) {
            throw new BusinessException("未知资源类型", "ADMIN_RESOURCE_TYPE_UNKNOWN");
        }
        return catalog;
    }

    private <T> void register(
            String type,
            String name,
            BaseMapper<T> mapper,
            Class<T> entityClass,
            boolean writable,
            Function<T, Long> id,
            Function<T, String> code,
            Function<T, String> label,
            Function<T, Integer> enabled,
            Function<T, Map<String, Object>> summary
    ) {
        catalogs.put(type, new ResourceCatalog<>(type, name, mapper, entityClass, writable, id, code, label, enabled, summary));
    }

    private static Map<String, Object> summary(Object... pairs) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int index = 0; index + 1 < pairs.length; index += 2) {
            Object value = pairs[index + 1];
            if (value != null) {
                values.put(String.valueOf(pairs[index]), value);
            }
        }
        return values;
    }

    private record ResourceCatalog<T>(
            String type,
            String name,
            BaseMapper<T> mapper,
            Class<T> entityClass,
            boolean writable,
            Function<T, Long> id,
            Function<T, String> code,
            Function<T, String> label,
            Function<T, Integer> enabled,
            Function<T, Map<String, Object>> summary
    ) {
        AdminResourceTypeResponse typeResponse() {
            List<T> rows = mapper.selectList(null);
            int enabledRows = (int) rows.stream().filter(this::isEnabled).count();
            return new AdminResourceTypeResponse(type, name, rows.size(), enabledRows);
        }

        List<AdminResourceResponse> resources() {
            return mapper.selectList(null).stream()
                    .map(row -> new AdminResourceResponse(type, id.apply(row), code.apply(row), label.apply(row), isEnabled(row), summary.apply(row)))
                    .toList();
        }

        AdminResourceResponse create(Map<String, Object> payload, ObjectMapper objectMapper) {
            ensureWritable();
            T entity = objectMapper.convertValue(payload, entityClass);
            String entityCode = normalizeCode(code.apply(entity));
            if (entityCode.isBlank()) {
                throw new BusinessException("资源 code 不能为空", "ADMIN_RESOURCE_CODE_REQUIRED");
            }
            if (findByCode(entityCode) != null) {
                throw new BusinessException("资源 code 已存在", "ADMIN_RESOURCE_DUPLICATE_CODE");
            }
            ensureId(entity);
            mapper.insert(entity);
            return toResponse(entity);
        }

        AdminResourceResponse update(String pathCode, Map<String, Object> payload, ObjectMapper objectMapper) {
            ensureWritable();
            String normalizedPathCode = normalizeCode(pathCode);
            if (normalizedPathCode.isBlank()) {
                throw new BusinessException("资源 code 不能为空", "ADMIN_RESOURCE_CODE_REQUIRED");
            }
            T existing = findByCode(normalizedPathCode);
            if (existing == null) {
                throw new BusinessException("资源不存在", "ADMIN_RESOURCE_NOT_FOUND");
            }
            T entity = objectMapper.convertValue(payload, entityClass);
            String bodyCode = normalizeCode(code.apply(entity));
            if (!bodyCode.isBlank() && !bodyCode.equals(normalizedPathCode)) {
                throw new BusinessException("请求体 code 与路径 code 不一致", "ADMIN_RESOURCE_CODE_MISMATCH");
            }
            setCode(entity, normalizedPathCode);
            setId(entity, id.apply(existing));
            mapper.updateById(entity);
            T updated = findByCode(normalizedPathCode);
            return toResponse(updated == null ? entity : updated);
        }

        private boolean isEnabled(T row) {
            Integer value = enabled.apply(row);
            return value == null || value == 1;
        }

        private AdminResourceResponse toResponse(T row) {
            return new AdminResourceResponse(type, id.apply(row), code.apply(row), label.apply(row), isEnabled(row), summary.apply(row));
        }

        private T findByCode(String value) {
            return mapper.selectOne(new QueryWrapper<T>().eq("code", value).last("LIMIT 1"));
        }

        private void ensureWritable() {
            if (!writable) {
                throw new BusinessException("该资源类型暂不支持通用写入", "ADMIN_RESOURCE_READONLY");
            }
        }

        private void ensureId(T entity) {
            if (id.apply(entity) == null) {
                setId(entity, IdWorker.getId());
            }
        }

        private void setId(T entity, Long value) {
            invokeSetter(entity, "setId", Long.class, value);
        }

        private void setCode(T entity, String value) {
            invokeSetter(entity, "setCode", String.class, value);
        }

        private void invokeSetter(T entity, String method, Class<?> type, Object value) {
            try {
                entityClass.getMethod(method, type).invoke(entity, value);
            } catch (ReflectiveOperationException exception) {
                throw new BusinessException("资源类型不支持该操作", "ADMIN_RESOURCE_UNWRITABLE");
            }
        }

        private String normalizeCode(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
