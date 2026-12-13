package com.macys.pricing.repository;

import com.macys.pricing.domain.entity.PriceableItem;
import com.macys.pricing.domain.enums.PriceableItemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PriceableItemRepository extends JpaRepository<PriceableItem, Long> {

    Optional<PriceableItem> findByTenantCodeAndPriceableItemTypeAndBusinessId(
            String tenantCode, PriceableItemType priceableItemType, Long businessId);

    @Query("SELECT p FROM PriceableItem p " +
           "LEFT JOIN FETCH p.basePrice " +
           "WHERE p.tenantCode = :tenantCode AND p.rootProductId = :rootProductId " +
           "ORDER BY p.priceableItemType, p.businessId")
    List<PriceableItem> findAllByTenantAndRootProductWithBasePrice(
            @Param("tenantCode") String tenantCode, @Param("rootProductId") Long rootProductId);

    List<PriceableItem> findByTenantCodeAndParentPriceableItemId(String tenantCode, Long parentPriceableItemId);
}
