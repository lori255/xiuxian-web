package com.xiuxian.game.world.service;

import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class WorldService {

    private final MapRegionMapper mapRegionMapper;

    public WorldService(MapRegionMapper mapRegionMapper) {
        this.mapRegionMapper = mapRegionMapper;
    }

    public List<MapRegion> listRegions() {
        return mapRegionMapper.selectList(null);
    }

    public BigDecimal cultivationRate(Long regionId) {
        if (regionId == null) {
            return BigDecimal.ONE;
        }
        MapRegion region = mapRegionMapper.selectById(regionId);
        return region == null ? BigDecimal.ONE : region.getCultivationRate();
    }
}
