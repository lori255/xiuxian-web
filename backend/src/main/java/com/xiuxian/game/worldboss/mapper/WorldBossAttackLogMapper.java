package com.xiuxian.game.worldboss.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.worldboss.entity.WorldBossAttackLog;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface WorldBossAttackLogMapper extends BaseMapper<WorldBossAttackLog> {

    @Select("""
            SELECT COUNT(*)
            FROM world_boss_attack_log
            WHERE player_id = #{playerId}
              AND created_at >= #{from}
              AND created_at < #{to}
            """)
    int countPlayerAttacksBetween(
            @Param("playerId") Long playerId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
