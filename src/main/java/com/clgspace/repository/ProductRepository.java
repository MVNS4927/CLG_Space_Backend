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

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Product p where p.id = :id")
    Optional<Product> lockById(@Param("id") Long id);
    @Query("select p from Product p where p.deleted = false and p.status = :status and lower(p.name) like lower(concat('%',:q,'%')) and (:category is null or p.category = :category) and (:condition is null or p.condition = :condition) and (:min is null or p.price >= :min) and (:max is null or p.price <= :max)")
    Page<Product> search(@Param("status") ProductStatus status, @Param("q") String q, @Param("category") Category category, @Param("condition") Condition condition, @Param("min") BigDecimal min, @Param("max") BigDecimal max, Pageable page);
    Page<Product> findBySellerIdAndDeletedFalse(Long sellerId, Pageable p);
}
