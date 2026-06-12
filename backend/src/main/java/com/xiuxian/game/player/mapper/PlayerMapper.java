package com.xiuxian.game.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.player.entity.Player;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerMapper extends BaseMapper<Player> {

    @Select("""
            SELECT *
            FROM player
            WHERE id = #{playerId}
              AND deleted = 0
            FOR UPDATE
            """)
    Player selectByIdForUpdate(@Param("playerId") Long playerId);

    @Update("""
            UPDATE player
            SET exp = exp + #{exp},
                spirit_stone = spirit_stone + #{spiritStone},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
            """)
    int addRewardStats(
            @Param("playerId") Long playerId,
            @Param("exp") long exp,
            @Param("spiritStone") long spiritStone
    );

    @Update("""
            UPDATE player
            SET exp = exp + #{exp},
                spirit_stone = spirit_stone + #{spiritStone},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND (cultivation_status IS NULL OR cultivation_status <> 'CULTIVATING')
            """)
    int refundSkillResources(
            @Param("playerId") Long playerId,
            @Param("exp") long exp,
            @Param("spiritStone") long spiritStone
    );

    @Update("""
            UPDATE player
            SET ban_status = #{banStatus},
                version = version + 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND version = #{version}
            """)
    int updateBanStatus(
            @Param("playerId") Long playerId,
            @Param("banStatus") String banStatus,
            @Param("version") Integer version
    );

    @Update("""
            UPDATE player
            SET hp = LEAST(#{maxHp}, hp + #{healHp}),
                mp = LEAST(#{maxMp}, mp + #{restoreMp}),
                exp = exp + #{exp},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
            """)
    int applyItemEffectStats(
            @Param("playerId") Long playerId,
            @Param("healHp") int healHp,
            @Param("restoreMp") int restoreMp,
            @Param("exp") long exp,
            @Param("maxHp") int maxHp,
            @Param("maxMp") int maxMp
    );

    @Update("""
            UPDATE player
            SET exp = exp + #{exp},
                last_online_at = #{settledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND last_online_at = #{previousLastOnlineAt}
            """)
    int settleOfflineCultivation(
            @Param("playerId") Long playerId,
            @Param("exp") long exp,
            @Param("previousLastOnlineAt") LocalDateTime previousLastOnlineAt,
            @Param("settledAt") LocalDateTime settledAt
    );

    @Update("""
            UPDATE player
            SET cultivation_status = 'CULTIVATING',
                cultivation_started_at = #{startedAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND (cultivation_status IS NULL OR cultivation_status NOT IN ('CULTIVATING', 'RESTING'))
            """)
    int startCultivation(
            @Param("playerId") Long playerId,
            @Param("startedAt") LocalDateTime startedAt
    );

    @Update("""
            UPDATE player
            SET exp = exp + #{exp},
                hp = LEAST(#{maxHp}, hp + #{healHp}),
                mp = LEAST(#{maxMp}, mp + #{restoreMp}),
                last_online_at = #{settledAt},
                cultivation_status = 'IDLE',
                cultivation_started_at = NULL,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND cultivation_status = 'CULTIVATING'
              AND cultivation_started_at = #{startedAt}
            """)
    int settleCultivation(
            @Param("playerId") Long playerId,
            @Param("exp") long exp,
            @Param("healHp") int healHp,
            @Param("restoreMp") int restoreMp,
            @Param("maxHp") int maxHp,
            @Param("maxMp") int maxMp,
            @Param("startedAt") LocalDateTime startedAt,
            @Param("settledAt") LocalDateTime settledAt
    );

    @Update("""
            UPDATE player
            SET cultivation_status = 'RESTING',
                cultivation_started_at = #{startedAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND (cultivation_status IS NULL OR cultivation_status NOT IN ('CULTIVATING', 'RESTING'))
            """)
    int startResting(
            @Param("playerId") Long playerId,
            @Param("startedAt") LocalDateTime startedAt
    );

    @Update("""
            UPDATE player
            SET hp = LEAST(#{maxHp}, hp + #{healHp}),
                mp = LEAST(#{maxMp}, mp + #{restoreMp}),
                last_online_at = #{settledAt},
                cultivation_status = 'IDLE',
                cultivation_started_at = NULL,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND cultivation_status = 'RESTING'
              AND cultivation_started_at = #{startedAt}
            """)
    int settleResting(
            @Param("playerId") Long playerId,
            @Param("healHp") int healHp,
            @Param("restoreMp") int restoreMp,
            @Param("maxHp") int maxHp,
            @Param("maxMp") int maxMp,
            @Param("startedAt") LocalDateTime startedAt,
            @Param("settledAt") LocalDateTime settledAt
    );

    @Update("""
            UPDATE player
            SET hp = LEAST(#{maxHp}, hp + #{recoverHp}),
                mp = LEAST(#{maxMp}, mp + #{recoverMp}),
                last_online_at = #{settledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND (cultivation_status IS NULL OR cultivation_status NOT IN ('CULTIVATING', 'RESTING'))
              AND last_online_at = #{previousLastOnlineAt}
            """)
    int recoverIdleVitals(
            @Param("playerId") Long playerId,
            @Param("recoverHp") int recoverHp,
            @Param("recoverMp") int recoverMp,
            @Param("maxHp") int maxHp,
            @Param("maxMp") int maxMp,
            @Param("previousLastOnlineAt") LocalDateTime previousLastOnlineAt,
            @Param("settledAt") LocalDateTime settledAt
    );

    @Update("""
            UPDATE player
            SET spirit_stone = spirit_stone - #{amount},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND spirit_stone >= #{amount}
            """)
    int spendSpiritStone(
            @Param("playerId") Long playerId,
            @Param("amount") long amount
    );

    @Update("""
            UPDATE player
            SET spirit_root = #{toRoot},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND spirit_root = #{fromRoot}
              AND (cultivation_status IS NULL OR cultivation_status <> 'CULTIVATING')
            """)
    int changeSpiritRoot(
            @Param("playerId") Long playerId,
            @Param("fromRoot") String fromRoot,
            @Param("toRoot") String toRoot
    );

    @Update("""
            UPDATE player
            SET hp = GREATEST(1, hp - #{damage}),
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
            """)
    int damageHpFloorOne(
            @Param("playerId") Long playerId,
            @Param("damage") int damage
    );

    @Update("""
            UPDATE player
            SET hp = GREATEST(1, #{hp}),
                mp = GREATEST(0, #{mp}),
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
            """)
    int updateBattleVitals(
            @Param("playerId") Long playerId,
            @Param("hp") int hp,
            @Param("mp") int mp
    );

    @Update("""
            UPDATE player
            SET hp = LEAST(hp, #{maxHp}),
                mp = LEAST(mp, #{maxMp}),
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
            """)
    int capVitals(
            @Param("playerId") Long playerId,
            @Param("maxHp") int maxHp,
            @Param("maxMp") int maxMp
    );

    @Update("""
            UPDATE player
            SET exp = exp - #{expCost},
                spirit_stone = spirit_stone - #{spiritStoneCost},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND exp >= #{expCost}
              AND spirit_stone >= #{spiritStoneCost}
              AND (cultivation_status IS NULL OR cultivation_status <> 'CULTIVATING')
            """)
    int spendForSkill(
            @Param("playerId") Long playerId,
            @Param("expCost") long expCost,
            @Param("spiritStoneCost") long spiritStoneCost
    );

    @Update("""
            UPDATE player
            SET exp = exp - #{requiredExp},
                spirit_stone = spirit_stone - #{requiredStone},
                realm = #{realm},
                realm_level = #{realmLevel},
                hp = #{hp},
                max_hp = #{maxHp},
                mp = #{mp},
                max_mp = #{maxMp},
                attack = #{attack},
                defense = #{defense},
                last_online_at = #{settledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
              AND exp >= #{requiredExp}
              AND spirit_stone >= #{requiredStone}
              AND realm = #{previousRealm}
              AND realm_level = #{previousRealmLevel}
              AND last_online_at = #{previousLastOnlineAt}
              AND (cultivation_status IS NULL OR cultivation_status <> 'CULTIVATING')
            """)
    int applyBreakthroughResult(
            @Param("playerId") Long playerId,
            @Param("requiredExp") long requiredExp,
            @Param("requiredStone") long requiredStone,
            @Param("previousRealm") String previousRealm,
            @Param("previousRealmLevel") int previousRealmLevel,
            @Param("previousLastOnlineAt") LocalDateTime previousLastOnlineAt,
            @Param("settledAt") LocalDateTime settledAt,
            @Param("realm") String realm,
            @Param("realmLevel") int realmLevel,
            @Param("hp") int hp,
            @Param("maxHp") int maxHp,
            @Param("mp") int mp,
            @Param("maxMp") int maxMp,
            @Param("attack") int attack,
            @Param("defense") int defense
    );

    /**
     * 局部更新玩家当前区域ID
     * 使用裸SQL避免与乐观锁冲突，不会覆盖其他字段
     */
    @Update("""
            UPDATE player
            SET current_region_id = #{regionId},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{playerId}
              AND deleted = 0
            """)
    int updateCurrentRegion(
            @Param("playerId") Long playerId,
            @Param("regionId") Long regionId
    );
}
