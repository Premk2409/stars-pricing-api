package com.macys.pricing.service;

import com.macys.pricing.domain.entity.ItemBasePrice;
import com.macys.pricing.domain.entity.PriceSchedule;
import com.macys.pricing.domain.entity.PriceableItem;
import com.macys.pricing.domain.enums.PriceSource;
import com.macys.pricing.domain.enums.PriceableItemType;
import com.macys.pricing.domain.enums.PricingStatus;
import com.macys.pricing.domain.enums.PricingView;
import com.macys.pricing.dto.ActivePromotionDto;
import com.macys.pricing.dto.PriceDetailDto;
import com.macys.pricing.repository.PriceScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PriceResolutionService {

    private final PriceScheduleRepository scheduleRepository;

    /**
     * Resolves the effective price for any item (Product, Colorway, or UPC)
     * adhering to 3-tier hierarchy and precedence rules:
     * UPC_SPECIFIC > COLORWAY_INHERITED > PRODUCT_INHERITED > BASE_TICKET
     */
    public PriceDetailDto resolveItemPrice(PriceableItem item, PricingView view, OffsetDateTime asOf) {
        if (asOf == null) {
            asOf = OffsetDateTime.now();
        }

        ItemBasePrice basePrice = item.getBasePrice();
        BigDecimal ticketPrice = basePrice != null ? basePrice.getTicketPrice() : BigDecimal.ZERO;
        BigDecimal msrp = basePrice != null ? basePrice.getSuggestedRetailPrice() : ticketPrice;
        String currency = basePrice != null ? basePrice.getCurrency() : "USD";

        if (view == PricingView.DEFAULT) {
            return PriceDetailDto.builder()
                    .tenant(item.getTenantCode())
                    .itemType(item.getPriceableItemType())
                    .businessId(item.getBusinessId())
                    .itemName(item.getItemName())
                    .parentId(item.getParent() != null ? item.getParent().getBusinessId() : null)
                    .rootProductId(item.getRootProductId())
                    .effectivePrice(ticketPrice)
                    .originalTicketPrice(ticketPrice)
                    .suggestedRetailPrice(msrp)
                    .currency(currency)
                    .status(PricingStatus.AVAILABLE)
                    .priceSource(PriceSource.BASE_TICKET)
                    .isOverridden(false)
                    .build();
        }

        if (view == PricingView.UPCOMING) {
            return resolveUpcomingPrice(item, asOf, ticketPrice, msrp, currency);
        }

        // Default to CURRENT view resolution
        return resolveCurrentPrice(item, asOf, ticketPrice, msrp, currency);
    }

    private PriceDetailDto resolveCurrentPrice(
            PriceableItem item, OffsetDateTime asOf, BigDecimal ticketPrice, BigDecimal msrp, String currency) {

        // 1. Direct Schedule at Item's Own Level
        List<PriceSchedule> directSchedules = scheduleRepository.findActiveSchedules(item.getPriceableItemId(), asOf);
        if (!directSchedules.isEmpty()) {
            PriceSchedule bestSchedule = directSchedules.get(0);
            PriceSource source = switch (item.getPriceableItemType()) {
                case UPC -> PriceSource.UPC_SPECIFIC;
                case COLORWAY -> PriceSource.COLORWAY_INHERITED;
                case PRODUCT -> PriceSource.PRODUCT_INHERITED;
            };

            return buildDto(item, bestSchedule.getPriceRetail(), ticketPrice, msrp, currency,
                    PricingStatus.AVAILABLE, source, item.getPriceableItemType() != PriceableItemType.PRODUCT,
                    bestSchedule.getStartTime(), bestSchedule.getEndTime(), mapPromotion(bestSchedule));
        }

        // 2. Inheritance: If UPC, check Parent Colorway
        if (item.getPriceableItemType() == PriceableItemType.UPC && item.getParent() != null) {
            PriceableItem parentColorway = item.getParent();
            List<PriceSchedule> colorwaySchedules = scheduleRepository.findActiveSchedules(parentColorway.getPriceableItemId(), asOf);
            if (!colorwaySchedules.isEmpty()) {
                PriceSchedule bestSchedule = colorwaySchedules.get(0);
                return buildDto(item, bestSchedule.getPriceRetail(), ticketPrice, msrp, currency,
                        PricingStatus.AVAILABLE, PriceSource.COLORWAY_INHERITED, false,
                        bestSchedule.getStartTime(), bestSchedule.getEndTime(), mapPromotion(bestSchedule));
            }
        }

        // 3. Inheritance: Check Parent Product (for UPC or Colorway)
        PriceableItem productLevel = findRootProduct(item);
        if (productLevel != null && !productLevel.getPriceableItemId().equals(item.getPriceableItemId())) {
            List<PriceSchedule> productSchedules = scheduleRepository.findActiveSchedules(productLevel.getPriceableItemId(), asOf);
            if (!productSchedules.isEmpty()) {
                PriceSchedule bestSchedule = productSchedules.get(0);
                return buildDto(item, bestSchedule.getPriceRetail(), ticketPrice, msrp, currency,
                        PricingStatus.AVAILABLE, PriceSource.PRODUCT_INHERITED, false,
                        bestSchedule.getStartTime(), bestSchedule.getEndTime(), mapPromotion(bestSchedule));
            }
        }

        // 4. Fallback to Standing Base Ticket Price
        return buildDto(item, ticketPrice, ticketPrice, msrp, currency,
                ticketPrice.compareTo(BigDecimal.ZERO) > 0 ? PricingStatus.AVAILABLE : PricingStatus.NO_DATA,
                PriceSource.BASE_TICKET, false, null, null, null);
    }

    private PriceDetailDto resolveUpcomingPrice(
            PriceableItem item, OffsetDateTime asOf, BigDecimal ticketPrice, BigDecimal msrp, String currency) {

        // Check direct upcoming
        List<PriceSchedule> directUpcoming = scheduleRepository.findUpcomingSchedules(item.getPriceableItemId(), asOf);
        if (!directUpcoming.isEmpty()) {
            PriceSchedule s = directUpcoming.get(0);
            return buildDto(item, s.getPriceRetail(), ticketPrice, msrp, currency,
                    PricingStatus.AVAILABLE, PriceSource.UPC_SPECIFIC, true,
                    s.getStartTime(), s.getEndTime(), mapPromotion(s));
        }

        // Check parent upcoming
        PriceableItem productLevel = findRootProduct(item);
        if (productLevel != null) {
            List<PriceSchedule> productUpcoming = scheduleRepository.findUpcomingSchedules(productLevel.getPriceableItemId(), asOf);
            if (!productUpcoming.isEmpty()) {
                PriceSchedule s = productUpcoming.get(0);
                return buildDto(item, s.getPriceRetail(), ticketPrice, msrp, currency,
                        PricingStatus.AVAILABLE, PriceSource.PRODUCT_INHERITED, false,
                        s.getStartTime(), s.getEndTime(), mapPromotion(s));
            }
        }

        return buildDto(item, null, ticketPrice, msrp, currency,
                PricingStatus.NO_DATA, PriceSource.BASE_TICKET, false, null, null, null);
    }

    private PriceableItem findRootProduct(PriceableItem item) {
        PriceableItem current = item;
        while (current.getParent() != null) {
            current = current.getParent();
        }
        return current;
    }

    private PriceDetailDto buildDto(
            PriceableItem item, BigDecimal effectivePrice, BigDecimal ticketPrice, BigDecimal msrp, String currency,
            PricingStatus status, PriceSource source, boolean isOverridden,
            OffsetDateTime start, OffsetDateTime end, ActivePromotionDto promo) {

        return PriceDetailDto.builder()
                .tenant(item.getTenantCode())
                .itemType(item.getPriceableItemType())
                .businessId(item.getBusinessId())
                .itemName(item.getItemName())
                .parentId(item.getParent() != null ? item.getParent().getBusinessId() : null)
                .rootProductId(item.getRootProductId())
                .effectivePrice(effectivePrice)
                .originalTicketPrice(ticketPrice)
                .suggestedRetailPrice(msrp)
                .currency(currency)
                .status(status)
                .priceSource(source)
                .isOverridden(isOverridden)
                .effectiveStart(start)
                .effectiveEnd(end)
                .activePromotion(promo)
                .build();
    }

    private ActivePromotionDto mapPromotion(PriceSchedule schedule) {
        if (schedule.getPriceEvent() == null) {
            return null;
        }
        return ActivePromotionDto.builder()
                .priceChangeNumber(schedule.getPriceEvent().getPriceChangeNumber())
                .eventType(schedule.getPriceEvent().getEventType())
                .eventCode(schedule.getPriceEvent().getEventCode())
                .eventCodeDesc(schedule.getPriceEvent().getEventCodeDesc())
                .startTime(schedule.getStartTime())
                .endTime(schedule.getEndTime())
                .saleValue(schedule.getSaleValue())
                .build();
    }
}
