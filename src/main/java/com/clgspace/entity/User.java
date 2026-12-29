package com.clgspace.entity;

import com.clgspace.enums.Enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity @Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(insertable = false, updatable = false) public LocalDateTime createdAt;
    @Column(name = "college_fk") public Long collegeFk = 1L;
    public String firstName;
    public String lastName;
    public String collegeId;
    @Enumerated(EnumType.STRING) public Department department;
    public String mobile;
    public String email;
    public String passwordHash;
    @Enumerated(EnumType.STRING) public UserStatus status;
    @ManyToMany(fetch = FetchType.EAGER) @JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"), inverseJoinColumns = @JoinColumn(name = "role_id")) public Set<Role> roles = new HashSet<>();
    public boolean has(String role) { return roles.stream().anyMatch(r -> r.name.equals(role)); }
    public boolean isAdmin() { return has("ADMIN") || has("SUPERADMIN"); }
}
