package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public Long userId;
    @ManyToOne @JoinColumn(name = "purchase_id") public PurchaseRequest purchase;
    @ManyToOne @JoinColumn(name = "booking_id") public RentalBooking booking;
    @Enumerated(EnumType.STRING) public PaymentMethod method;
    @Enumerated(EnumType.STRING) public PaymentStatus status;
    public BigDecimal amount;
    public String txnId;
    public String adminNote;
}
