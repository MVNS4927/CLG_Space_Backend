package com.clgspace.controller;

import com.clgspace.dto.Dtos.*;
import com.clgspace.entity.User;
import com.clgspace.enums.Enums.*;
import com.clgspace.service.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class RentalController {
    private final RentalService rentals;
    private final PurchaseService purchases;
    public RentalController(RentalService r, PurchaseService p) { rentals = r; purchases = p; }

    @GetMapping("/rentals")
    Page<ListingView> browse(@RequestParam(defaultValue = "") String q, @RequestParam(required = false) Category category,
            @RequestParam(required = false) PricingUnit unit, @RequestParam(required = false) BigDecimal min, @RequestParam(required = false) BigDecimal max,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue = "0") int page) {
        return rentals.browse(ListingStatus.AVAILABLE, q, category, unit, min, max, from, to, page);
    }
    @GetMapping("/rentals/mine") Page<ListingView> mine(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return rentals.mine(u, page); }
    @GetMapping("/rentals/{id}") ListingView get(@PathVariable Long id, @AuthenticationPrincipal User u) { return rentals.get(id, u); }
    @PostMapping(value = "/rentals", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ListingView create(@AuthenticationPrincipal User u, @Valid @ModelAttribute RentalForm form, @RequestParam("photos") List<MultipartFile> photos,
            @RequestParam(value = "warranty", required = false) List<MultipartFile> warranty) {
        return rentals.create(u, form, photos, warranty == null ? List.of() : warranty);
    }
    @GetMapping("/files/rentals/{id}")
    ResponseEntity<byte[]> image(@PathVariable Long id, @AuthenticationPrincipal User u) {
        var f = rentals.image(id, u);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.contentType())).header("X-Content-Type-Options", "nosniff").body(f.data());
    }
    @PostMapping("/rentals/{id}/quote") Quote quote(@PathVariable Long id, @Valid @RequestBody DateRange p) { return rentals.quote(id, p); }
    @PostMapping("/rentals/{id}/bookings") BookingView book(@AuthenticationPrincipal User u, @PathVariable Long id, @Valid @RequestBody DateRange p) { return rentals.book(u, id, p); }
    @GetMapping("/bookings") Page<BookingView> bookings(@AuthenticationPrincipal User u, @RequestParam(defaultValue = "0") int page) { return rentals.myBookings(u, page); }
    @DeleteMapping("/bookings/{id}") void cancel(@AuthenticationPrincipal User u, @PathVariable Long id) { rentals.cancel(u, id); }
    @PutMapping("/bookings/{id}/return") void requestReturn(@AuthenticationPrincipal User u, @PathVariable Long id) { rentals.requestReturn(u, id); }
    @PostMapping(value = "/bookings/{id}/payment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PaymentView pay(@AuthenticationPrincipal User u, @PathVariable Long id, @RequestParam PaymentMethod method,
            @RequestParam(required = false) String txnId, @RequestParam(required = false) MultipartFile proof) {
        return purchases.payBooking(u, id, method, txnId, proof);
    }

    @GetMapping("/admin/rentals")
    Page<ListingView> review(@RequestParam ListingStatus status, @RequestParam(defaultValue = "0") int page) {
        return rentals.browse(status, "", null, null, null, null, null, null, page);
    }
    @PutMapping("/admin/rentals/{id}/approve") void approve(@AuthenticationPrincipal User a, @PathVariable Long id) { rentals.review(a, id, true, null); }
    @PutMapping("/admin/rentals/{id}/reject") void reject(@AuthenticationPrincipal User a, @PathVariable Long id, @Valid @RequestBody Reason r) { rentals.review(a, id, false, r.reason()); }
    @GetMapping("/admin/bookings") Page<BookingView> open(@RequestParam(defaultValue = "0") int page) { return rentals.openBookings(page); }
    @PutMapping("/admin/bookings/{id}/collected") void collected(@AuthenticationPrincipal User a, @PathVariable Long id) { rentals.collected(a, id); }
    @PutMapping("/admin/bookings/{id}/returned") void returned(@AuthenticationPrincipal User a, @PathVariable Long id) { rentals.returned(a, id); }
}
