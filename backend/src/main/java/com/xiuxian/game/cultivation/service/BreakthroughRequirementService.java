package com.xiuxian.game.cultivation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cultivation.dto.BreakthroughMaterialResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.entity.Player;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BreakthroughRequirementService {

    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;

    public BreakthroughRequirementService(ItemTemplateMapper itemTemplateMapper, PlayerItemMapper playerItemMapper) {
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
    }

    public List<BreakthroughMaterialResponse> materialStatus(Long playerId, Player player) {
        return requirements(player).stream()
                .map(requirement -> {
                    ItemTemplate template = requireTemplate(requirement.itemCode());
                    int ownedQuantity = ownedQuantity(playerId, template.getId());
                    return new BreakthroughMaterialResponse(
                            template.getCode(),
                            template.getName(),
                            template.getItemType(),
                            template.getRarity(),
                            requirement.quantity(),
                            ownedQuantity,
                            ownedQuantity >= requirement.quantity(),
                            template.getSourceText()
                    );
                })
                .toList();
    }

    public void consume(Long playerId, Player player) {
        List<BreakthroughMaterialResponse> statuses = materialStatus(playerId, player);
        List<String> missing = statuses.stream()
                .filter(status -> !status.sufficient())
                .map(status -> status.name() + " " + status.ownedQuantity() + "/" + status.requiredQuantity())
                .toList();
        if (!missing.isEmpty()) {
            throw new BusinessException("突破材料不足：" + String.join("，", missing));
        }

        for (BreakthroughMaterialResponse status : statuses) {
            ItemTemplate template = requireTemplate(status.code());
            consumeTemplate(playerId, template.getId(), status.requiredQuantity());
        }
    }

    private List<MaterialRequirement> requirements(Player player) {
        if (player.getRealmLevel() == null || player.getRealmLevel() < 9) {
            return List.of();
        }
        return switch (player.getRealm()) {
            case "QI_REFINING" -> List.of(
                    new MaterialRequirement("BREAKTHROUGH_PILL", 1)
            );
            case "FOUNDATION" -> List.of(
                    new MaterialRequirement("CORE_SEED_PILL", 1),
                    new MaterialRequirement("ASH_HEART_CINDER", 1),
                    new MaterialRequirement("RUIN_SWORD_FRAGMENT", 1)
            );
            case "GOLDEN_CORE" -> List.of(
                    new MaterialRequirement("MINOR_MERIDIAN_PILL", 2),
                    new MaterialRequirement("MIST_JADE_CHARM", 1),
                    new MaterialRequirement("RUIN_SWORD_FRAGMENT", 3)
            );
            default -> List.of();
        };
    }

    private ItemTemplate requireTemplate(String code) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .eq(ItemTemplate::getEnabled, 1));
        if (template == null) {
            throw new BusinessException("突破材料配置不存在：" + code);
        }
        return template;
    }

    private int ownedQuantity(Long playerId, Long itemTemplateId) {
        return playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .eq(PlayerItem::getItemTemplateId, itemTemplateId)
                        .gt(PlayerItem::getQuantity, 0))
                .stream()
                .map(PlayerItem::getQuantity)
                .reduce(0, Integer::sum);
    }

    private void consumeTemplate(Long playerId, Long itemTemplateId, int quantity) {
        int remaining = quantity;
        List<PlayerItem> stacks = new ArrayList<>(playerItemMapper.selectList(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, itemTemplateId)
                .gt(PlayerItem::getQuantity, 0)
                .orderByAsc(PlayerItem::getId)));
        for (PlayerItem stack : stacks) {
            if (remaining <= 0) {
                return;
            }
            int consumed = Math.min(remaining, stack.getQuantity());
            int updated = playerItemMapper.decrementQuantity(stack.getId(), playerId, consumed);
            if (updated != 1) {
                throw new BusinessException("突破材料已变化，请重试");
            }
            remaining -= consumed;
        }
        if (remaining > 0) {
            throw new BusinessException("突破材料不足");
        }
    }

    private record MaterialRequirement(String itemCode, int quantity) {
    }
}
