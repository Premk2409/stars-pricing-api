package com.macys.pricing.repository;

import com.macys.pricing.domain.entity.PriceSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PriceScheduleRepository extends JpaRepository<PriceSchedule, Long> {

    @Query("SELECT s FROM PriceSchedule s " +
           "JOIN FETCH s.priceEvent e " +
           "WHERE s.priceableItem.priceableItemId = :itemId " +
           "  AND s.disabledFlag = FALSE " +
           "  AND s.startTime <= :asOf " +
           "  AND (s.endTime IS NULL OR s.endTime >= :asOf) " +
           "ORDER BY s.priceRetail ASC, s.startTime DESC")
    List<PriceSchedule> findActiveSchedules(
            @Param("itemId") Long priceableItemId, @Param("asOf") OffsetDateTime asOf);

    @Query("SELECT s FROM PriceSchedule s " +
           "JOIN FETCH s.priceEvent e " +
           "WHERE s.priceableItem.priceableItemId = :itemId " +
           "  AND s.disabledFlag = FALSE " +
           "  AND s.startTime > :asOf " +
           "ORDER BY s.startTime ASC")
    List<PriceSchedule> findUpcomingSchedules(
            @Param("itemId") Long priceableItemId, @Param("asOf") OffsetDateTime asOf);

    @Query("SELECT s FROM PriceSchedule s " +
           "JOIN FETCH s.priceEvent e " +
           "WHERE s.priceableItem.priceableItemId = :itemId " +
           "  AND s.disabledFlag = FALSE " +
           "  AND s.endTime < :asOf " +
           "ORDER BY s.endTime DESC")
    List<PriceSchedule> findExpiredSchedules(
            @Param("itemId") Long priceableItemId, @Param("asOf") OffsetDateTime asOf);

    @Query("SELECT s FROM PriceSchedule s " +
           "JOIN FETCH s.priceEvent e " +
           "WHERE s.priceableItem.priceableItemId IN :itemIds " +
           "  AND s.disabledFlag = FALSE " +
           "  AND s.startTime <= :asOf " +
           "  AND (s.endTime IS NULL OR s.endTime >= :asOf) " +
           "ORDER BY s.priceRetail ASC")
    List<PriceSchedule> findAllActiveForItems(
            @Param("itemIds") List<Long> itemIds, @Param("asOf") OffsetDateTime asOf);

    @Query("SELECT s FROM PriceSchedule s " +
           "JOIN FETCH s.priceEvent e " +
           "WHERE s.priceableItem.priceableItemId IN :itemIds " +
           "  AND s.disabledFlag = FALSE " +
           "  AND s.startTime > :asOf " +
           "ORDER BY s.startTime ASC")
    List<PriceSchedule> findAllUpcomingForItems(
            @Param("itemIds") List<Long> itemIds, @Param("asOf") OffsetDateTime asOf);
}
