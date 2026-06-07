package com.xiuxian.game.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.merchant.entity.MerchantOfferTemplate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MerchantOfferTemplateMapper extends BaseMapper<MerchantOfferTemplate> {

    @Select("""
            SELECT offer.*, item.code AS item_code
            FROM merchant_offer_template offer
            JOIN item_template item ON item.id = offer.item_template_id
            WHERE offer.merchant_id = #{merchantId}
              AND offer.enabled = 1
              AND item.enabled = 1
            ORDER BY offer.offer_type, offer.sort_order, offer.id
            """)
    List<MerchantOfferTemplate> selectEnabledByMerchantId(@Param("merchantId") Long merchantId);

    @Select("""
            SELECT DISTINCT offer.*, item.code AS item_code
            FROM merchant_offer_template offer
            JOIN merchant_template merchant ON merchant.id = offer.merchant_id
            JOIN item_template item ON item.id = offer.item_template_id
            WHERE offer.enabled = 1
              AND merchant.enabled = 1
              AND item.enabled = 1
            ORDER BY item.code
            """)
    List<MerchantOfferTemplate> selectEnabledOffersWithItemCode();
}
