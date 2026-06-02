package com.xiuxian.game.progression.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.progression.entity.PlayerDailyTask;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerDailyTaskMapper extends BaseMapper<PlayerDailyTask> {

    @Insert("""
            <script>
            INSERT IGNORE INTO player_daily_task
                (id, player_id, task_code, progress, claimed, task_date)
            VALUES
            <foreach collection="tasks" item="task" separator=",">
                (#{task.id}, #{task.playerId}, #{task.taskCode}, #{task.progress}, #{task.claimed}, #{task.taskDate})
            </foreach>
            </script>
            """)
    int insertIgnoreBatch(@Param("tasks") List<PlayerDailyTask> tasks);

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
