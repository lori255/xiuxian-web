package com.xiuxian.game.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.ranking.dto.RankingMetricRow;
import com.xiuxian.game.world.entity.PlayerNodeDiscovery;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerNodeDiscoveryMapper extends BaseMapper<PlayerNodeDiscovery> {

    /** 探幽榜：按玩家征服地标数量排序（并列看探明深度总和）。 */
    @Select("""
            SELECT player_id AS playerId,
                   SUM(CASE WHEN discovery_level = 'CONQUERED' THEN 1 ELSE 0 END) AS metricValue,
                   MAX(updated_at) AS updatedAt
            FROM player_node_discovery
            GROUP BY player_id
            HAVING metricValue > 0
            ORDER BY metricValue DESC, SUM(COALESCE(explore_depth, 0)) DESC, MAX(updated_at) ASC
            LIMIT #{limit}
            """)
    List<RankingMetricRow> topConquered(@Param("limit") int limit);

    @Insert("""
            INSERT INTO player_node_discovery (player_id, node_id, discovery_level, explore_depth, unlock_source, discovered_at, last_visited_at)
            VALUES (#{playerId}, #{nodeId}, #{discoveryLevel}, #{exploreDepth}, #{unlockSource}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE
                discovery_level = IF(discovery_level IN ('EXPLORED', 'CONQUERED'), discovery_level, VALUES(discovery_level)),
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

    @Update("""
            UPDATE player_node_discovery
            SET explore_depth = LEAST(#{maxDepth}, COALESCE(explore_depth, 0) + 1),
                last_visited_at = CURRENT_TIMESTAMP,
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId} AND node_id = #{nodeId}
              AND COALESCE(explore_depth, 0) < #{maxDepth}
            """)
    int advanceDepth(
            @Param("playerId") Long playerId,
            @Param("nodeId") Long nodeId,
            @Param("maxDepth") Integer maxDepth
    );

    @Update("""
            UPDATE player_node_discovery
            SET discovery_level = 'CONQUERED',
                explore_depth = GREATEST(COALESCE(explore_depth, 0), #{maxDepth}),
                last_visited_at = CURRENT_TIMESTAMP,
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId} AND node_id = #{nodeId}
            """)
    int markConquered(
            @Param("playerId") Long playerId,
            @Param("nodeId") Long nodeId,
            @Param("maxDepth") Integer maxDepth
    );
}
