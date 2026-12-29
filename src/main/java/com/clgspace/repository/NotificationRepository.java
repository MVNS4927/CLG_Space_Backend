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

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUserId(Long userId, Pageable p);
    long countByUserIdAndReadFalse(Long userId);
    @Modifying @Query("update Notification n set n.read = true where n.userId = :id")
    void readAll(@Param("id") Long userId);
}
