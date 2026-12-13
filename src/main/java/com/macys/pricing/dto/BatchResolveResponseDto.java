package com.macys.pricing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchResolveResponseDto {
    private String tenant;
    private int resolvedCount;
    private List<PriceDetailDto> items;
}
