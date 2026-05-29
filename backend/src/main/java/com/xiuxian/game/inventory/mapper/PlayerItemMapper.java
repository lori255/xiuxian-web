package com.xiuxian.game.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.inventory.entity.PlayerItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerItemMapper extends BaseMapper<PlayerItem> {

    @Insert("""
            INSERT INTO player_item (id, player_id, item_template_id, quantity, bind_status)
            VALUES (#{id}, #{playerId}, #{itemTemplateId}, #{quantity}, #{bindStatus})
            ON DUPLICATE KEY UPDATE
                quantity = quantity + #{quantity},
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsertQuantity(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("itemTemplateId") Long itemTemplateId,
            @Param("quantity") int quantity,
            @Param("bindStatus") String bindStatus
    );

    @Update("""
            UPDATE player_item
            SET quantity = quantity - #{quantity},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{itemId}
              AND player_id = #{playerId}
              AND quantity >= #{quantity}
            """)
    int decrementQuantity(
            @Param("itemId") Long itemId,
            @Param("playerId") Long playerId,
            @Param("quantity") int quantity
    );
}
