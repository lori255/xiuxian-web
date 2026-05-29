package com.xiuxian.game.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.player.entity.PlayerEquipment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerEquipmentMapper extends BaseMapper<PlayerEquipment> {

    @Update("""
            UPDATE player_equipment
            SET level = level + 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{equipmentId}
              AND player_id = #{playerId}
              AND level = #{expectedLevel}
              AND level < #{maxLevel}
            """)
    int upgrade(
            @Param("equipmentId") Long equipmentId,
            @Param("playerId") Long playerId,
            @Param("expectedLevel") int expectedLevel,
            @Param("maxLevel") int maxLevel
    );

    @Update("""
            UPDATE player_equipment
            SET durability = GREATEST(0, durability - #{amount}),
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND durability > 0
            """)
    int damageEquippedDurability(
            @Param("playerId") Long playerId,
            @Param("amount") int amount
    );

    @Update("""
            UPDATE player_equipment
            SET durability = max_durability,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{equipmentId}
              AND player_id = #{playerId}
              AND durability < max_durability
            """)
    int repair(
            @Param("equipmentId") Long equipmentId,
            @Param("playerId") Long playerId
    );
}
