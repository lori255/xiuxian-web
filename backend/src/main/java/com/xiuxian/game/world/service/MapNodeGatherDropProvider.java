package com.xiuxian.game.world.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;

/**
 * 地图节点 GATHER 掉落定义读取：drop_rule(MAP_NODE, GATHER) + drop_rule_item。
 * 替代旧 map_node_item_drop 表的全部读取场景（采集产物、探幽物产、动作可用性判定）。
 * 与旧 toResourceDrop 行为一致：每次读取时在 quantity_min/max 间掷出具体数量。
 */
@Service
public class MapNodeGatherDropProvider {

    private static final String OWNER_TYPE_MAP_NODE = "MAP_NODE";
    private static final String CHANNEL_GATHER = "GATHER";
    private static final String TARGET_TYPE_ITEM = "ITEM";

    private final DropRuleMapper dropRuleMapper;
    private final DropRuleItemMapper dropRuleItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;

    public MapNodeGatherDropProvider(
            DropRuleMapper dropRuleMapper,
            DropRuleItemMapper dropRuleItemMapper,
            ItemTemplateMapper itemTemplateMapper
    ) {
        this.dropRuleMapper = dropRuleMapper;
        this.dropRuleItemMapper = dropRuleItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
    }

    public record GatherDrop(String itemCode, String itemName, int quantity, int weight) {
    }

    public List<GatherDrop> enabledGatherDrops(Long nodeId) {
        if (nodeId == null) {
            return List.of();
        }
        List<DropRule> rules = dropRuleMapper.selectList(new LambdaQueryWrapper<DropRule>()
                .eq(DropRule::getOwnerType, OWNER_TYPE_MAP_NODE)
                .eq(DropRule::getOwnerId, nodeId)
                .eq(DropRule::getDropChannel, CHANNEL_GATHER)
                .eq(DropRule::getEnabled, 1));
        if (rules.isEmpty()) {
            return List.of();
        }
        List<DropRuleItem> items = dropRuleItemMapper.selectList(new LambdaQueryWrapper<DropRuleItem>()
                .in(DropRuleItem::getDropRuleId, rules.stream().map(DropRule::getId).toList())
                .eq(DropRuleItem::getTargetType, TARGET_TYPE_ITEM)
                .eq(DropRuleItem::getEnabled, 1)
                .orderByAsc(DropRuleItem::getPriority)
                .orderByAsc(DropRuleItem::getId));
        if (items.isEmpty()) {
            return List.of();
        }
        Map<String, String> namesByCode = itemNames(items);
        List<GatherDrop> drops = new ArrayList<>();
        for (DropRuleItem item : items) {
            String code = item.getTargetCode();
            if (code == null || code.isBlank()) {
                continue;
            }
            int min = Math.max(1, item.getQuantityMin() == null ? 1 : item.getQuantityMin());
            int max = Math.max(min, item.getQuantityMax() == null ? min : item.getQuantityMax());
            int quantity = min == max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);
            int weight = Math.max(0, item.getWeight() == null ? 0 : item.getWeight());
            drops.add(new GatherDrop(code, namesByCode.getOrDefault(code, code), quantity, weight));
        }
        return drops;
    }

    private Map<String, String> itemNames(List<DropRuleItem> items) {
        Set<String> codes = new HashSet<>();
        for (DropRuleItem item : items) {
            if (item.getTargetCode() != null && !item.getTargetCode().isBlank()) {
                codes.add(item.getTargetCode());
            }
        }
        if (codes.isEmpty()) {
            return Map.of();
        }
        Map<String, String> names = new HashMap<>();
        for (ItemTemplate template : itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                .in(ItemTemplate::getCode, codes))) {
            if (template.getCode() != null && template.getName() != null) {
                names.put(template.getCode(), template.getName());
            }
        }
        return names;
    }
}
