package com.xiuxian.game.inventory.source;

import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.merchant.entity.MerchantOfferTemplate;
import com.xiuxian.game.merchant.mapper.MerchantOfferTemplateMapper;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class MerchantOfferRelationProvider {

    private final MerchantOfferTemplateMapper merchantOfferTemplateMapper;
    private final SourcePresentationAssembler assembler;

    public MerchantOfferRelationProvider(MerchantOfferTemplateMapper merchantOfferTemplateMapper, SourcePresentationAssembler assembler) {
        this.merchantOfferTemplateMapper = merchantOfferTemplateMapper;
        this.assembler = assembler;
    }

    public List<ItemSourceVO> sourcesFor(String itemCode) {
        if (itemCode == null || itemCode.isBlank()) {
            return List.of();
        }
        return merchantOfferTemplateMapper.selectEnabledOffersWithItemCode().stream()
                .filter(offer -> itemCode.equals(offer.getItemCode()))
                .map(this::toSource)
                .toList();
    }

    private ItemSourceVO toSource(MerchantOfferTemplate offer) {
        String detail = "NORMAL".equals(offer.getOfferType()) ? "每日普通货物" : "每日特价货物池";
        return assembler.source(
                "MERCHANT_OFFER",
                offer.getMerchantId(),
                offer.getPoolCode(),
                "系统商人",
                detail,
                "/merchant",
                "前往商人",
                List.of("商店"),
                40,
                "MERCHANT_OFFER_RELATION"
        );
    }
}
