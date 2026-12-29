package com.clgspace.controller;

import com.clgspace.dto.Dtos.*;
import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final ProductService products;
    private final PurchaseService purchases;
    private final AccountService account;
    public AdminController(ProductService p, PurchaseService s, AccountService a) { products = p; purchases = s; account = a; }

    @GetMapping("/products") Page<ProductView> products(@RequestParam ProductStatus status, @RequestParam(defaultValue = "0") int page) { return products.byStatus(status, page); }
    @PutMapping("/products/{id}/approve") void approve(@AuthenticationPrincipal User a, @PathVariable Long id) { products.decide(a, id, true, null); }
    @PutMapping("/products/{id}/reject") void reject(@AuthenticationPrincipal User a, @PathVariable Long id, @Valid @RequestBody Reason r) { products.decide(a, id, false, r.reason()); }

    @GetMapping("/payments") Page<PaymentView> payments(@RequestParam PaymentStatus status, @RequestParam(defaultValue = "0") int page) { return account.paymentsByStatus(status, page); }
    @PutMapping("/payments/{id}") void decide(@AuthenticationPrincipal User a, @PathVariable Long id, @Valid @RequestBody Decision d) { purchases.decide(a, id, d.approve(), d.note()); }
    @GetMapping("/payments/{id}/proof")
    ResponseEntity<byte[]> proof(@PathVariable Long id) {
        var f = account.proof(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.contentType())).body(f.data());
    }
    @PostMapping("/appointments") void schedule(@AuthenticationPrincipal User a, @Valid @RequestBody AppointmentForm f) { purchases.schedule(a, f); }
    @PutMapping("/purchases/{id}/handover") void handover(@AuthenticationPrincipal User a, @PathVariable Long id) { purchases.handover(a, id); }
    @GetMapping("/payouts") Page<PayoutView> payouts(@RequestParam(defaultValue = "0") int page) { return account.allPayouts(page); }
    @PutMapping("/payouts/{id}") void paid(@AuthenticationPrincipal User a, @PathVariable Long id, @Valid @RequestBody Reason reference) { purchases.paidOut(a, id, reference.reason()); }

    @GetMapping("/users") Page<Me> users(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page) { return account.users(q, page); }
    @PutMapping("/users/{id}/status") void status(@AuthenticationPrincipal User a, @PathVariable Long id, @RequestParam UserStatus value) { account.setStatus(a, id, value); }
    @PostMapping("/admins") void invite(@AuthenticationPrincipal User a, @Valid @RequestBody EmailOnly e) { account.setAdmin(a, e.email(), true); }
    @DeleteMapping("/admins") void revoke(@AuthenticationPrincipal User a, @RequestParam String email) { account.setAdmin(a, email, false); }

    @GetMapping("/settings") Settings settings() { return account.settings(); }
    @PutMapping("/settings") void save(@AuthenticationPrincipal User a, @Valid @RequestBody Settings s) { account.save(a, s); }
    @PostMapping(value = "/settings/qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    void qr(@AuthenticationPrincipal User a, @RequestParam MultipartFile file) { account.saveQr(a, file); }
}
