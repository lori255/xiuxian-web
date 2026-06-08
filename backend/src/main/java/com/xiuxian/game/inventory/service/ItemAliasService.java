package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.inventory.entity.ItemAlias;
import com.xiuxian.game.inventory.mapper.ItemAliasMapper;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ItemAliasService {

    private final ItemAliasMapper itemAliasMapper;

    public ItemAliasService(ItemAliasMapper itemAliasMapper) {
        this.itemAliasMapper = itemAliasMapper;
    }

    public String canonicalCode(String rawCode) {
        String normalized = normalize(rawCode);
        if (normalized.isBlank()) {
            return "";
        }
        return canonicalCodes(Set.of(normalized)).get(normalized);
    }

    public Map<String, String> canonicalCodes(Collection<String> rawCodes) {
        Set<String> normalizedCodes = new LinkedHashSet<>();
        if (rawCodes != null) {
            for (String rawCode : rawCodes) {
                String normalized = normalize(rawCode);
                if (!normalized.isBlank()) {
                    normalizedCodes.add(normalized);
                }
            }
        }
        if (normalizedCodes.isEmpty()) {
            return Map.of();
        }

        Map<String, String> canonicalByRawCode = new LinkedHashMap<>();
        for (String normalized : normalizedCodes) {
            canonicalByRawCode.put(normalized, normalized.toUpperCase(Locale.ROOT));
        }
        for (ItemAlias alias : itemAliasMapper.selectList(new LambdaQueryWrapper<ItemAlias>()
                .in(ItemAlias::getAliasCode, normalizedCodes)
                .eq(ItemAlias::getEnabled, 1))) {
            if (alias.getAliasCode() != null && alias.getCanonicalCode() != null && !alias.getCanonicalCode().isBlank()) {
                canonicalByRawCode.put(alias.getAliasCode(), alias.getCanonicalCode());
            }
        }
        return canonicalByRawCode;
    }

    private String normalize(String rawCode) {
        return rawCode == null ? "" : rawCode.trim();
    }
}
