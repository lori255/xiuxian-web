package com.xiuxian.game.exploration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.ranking.dto.RankingMetricRow;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PlayerExplorationSessionMapper extends BaseMapper<PlayerExplorationSession> {

    @Select("""
            SELECT player_id AS playerId,
                   COUNT(*) AS metricValue,
                   MAX(resolved_at) AS updatedAt
            FROM player_exploration_session
            WHERE status = 'RESOLVED'
            GROUP BY player_id
            ORDER BY metricValue DESC, updatedAt ASC
            LIMIT #{limit}
            """)
    List<RankingMetricRow> topResolvedExplorations(int limit);
}
