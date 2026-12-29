package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "otp_verifications")
public class OtpVerification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public Long userId;
    @Enumerated(EnumType.STRING) public OtpPurpose purpose;
    public String codeHash;
    public Instant expiresAt;
    public int attempts;
    public boolean consumed;
}
