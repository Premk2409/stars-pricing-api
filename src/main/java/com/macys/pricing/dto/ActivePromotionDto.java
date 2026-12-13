package com.macys.pricing.dto;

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
public class ActivePromotionDto {
    private String priceChangeNumber;
    private String eventType;
    private String eventCode;
    private String eventCodeDesc;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private BigDecimal saleValue;
}
