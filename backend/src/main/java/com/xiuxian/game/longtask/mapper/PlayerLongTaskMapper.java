package com.xiuxian.game.longtask.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerLongTaskMapper extends BaseMapper<PlayerLongTask> {

    @Update("""
            UPDATE player_long_task
            SET status = 'CLAIMED',
                claimed_at = #{claimedAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{taskId}
              AND player_id = #{playerId}
              AND status = 'RUNNING'
              AND finish_at <= #{claimedAt}
            """)
    int markClaimed(
            @Param("taskId") Long taskId,
            @Param("playerId") Long playerId,
            @Param("claimedAt") LocalDateTime claimedAt
    );

    @Update("""
            UPDATE player_long_task
            SET status = 'CANCELED',
                canceled_at = #{canceledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{taskId}
              AND player_id = #{playerId}
              AND status = 'RUNNING'
              AND finish_at > #{canceledAt}
            """)
    int markCanceled(
            @Param("taskId") Long taskId,
            @Param("playerId") Long playerId,
            @Param("canceledAt") LocalDateTime canceledAt
    );
}
