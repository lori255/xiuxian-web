package com.xiuxian.game.drop.service;

import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DropRuleService {

    private final DropRuleItemMapper dropRuleItemMapper;

    public DropRuleService(DropRuleItemMapper dropRuleItemMapper) {
        this.dropRuleItemMapper = dropRuleItemMapper;
    }

    public List<DropRuleItemMapper.NpcItemDropSourceRow> enabledNpcItemSources(String itemCode) {
        if (itemCode == null || itemCode.isBlank()) {
            return List.of();
        }
        return dropRuleItemMapper.selectEnabledNpcItemSourcesByItemCode(itemCode.toUpperCase());
    }
}
