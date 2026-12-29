package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "appointments")
public class Appointment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    public Long userId;
    public Long otherUserId;
    @Enumerated(EnumType.STRING) public AppointmentType type;
    public Long purchaseId;
    public Long bookingId;
    public String location;
    public LocalDateTime startsAt;
    public String instructions;
}
