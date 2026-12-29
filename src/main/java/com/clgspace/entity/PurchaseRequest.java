package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "purchase_requests")
public class PurchaseRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    @ManyToOne(optional = false) @JoinColumn(name = "product_id") public Product product;
    @ManyToOne(optional = false) @JoinColumn(name = "buyer_id") public User buyer;
    public BigDecimal amount;
    @Enumerated(EnumType.STRING) public PurchaseStatus status;
    public Instant expiresAt;
}
