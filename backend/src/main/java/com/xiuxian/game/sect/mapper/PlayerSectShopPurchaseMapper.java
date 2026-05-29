package com.xiuxian.game.sect.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.sect.entity.PlayerSectShopPurchase;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerSectShopPurchaseMapper extends BaseMapper<PlayerSectShopPurchase> {

    @Update("""
            UPDATE player_sect_shop_purchase
            SET quantity = quantity + #{quantity},
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND shop_item_id = #{shopItemId}
              AND week_start = #{weekStart}
              AND quantity + #{quantity} <= #{weeklyLimit}
            """)
    int incrementExistingWithinWeeklyLimit(
            @Param("playerId") Long playerId,
            @Param("shopItemId") Long shopItemId,
            @Param("weekStart") LocalDate weekStart,
            @Param("quantity") int quantity,
            @Param("weeklyLimit") int weeklyLimit
    );
}
