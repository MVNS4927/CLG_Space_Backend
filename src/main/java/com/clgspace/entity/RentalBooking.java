package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "rental_bookings")
public class RentalBooking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "listing_id") public RentalListing listing;
    @ManyToOne(optional = false) @JoinColumn(name = "renter_id") public User renter;
    public LocalDate startDate;
    public LocalDate endDate;
    public BigDecimal amount;
    @Enumerated(EnumType.STRING) public BookingStatus status;
    public Instant holdExpiresAt;
}
