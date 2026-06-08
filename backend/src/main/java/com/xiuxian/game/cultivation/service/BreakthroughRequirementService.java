package com.xiuxian.game.cultivation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cultivation.dto.BreakthroughMaterialResponse;
import com.xiuxian.game.cultivation.entity.BreakthroughRequirement;
import com.xiuxian.game.cultivation.mapper.BreakthroughRequirementMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.player.entity.Player;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BreakthroughRequirementService {

    private final BreakthroughRequirementMapper breakthroughRequirementMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemCatalogSourceService itemCatalogSourceService;

    public BreakthroughRequirementService(
            BreakthroughRequirementMapper breakthroughRequirementMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerItemMapper playerItemMapper,
            ItemCatalogSourceService itemCatalogSourceService
    ) {
        this.breakthroughRequirementMapper = breakthroughRequirementMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemCatalogSourceService = itemCatalogSourceService;
    }

    public List<BreakthroughMaterialResponse> materialStatus(Long playerId, Player player) {
        return requirements(player).stream()
                .map(requirement -> {
                    ItemTemplate template = requireTemplate(requirement);
                    int ownedQuantity = ownedQuantity(playerId, template.getId());
                    return new BreakthroughMaterialResponse(
                            template.getCode(),
                            template.getName(),
                            template.getItemType(),
                            template.getRarity(),
                            requirement.getQuantity(),
                            ownedQuantity,
                            ownedQuantity >= requirement.getQuantity(),
                            itemCatalogSourceService.sourcesForCode(template.getCode())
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

    private List<BreakthroughRequirement> requirements(Player player) {
        String realm = player.getRealm();
        if (realm == null || realm.isBlank()) {
            return List.of();
        }
        int realmLevel = player.getRealmLevel() == null ? 0 : player.getRealmLevel();
        List<BreakthroughRequirement> configured = breakthroughRequirementMapper.selectEnabledBySourceRealm(realm);
        if (configured == null) {
            return List.of();
        }
        return configured.stream()
                .filter(requirement -> realmLevel >= Math.max(1, requirement.getMinRealmLevel() == null ? 9 : requirement.getMinRealmLevel()))
                .toList();
    }

    private ItemTemplate requireTemplate(BreakthroughRequirement requirement) {
        ItemTemplate template = itemTemplateMapper.selectById(requirement.getItemTemplateId());
        if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
            String code = requirement.getItemCode() == null || requirement.getItemCode().isBlank()
                    ? String.valueOf(requirement.getItemTemplateId())
                    : requirement.getItemCode();
            throw new BusinessException("突破材料配置不存在：" + code);
        }
        return template;
    }

    private ItemTemplate requireTemplate(String code) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .eq(ItemTemplate::getEnabled, 1)
                .last("LIMIT 1"));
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
}
