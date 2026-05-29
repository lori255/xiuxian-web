package com.xiuxian.game.achievement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.achievement.entity.PlayerAchievement;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
            @Param("completedAt") java.time.LocalDateTime completedAt
    );
}
