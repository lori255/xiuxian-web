package com.xiuxian.game.inventory.source;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.sect.entity.SectShopItem;
import com.xiuxian.game.sect.mapper.SectShopItemMapper;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SectShopRelationProvider {

    private final SectShopItemMapper sectShopItemMapper;
    private final SourcePresentationAssembler assembler;

    public SectShopRelationProvider(SectShopItemMapper sectShopItemMapper, SourcePresentationAssembler assembler) {
        this.sectShopItemMapper = sectShopItemMapper;
        this.assembler = assembler;
    }

    public List<ItemSourceVO> sourcesFor(ItemTemplate item) {
        if (item == null || item.getId() == null) {
            return List.of();
        }
        return sectShopItemMapper.selectList(new LambdaQueryWrapper<SectShopItem>()
                        .eq(SectShopItem::getItemTemplateId, item.getId())
                        .eq(SectShopItem::getEnabled, 1))
                .stream()
                .map(this::toSource)
                .toList();
    }

    private ItemSourceVO toSource(SectShopItem item) {
        return assembler.source(
                "SECT_SHOP",
                item.getId(),
                null,
                "宗门商店",
                "宗门 " + item.getSectLevelRequired() + " 级，贡献 " + item.getCostContribution(),
                "/sect",
                "前往宗门",
                List.of("宗门"),
                50,
                "SECT_SHOP_RELATION"
        );
    }
}
