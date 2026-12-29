package com.clgspace.dto;

import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public final class Dtos {
    private Dtos() {}
    static final String PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$";

    public record Register(@NotBlank @Size(max = 60) String firstName, @NotBlank @Size(max = 60) String lastName,
            @NotBlank @Size(max = 30) String collegeId, @NotNull Department department,
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a 10-digit Indian mobile number") String mobile,
            @NotBlank @Email String email,
            @NotNull @Pattern(regexp = PASSWORD, message = "Use 8+ characters with upper, lower, digit and symbol") String password,
            @NotNull String confirmPassword) {}
    public record Verify(@NotBlank String email, @NotBlank String code) {}
    public record EmailOnly(@NotBlank String email) {}
    public record Reset(@NotBlank String email, @NotBlank String code, @NotNull @Pattern(regexp = PASSWORD, message = "Password is too weak") String password) {}
    public record Login(@NotBlank String identifier, @NotBlank String password, boolean remember) {}
    public record Me(Long id, String firstName, String lastName, String collegeId, Department department, String mobile,
            String email, UserStatus status, boolean admin, boolean superAdmin) {
        public static Me of(User u) {
            return new Me(u.id, u.firstName, u.lastName, u.collegeId, u.department, u.mobile, u.email, u.status, u.isAdmin(), u.has("SUPERADMIN"));
        }
    }
    public record Token(String accessToken, Me user) {}
    public record ProductForm(@NotBlank @Size(max = 120) String name, @NotNull Category category,
            @NotNull @DecimalMin("1") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @NotBlank @Size(max = 2000) String description, @NotNull Condition condition) {}
    public record ImageView(Long id, boolean warranty) {}
    public record ProductView(Long id, String name, Category category, BigDecimal price, String description, Condition condition,
            ProductStatus status, String rejectionReason, Long sellerId, String sellerName, Department sellerDepartment, List<ImageView> images) {}
    public record Reason(@NotBlank @Size(max = 500) String reason) {}
    public record PurchaseView(Long id, Long productId, String productName, BigDecimal amount, PurchaseStatus status, Instant expiresAt) {
        public static PurchaseView of(PurchaseRequest p) { return new PurchaseView(p.id, p.product.id, p.product.name, p.amount, p.status, p.expiresAt); }
    }
    public record PaymentView(Long id, Long userId, Long purchaseId, Long bookingId, String item, PaymentMethod method, PaymentStatus status,
            BigDecimal amount, String txnId, String adminNote, LocalDateTime createdAt, boolean hasProof) {}
    public record Decision(boolean approve, @Size(max = 500) String note) {}
    public record AppointmentForm(@NotNull AppointmentType type, Long purchaseId, Long bookingId, @NotBlank String location,
            @NotNull @Future LocalDateTime startsAt, @Size(max = 500) String instructions) {}
    public record Settings(@NotBlank String collegeName, @NotNull String allowedDomains,
            @NotNull @DecimalMin("0.01") BigDecimal singleRate, @NotNull @DecimalMin("0.01") BigDecimal doubleRate,
            @Min(5) @Max(1440) int reservationMinutes, @Min(1) @Max(168) int offerHours) {}
    public record PayoutView(Long id, Long userId, BigDecimal amount, PayoutStatus status, String reference) {
        public static PayoutView of(Payout p) { return new PayoutView(p.id, p.userId, p.amount, p.status, p.reference); }
    }
    public record AppointmentView(Long id, AppointmentType type, Long purchaseId, Long bookingId, String location, LocalDateTime startsAt, String instructions) {
        public static AppointmentView of(Appointment a) { return new AppointmentView(a.id, a.type, a.purchaseId, a.bookingId, a.location, a.startsAt, a.instructions); }
    }
    public record NotificationView(Long id, String message, String link, boolean read, LocalDateTime createdAt) {
        public static NotificationView of(Notification n) { return new NotificationView(n.id, n.message, n.link, n.read, n.createdAt); }
    }
    public record RentalForm(@NotBlank @Size(max = 120) String name, @NotNull Category category, @NotBlank @Size(max = 2000) String description,
            @NotNull Condition condition, @NotNull @DecimalMin("1") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @NotNull PricingUnit pricingUnit, @NotNull @FutureOrPresent LocalDate availableFrom, @NotNull LocalDate availableUntil) {}
    public record ListingView(Long id, String name, Category category, String description, Condition condition, BigDecimal price,
            PricingUnit pricingUnit, LocalDate availableFrom, LocalDate availableUntil, ListingStatus status, String rejectionReason,
            Long ownerId, String ownerName, List<ImageView> images) {}
    public record DateRange(@NotNull LocalDate start, @NotNull LocalDate end) {}
    public record Quote(boolean available, BigDecimal amount) {}
    public record BookingView(Long id, Long listingId, String name, Long renterId, LocalDate startDate, LocalDate endDate, BigDecimal amount, BookingStatus status) {
        public static BookingView of(RentalBooking b) { return new BookingView(b.id, b.listing.id, b.listing.name, b.renter.id, b.startDate, b.endDate, b.amount, b.status); }
    }
}
