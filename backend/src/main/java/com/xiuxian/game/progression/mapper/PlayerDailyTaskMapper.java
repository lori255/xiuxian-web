package com.xiuxian.game.progression.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.progression.entity.PlayerDailyTask;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerDailyTaskMapper extends BaseMapper<PlayerDailyTask> {

    @Update("""
            UPDATE player_daily_task
            SET progress = CASE
                    WHEN progress + #{value} >= #{targetCount} THEN #{targetCount}
                    ELSE progress + #{value}
                END,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
              AND player_id = #{playerId}
              AND task_code = #{taskCode}
              AND task_date = #{taskDate}
              AND progress < #{targetCount}
            """)
    int incrementProgress(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("taskCode") String taskCode,
            @Param("taskDate") LocalDate taskDate,
            @Param("value") int value,
            @Param("targetCount") int targetCount
    );
}
