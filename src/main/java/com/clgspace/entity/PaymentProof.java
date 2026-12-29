package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "payment_proofs")
public class PaymentProof {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public Long paymentId;
    public String path;
    public String contentType;
}
