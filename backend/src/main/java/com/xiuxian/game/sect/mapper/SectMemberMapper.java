package com.xiuxian.game.sect.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.ranking.dto.RankingMetricRow;
import com.xiuxian.game.sect.entity.SectMember;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SectMemberMapper extends BaseMapper<SectMember> {

    @Update("""
            UPDATE sect_member
            SET contribution = contribution + #{amount},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{memberId}
            """)
    int addContribution(@Param("memberId") Long memberId, @Param("amount") long amount);

    @Update("""
            UPDATE sect_member
            SET contribution = contribution - #{amount},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{memberId}
              AND contribution >= #{amount}
            """)
    int spendContribution(@Param("memberId") Long memberId, @Param("amount") long amount);

    @Select("""
            SELECT player_id AS playerId,
                   contribution AS metricValue,
                   updated_at AS updatedAt
            FROM sect_member
            WHERE contribution > 0
            ORDER BY contribution DESC, updated_at ASC
            LIMIT #{limit}
            """)
    List<RankingMetricRow> topContribution(int limit);
}
