package com.xiuxian.game.worldboss.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.worldboss.entity.WorldBossContribution;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WorldBossContributionMapper extends BaseMapper<WorldBossContribution> {

    @Select("""
            SELECT *
            FROM world_boss_contribution
            WHERE spawn_id = #{spawnId}
              AND player_id = #{playerId}
            LIMIT 1
            """)
    WorldBossContribution selectBySpawnAndPlayer(
            @Param("spawnId") Long spawnId,
            @Param("playerId") Long playerId
    );

    @Select("""
            SELECT *
            FROM world_boss_contribution
            WHERE spawn_id = #{spawnId}
              AND player_id = #{playerId}
            LIMIT 1
            FOR UPDATE
            """)
    WorldBossContribution selectBySpawnAndPlayerForUpdate(
            @Param("spawnId") Long spawnId,
            @Param("playerId") Long playerId
    );

    @Insert("""
            INSERT INTO world_boss_contribution
                (id, spawn_id, player_id, damage, attack_count, last_attack_at, reward_claimed, created_at, updated_at)
            VALUES
                (#{id}, #{spawnId}, #{playerId}, 0, 1, #{attackedAt}, 0, #{attackedAt}, #{attackedAt})
            ON DUPLICATE KEY UPDATE
                attack_count = attack_count + 1,
                last_attack_at = VALUES(last_attack_at),
                updated_at = VALUES(updated_at)
            """)
    int addAttackCount(
            @Param("id") Long id,
            @Param("spawnId") Long spawnId,
            @Param("playerId") Long playerId,
            @Param("attackedAt") LocalDateTime attackedAt
    );

    @Insert("""
            INSERT INTO world_boss_contribution
                (id, spawn_id, player_id, damage, attack_count, last_attack_at, reward_claimed, created_at, updated_at)
            VALUES
                (#{id}, #{spawnId}, #{playerId}, #{damage}, 1, #{attackedAt}, 0, #{attackedAt}, #{attackedAt})
            ON DUPLICATE KEY UPDATE
                damage = damage + VALUES(damage),
                last_attack_at = VALUES(last_attack_at),
                updated_at = VALUES(updated_at)
            """)
    int addContributionDamage(
            @Param("id") Long id,
            @Param("spawnId") Long spawnId,
            @Param("playerId") Long playerId,
            @Param("damage") long damage,
            @Param("attackedAt") LocalDateTime attackedAt
    );

    @Update("""
            UPDATE world_boss_contribution
            SET reward_claimed = 1,
                claimed_tier = #{tierCode},
                reward_claimed_at = #{claimedAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE spawn_id = #{spawnId}
              AND player_id = #{playerId}
              AND reward_claimed = 0
            """)
    int markRewardClaimed(
            @Param("spawnId") Long spawnId,
            @Param("playerId") Long playerId,
            @Param("tierCode") String tierCode,
            @Param("claimedAt") LocalDateTime claimedAt
    );

    @Select("""
            SELECT *
            FROM world_boss_contribution
            WHERE spawn_id = #{spawnId}
            ORDER BY damage DESC, updated_at ASC
            LIMIT #{limit}
            """)
    List<WorldBossContribution> selectTop(@Param("spawnId") Long spawnId, @Param("limit") int limit);
}
