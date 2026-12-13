package com.macys.pricing.repository;

import com.macys.pricing.domain.entity.ItemBasePrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ItemBasePriceRepository extends JpaRepository<ItemBasePrice, Long> {

    Optional<ItemBasePrice> findByPriceableItemPriceableItemId(Long priceableItemId);
}
