package com.xiuxian.game.drop.source;

import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DropRuleSourceProvider {

    private final DropRuleItemMapper dropRuleItemMapper;
    private final SourcePresentationAssembler assembler;

    public DropRuleSourceProvider(DropRuleItemMapper dropRuleItemMapper, SourcePresentationAssembler assembler) {
        this.dropRuleItemMapper = dropRuleItemMapper;
        this.assembler = assembler;
    }

    public List<ItemSourceVO> npcDropSourcesFor(ItemTemplate item) {
        if (item == null || item.getCode() == null || item.getCode().isBlank()) {
            return List.of();
        }
        return dropRuleItemMapper.selectEnabledNpcItemSourcesByItemCode(item.getCode().toUpperCase()).stream()
                .map(this::toSource)
                .toList();
    }

    public List<ItemSourceVO> mapNodeDropSourcesFor(ItemTemplate item) {
        if (item == null || item.getCode() == null || item.getCode().isBlank()) {
            return List.of();
        }
        return dropRuleItemMapper.selectEnabledMapNodeItemSourcesByItemCode(item.getCode().toUpperCase()).stream()
                .map(this::toMapNodeSource)
                .toList();
    }

    private ItemSourceVO toSource(DropRuleItemMapper.NpcItemDropSourceRow row) {
        return assembler.source(
                "NPC_DROP",
                row.ownerId(),
                row.ownerCode(),
                row.ownerName(),
                detail(row),
                "/world?intent=ENCOUNTER",
                "前往挑战",
                List.of("战斗"),
                10,
                "DROP_RULE"
        );
    }

    private ItemSourceVO toMapNodeSource(DropRuleItemMapper.MapNodeItemDropSourceRow row) {
        // 根据 drop_channel 区分获取途径：GATHER=采集/探幽，SKILL_MANUAL=搜索
        String channel = row.dropChannel();
        String detail;
        String intent;
        String ctaLabel;
        if ("SKILL_MANUAL".equals(channel)) {
            detail = "搜索可获得功法玉简 " + row.targetName();
            intent = "/world?nodeId=" + row.ownerId() + "&intent=SEARCH";
            ctaLabel = "前往搜索";
        } else {
            // GATHER 或 null（兼容旧数据，默认视为 GATHER）
            detail = "采集/探幽可获得 " + row.targetName();
            intent = "/world?nodeId=" + row.ownerId() + "&intent=RESOURCE";
            ctaLabel = "前往地点";
        }
        return assembler.source(
                "MAP_NODE_DROP",
                row.ownerId(),
                row.ownerCode(),
                row.ownerName(),
                detail,
                intent,
                ctaLabel,
                List.of("地图"),
                20,
                "DROP_RULE"
        );
    }

    private String detail(DropRuleItemMapper.NpcItemDropSourceRow row) {
        StringBuilder detail = new StringBuilder("战胜后掉落，概率 ").append(probabilityText(row.probability()));
        String quantity = quantityText(row.quantityMin(), row.quantityMax());
        if (!quantity.isBlank()) {
            detail.append("，数量 ").append(quantity);
        }
        return detail.toString();
    }

    private String probabilityText(BigDecimal probability) {
        if (probability == null) {
            return "按规则";
        }
        if (probability.compareTo(BigDecimal.ONE) >= 0) {
            return "必定";
        }
        BigDecimal percent = probability.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return percent.toPlainString() + "%";
    }

    private String quantityText(Integer min, Integer max) {
        int safeMin = min == null || min < 1 ? 1 : min;
        int safeMax = max == null || max < safeMin ? safeMin : max;
        if (safeMin == 1 && safeMax == 1) {
            return "";
        }
        if (safeMin == safeMax) {
            return String.valueOf(safeMin);
        }
        return safeMin + "-" + safeMax;
    }
}
