package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "rental_images")
public class RentalImage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long listingId;
    public String path;
    public String contentType;
    public boolean warranty;
}
