package com.xiuxian.game.battle.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.ranking.dto.RankingMetricRow;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BattleRecordMapper extends BaseMapper<BattleRecord> {

    @Select("""
            SELECT attacker_id AS playerId,
                   COUNT(*) AS metricValue,
                   MAX(created_at) AS updatedAt
            FROM battle_record
            WHERE winner_id = attacker_id
            GROUP BY attacker_id
            ORDER BY metricValue DESC, updatedAt ASC
            LIMIT #{limit}
            """)
    List<RankingMetricRow> topBattleWins(int limit);
}
