package com.macys.pricing.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchResolveRequestDto {

    @NotEmpty(message = "upcList cannot be empty")
    private List<Long> upcList;
}
