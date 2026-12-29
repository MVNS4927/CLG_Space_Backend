package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "rental_listings")
public class RentalListing {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "owner_id") public User owner;
    public String name;
    @Enumerated(EnumType.STRING) public Category category;
    public String description;
    @Enumerated(EnumType.STRING) @Column(name = "item_condition") public Condition condition;
    public BigDecimal price;
    @Enumerated(EnumType.STRING) public PricingUnit pricingUnit;
    public LocalDate availableFrom;
    public LocalDate availableUntil;
    @Enumerated(EnumType.STRING) public ListingStatus status;
    public String rejectionReason;
}
