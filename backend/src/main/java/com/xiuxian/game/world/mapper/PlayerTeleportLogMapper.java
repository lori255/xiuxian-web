package com.xiuxian.game.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.world.entity.PlayerTeleportLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;

@Mapper
public interface PlayerTeleportLogMapper extends BaseMapper<PlayerTeleportLog> {

    @Select("""
        SELECT * FROM player_teleport_log
        WHERE player_id = #{playerId}
        ORDER BY teleported_at DESC
        LIMIT 1
        """)
    PlayerTeleportLog selectLastTeleport(@Param("playerId") Long playerId);
}
