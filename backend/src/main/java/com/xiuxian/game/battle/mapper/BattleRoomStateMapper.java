package com.xiuxian.game.battle.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.battle.model.BattleRoomState;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BattleRoomStateMapper extends BaseMapper<BattleRoomState> {

    @Insert("""
            INSERT INTO battle_room_state
                (room_id, player_id, defender_player_id, source_type, source_id, status, turn_deadline, room_json, created_at, updated_at)
            VALUES
                (#{roomId}, #{playerId}, #{defenderPlayerId}, #{sourceType}, #{sourceId}, #{status}, #{turnDeadline}, #{roomJson}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE
                player_id = VALUES(player_id),
                defender_player_id = VALUES(defender_player_id),
                source_type = VALUES(source_type),
                source_id = VALUES(source_id),
                status = VALUES(status),
                turn_deadline = VALUES(turn_deadline),
                room_json = VALUES(room_json),
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsert(
            @Param("roomId") String roomId,
            @Param("playerId") Long playerId,
            @Param("defenderPlayerId") Long defenderPlayerId,
            @Param("sourceType") String sourceType,
            @Param("sourceId") String sourceId,
            @Param("status") String status,
            @Param("turnDeadline") LocalDateTime turnDeadline,
            @Param("roomJson") String roomJson
    );

    @Select("""
            SELECT *
            FROM battle_room_state
            WHERE status = 'ACTIVE'
              AND turn_deadline IS NOT NULL
              AND turn_deadline <= #{now}
            ORDER BY turn_deadline ASC
            LIMIT #{limit}
            """)
    List<BattleRoomState> selectExpiredActive(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Select("""
            SELECT *
            FROM battle_room_state
            WHERE status = 'ACTIVE'
              AND (
                    player_id = #{playerId}
                    OR defender_player_id = #{playerId}
                  )
            ORDER BY updated_at DESC
            LIMIT 1
            """)
    BattleRoomState selectActiveByPlayer(@Param("playerId") Long playerId);
}
