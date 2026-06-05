package com.xiuxian.game.worldboss.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.worldboss.entity.WorldBossAttackLog;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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

    @Update("""
            UPDATE world_boss_attack_log
            SET boss_remaining_hp = #{bossRemainingHp},
                settled = 1
            WHERE battle_room_id = #{battleRoomId}
              AND settled = 0
            """)
    int settleBattleAttempt(
            @Param("battleRoomId") String battleRoomId,
            @Param("bossRemainingHp") long bossRemainingHp
    );

    @Update("""
            UPDATE world_boss_attack_log
            SET damage = damage + #{damage},
                boss_remaining_hp = #{bossRemainingHp}
            WHERE battle_room_id = #{battleRoomId}
              AND settled = 0
            """)
    int addBattleDamage(
            @Param("battleRoomId") String battleRoomId,
            @Param("damage") long damage,
            @Param("bossRemainingHp") long bossRemainingHp
    );
}
