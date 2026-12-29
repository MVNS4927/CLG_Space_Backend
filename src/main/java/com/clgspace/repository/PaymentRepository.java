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

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByPurchaseId(Long purchaseId);
    Optional<Payment> findByBookingId(Long bookingId);
    boolean existsByTxnId(String txnId);
    Page<Payment> findByUserId(Long userId, Pageable p);
    Page<Payment> findByStatus(PaymentStatus status, Pageable p);
}
