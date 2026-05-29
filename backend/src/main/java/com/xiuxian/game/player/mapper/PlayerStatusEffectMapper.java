package com.xiuxian.game.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.player.entity.PlayerStatusEffect;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PlayerStatusEffectMapper extends BaseMapper<PlayerStatusEffect> {

    @Insert("""
            INSERT INTO player_status_effect (
                id, player_id, effect_code, effect_name, effect_type,
                stack_count, effect_value, source_type, source_id, expires_at
            )
            VALUES (
                #{id}, #{playerId}, #{effectCode}, #{effectName}, #{effectType},
                #{stackCount}, #{effectValue}, #{sourceType}, #{sourceId}, #{expiresAt}
            )
            ON DUPLICATE KEY UPDATE
                effect_name = #{effectName},
                effect_type = #{effectType},
                stack_count = stack_count + #{stackCount},
                effect_value = effect_value + #{effectValue},
                source_type = #{sourceType},
                source_id = #{sourceId},
                expires_at = #{expiresAt},
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsertStatusEffect(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("effectCode") String effectCode,
            @Param("effectName") String effectName,
            @Param("effectType") String effectType,
            @Param("stackCount") int stackCount,
            @Param("effectValue") int effectValue,
            @Param("sourceType") String sourceType,
            @Param("sourceId") String sourceId,
            @Param("expiresAt") LocalDateTime expiresAt
    );
}
