package com.macys.pricing.dto;

import com.macys.pricing.domain.enums.PriceSource;
import com.macys.pricing.domain.enums.PricingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ColorwayPricingDto {
    private Long colorwayId;
    private String colorwayName;
    private Long rootProductId;
    private BigDecimal effectivePrice;
    private BigDecimal ticketPrice;
    private String currency;
    private PricingStatus status;
    private PriceSource priceSource;
    private Boolean isOverridden;
    private Integer upcCount;
    private ActivePromotionDto activePromotion;
    @Builder.Default
    private List<UpcPricingDto> upcs = new ArrayList<>();
}
