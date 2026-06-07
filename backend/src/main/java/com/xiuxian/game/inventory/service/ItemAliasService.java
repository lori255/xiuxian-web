package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.inventory.entity.ItemAlias;
import com.xiuxian.game.inventory.mapper.ItemAliasMapper;
import org.springframework.stereotype.Service;

@Service
public class ItemAliasService {

    private final ItemAliasMapper itemAliasMapper;

    public ItemAliasService(ItemAliasMapper itemAliasMapper) {
        this.itemAliasMapper = itemAliasMapper;
    }

    public String canonicalCode(String rawCode) {
        if (rawCode == null) {
            return "";
        }
        String normalized = rawCode.trim();
        if (normalized.isBlank()) {
            return "";
        }
        ItemAlias alias = itemAliasMapper.selectOne(new LambdaQueryWrapper<ItemAlias>()
                .eq(ItemAlias::getAliasCode, normalized)
                .eq(ItemAlias::getEnabled, 1)
                .last("LIMIT 1"));
        if (alias != null && alias.getCanonicalCode() != null && !alias.getCanonicalCode().isBlank()) {
            return alias.getCanonicalCode();
        }
        return normalized.toUpperCase();
    }
}
