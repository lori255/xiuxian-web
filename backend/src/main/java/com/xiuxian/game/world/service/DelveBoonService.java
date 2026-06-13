package com.xiuxian.game.world.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.world.entity.DelveBoonTemplate;
import com.xiuxian.game.world.entity.PlayerNodeDelve;
import com.xiuxian.game.world.mapper.DelveBoonTemplateMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDelveMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 探幽词条（临时增益）：单次探幽会话内生效的小构筑。
 *
 * <p>每深入 {@code delve.boon_interval_layers} 层提供一次「三选一」（会话种子驱动，刷新不重 roll），
 * 已选词条存 {@link PlayerNodeDelve#getBoonsJson()}，收手/过期随会话清空。词条对 yield/risk/setback 的
 * 修正在 WorldMapService 计算点统一聚合（与天象叠加，均有 ±cap）。</p>
 *
 * <p>自成一体：仅依赖 boon 模板与 delve mapper，由 WorldMapService 以可空字段注入消费，避免其多构造器改签名。</p>
 */
@Service
public class DelveBoonService {

    private final DelveBoonTemplateMapper boonTemplateMapper;
    private final PlayerNodeDelveMapper playerNodeDelveMapper;
    private final GameConfigService gameConfigService;
    private final ObjectMapper objectMapper;

    public DelveBoonService(
            DelveBoonTemplateMapper boonTemplateMapper,
            PlayerNodeDelveMapper playerNodeDelveMapper,
            GameConfigService gameConfigService,
            ObjectMapper objectMapper
    ) {
        this.boonTemplateMapper = boonTemplateMapper;
        this.playerNodeDelveMapper = playerNodeDelveMapper;
        this.gameConfigService = gameConfigService;
        this.objectMapper = objectMapper;
    }

    /** 当前层是否到了发词条的节点（每 interval 层一次，基于当前深度）。 */
    public boolean isBoonLayer(PlayerNodeDelve delve) {
        if (delve == null) {
            return false;
        }
        int interval = Math.max(1, gameConfigService.intValue("delve.boon_interval_layers", 2));
        int depth = delve.getCurrentDepth() == null ? 0 : delve.getCurrentDepth();
        return depth > 0 && depth % interval == 0;
    }

    /**
     * 基于会话种子 + 当前深度，确定性地生成本次的三选一候选（刷新页面不变）。
     * 已选满（该层已 roll 过）时返回空列表。
     */
    public List<DelveBoonTemplate> rollChoices(PlayerNodeDelve delve) {
        List<DelveBoonTemplate> pool = boonTemplateMapper.selectList(new LambdaQueryWrapper<DelveBoonTemplate>()
                .eq(DelveBoonTemplate::getEnabled, 1));
        if (pool.isEmpty()) {
            return List.of();
        }
        long seed = (delve.getSessionSeed() == null ? 0L : delve.getSessionSeed())
                + 31L * (delve.getCurrentDepth() == null ? 0 : delve.getCurrentDepth());
        Random rng = new Random(seed);
        int wC = gameConfigService.intValue("delve.boon_rarity_weight_common", 70);
        int wR = gameConfigService.intValue("delve.boon_rarity_weight_rare", 25);
        int wE = gameConfigService.intValue("delve.boon_rarity_weight_epic", 5);

        List<DelveBoonTemplate> picks = new ArrayList<>();
        List<DelveBoonTemplate> remaining = new ArrayList<>(pool);
        for (int i = 0; i < 3 && !remaining.isEmpty(); i++) {
            String rarity = rollRarity(rng, wC, wR, wE);
            List<DelveBoonTemplate> band = remaining.stream().filter(b -> rarity.equalsIgnoreCase(b.getRarity())).toList();
            if (band.isEmpty()) {
                band = remaining;
            }
            DelveBoonTemplate pick = weightedPick(band, rng);
            picks.add(pick);
            remaining.remove(pick);
        }
        return picks;
    }

    /** 选择一个词条加入本次会话。校验该词条在当前层候选内，防止越权选取。 */
    @Transactional
    public void chooseBoon(PlayerNodeDelve delve, String boonCode) {
        if (!isBoonLayer(delve)) {
            throw new BusinessException("当前层无可选词条", "DELVE_NO_BOON_LAYER");
        }
        List<DelveBoonTemplate> choices = rollChoices(delve);
        DelveBoonTemplate chosen = choices.stream()
                .filter(b -> b.getCode().equals(boonCode))
                .findFirst()
                .orElseThrow(() -> new BusinessException("该词条不在本层候选内", "DELVE_BOON_NOT_OFFERED"));
        List<String> owned = ownedBoonCodes(delve);
        // 同一层只能选一次：用「深度标记」防重复，存为 code@depth。
        String marker = chosen.getCode() + "@" + delve.getCurrentDepth();
        if (owned.stream().anyMatch(c -> c.endsWith("@" + delve.getCurrentDepth()))) {
            throw new BusinessException("本层已选过词条", "DELVE_BOON_ALREADY_CHOSEN");
        }
        owned.add(marker);
        delve.setBoonsJson(writeCodes(owned));
        playerNodeDelveMapper.updateById(delve);
    }

    /** 本次会话已选词条对产出的聚合百分比（含 cap）。 */
    public int aggregateYieldPercent(PlayerNodeDelve delve) {
        int sum = sumEffect(delve, "yieldPercent");
        return capped(sum);
    }

    /** 本次会话已选词条对风险增量的聚合平点修正（负为降低；含 cap）。 */
    public int aggregateRiskFlat(PlayerNodeDelve delve) {
        int sum = sumEffect(delve, "riskFlat");
        int cap = gameConfigService.intValue("delve.boon_cap_percent", 60);
        return Math.max(-cap, Math.min(cap, sum));
    }

    /** 遇挫保留率加成百分比（含 cap）。 */
    public int aggregateSetbackKeepPercent(PlayerNodeDelve delve) {
        return capped(sumEffect(delve, "setbackKeepPercent"));
    }

    /** 复杂事件触发率加成百分比（含 cap）。 */
    public int aggregateComplexEventPercent(PlayerNodeDelve delve) {
        return capped(sumEffect(delve, "complexEventPercent"));
    }

    /** 是否拥有「遇挫必保全」词条。 */
    public boolean hasSetbackImmune(PlayerNodeDelve delve) {
        return anyBoolEffect(delve, "setbackImmune");
    }

    /** 辅料掉落加成件数。 */
    public int aggregateAuxBonus(PlayerNodeDelve delve) {
        return Math.max(0, sumEffect(delve, "auxBonus"));
    }

    // ===== 内部 =====

    private int sumEffect(PlayerNodeDelve delve, String key) {
        int sum = 0;
        for (DelveBoonTemplate b : ownedTemplates(delve)) {
            JsonNode eff = readJson(b.getEffectJson());
            sum += eff.path(key).asInt(0);
        }
        return sum;
    }

    private boolean anyBoolEffect(PlayerNodeDelve delve, String key) {
        for (DelveBoonTemplate b : ownedTemplates(delve)) {
            if (readJson(b.getEffectJson()).path(key).asBoolean(false)) {
                return true;
            }
        }
        return false;
    }

    private List<DelveBoonTemplate> ownedTemplates(PlayerNodeDelve delve) {
        List<String> codes = ownedBoonCodes(delve).stream()
                .map(c -> c.contains("@") ? c.substring(0, c.indexOf('@')) : c)
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            return List.of();
        }
        return boonTemplateMapper.selectList(new LambdaQueryWrapper<DelveBoonTemplate>()
                .in(DelveBoonTemplate::getCode, codes));
    }

    private List<String> ownedBoonCodes(PlayerNodeDelve delve) {
        List<String> codes = new ArrayList<>();
        JsonNode arr = readJson(delve.getBoonsJson());
        if (arr != null && arr.isArray()) {
            for (JsonNode n : arr) {
                String c = n.asText("");
                if (!c.isBlank()) {
                    codes.add(c);
                }
            }
        }
        return codes;
    }

    private int capped(int value) {
        int cap = gameConfigService.intValue("delve.boon_cap_percent", 60);
        return Math.max(0, Math.min(cap, value));
    }

    private String rollRarity(Random rng, int wC, int wR, int wE) {
        int total = Math.max(1, wC + wR + wE);
        int r = rng.nextInt(total);
        if (r < wC) {
            return "COMMON";
        }
        if (r < wC + wR) {
            return "RARE";
        }
        return "EPIC";
    }

    private DelveBoonTemplate weightedPick(List<DelveBoonTemplate> band, Random rng) {
        int total = band.stream().mapToInt(b -> Math.max(1, b.getWeight() == null ? 1 : b.getWeight())).sum();
        int r = rng.nextInt(Math.max(1, total));
        int acc = 0;
        for (DelveBoonTemplate b : band) {
            acc += Math.max(1, b.getWeight() == null ? 1 : b.getWeight());
            if (r < acc) {
                return b;
            }
        }
        return band.get(band.size() - 1);
    }

    private String writeCodes(List<String> codes) {
        try {
            return objectMapper.writeValueAsString(codes);
        } catch (Exception e) {
            return "[]";
        }
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }
}
