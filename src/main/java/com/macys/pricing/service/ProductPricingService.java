package com.macys.pricing.service;

import com.macys.pricing.domain.entity.PriceableItem;
import com.macys.pricing.domain.enums.PriceableItemType;
import com.macys.pricing.domain.enums.PricingAvailability;
import com.macys.pricing.domain.enums.PricingStatus;
import com.macys.pricing.domain.enums.PricingView;
import com.macys.pricing.dto.*;
import com.macys.pricing.repository.PriceableItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductPricingService {

    private final PriceableItemRepository itemRepository;
    private final PriceResolutionService resolutionService;

    public ProductPricingSummaryDto getProductSummary(String tenant, Long productId) {
        String normalizedTenant = tenant.toUpperCase();
        List<PriceableItem> allItems = itemRepository.findAllByTenantAndRootProductWithBasePrice(normalizedTenant, productId);

        if (allItems.isEmpty()) {
            throw new NoSuchElementException("Product not found: " + productId + " for tenant: " + tenant);
        }

        PriceableItem product = allItems.stream()
                .filter(i -> i.getPriceableItemType() == PriceableItemType.PRODUCT)
                .findFirst()
                .orElse(allItems.get(0));

        List<PriceableItem> colorways = allItems.stream()
                .filter(i -> i.getPriceableItemType() == PriceableItemType.COLORWAY)
                .toList();

        List<PriceableItem> upcs = allItems.stream()
                .filter(i -> i.getPriceableItemType() == PriceableItemType.UPC)
                .toList();

        OffsetDateTime now = OffsetDateTime.now();

        // Compute Availability Matrix
        Map<String, Map<String, PricingAvailability>> availability = new LinkedHashMap<>();
        availability.put("product", computeAvailability(Collections.singletonList(product), now));
        availability.put("colorway", computeAvailability(colorways, now));
        availability.put("upc", computeAvailability(upcs, now));

        return ProductPricingSummaryDto.builder()
                .tenant(normalizedTenant)
                .productId(productId)
                .productName(product.getItemName())
                .colorwayCount(colorways.size())
                .upcCount(upcs.size())
                .pricingAvailability(availability)
                .build();
    }

    public PriceDetailDto getProductPricing(String tenant, Long productId, PricingView view) {
        String normalizedTenant = tenant.toUpperCase();
        PriceableItem product = itemRepository.findByTenantCodeAndPriceableItemTypeAndBusinessId(
                normalizedTenant, PriceableItemType.PRODUCT, productId)
                .orElseThrow(() -> new NoSuchElementException("Product not found: " + productId + " for tenant: " + tenant));

        return resolutionService.resolveItemPrice(product, view, OffsetDateTime.now());
    }

    public List<ColorwayPricingDto> getColorwaysPricing(String tenant, Long productId, PricingView view) {
        String normalizedTenant = tenant.toUpperCase();
        List<PriceableItem> allItems = itemRepository.findAllByTenantAndRootProductWithBasePrice(normalizedTenant, productId);

        List<PriceableItem> colorways = allItems.stream()
                .filter(i -> i.getPriceableItemType() == PriceableItemType.COLORWAY)
                .toList();

        Map<Long, List<PriceableItem>> upcsByColorwayId = allItems.stream()
                .filter(i -> i.getPriceableItemType() == PriceableItemType.UPC && i.getParent() != null)
                .collect(Collectors.groupingBy(i -> i.getParent().getBusinessId()));

        OffsetDateTime now = OffsetDateTime.now();

        return colorways.stream().map(colorway -> {
            PriceDetailDto resolved = resolutionService.resolveItemPrice(colorway, view, now);
            List<PriceableItem> childUpcs = upcsByColorwayId.getOrDefault(colorway.getBusinessId(), Collections.emptyList());

            List<UpcPricingDto> upcDtos = childUpcs.stream().map(upc -> {
                PriceDetailDto upcResolved = resolutionService.resolveItemPrice(upc, view, now);
                return UpcPricingDto.builder()
                        .upc(upc.getBusinessId())
                        .upcName(upc.getItemName())
                        .colorwayId(colorway.getBusinessId())
                        .colorwayName(colorway.getItemName())
                        .rootProductId(productId)
                        .effectivePrice(upcResolved.getEffectivePrice())
                        .ticketPrice(upcResolved.getOriginalTicketPrice())
                        .currency(upcResolved.getCurrency())
                        .status(upcResolved.getStatus())
                        .priceSource(upcResolved.getPriceSource())
                        .isOverridden(upcResolved.getIsOverridden())
                        .activePromotion(upcResolved.getActivePromotion())
                        .build();
            }).toList();

            return ColorwayPricingDto.builder()
                    .colorwayId(colorway.getBusinessId())
                    .colorwayName(colorway.getItemName())
                    .rootProductId(productId)
                    .effectivePrice(resolved.getEffectivePrice())
                    .ticketPrice(resolved.getOriginalTicketPrice())
                    .currency(resolved.getCurrency())
                    .status(resolved.getStatus())
                    .priceSource(resolved.getPriceSource())
                    .isOverridden(resolved.getIsOverridden())
                    .upcCount(childUpcs.size())
                    .activePromotion(resolved.getActivePromotion())
                    .upcs(upcDtos)
                    .build();
        }).toList();
    }

    public List<UpcPricingDto> getUpcsPricing(String tenant, Long productId, PricingView view) {
        String normalizedTenant = tenant.toUpperCase();
        List<PriceableItem> allItems = itemRepository.findAllByTenantAndRootProductWithBasePrice(normalizedTenant, productId);

        List<PriceableItem> upcs = allItems.stream()
                .filter(i -> i.getPriceableItemType() == PriceableItemType.UPC)
                .toList();

        OffsetDateTime now = OffsetDateTime.now();

        return upcs.stream().map(upc -> {
            PriceDetailDto resolved = resolutionService.resolveItemPrice(upc, view, now);
            Long colorwayId = upc.getParent() != null ? upc.getParent().getBusinessId() : null;
            String colorwayName = upc.getParent() != null ? upc.getParent().getItemName() : null;

            return UpcPricingDto.builder()
                    .upc(upc.getBusinessId())
                    .upcName(upc.getItemName())
                    .colorwayId(colorwayId)
                    .colorwayName(colorwayName)
                    .rootProductId(productId)
                    .effectivePrice(resolved.getEffectivePrice())
                    .ticketPrice(resolved.getOriginalTicketPrice())
                    .currency(resolved.getCurrency())
                    .status(resolved.getStatus())
                    .priceSource(resolved.getPriceSource())
                    .isOverridden(resolved.getIsOverridden())
                    .activePromotion(resolved.getActivePromotion())
                    .build();
        }).toList();
    }

    public BatchResolveResponseDto resolveBatch(String tenant, List<Long> upcList) {
        String normalizedTenant = tenant.toUpperCase();
        OffsetDateTime now = OffsetDateTime.now();

        List<PriceDetailDto> results = upcList.stream().map(upc -> {
            Optional<PriceableItem> itemOpt = itemRepository.findByTenantCodeAndPriceableItemTypeAndBusinessId(
                    normalizedTenant, PriceableItemType.UPC, upc);

            if (itemOpt.isPresent()) {
                return resolutionService.resolveItemPrice(itemOpt.get(), PricingView.CURRENT, now);
            } else {
                return PriceDetailDto.builder()
                        .tenant(normalizedTenant)
                        .itemType(PriceableItemType.UPC)
                        .businessId(upc)
                        .status(PricingStatus.NO_DATA)
                        .build();
            }
        }).toList();

        return BatchResolveResponseDto.builder()
                .tenant(normalizedTenant)
                .resolvedCount(results.size())
                .items(results)
                .build();
    }

    private Map<String, PricingAvailability> computeAvailability(List<PriceableItem> items, OffsetDateTime now) {
        Map<String, PricingAvailability> map = new LinkedHashMap<>();
        if (items.isEmpty()) {
            map.put("default", PricingAvailability.NO_DATA);
            map.put("current", PricingAvailability.NO_DATA);
            map.put("upcoming", PricingAvailability.NO_DATA);
            return map;
        }

        boolean hasDefault = items.stream().anyMatch(i -> i.getBasePrice() != null);
        boolean hasCurrent = items.stream().anyMatch(i -> {
            PriceDetailDto d = resolutionService.resolveItemPrice(i, PricingView.CURRENT, now);
            return d.getStatus() == PricingStatus.AVAILABLE;
        });
        boolean hasUpcoming = items.stream().anyMatch(i -> {
            PriceDetailDto d = resolutionService.resolveItemPrice(i, PricingView.UPCOMING, now);
            return d.getStatus() == PricingStatus.AVAILABLE;
        });

        map.put("default", hasDefault ? PricingAvailability.AVAILABLE : PricingAvailability.NO_DATA);
        map.put("current", hasCurrent ? PricingAvailability.AVAILABLE : PricingAvailability.NO_DATA);
        map.put("upcoming", hasUpcoming ? PricingAvailability.AVAILABLE : PricingAvailability.NO_DATA);

        return map;
    }
}
