package com.macys.pricing.dto;

import com.macys.pricing.domain.enums.PricingAvailability;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductPricingSummaryDto {
    private String tenant;
    private Long productId;
    private String productName;
    private Integer colorwayCount;
    private Integer upcCount;
    private Map<String, Map<String, PricingAvailability>> pricingAvailability;
}
