package com.xiuxian.game.world.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.world.dto.WorldChronicleResponse;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.entity.WorldChronicle;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.WorldStateDaily;
import com.xiuxian.game.world.entity.WorldStateTemplate;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.WorldChronicleMapper;
import com.xiuxian.game.world.mapper.WorldStateDailyMapper;
import com.xiuxian.game.world.mapper.WorldStateTemplateMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorldService {
    private static final Logger log = LoggerFactory.getLogger(WorldService.class);
    private static final String GLOBAL_SCOPE = "GLOBAL";
    private static final int TODAY_STATE_RACE_RETRY_COUNT = 5;
    private static final long TODAY_STATE_RACE_RETRY_MILLIS = 40L;

    private final MapRegionMapper mapRegionMapper;
    private final WorldChronicleMapper worldChronicleMapper;
    private final WorldStateTemplateMapper worldStateTemplateMapper;
    private final WorldStateDailyMapper worldStateDailyMapper;
    private final ObjectMapper objectMapper;

    public WorldService(
            MapRegionMapper mapRegionMapper,
            WorldChronicleMapper worldChronicleMapper,
            WorldStateTemplateMapper worldStateTemplateMapper,
            WorldStateDailyMapper worldStateDailyMapper,
            ObjectMapper objectMapper
    ) {
        this.mapRegionMapper = mapRegionMapper;
        this.worldChronicleMapper = worldChronicleMapper;
        this.worldStateTemplateMapper = worldStateTemplateMapper;
        this.worldStateDailyMapper = worldStateDailyMapper;
        this.objectMapper = objectMapper;
    }

    public List<MapRegion> listRegions() {
        return mapRegionMapper.selectList(new LambdaQueryWrapper<MapRegion>()
                .ne(MapRegion::getHierarchyType, "CONTINENT")
                .orderByAsc(MapRegion::getSortOrder)
                .orderByAsc(MapRegion::getRiskLevel)
                .orderByAsc(MapRegion::getId));
    }

    public BigDecimal cultivationRate(Long regionId) {
        if (regionId == null) {
            return BigDecimal.ONE;
        }
        MapRegion region = mapRegionMapper.selectById(regionId);
        BigDecimal regionRate = region == null ? BigDecimal.ONE : region.getCultivationRate();
        return regionRate
                .multiply(today().cultivationRateMultiplier())
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRES_NEW)
    public WorldStateResponse today() {
        WorldStateDaily daily = ensureTodayState();
        WorldStateTemplate template = templateByCode(daily.getStateCode());
        return toStateResponse(daily, template);
    }

    @Transactional
    public WorldStateResponse refreshToday(Long operatorPlayerId) {
        LocalDate today = LocalDate.now();
        WorldStateDaily existing = worldStateDailyMapper.selectOne(new LambdaQueryWrapper<WorldStateDaily>()
                .eq(WorldStateDaily::getStateDate, today)
                .eq(WorldStateDaily::getGroupScope, GLOBAL_SCOPE)
                .last("LIMIT 1"));
        String previousCode = existing == null ? null : existing.getStateCode();
        WorldStateTemplate template = pickRefreshTemplate(previousCode);
        LocalDateTime now = LocalDateTime.now();

        WorldStateDaily daily = existing == null ? new WorldStateDaily() : existing;
        if (existing == null) {
            daily.setId(IdWorker.getId());
            daily.setStateDate(today);
            daily.setGroupScope(GLOBAL_SCOPE);
        }
        daily.setStateCode(template.getCode());
        daily.setGeneratedAt(now);
        if (existing == null) {
            worldStateDailyMapper.insert(daily);
        } else {
            worldStateDailyMapper.updateById(daily);
        }

        recordChronicle(
                operatorPlayerId,
                "WORLD_STATE",
                "天象刷新：" + template.getName(),
                template.getSummary(),
                refreshPayload(previousCode, template)
        );
        return toStateResponse(daily, template);
    }

    public List<WorldChronicleResponse> recentChronicles(int limit) {
        int pageSize = Math.max(1, Math.min(50, limit));
        return worldChronicleMapper.selectPage(
                        Page.of(1, pageSize),
                        new LambdaQueryWrapper<WorldChronicle>()
                                .orderByDesc(WorldChronicle::getCreatedAt)
                )
                .getRecords()
                .stream()
                .map(this::toChronicleResponse)
                .toList();
    }

    public void recordChronicle(Long playerId, String eventType, String title, String content, String payloadJson) {
        try {
            WorldChronicle chronicle = new WorldChronicle();
            chronicle.setId(IdWorker.getId());
            chronicle.setEventType(eventType);
            chronicle.setPlayerId(playerId);
            chronicle.setTitle(title);
            chronicle.setContent(content);
            chronicle.setPayloadJson(payloadJson == null || payloadJson.isBlank() ? "{}" : payloadJson);
            chronicle.setCreatedAt(LocalDateTime.now());
            worldChronicleMapper.insert(chronicle);
        } catch (Exception exception) {
            throw new BusinessException("世界纪事保存失败");
        }
    }

    private WorldChronicleResponse toChronicleResponse(WorldChronicle chronicle) {
        return new WorldChronicleResponse(
                chronicle.getId(),
                chronicle.getEventType(),
                chronicle.getPlayerId(),
                chronicle.getTitle(),
                chronicle.getContent(),
                chronicle.getPayloadJson(),
                chronicle.getCreatedAt()
        );
    }

    private WorldStateDaily ensureTodayState() {
        LocalDate today = LocalDate.now();
        WorldStateDaily existing = selectTodayState(today);
        if (existing != null) {
            return existing;
        }

        WorldStateTemplate template = pickTemplate(today);
        WorldStateDaily daily = new WorldStateDaily();
        daily.setId(IdWorker.getId());
        daily.setStateDate(today);
        daily.setGroupScope(GLOBAL_SCOPE);
        daily.setStateCode(template.getCode());
        daily.setGeneratedAt(LocalDateTime.now());
        try {
            worldStateDailyMapper.insert(daily);
        } catch (DuplicateKeyException exception) {
            WorldStateDaily raced = waitForRacedTodayState(today);
            if (raced != null) {
                return raced;
            }
            throw new BusinessException("今日世界状态生成失败");
        }
        recordChronicleSafely(
                null,
                "WORLD_STATE",
                template.getName(),
                template.getSummary(),
                template.getModifierJson()
        );
        return daily;
    }

    private void recordChronicleSafely(Long playerId, String eventType, String title, String content, String payloadJson) {
        try {
            recordChronicle(playerId, eventType, title, content, payloadJson);
        } catch (BusinessException exception) {
            log.warn("World chronicle write skipped: {}", exception.getMessage());
        }
    }

    private WorldStateDaily selectTodayState(LocalDate today) {
        return worldStateDailyMapper.selectOne(new LambdaQueryWrapper<WorldStateDaily>()
                .eq(WorldStateDaily::getStateDate, today)
                .eq(WorldStateDaily::getGroupScope, GLOBAL_SCOPE)
                .last("LIMIT 1"));
    }

    private WorldStateDaily waitForRacedTodayState(LocalDate today) {
        for (int attempt = 0; attempt < TODAY_STATE_RACE_RETRY_COUNT; attempt++) {
            WorldStateDaily raced = selectTodayState(today);
            if (raced != null) {
                return raced;
            }
            try {
                Thread.sleep(TODAY_STATE_RACE_RETRY_MILLIS);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    private WorldStateTemplate pickTemplate(LocalDate today) {
        List<WorldStateTemplate> templates = worldStateTemplateMapper.selectList(new LambdaQueryWrapper<WorldStateTemplate>()
                .eq(WorldStateTemplate::getEnabled, 1));
        if (templates.isEmpty()) {
            throw new BusinessException("世界状态模板未配置");
        }
        List<WorldStateTemplate> ordered = templates.stream()
                .sorted(Comparator.comparing(WorldStateTemplate::getCode))
                .toList();
        int totalWeight = ordered.stream().mapToInt(template -> Math.max(1, template.getWeight())).sum();
        int cursor = (int) Math.floorMod(today.toEpochDay(), totalWeight);
        for (WorldStateTemplate template : ordered) {
            cursor -= Math.max(1, template.getWeight());
            if (cursor < 0) {
                return template;
            }
        }
        return ordered.get(0);
    }

    private WorldStateTemplate pickRefreshTemplate(String previousCode) {
        List<WorldStateTemplate> ordered = worldStateTemplateMapper.selectList(new LambdaQueryWrapper<WorldStateTemplate>()
                        .eq(WorldStateTemplate::getEnabled, 1))
                .stream()
                .sorted(Comparator.comparing(WorldStateTemplate::getCode))
                .toList();
        if (ordered.isEmpty()) {
            throw new BusinessException("世界状态模板未配置");
        }
        if (previousCode == null || ordered.size() == 1) {
            return ordered.get(0);
        }
        for (int index = 0; index < ordered.size(); index++) {
            if (previousCode.equals(ordered.get(index).getCode())) {
                return ordered.get((index + 1) % ordered.size());
            }
        }
        return ordered.get(0);
    }

    private WorldStateTemplate templateByCode(String code) {
        WorldStateTemplate template = worldStateTemplateMapper.selectOne(new LambdaQueryWrapper<WorldStateTemplate>()
                .eq(WorldStateTemplate::getCode, code)
                .eq(WorldStateTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("今日世界状态模板不存在");
        }
        return template;
    }

    private WorldStateResponse toStateResponse(WorldStateDaily daily, WorldStateTemplate template) {
        JsonNode modifier = readModifier(template.getModifierJson());
        return new WorldStateResponse(
                daily.getStateDate(),
                template.getCode(),
                template.getName(),
                template.getSummary(),
                readMultiplier(modifier, "cultivationRateMultiplier"),
                readMultiplier(modifier, "battleRewardMultiplier"),
                readMultiplier(modifier, "explorationRewardMultiplier"),
                readMultiplier(modifier, "explorationRiskMultiplier"),
                readMultiplier(modifier, "rareDropChanceMultiplier"),
                daily.getGeneratedAt()
        );
    }

    private JsonNode readModifier(String modifierJson) {
        try {
            JsonNode root = objectMapper.readTree(modifierJson);
            if (root == null || !root.isObject()) {
                throw new BusinessException("世界状态配置格式错误");
            }
            return root;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("世界状态配置解析失败");
        }
    }

    private String refreshPayload(String previousCode, WorldStateTemplate template) {
        try {
            return objectMapper.createObjectNode()
                    .put("previousCode", previousCode == null ? "" : previousCode)
                    .put("stateCode", template.getCode())
                    .put("stateName", template.getName())
                    .set("modifier", readModifier(template.getModifierJson()))
                    .toString();
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("世界状态刷新记录生成失败");
        }
    }

    private BigDecimal readMultiplier(JsonNode modifier, String field) {
        JsonNode value = modifier.path(field);
        if (value.isMissingNode()) {
            return BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP);
        }
        if (!value.isNumber()) {
            throw new BusinessException("世界状态倍率配置错误");
        }
        BigDecimal multiplier = value.decimalValue();
        if (multiplier.compareTo(BigDecimal.ZERO) <= 0 || multiplier.compareTo(BigDecimal.valueOf(3)) > 0) {
            throw new BusinessException("世界状态倍率超出范围");
        }
        return multiplier.setScale(2, RoundingMode.HALF_UP);
    }
}
