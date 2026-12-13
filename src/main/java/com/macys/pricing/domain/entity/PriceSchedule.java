package com.macys.pricing.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "price_schedules", uniqueConstraints = {
    @UniqueConstraint(name = "uq_event_item", columnNames = {"price_event_id", "priceable_item_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class PriceSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "schedule_id")
    private Long scheduleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "price_event_id", nullable = false)
    private PriceEvent priceEvent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "priceable_item_id", nullable = false)
    private PriceableItem priceableItem;

    @Column(name = "start_time", nullable = false)
    private OffsetDateTime startTime;

    @Column(name = "end_time")
    private OffsetDateTime endTime;

    @Column(name = "price_original", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceOriginal;

    @Column(name = "price_retail", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceRetail;

    @Column(name = "stored_value", precision = 10, scale = 2)
    private BigDecimal storedValue;

    @Column(name = "owned_value", precision = 10, scale = 2)
    private BigDecimal ownedValue;

    @Column(name = "sale_value", precision = 10, scale = 2)
    private BigDecimal saleValue;

    @Column(name = "disabled_flag", nullable = false)
    private Boolean disabledFlag = false;

    @Column(name = "schedulable_flag", nullable = false)
    private Boolean schedulableFlag = true;

    @Column(name = "not_applicable_flag", nullable = false)
    private Boolean notApplicableFlag = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
