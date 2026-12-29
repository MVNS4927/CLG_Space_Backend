package com.clgspace.repository;

import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByEmailIgnoreCaseOrCollegeIdIgnoreCase(String email, String collegeId);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByCollegeIdIgnoreCase(String collegeId);
    boolean existsByMobile(String mobile);
    @Query("select u from User u where lower(u.collegeId) like lower(concat('%',:q,'%')) or lower(concat(u.firstName,' ',u.lastName)) like lower(concat('%',:q,'%'))")
    Page<User> search(@Param("q") String q, Pageable p);
    @Query("select u from User u join u.roles r where r.name in ('ADMIN','SUPERADMIN')")
    List<User> admins();
}
