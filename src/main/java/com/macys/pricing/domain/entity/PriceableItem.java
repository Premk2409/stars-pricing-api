package com.macys.pricing.domain.entity;

import com.macys.pricing.domain.enums.PriceableItemType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "priceable_items", uniqueConstraints = {
    @UniqueConstraint(name = "uq_tenant_type_business", columnNames = {"tenant_code", "priceable_item_type", "business_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class PriceableItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "priceable_item_id")
    private Long priceableItemId;

    @Column(name = "tenant_code", nullable = false, length = 8)
    private String tenantCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "priceable_item_type", nullable = false, length = 16)
    private PriceableItemType priceableItemType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_priceable_item_id")
    private PriceableItem parent;

    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    private List<PriceableItem> children = new ArrayList<>();

    @Column(name = "root_product_id", nullable = false)
    private Long rootProductId;

    @Column(name = "item_name")
    private String itemName;

    @Column(name = "division_hard_limit")
    private Integer divisionHardLimit;

    @Column(name = "division_soft_limit")
    private Integer divisionSoftLimit;

    @Column(name = "first_available_purchase_date")
    private OffsetDateTime firstAvailablePurchaseDate;

    @OneToOne(mappedBy = "priceableItem", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private ItemBasePrice basePrice;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
