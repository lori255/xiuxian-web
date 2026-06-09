package com.xiuxian.game.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.player.entity.PlayerSkill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerSkillMapper extends BaseMapper<PlayerSkill> {

    @Update("""
            UPDATE player_skill
            SET equipped = 1,
                slot_type = #{slotType},
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND skill_id = #{skillId}
            """)
    int equip(@Param("playerId") Long playerId, @Param("skillId") Long skillId, @Param("slotType") String slotType);

    @Update("""
            UPDATE player_skill
            SET equipped = 0,
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND skill_id = #{skillId}
            """)
    int unequip(@Param("playerId") Long playerId, @Param("skillId") Long skillId);

    @Update("""
            UPDATE player_skill
            SET equipped = 0,
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND skill_id IN (${skillIdsCsv})
              AND equipped = 1
            """)
    int unequipBatch(@Param("playerId") Long playerId, @Param("skillIdsCsv") String skillIdsCsv);

    @Update("""
            UPDATE player_skill
            SET level = level + 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND skill_id = #{skillId}
              AND level = #{expectedLevel}
              AND level < #{maxLevel}
            """)
    int upgrade(
            @Param("playerId") Long playerId,
            @Param("skillId") Long skillId,
            @Param("expectedLevel") int expectedLevel,
            @Param("maxLevel") int maxLevel
    );

    @Update("""
            DELETE FROM player_skill
            WHERE player_id = #{playerId}
              AND skill_id = #{skillId}
            """)
    int deleteOwnedSkill(@Param("playerId") Long playerId, @Param("skillId") Long skillId);
}
