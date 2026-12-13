package com.macys.pricing.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "price_events")
@Getter
@Setter
@NoArgsConstructor
public class PriceEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "price_event_id")
    private Long priceEventId;

    @Column(name = "tenant_code", nullable = false, length = 8)
    private String tenantCode;

    @Column(name = "price_change_number", unique = true, length = 64)
    private String priceChangeNumber;

    @Column(name = "event_type", nullable = false, length = 32)
    private String eventType;

    @Column(name = "start_time", nullable = false)
    private OffsetDateTime startTime;

    @Column(name = "end_time")
    private OffsetDateTime endTime;

    @Column(name = "sale_value", precision = 10, scale = 2)
    private BigDecimal saleValue;

    @Column(name = "auto_round_flag")
    private Boolean autoRoundFlag = false;

    @Column(name = "mass_event_flag")
    private Boolean massEventFlag = false;

    @Column(name = "event_code", length = 16)
    private String eventCode;

    @Column(name = "event_code_desc", length = 64)
    private String eventCodeDesc;

    @Column(name = "created_by", nullable = false, length = 64)
    private String createdBy = "SYSTEM";

    @OneToMany(mappedBy = "priceEvent", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PriceSchedule> schedules = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
