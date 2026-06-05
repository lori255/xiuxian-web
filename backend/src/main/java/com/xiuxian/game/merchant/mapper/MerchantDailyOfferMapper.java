package com.xiuxian.game.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.merchant.entity.MerchantDailyOffer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface MerchantDailyOfferMapper extends BaseMapper<MerchantDailyOffer> {

    @Update("""
            UPDATE merchant_daily_offer
            SET remaining_stock = remaining_stock - #{quantity},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{offerId}
              AND enabled = 1
              AND remaining_stock >= #{quantity}
            """)
    int decrementStock(@Param("offerId") Long offerId, @Param("quantity") int quantity);
}
