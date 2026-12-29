package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "refresh_tokens")
public class RefreshToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public Long userId;
    public String tokenHash;
    public Instant expiresAt;
    public boolean revoked;
    public boolean remember;
}
