package com.xiuxian.game.material.service;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AuxiliaryMaterialRewardService {

    private static final List<String> AUXILIARY_CODES = List.of(
            "GOLD_PATTERN_STONE",
            "WOOD_PATTERN_SAND",
            "WATER_PATTERN_PEARL",
            "FIRE_PATTERN_CRYSTAL",
            "EARTH_PATTERN_JADE"
    );

    private final DirectRewardGrantService directRewardGrantService;

    public AuxiliaryMaterialRewardService(DirectRewardGrantService directRewardGrantService) {
        this.directRewardGrantService = directRewardGrantService;
    }

    public RewardSummary grantAuxiliaryMaterials(Long playerId, String sourceType, String sourceId, String reason, int count) {
        if (count <= 0) {
            return new RewardSummary(0L, 0L, List.of(), List.of());
        }
        int offset = Math.floorMod((playerId + ":" + sourceId).hashCode(), AUXILIARY_CODES.size());
        List<DirectRewardGrantService.DirectItemGrant> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String code = AUXILIARY_CODES.get((offset + i) % AUXILIARY_CODES.size());
            items.add(new DirectRewardGrantService.DirectItemGrant(code, 1));
        }
        return directRewardGrantService.grant(playerId, sourceType, sourceId, reason, 0L, 0L, items);
    }
}
