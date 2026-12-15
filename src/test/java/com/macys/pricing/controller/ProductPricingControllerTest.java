package com.macys.pricing.controller;

import com.macys.pricing.domain.enums.PriceSource;
import com.macys.pricing.domain.enums.PriceableItemType;
import com.macys.pricing.domain.enums.PricingAvailability;
import com.macys.pricing.domain.enums.PricingStatus;
import com.macys.pricing.dto.ColorwayPricingDto;
import com.macys.pricing.dto.PriceDetailDto;
import com.macys.pricing.dto.ProductPricingSummaryDto;
import com.macys.pricing.service.ProductPricingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductPricingController.class)
class ProductPricingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductPricingService pricingService;

    @Test
    @DisplayName("GET /api/v1/tenants/MCOM/products/10001/summary returns 200 with availability matrix")
    void shouldReturnProductSummary() throws Exception {
        Map<String, Map<String, PricingAvailability>> matrix = new LinkedHashMap<>();
        Map<String, PricingAvailability> views = new LinkedHashMap<>();
        views.put("default", PricingAvailability.AVAILABLE);
        views.put("current", PricingAvailability.AVAILABLE);
        views.put("upcoming", PricingAvailability.AVAILABLE);
        matrix.put("product", views);

        ProductPricingSummaryDto summary = ProductPricingSummaryDto.builder()
                .tenant("MCOM")
                .productId(10001L)
                .productName("Men's Classic-Fit Polo Shirt")
                .colorwayCount(2)
                .upcCount(6)
                .pricingAvailability(matrix)
                .build();

        when(pricingService.getProductSummary(eq("MCOM"), eq(10001L))).thenReturn(summary);

        mockMvc.perform(get("/api/v1/tenants/MCOM/products/10001/summary")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenant").value("MCOM"))
                .andExpect(jsonPath("$.productId").value(10001))
                .andExpect(jsonPath("$.productName").value("Men's Classic-Fit Polo Shirt"))
                .andExpect(jsonPath("$.colorwayCount").value(2))
                .andExpect(jsonPath("$.pricingAvailability.product.current").value("AVAILABLE"));
    }

    @Test
    @DisplayName("GET /api/v1/tenants/MCOM/products/10001/colorways returns colorway list with nested UPCs")
    void shouldReturnColorwaysPricing() throws Exception {
        ColorwayPricingDto colorwayDto = ColorwayPricingDto.builder()
                .colorwayId(1001L)
                .colorwayName("Black Polo")
                .rootProductId(10001L)
                .effectivePrice(new BigDecimal("34.99"))
                .ticketPrice(new BigDecimal("49.50"))
                .currency("USD")
                .status(PricingStatus.AVAILABLE)
                .priceSource(PriceSource.PRODUCT_INHERITED)
                .isOverridden(false)
                .upcCount(3)
                .upcs(Collections.emptyList())
                .build();

        when(pricingService.getColorwaysPricing(eq("MCOM"), eq(10001L), any()))
                .thenReturn(List.of(colorwayDto));

        mockMvc.perform(get("/api/v1/tenants/MCOM/products/10001/colorways")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].colorwayId").value(1001))
                .andExpect(jsonPath("$[0].colorwayName").value("Black Polo"))
                .andExpect(jsonPath("$[0].effectivePrice").value(34.99))
                .andExpect(jsonPath("$[0].priceSource").value("PRODUCT_INHERITED"));
    }
}
