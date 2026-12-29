package com.clgspace.controller;

import com.clgspace.dto.Dtos.*;
import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.service.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Student-facing endpoints. */
@RestController
@RequestMapping("/api")
public class ApiController {
    private final ProductService products;
    private final PurchaseService purchases;
    private final AccountService account;
    public ApiController(ProductService p, PurchaseService s, AccountService a) { products = p; purchases = s; account = a; }

    @GetMapping("/users/me") Me me(@AuthenticationPrincipal User u) { return Me.of(u); }

    @GetMapping("/products")
    Page<ProductView> browse(@RequestParam(defaultValue = "") String q, @RequestParam(required = false) Category category,
            @RequestParam(required = false) Condition condition, @RequestParam(required = false) BigDecimal min,
            @RequestParam(required = false) BigDecimal max, @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page) {
        return products.browse(q, category, condition, min, max, sort, page);
    }
    @GetMapping("/products/{id}") ProductView product(@PathVariable Long id, @AuthenticationPrincipal User u) { return products.get(id, u); }
    @GetMapping("/products/mine") Page<ProductView> mine(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return products.mine(u, page); }

    @PostMapping(value = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ProductView create(@AuthenticationPrincipal User u, @Valid @ModelAttribute ProductForm form,
            @RequestParam("photos") List<MultipartFile> photos, @RequestParam(value = "warranty", required = false) List<MultipartFile> warranty) {
        return products.create(u, form, photos, warranty == null ? List.of() : warranty);
    }
    @PutMapping("/products/{id}") ProductView update(@AuthenticationPrincipal User u, @PathVariable Long id, @Valid @RequestBody ProductForm form) { return products.update(u, id, form); }

    @GetMapping("/files/products/{id}")
    ResponseEntity<byte[]> image(@PathVariable Long id, @AuthenticationPrincipal User u) { return file(products.image(id, u)); }

    @PostMapping("/purchases/{productId}") PurchaseView buy(@AuthenticationPrincipal User u, @PathVariable Long productId) { return purchases.buy(u, productId); }
    @DeleteMapping("/purchases/{id}") void cancel(@AuthenticationPrincipal User u, @PathVariable Long id) { purchases.cancel(u, id); }
    @GetMapping("/purchases") Page<PurchaseView> myPurchases(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return account.purchases(u, page); }

    @PostMapping(value = "/payments/{purchaseId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PaymentView pay(@AuthenticationPrincipal User u, @PathVariable Long purchaseId, @RequestParam PaymentMethod method,
            @RequestParam(required = false) String txnId, @RequestParam(required = false) MultipartFile proof) {
        return purchases.pay(u, purchaseId, method, txnId, proof);
    }
    @GetMapping("/payments") Page<PaymentView> myPayments(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return account.payments(u, page); }
    @GetMapping("/payments/qr") ResponseEntity<byte[]> qr() { return file(account.qr()); }

    @GetMapping("/payouts") Page<PayoutView> payouts(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return account.payouts(u, page); }
    @GetMapping("/appointments") Page<AppointmentView> appointments(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return account.appointments(u, page); }
    @GetMapping("/notifications") Page<NotificationView> notifications(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return account.notifications(u, page); }
    @GetMapping("/notifications/unread") Map<String, Long> unread(@AuthenticationPrincipal User u) { return Map.of("count", account.unread(u)); }
    @PutMapping("/notifications/{id}/read") void read(@AuthenticationPrincipal User u, @PathVariable Long id) { account.read(u, id); }
    @PutMapping("/notifications/read-all") void readAll(@AuthenticationPrincipal User u) { account.readAll(u); }

    private static ResponseEntity<byte[]> file(ProductService.File f) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.contentType())).header("X-Content-Type-Options", "nosniff").body(f.data());
    }
}
