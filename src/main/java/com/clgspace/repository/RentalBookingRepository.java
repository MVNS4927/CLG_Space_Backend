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

public interface RentalBookingRepository extends JpaRepository<RentalBooking, Long> {
    @Query("select count(b) from RentalBooking b where b.listing.id = :listing and b.status not in ('CANCELLED','RETURNED') and b.startDate <= :to and b.endDate >= :from")
    long overlapping(@Param("listing") Long listing, @Param("from") LocalDate from, @Param("to") LocalDate to);
    List<RentalBooking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, Instant time);
    List<RentalBooking> findByStatusInAndEndDateBefore(List<BookingStatus> statuses, LocalDate date);
    List<RentalBooking> findByStatusAndEndDate(BookingStatus status, LocalDate date);
    Page<RentalBooking> findByRenterId(Long renterId, Pageable p);
    Page<RentalBooking> findByStatusIn(List<BookingStatus> statuses, Pageable p);
}
