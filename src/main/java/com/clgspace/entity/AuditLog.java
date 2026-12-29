package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "audit_logs")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public Long actorId;
    public String action;
    public String target;
}
