package com.macys.pricing.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "item_base_prices")
@Getter
@Setter
@NoArgsConstructor
public class ItemBasePrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "base_price_id")
    private Long basePriceId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "priceable_item_id", nullable = false, unique = true)
    private PriceableItem priceableItem;

    @Column(name = "ticket_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPrice;

    @Column(name = "ticket_price_unaltered", precision = 10, scale = 2)
    private BigDecimal ticketPriceUnaltered;

    @Column(name = "owned_price", precision = 10, scale = 2)
    private BigDecimal ownedPrice;

    @Column(name = "suggested_retail_price", precision = 10, scale = 2)
    private BigDecimal suggestedRetailPrice;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
