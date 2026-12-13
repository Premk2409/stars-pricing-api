package com.macys.pricing.dto;

import com.macys.pricing.domain.enums.PriceSource;
import com.macys.pricing.domain.enums.PricingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpcPricingDto {
    private Long upc;
    private String upcName;
    private Long colorwayId;
    private String colorwayName;
    private Long rootProductId;
    private BigDecimal effectivePrice;
    private BigDecimal ticketPrice;
    private String currency;
    private PricingStatus status;
    private PriceSource priceSource;
    private Boolean isOverridden;
    private ActivePromotionDto activePromotion;
}
