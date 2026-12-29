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

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {
    List<PurchaseRequest> findByStatusAndExpiresAtBefore(PurchaseStatus status, Instant time);
    Page<PurchaseRequest> findByBuyerId(Long buyerId, Pageable p);
}
