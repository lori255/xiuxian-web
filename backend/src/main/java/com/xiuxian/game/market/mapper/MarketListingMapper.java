package com.xiuxian.game.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.market.entity.MarketListing;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface MarketListingMapper extends BaseMapper<MarketListing> {

    @Update("""
            UPDATE market_listing
            SET status = 'SOLD',
                buyer_player_id = #{buyerPlayerId},
                tax_rate_percent = #{taxRatePercent},
                tax_amount = #{taxAmount},
                sold_at = #{soldAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{listingId}
              AND seller_player_id <> #{buyerPlayerId}
              AND status = 'LISTED'
            """)
    int markSold(
            @Param("listingId") Long listingId,
            @Param("buyerPlayerId") Long buyerPlayerId,
            @Param("taxRatePercent") int taxRatePercent,
            @Param("taxAmount") long taxAmount,
            @Param("soldAt") LocalDateTime soldAt
    );

    @Update("""
            UPDATE market_listing
            SET status = 'CANCELED',
                canceled_at = #{canceledAt},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{listingId}
              AND seller_player_id = #{sellerPlayerId}
              AND status = 'LISTED'
            """)
    int markCanceled(
            @Param("listingId") Long listingId,
            @Param("sellerPlayerId") Long sellerPlayerId,
            @Param("canceledAt") LocalDateTime canceledAt
    );
}
