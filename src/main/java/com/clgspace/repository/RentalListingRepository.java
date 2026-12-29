package com.clgspace.repository;

import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface RentalListingRepository extends JpaRepository<RentalListing, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select l from RentalListing l where l.id = :id")
    Optional<RentalListing> lockById(@Param("id") Long id);
    @Query("select l from RentalListing l where l.status = :status and lower(l.name) like lower(concat('%',:q,'%')) and (:category is null or l.category = :category) and (:unit is null or l.pricingUnit = :unit) and (:min is null or l.price >= :min) and (:max is null or l.price <= :max) and (:from is null or (l.availableFrom <= :from and l.availableUntil >= :to and not exists (select b.id from RentalBooking b where b.listing = l and b.status not in ('CANCELLED','RETURNED') and b.startDate <= :to and b.endDate >= :from)))")
    Page<RentalListing> search(@Param("status") ListingStatus status, @Param("q") String q, @Param("category") Category category, @Param("unit") PricingUnit unit,
            @Param("min") BigDecimal min, @Param("max") BigDecimal max, @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable p);
    Page<RentalListing> findByOwnerId(Long ownerId, Pageable p);
}
