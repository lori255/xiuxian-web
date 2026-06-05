package com.xiuxian.game.worldboss.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.worldboss.entity.WorldBossSpawn;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WorldBossSpawnMapper extends BaseMapper<WorldBossSpawn> {

    @Select("""
            SELECT *
            FROM world_boss_spawn
            WHERE status IN ('ACTIVE', 'DEFEATED')
              AND ends_at > #{now}
            ORDER BY started_at DESC
            LIMIT 1
            FOR UPDATE
            """)
    WorldBossSpawn selectActiveForUpdate(@Param("now") LocalDateTime now);

    @Update("""
            UPDATE world_boss_spawn
            SET status = 'EXPIRED',
                updated_at = CURRENT_TIMESTAMP
            WHERE status IN ('ACTIVE', 'DEFEATED')
              AND ends_at <= #{now}
            """)
    int expireOldActive(@Param("now") LocalDateTime now);
}
