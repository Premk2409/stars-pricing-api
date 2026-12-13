package com.macys.pricing.controller;

import com.macys.pricing.domain.entity.PriceableItem;
import com.macys.pricing.domain.enums.PriceableItemType;
import com.macys.pricing.domain.enums.PricingView;
import com.macys.pricing.dto.BatchResolveRequestDto;
import com.macys.pricing.dto.BatchResolveResponseDto;
import com.macys.pricing.dto.PriceDetailDto;
import com.macys.pricing.repository.PriceableItemRepository;
import com.macys.pricing.service.PriceResolutionService;
import com.macys.pricing.service.ProductPricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/v1/tenants/{tenant}/prices")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Tag(name = "Price Resolution Engine", description = "Endpoints for point-in-time price calculations and batch checkouts")
public class PriceResolutionController {

    private final PriceableItemRepository itemRepository;
    private final PriceResolutionService resolutionService;
    private final ProductPricingService productPricingService;

    @GetMapping("/{type}/{businessId}")
    @Operation(summary = "Resolve effective price for an individual item by level (PRODUCT, COLORWAY, or UPC)")
    public ResponseEntity<PriceDetailDto> resolveSinglePrice(
            @Parameter(description = "Tenant: MCOM or BCOM", example = "MCOM")
            @PathVariable String tenant,
            @Parameter(description = "Pricing level type: PRODUCT, COLORWAY, or UPC", example = "UPC")
            @PathVariable PriceableItemType type,
            @Parameter(description = "Business Identifier", example = "100101")
            @PathVariable Long businessId,
            @Parameter(description = "Pricing view: DEFAULT, CURRENT, or UPCOMING")
            @RequestParam(defaultValue = "CURRENT") PricingView view) {

        String normalizedTenant = tenant.toUpperCase();
        PriceableItem item = itemRepository.findByTenantCodeAndPriceableItemTypeAndBusinessId(
                normalizedTenant, type, businessId)
                .orElseThrow(() -> new NoSuchElementException("Item not found: " + type + " " + businessId + " for tenant: " + tenant));

        return ResponseEntity.ok(resolutionService.resolveItemPrice(item, view, null));
    }

    @PostMapping("/resolve-batch")
    @Operation(summary = "Batch resolve prices for a list of UPCs (for Cart, Checkout, or POS)")
    public ResponseEntity<BatchResolveResponseDto> resolveBatch(
            @Parameter(description = "Tenant: MCOM or BCOM", example = "MCOM")
            @PathVariable String tenant,
            @Valid @RequestBody BatchResolveRequestDto request) {

        return ResponseEntity.ok(productPricingService.resolveBatch(tenant, request.getUpcList()));
    }
}
