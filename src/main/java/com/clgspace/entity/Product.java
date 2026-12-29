package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    @ManyToOne(optional = false) @JoinColumn(name = "seller_id") public User seller;
    public String name;
    @Enumerated(EnumType.STRING) public Category category;
    public BigDecimal price;
    public String description;
    @Enumerated(EnumType.STRING) @Column(name = "item_condition") public Condition condition;
    @Enumerated(EnumType.STRING) public ProductStatus status;
    public String rejectionReason;
    public boolean deleted;
}
