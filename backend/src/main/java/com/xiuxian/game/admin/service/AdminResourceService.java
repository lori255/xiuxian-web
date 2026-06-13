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
import com.xiuxian.game.world.entity.DelveEventTemplate;
import com.xiuxian.game.world.mapper.DelveEventTemplateMapper;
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
import com.xiuxian.game.sky.entity.SkyPhenomenonTemplate;
import com.xiuxian.game.sky.mapper.SkyPhenomenonTemplateMapper;
import com.xiuxian.game.tower.entity.TowerModifierTemplate;
import com.xiuxian.game.tower.mapper.TowerModifierTemplateMapper;
import com.xiuxian.game.natal.entity.NatalArtifactTemplate;
import com.xiuxian.game.natal.entity.NatalForgeStageRule;
import com.xiuxian.game.natal.mapper.NatalArtifactTemplateMapper;
import com.xiuxian.game.natal.mapper.NatalForgeStageRuleMapper;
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
            DelveEventTemplateMapper delveEventTemplateMapper,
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
            SkyPhenomenonTemplateMapper skyPhenomenonTemplateMapper,
            TowerModifierTemplateMapper towerModifierTemplateMapper,
            com.xiuxian.game.natal.mapper.NatalArtifactTemplateMapper natalArtifactTemplateMapper,
            com.xiuxian.game.natal.mapper.NatalForgeStageRuleMapper natalForgeStageRuleMapper,
            com.xiuxian.game.pet.mapper.PetTemplateMapper petTemplateMapper,
            com.xiuxian.game.auction.mapper.AuctionPoolItemMapper auctionPoolItemMapper,
            ObjectMapper objectMapper
    ) {
        this.objectMapper = objectMapper;
        this.catalogs = new LinkedHashMap<>();
        // 参数顺序：type, name, mapper, entityClass, writable, hasCode, hasEnabled, id, code, label, enabled, summary
        register("items", "物品", itemTemplateMapper, ItemTemplate.class, true, true, true, ItemTemplate::getId, ItemTemplate::getCode, ItemTemplate::getName, ItemTemplate::getEnabled,
                item -> summary("type", item.getItemType(), "rarity", item.getRarity(), "realm", item.getRealmRequired()));
        register("skills", "功法", skillMapper, Skill.class, true, true, true, Skill::getId, Skill::getCode, Skill::getName, Skill::getEnabled,
                skill -> summary("type", skill.getType(), "element", skill.getElement(), "realm", skill.getRealmRequired()));
        register("regions", "区域", mapRegionMapper, MapRegion.class, true, true, false, MapRegion::getId, MapRegion::getCode, MapRegion::getName, ignored -> 1,
                region -> summary("type", region.getRegionType(), "minRealm", region.getMinRealm(), "risk", region.getRiskLevel()));
        register("delveEvents", "探幽事件", delveEventTemplateMapper, DelveEventTemplate.class, true, true, true, DelveEventTemplate::getId, DelveEventTemplate::getCode, DelveEventTemplate::getName, DelveEventTemplate::getEnabled,
                event -> summary("nodeId", event.getNodeId(), "type", event.getEventType(), "depthBand", event.getDepthBand(), "weight", event.getWeight()));
        register("npcTemplates", "NPC 模板", npcTemplateMapper, NpcTemplate.class, true, true, false, NpcTemplate::getId, NpcTemplate::getCode, NpcTemplate::getName, ignored -> 1,
                npc -> summary("type", npc.getNpcType(), "realm", npc.getRealm(), "level", npc.getRealmLevel()));
        register("dailyTasks", "每日目标", dailyTaskTemplateMapper, DailyTaskTemplate.class, true, true, true, DailyTaskTemplate::getId, DailyTaskTemplate::getCode, DailyTaskTemplate::getName, DailyTaskTemplate::getEnabled,
                task -> summary("type", task.getTaskType(), "target", task.getTargetCount()));
        register("worldStates", "天象", worldStateTemplateMapper, WorldStateTemplate.class, true, true, true, WorldStateTemplate::getId, WorldStateTemplate::getCode, WorldStateTemplate::getName, WorldStateTemplate::getEnabled,
                state -> summary("weight", state.getWeight(), "summary", state.getSummary()));
        register("skyPhenomena", "天象灵潮", skyPhenomenonTemplateMapper, SkyPhenomenonTemplate.class, true, true, true, SkyPhenomenonTemplate::getId, SkyPhenomenonTemplate::getCode, SkyPhenomenonTemplate::getName, SkyPhenomenonTemplate::getEnabled,
                sky -> summary("weight", sky.getWeight(), "description", sky.getDescription()));
        register("towerModifiers", "试炼塔词条", towerModifierTemplateMapper, TowerModifierTemplate.class, true, true, true, TowerModifierTemplate::getId, TowerModifierTemplate::getCode, TowerModifierTemplate::getName, TowerModifierTemplate::getEnabled,
                modifier -> summary("weight", modifier.getWeight(), "description", modifier.getDescription()));
        register("achievements", "成就", achievementTemplateMapper, AchievementTemplate.class, true, true, true, AchievementTemplate::getId, AchievementTemplate::getCode, AchievementTemplate::getName, AchievementTemplate::getEnabled,
                achievement -> summary("type", achievement.getAchievementType(), "title", achievement.getTitleCode()));
        register("titles", "称号", titleTemplateMapper, TitleTemplate.class, true, true, true, TitleTemplate::getId, TitleTemplate::getCode, TitleTemplate::getName, TitleTemplate::getEnabled,
                title -> summary("rarity", title.getRarity()));
        register("sectTasks", "宗门任务", sectTaskTemplateMapper, SectTaskTemplate.class, true, true, true, SectTaskTemplate::getId, SectTaskTemplate::getCode, SectTaskTemplate::getName, SectTaskTemplate::getEnabled,
                task -> summary("type", task.getTaskType(), "contribution", task.getContribution()));
        register("shopItems", "宗门商店", sectShopItemMapper, SectShopItem.class, false, false, true, SectShopItem::getId, item -> String.valueOf(item.getId()), item -> "商店物品 " + item.getId(), SectShopItem::getEnabled,
                item -> summary("itemTemplateId", item.getItemTemplateId(), "cost", item.getCostContribution(), "sectLevel", item.getSectLevelRequired()));
        register("longTasks", "长期派遣", longTaskTemplateMapper, LongTaskTemplate.class, true, true, true, LongTaskTemplate::getId, LongTaskTemplate::getCode, LongTaskTemplate::getName, LongTaskTemplate::getEnabled,
                task -> summary("type", task.getTaskType(), "durationMinutes", task.getDurationMinutes(), "slot", task.getSlotType()));
        register("facilities", "设施", facilityTemplateMapper, FacilityTemplate.class, true, true, true, FacilityTemplate::getId, FacilityTemplate::getCode, FacilityTemplate::getName, FacilityTemplate::getEnabled,
                facility -> summary("type", facility.getFacilityType(), "maxLevel", facility.getMaxLevel(), "slots", facility.getBaseSlotCount()));
        register("facilityTasks", "设施派遣", facilityTaskMapper, FacilityTask.class, false, false, true, FacilityTask::getId, task -> task.getFacilityCode() + ":" + task.getLongTaskTemplateCode(), FacilityTask::getLongTaskTemplateCode, FacilityTask::getEnabled,
                task -> summary("facility", task.getFacilityCode(), "requiredLevel", task.getRequiredLevel()));
        register("natalArtifacts", "本命法宝", natalArtifactTemplateMapper, com.xiuxian.game.natal.entity.NatalArtifactTemplate.class, true, true, true,
                com.xiuxian.game.natal.entity.NatalArtifactTemplate::getId, com.xiuxian.game.natal.entity.NatalArtifactTemplate::getCode, com.xiuxian.game.natal.entity.NatalArtifactTemplate::getName, com.xiuxian.game.natal.entity.NatalArtifactTemplate::getEnabled,
                artifact -> summary("description", artifact.getDescription()));
        register("natalForgeRules", "本命锻造阶规则", natalForgeStageRuleMapper, com.xiuxian.game.natal.entity.NatalForgeStageRule.class, true, false, false,
                rule -> rule.getStage() == null ? null : rule.getStage().longValue(), rule -> String.valueOf(rule.getStage()), rule -> "第 " + rule.getStage() + " 阶", ignored -> 1,
                rule -> summary("success", rule.getSuccessPercent(), "main", rule.getMainMaterialCount(), "aux", rule.getAuxMaterialCount(), "stone", rule.getSpiritStoneCost()));
        register("pets", "灵宠", petTemplateMapper, com.xiuxian.game.pet.entity.PetTemplate.class, true, true, true,
                com.xiuxian.game.pet.entity.PetTemplate::getId, com.xiuxian.game.pet.entity.PetTemplate::getCode, com.xiuxian.game.pet.entity.PetTemplate::getName, com.xiuxian.game.pet.entity.PetTemplate::getEnabled,
                pet -> summary("element", pet.getElement(), "rarity", pet.getRarity()));
        register("auctionPool", "拍卖池", auctionPoolItemMapper, com.xiuxian.game.auction.entity.AuctionPoolItem.class, true, false, true,
                com.xiuxian.game.auction.entity.AuctionPoolItem::getId, item -> String.valueOf(item.getId()), item -> "拍品 " + item.getId(), com.xiuxian.game.auction.entity.AuctionPoolItem::getEnabled,
                item -> summary("itemTemplateId", item.getItemTemplateId(), "startPrice", item.getStartPrice(), "weight", item.getWeight()));
    }

    public List<AdminResourceTypeResponse> types() {
        return catalogs.values().stream()
                .map(ResourceCatalog::typeResponse)
                .toList();
    }

    public List<AdminResourceResponse> resources(String type) {
        return catalog(type).resources();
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

    // ---- 供配置工作流（草稿/校验/发布/回滚/diff）复用的只读 / 元数据能力 ----

    /** 按 code 查当前生效实体并转成 Map（用于 diff 的 current、审计 before）；不存在返回 null。 */
    public Map<String, Object> currentPayload(String type, String code) {
        return catalog(type).currentPayload(code, objectMapper);
    }

    /** 仅校验 payload 能转成目标实体且 code 合法（不落库）；失败抛 BusinessException。 */
    public void validate(String type, String code, Map<String, Object> payload) {
        catalog(type).validate(code, payload, objectMapper);
    }

    /** 启用/禁用。仅对真有 enabled 列的类型生效；其余抛 BusinessException。 */
    public void setEnabled(String type, String code, boolean enabled) {
        catalog(type).setEnabled(code, enabled, objectMapper);
    }

    public boolean isWritable(String type) {
        return catalog(type).writable();
    }

    public boolean hasCode(String type) {
        return catalog(type).hasCode();
    }

    public boolean hasEnabled(String type) {
        return catalog(type).hasEnabled();
    }

    public boolean exists(String type) {
        return catalogs.containsKey(type);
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
            boolean hasCode,
            boolean hasEnabled,
            Function<T, Long> id,
            Function<T, String> code,
            Function<T, String> label,
            Function<T, Integer> enabled,
            Function<T, Map<String, Object>> summary
    ) {
        catalogs.put(type, new ResourceCatalog<>(type, name, mapper, entityClass, writable, hasCode, hasEnabled, id, code, label, enabled, summary));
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
            boolean hasCode,
            boolean hasEnabled,
            Function<T, Long> id,
            Function<T, String> code,
            Function<T, String> label,
            Function<T, Integer> enabled,
            Function<T, Map<String, Object>> summary
    ) {
        AdminResourceTypeResponse typeResponse() {
            List<T> rows = mapper.selectList(null);
            int enabledRows = (int) rows.stream().filter(this::isEnabled).count();
            return new AdminResourceTypeResponse(type, name, rows.size(), enabledRows, writable, hasCode, hasEnabled);
        }

        List<AdminResourceResponse> resources() {
            return mapper.selectList(null).stream()
                    .map(row -> new AdminResourceResponse(type, id.apply(row), code.apply(row), label.apply(row), isEnabled(row), summary.apply(row)))
                    .toList();
        }

        AdminResourceResponse create(Map<String, Object> payload, ObjectMapper objectMapper) {
            ensureWritable();
            T entity = toEntity(payload, objectMapper);
            validateNewCode(entity);
            ensureId(entity);
            mapper.insert(entity);
            return toResponse(entity);
        }

        AdminResourceResponse update(String pathCode, Map<String, Object> payload, ObjectMapper objectMapper) {
            ensureWritable();
            String normalizedPathCode = requireExistingCode(pathCode);
            T existing = findByCode(normalizedPathCode);
            T entity = toEntity(payload, objectMapper);
            validateBodyCodeMatches(entity, normalizedPathCode);
            setCode(entity, normalizedPathCode);
            setId(entity, id.apply(existing));
            mapper.updateById(entity);
            T updated = findByCode(normalizedPathCode);
            return toResponse(updated == null ? entity : updated);
        }

        /** 仅校验不落库。code 为 create（不存在）/update（存在）皆可，按是否已存在分别校验。 */
        void validate(String pathCode, Map<String, Object> payload, ObjectMapper objectMapper) {
            ensureWritable();
            String normalizedPathCode = normalizeCode(pathCode);
            if (normalizedPathCode.isBlank()) {
                throw new BusinessException("资源 code 不能为空", "ADMIN_RESOURCE_CODE_REQUIRED");
            }
            T entity = toEntity(payload, objectMapper);
            validateBodyCodeMatches(entity, normalizedPathCode);
            // create 场景（不存在）才查重；update 场景（存在）允许同 code。
            if (findByCode(normalizedPathCode) == null) {
                String entityCode = normalizeCode(code.apply(entity));
                if (!entityCode.isBlank() && findByCode(entityCode) != null) {
                    throw new BusinessException("资源 code 已存在", "ADMIN_RESOURCE_DUPLICATE_CODE");
                }
            }
        }

        Map<String, Object> currentPayload(String pathCode, ObjectMapper objectMapper) {
            T existing = findByCode(normalizeCode(pathCode));
            if (existing == null) {
                return null;
            }
            return objectMapper.convertValue(existing, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
        }

        void setEnabled(String pathCode, boolean value, ObjectMapper objectMapper) {
            ensureWritable();
            if (!hasEnabled) {
                throw new BusinessException("该资源类型不支持启用/禁用", "ADMIN_RESOURCE_NO_ENABLED");
            }
            String normalizedPathCode = requireExistingCode(pathCode);
            T existing = findByCode(normalizedPathCode);
            Map<String, Object> payload = objectMapper.convertValue(existing, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
            payload.put("enabled", value ? 1 : 0);
            T entity = toEntity(payload, objectMapper);
            setCode(entity, normalizedPathCode);
            setId(entity, id.apply(existing));
            mapper.updateById(entity);
        }

        private T toEntity(Map<String, Object> payload, ObjectMapper objectMapper) {
            try {
                return objectMapper.convertValue(payload, entityClass);
            } catch (IllegalArgumentException e) {
                throw new BusinessException("配置数据格式不正确：" + rootMessage(e), "ADMIN_RESOURCE_PAYLOAD_INVALID");
            }
        }

        private String validateNewCode(T entity) {
            String entityCode = normalizeCode(code.apply(entity));
            if (entityCode.isBlank()) {
                throw new BusinessException("资源 code 不能为空", "ADMIN_RESOURCE_CODE_REQUIRED");
            }
            if (findByCode(entityCode) != null) {
                throw new BusinessException("资源 code 已存在", "ADMIN_RESOURCE_DUPLICATE_CODE");
            }
            return entityCode;
        }
        private String requireExistingCode(String pathCode) {
            String normalizedPathCode = normalizeCode(pathCode);
            if (normalizedPathCode.isBlank()) {
                throw new BusinessException("资源 code 不能为空", "ADMIN_RESOURCE_CODE_REQUIRED");
            }
            if (findByCode(normalizedPathCode) == null) {
                throw new BusinessException("资源不存在", "ADMIN_RESOURCE_NOT_FOUND");
            }
            return normalizedPathCode;
        }

        private void validateBodyCodeMatches(T entity, String normalizedPathCode) {
            String bodyCode = normalizeCode(code.apply(entity));
            if (!bodyCode.isBlank() && !bodyCode.equals(normalizedPathCode)) {
                throw new BusinessException("请求体 code 与路径 code 不一致", "ADMIN_RESOURCE_CODE_MISMATCH");
            }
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

        private String rootMessage(Throwable e) {
            Throwable cause = e;
            while (cause.getCause() != null && cause.getCause() != cause) {
                cause = cause.getCause();
            }
            return cause.getMessage() == null ? e.toString() : cause.getMessage();
        }
    }
}
