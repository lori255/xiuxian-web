package com.xiuxian.game.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.world.entity.PlayerNodeDiscovery;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PlayerNodeDiscoveryMapper extends BaseMapper<PlayerNodeDiscovery> {

    @Insert("""
            INSERT INTO player_node_discovery (player_id, node_id, discovery_level, explore_depth, unlock_source, discovered_at, last_visited_at)
            VALUES (#{playerId}, #{nodeId}, #{discoveryLevel}, #{exploreDepth}, #{unlockSource}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE
                discovery_level = IF(discovery_level = 'EXPLORED', discovery_level, VALUES(discovery_level)),
                explore_depth = GREATEST(explore_depth, #{exploreDepth}),
                last_visited_at = CURRENT_TIMESTAMP,
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsertDiscovery(
            @Param("playerId") Long playerId,
            @Param("nodeId") Long nodeId,
            @Param("discoveryLevel") String discoveryLevel,
            @Param("exploreDepth") Integer exploreDepth,
            @Param("unlockSource") String unlockSource
    );
}
