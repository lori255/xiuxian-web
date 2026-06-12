package com.xiuxian.game.sky.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.sky.dto.SkyPhenomenonResponse;
import com.xiuxian.game.sky.dto.SkyPhenomenonSummary;
import com.xiuxian.game.sky.entity.SkyPhenomenonTemplate;
import com.xiuxian.game.sky.entity.WorldSkyPhenomenon;
import com.xiuxian.game.sky.mapper.SkyPhenomenonTemplateMapper;
import com.xiuxian.game.sky.mapper.WorldSkyPhenomenonMapper;
import com.xiuxian.game.world.service.WorldService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkyPhenomenonService {

    private final SkyPhenomenonTemplateMapper templateMapper;
    private final WorldSkyPhenomenonMapper dailyMapper;
    private final GameConfigService gameConfigService;
    private final WorldService worldService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public SkyPhenomenonService(
            SkyPhenomenonTemplateMapper templateMapper,
            WorldSkyPhenomenonMapper dailyMapper,
            GameConfigService gameConfigService,
            WorldService worldService,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.templateMapper = templateMapper;
        this.dailyMapper = dailyMapper;
        this.gameConfigService = gameConfigService;
        this.worldService = worldService;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public SkyPhenomenonResponse today() {
        LocalDate today = LocalDate.now(clock);
        List<WorldSkyPhenomenon> activeRows = activeRows(today);
        if (activeRows.isEmpty()) {
            activeRows = createTodayRows(today);
        }
        Map<String, SkyPhenomenonTemplate> templates = enabledTemplates().stream()
                .collect(Collectors.toMap(SkyPhenomenonTemplate::getCode, Function.identity(), (left, right) -> left));
        List<SkyPhenomenonSummary> summaries = activeRows.stream()
                .sorted(Comparator.comparing(WorldSkyPhenomenon::getPhenomenonCode))
                .map(row -> templates.get(row.getPhenomenonCode()))
                .filter(template -> template != null)
                .map(this::toSummary)
                .toList();
        return new SkyPhenomenonResponse(today, summaries);
    }

    public List<SkyPhenomenonEffect> activeEffects(String type) {
        String normalized = normalize(type);
        List<SkyPhenomenonEffect> effects = new ArrayList<>();
        for (SkyPhenomenonSummary ignored : today().phenomena()) {
            // today() ensures rows exist; parse from templates for typed fields.
        }
        Set<String> activeCodes = activeRows(LocalDate.now(clock)).stream()
                .map(WorldSkyPhenomenon::getPhenomenonCode)
                .collect(Collectors.toSet());
        for (SkyPhenomenonTemplate template : enabledTemplates()) {
            if (!activeCodes.contains(template.getCode())) {
                continue;
            }
            effects.addAll(parseEffects(template).stream()
                    .filter(effect -> normalize(effect.type()).equals(normalized))
                    .toList());
        }
        return effects;
    }

    private List<WorldSkyPhenomenon> activeRows(LocalDate date) {
        return dailyMapper.selectList(new LambdaQueryWrapper<WorldSkyPhenomenon>()
                .eq(WorldSkyPhenomenon::getActiveDate, date));
    }

    private List<WorldSkyPhenomenon> createTodayRows(LocalDate date) {
        List<SkyPhenomenonTemplate> templates = enabledTemplates();
        if (templates.isEmpty()) {
            return List.of();
        }
        int dailyCount = Math.max(1, gameConfigService.intValue("sky.daily_count", 2));
        int targetCount = Math.min(dailyCount, templates.size());
        int cursorSeed = Math.floorMod((int) date.toEpochDay(), Math.max(1, totalWeight(templates)));
        List<SkyPhenomenonTemplate> selected = new ArrayList<>();
        Set<String> used = new HashSet<>();
        int cursor = cursorSeed;
        while (selected.size() < targetCount) {
            SkyPhenomenonTemplate template = selectByWeight(templates, cursor++);
            if (template != null && used.add(template.getCode())) {
                selected.add(template);
            }
        }
        List<WorldSkyPhenomenon> rows = new ArrayList<>();
        for (SkyPhenomenonTemplate template : selected) {
            WorldSkyPhenomenon row = new WorldSkyPhenomenon();
            row.setId(IdWorker.getId());
            row.setPhenomenonCode(template.getCode());
            row.setActiveDate(date);
            row.setCreatedAt(LocalDateTime.now(clock));
            dailyMapper.insert(row);
            rows.add(row);
        }
        if (!selected.isEmpty()) {
            worldService.recordChronicle(null, "SKY_PHENOMENON", "天象灵潮刷新",
                    selected.stream().map(SkyPhenomenonTemplate::getName).collect(Collectors.joining("、")), "{}");
        }
        return rows;
    }

    private List<SkyPhenomenonTemplate> enabledTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<SkyPhenomenonTemplate>()
                        .eq(SkyPhenomenonTemplate::getEnabled, 1))
                .stream()
                .sorted(Comparator.comparing(SkyPhenomenonTemplate::getCode))
                .toList();
    }

    private SkyPhenomenonTemplate selectByWeight(List<SkyPhenomenonTemplate> templates, int ticketSeed) {
        int total = totalWeight(templates);
        int ticket = Math.floorMod(ticketSeed, total);
        for (SkyPhenomenonTemplate template : templates) {
            ticket -= Math.max(1, template.getWeight() == null ? 1 : template.getWeight());
            if (ticket < 0) {
                return template;
            }
        }
        return templates.get(0);
    }

    private int totalWeight(List<SkyPhenomenonTemplate> templates) {
        return templates.stream().mapToInt(template -> Math.max(1, template.getWeight() == null ? 1 : template.getWeight())).sum();
    }

    private SkyPhenomenonSummary toSummary(SkyPhenomenonTemplate template) {
        return new SkyPhenomenonSummary(
                template.getCode(),
                template.getName(),
                template.getDescription(),
                parseEffects(template).stream().map(this::effectSummary).toList()
        );
    }

    private List<SkyPhenomenonEffect> parseEffects(SkyPhenomenonTemplate template) {
        try {
            JsonNode root = objectMapper.readTree(template.getEffectJson());
            if (!root.isArray()) {
                throw new BusinessException("天象效果配置格式错误");
            }
            List<SkyPhenomenonEffect> effects = new ArrayList<>();
            int cap = Math.max(0, gameConfigService.intValue("sky.effect_percent_cap", 15));
            for (JsonNode node : root) {
                String effectType = node.path("type").asText("");
                if (effectType.isBlank()) {
                    continue;
                }
                Integer percent = node.has("percent") ? clamp(node.path("percent").asInt(), cap) : null;
                Integer extraCount = node.has("extraCount") ? Math.min(1, Math.max(0, node.path("extraCount").asInt())) : null;
                effects.add(new SkyPhenomenonEffect(
                        template.getCode(),
                        effectType,
                        node.path("element").asText(""),
                        node.path("professionCode").asText(""),
                        node.path("itemTag").asText(""),
                        percent,
                        extraCount
                ));
            }
            return effects;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("天象效果配置解析失败");
        }
    }

    private int clamp(int value, int cap) {
        return Math.max(-cap, Math.min(cap, value));
    }

    private String effectSummary(SkyPhenomenonEffect effect) {
        String value = effect.percent() == null ? "" : (effect.percent() > 0 ? "+" : "") + effect.percent() + "%";
        return switch (normalize(effect.type())) {
            case "BATTLE_ELEMENT_DAMAGE" -> elementLabel(effect.element()) + "系伤害" + value;
            case "CRAFT_OUTPUT_BONUS" -> professionLabel(effect.professionCode()) + "产出+" + (effect.extraCount() == null ? 0 : effect.extraCount());
            case "DROP_RATE" -> dropTagLabel(effect.itemTag()) + "掉落" + value;
            case "DELVE_RISK" -> "探幽风险" + value;
            case "DELVE_COMPLEX_EVENT" -> "探幽事件" + value;
            case "MARKET_FEE" -> "坊市手续费" + value;
            default -> effect.type() + value;
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String elementLabel(String element) {
        return switch (normalize(element)) {
            case "METAL" -> "金";
            case "WOOD" -> "木";
            case "WATER" -> "水";
            case "FIRE" -> "火";
            case "EARTH" -> "土";
            case "WIND" -> "风";
            case "ICE" -> "冰";
            case "THUNDER" -> "雷";
            default -> element == null ? "" : element;
        };
    }

    private String professionLabel(String professionCode) {
        return switch (normalize(professionCode)) {
            case "ALCHEMY" -> "炼丹";
            case "ARTIFACT" -> "炼器";
            case "TALISMAN" -> "制符";
            default -> professionCode == null ? "" : professionCode;
        };
    }

    private String dropTagLabel(String itemTag) {
        return switch (normalize(itemTag)) {
            case "ALL" -> "全部";
            case "HERB" -> "草药";
            case "ORE" -> "矿料";
            default -> itemTag == null ? "" : itemTag;
        };
    }
}
