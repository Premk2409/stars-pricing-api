package com.macys.pricing.service;

import com.macys.pricing.domain.entity.ItemBasePrice;
import com.macys.pricing.domain.entity.PriceEvent;
import com.macys.pricing.domain.entity.PriceSchedule;
import com.macys.pricing.domain.entity.PriceableItem;
import com.macys.pricing.domain.enums.PriceSource;
import com.macys.pricing.domain.enums.PriceableItemType;
import com.macys.pricing.domain.enums.PricingStatus;
import com.macys.pricing.domain.enums.PricingView;
import com.macys.pricing.dto.PriceDetailDto;
import com.macys.pricing.repository.PriceScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PriceResolutionServiceTest {

    @Mock
    private PriceScheduleRepository scheduleRepository;

    @InjectMocks
    private PriceResolutionService resolutionService;

    private PriceableItem product;
    private PriceableItem colorway;
    private PriceableItem upc;
    private PriceEvent fallEvent;

    @BeforeEach
    void setUp() {
        product = new PriceableItem();
        product.setPriceableItemId(1L);
        product.setTenantCode("MCOM");
        product.setPriceableItemType(PriceableItemType.PRODUCT);
        product.setBusinessId(10001L);
        product.setRootProductId(10001L);

        ItemBasePrice productBase = new ItemBasePrice();
        productBase.setTicketPrice(new BigDecimal("49.50"));
        productBase.setCurrency("USD");
        product.setBasePrice(productBase);

        colorway = new PriceableItem();
        colorway.setPriceableItemId(2L);
        colorway.setTenantCode("MCOM");
        colorway.setPriceableItemType(PriceableItemType.COLORWAY);
        colorway.setBusinessId(1001L);
        colorway.setParent(product);
        colorway.setRootProductId(10001L);

        upc = new PriceableItem();
        upc.setPriceableItemId(4L);
        upc.setTenantCode("MCOM");
        upc.setPriceableItemType(PriceableItemType.UPC);
        upc.setBusinessId(100101L);
        upc.setParent(colorway);
        upc.setRootProductId(10001L);

        ItemBasePrice upcBase = new ItemBasePrice();
        upcBase.setTicketPrice(new BigDecimal("49.50"));
        upcBase.setCurrency("USD");
        upc.setBasePrice(upcBase);

        fallEvent = new PriceEvent();
        fallEvent.setPriceChangeNumber("PCN-FALL-01");
        fallEvent.setEventType("MARKDOWN");
    }

    @Test
    @DisplayName("Should resolve DEFAULT view to base ticket price")
    void shouldResolveDefaultViewToBaseTicketPrice() {
        PriceDetailDto result = resolutionService.resolveItemPrice(upc, PricingView.DEFAULT, OffsetDateTime.now());

        assertThat(result.getEffectivePrice()).isEqualByComparingTo("49.50");
        assertThat(result.getPriceSource()).isEqualTo(PriceSource.BASE_TICKET);
        assertThat(result.getStatus()).isEqualTo(PricingStatus.AVAILABLE);
        assertThat(result.getIsOverridden()).isFalse();
    }

    @Test
    @DisplayName("Should resolve UPC price inherited from Product promo when UPC and Colorway have no direct schedule")
    void shouldInheritPriceFromProduct() {
        PriceSchedule productSchedule = new PriceSchedule();
        productSchedule.setPriceRetail(new BigDecimal("34.99"));
        productSchedule.setPriceEvent(fallEvent);
        productSchedule.setStartTime(OffsetDateTime.now().minusDays(2));
        productSchedule.setEndTime(OffsetDateTime.now().plusDays(10));

        when(scheduleRepository.findActiveSchedules(eq(4L), any())).thenReturn(Collections.emptyList());
        when(scheduleRepository.findActiveSchedules(eq(2L), any())).thenReturn(Collections.emptyList());
        when(scheduleRepository.findActiveSchedules(eq(1L), any())).thenReturn(List.of(productSchedule));

        PriceDetailDto result = resolutionService.resolveItemPrice(upc, PricingView.CURRENT, OffsetDateTime.now());

        assertThat(result.getEffectivePrice()).isEqualByComparingTo("34.99");
        assertThat(result.getPriceSource()).isEqualTo(PriceSource.PRODUCT_INHERITED);
        assertThat(result.getIsOverridden()).isFalse();
        assertThat(result.getActivePromotion()).isNotNull();
        assertThat(result.getActivePromotion().getPriceChangeNumber()).isEqualTo("PCN-FALL-01");
    }

    @Test
    @DisplayName("Should resolve UPC specific clearance price overriding parent promotions")
    void shouldResolveUpcSpecificPriceWhenOverridden() {
        PriceSchedule upcSchedule = new PriceSchedule();
        upcSchedule.setPriceRetail(new BigDecimal("19.99"));
        upcSchedule.setPriceEvent(fallEvent);
        upcSchedule.setStartTime(OffsetDateTime.now().minusDays(1));

        when(scheduleRepository.findActiveSchedules(eq(4L), any())).thenReturn(List.of(upcSchedule));

        PriceDetailDto result = resolutionService.resolveItemPrice(upc, PricingView.CURRENT, OffsetDateTime.now());

        assertThat(result.getEffectivePrice()).isEqualByComparingTo("19.99");
        assertThat(result.getPriceSource()).isEqualTo(PriceSource.UPC_SPECIFIC);
        assertThat(result.getIsOverridden()).isTrue();
    }

    @Test
    @DisplayName("Should fallback to BASE_TICKET if no active schedule exists in CURRENT view")
    void shouldFallbackToBaseTicketWhenNoScheduleActive() {
        when(scheduleRepository.findActiveSchedules(any(), any())).thenReturn(Collections.emptyList());

        PriceDetailDto result = resolutionService.resolveItemPrice(upc, PricingView.CURRENT, OffsetDateTime.now());

        assertThat(result.getEffectivePrice()).isEqualByComparingTo("49.50");
        assertThat(result.getPriceSource()).isEqualTo(PriceSource.BASE_TICKET);
        assertThat(result.getIsOverridden()).isFalse();
    }
}
