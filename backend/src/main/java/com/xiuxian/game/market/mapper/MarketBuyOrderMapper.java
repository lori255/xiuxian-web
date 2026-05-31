package com.xiuxian.game.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.market.entity.MarketBuyOrder;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface MarketBuyOrderMapper extends BaseMapper<MarketBuyOrder> {

    @Update("""
            UPDATE market_buy_order
            SET status = 'FILLED',
                seller_player_id = #{sellerPlayerId},
                tax_rate_percent = #{taxRatePercent},
                tax_amount = #{taxAmount},
                filled_at = #{filledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{orderId}
              AND buyer_player_id <> #{sellerPlayerId}
              AND status = 'OPEN'
            """)
    int markFilled(
            @Param("orderId") Long orderId,
            @Param("sellerPlayerId") Long sellerPlayerId,
            @Param("taxRatePercent") int taxRatePercent,
            @Param("taxAmount") long taxAmount,
            @Param("filledAt") LocalDateTime filledAt
    );

    @Update("""
            UPDATE market_buy_order
            SET status = 'CANCELED',
                canceled_at = #{canceledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{orderId}
              AND buyer_player_id = #{buyerPlayerId}
              AND status = 'OPEN'
            """)
    int markCanceled(
            @Param("orderId") Long orderId,
            @Param("buyerPlayerId") Long buyerPlayerId,
            @Param("canceledAt") LocalDateTime canceledAt
    );
}
