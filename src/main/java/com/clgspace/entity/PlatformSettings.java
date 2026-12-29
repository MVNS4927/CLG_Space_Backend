package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "platform_settings")
public class PlatformSettings {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public String collegeName;
    public String allowedDomains;
    public String qrPath;
    public String qrType;
    public BigDecimal singleRate;
    public BigDecimal doubleRate;
    public int reservationMinutes;
    public int offerHours;
}
