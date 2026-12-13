package com.macys.pricing.dto;

import com.macys.pricing.domain.enums.PriceSource;
import com.macys.pricing.domain.enums.PriceableItemType;
import com.macys.pricing.domain.enums.PricingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceDetailDto {
    private String tenant;
    private PriceableItemType itemType;
    private Long businessId;
    private String itemName;
    private Long parentId;
    private Long rootProductId;
    private BigDecimal effectivePrice;
    private BigDecimal originalTicketPrice;
    private BigDecimal suggestedRetailPrice;
    private String currency;
    private PricingStatus status;
    private PriceSource priceSource;
    private Boolean isOverridden;
    private OffsetDateTime effectiveStart;
    private OffsetDateTime effectiveEnd;
    private ActivePromotionDto activePromotion;
}
