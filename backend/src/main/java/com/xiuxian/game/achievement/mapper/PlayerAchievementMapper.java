package com.xiuxian.game.achievement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.achievement.entity.PlayerAchievement;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerAchievementMapper extends BaseMapper<PlayerAchievement> {

    @Insert("""
            INSERT INTO player_achievement (id, player_id, achievement_code, progress, completed, completed_at)
            VALUES (#{id}, #{playerId}, #{achievementCode}, #{progress}, #{completed}, #{completedAt})
            ON DUPLICATE KEY UPDATE
                progress = GREATEST(progress, VALUES(progress)),
                completed = GREATEST(completed, VALUES(completed)),
                completed_at = IF(completed_at IS NULL, VALUES(completed_at), completed_at),
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsertProgress(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("achievementCode") String achievementCode,
            @Param("progress") int progress,
            @Param("completed") int completed,
            @Param("completedAt") LocalDateTime completedAt
    );

    @Update("""
            UPDATE player_achievement
            SET completed_at = CASE
                    WHEN progress + #{value} >= #{targetCount} AND completed_at IS NULL THEN #{completedAt}
                    ELSE completed_at
                END,
                completed = CASE
                    WHEN progress + #{value} >= #{targetCount} THEN 1
                    ELSE completed
                END,
                progress = LEAST(#{targetCount}, progress + #{value}),
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND achievement_code = #{achievementCode}
              AND completed = 0
            """)
    int incrementProgress(
            @Param("playerId") Long playerId,
            @Param("achievementCode") String achievementCode,
            @Param("value") int value,
            @Param("targetCount") int targetCount,
            @Param("completedAt") LocalDateTime completedAt
    );
}
