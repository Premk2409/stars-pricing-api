package com.macys.pricing.controller;

import com.macys.pricing.domain.enums.PricingView;
import com.macys.pricing.dto.ColorwayPricingDto;
import com.macys.pricing.dto.PriceDetailDto;
import com.macys.pricing.dto.ProductPricingSummaryDto;
import com.macys.pricing.dto.UpcPricingDto;
import com.macys.pricing.service.ProductPricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tenants/{tenant}/products")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Tag(name = "Product Pricing APIs", description = "Endpoints for Product, Colorway, and UPC pricing lookups")
public class ProductPricingController {

    private final ProductPricingService pricingService;

    @GetMapping("/{productId}/summary")
    @Operation(summary = "Get product pricing summary and tab availability matrix")
    public ResponseEntity<ProductPricingSummaryDto> getProductSummary(
            @Parameter(description = "Tenant: MCOM or BCOM", example = "MCOM")
            @PathVariable String tenant,
            @Parameter(description = "Product Business ID", example = "10001")
            @PathVariable Long productId) {

        return ResponseEntity.ok(pricingService.getProductSummary(tenant, productId));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get product-level pricing details")
    public ResponseEntity<PriceDetailDto> getProductPricing(
            @Parameter(description = "Tenant: MCOM or BCOM", example = "MCOM")
            @PathVariable String tenant,
            @Parameter(description = "Product Business ID", example = "10001")
            @PathVariable Long productId,
            @Parameter(description = "Pricing View (DEFAULT, CURRENT, UPCOMING)")
            @RequestParam(defaultValue = "CURRENT") PricingView view) {

        return ResponseEntity.ok(pricingService.getProductPricing(tenant, productId, view));
    }

    @GetMapping("/{productId}/colorways")
    @Operation(summary = "Get colorway pricing list with child UPCs")
    public ResponseEntity<List<ColorwayPricingDto>> getColorwaysPricing(
            @Parameter(description = "Tenant: MCOM or BCOM", example = "MCOM")
            @PathVariable String tenant,
            @Parameter(description = "Product Business ID", example = "10001")
            @PathVariable Long productId,
            @Parameter(description = "Pricing View (DEFAULT, CURRENT, UPCOMING)")
            @RequestParam(defaultValue = "CURRENT") PricingView view) {

        return ResponseEntity.ok(pricingService.getColorwaysPricing(tenant, productId, view));
    }

    @GetMapping("/{productId}/upcs")
    @Operation(summary = "Get UPC pricing list with inherited vs directly assigned prices")
    public ResponseEntity<List<UpcPricingDto>> getUpcsPricing(
            @Parameter(description = "Tenant: MCOM or BCOM", example = "MCOM")
            @PathVariable String tenant,
            @Parameter(description = "Product Business ID", example = "10001")
            @PathVariable Long productId,
            @Parameter(description = "Pricing View (DEFAULT, CURRENT, UPCOMING)")
            @RequestParam(defaultValue = "CURRENT") PricingView view) {

        return ResponseEntity.ok(pricingService.getUpcsPricing(tenant, productId, view));
    }
}
