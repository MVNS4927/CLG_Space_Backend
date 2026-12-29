package com.clgspace.service;

import com.clgspace.dto.Dtos.*;
import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.exception.ApiException;
import com.clgspace.repository.*;
import com.clgspace.util.Pricing;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Rule: every change to a booking first locks its listing row, so two bookings cannot overlap. */
@Service
@Transactional
public class RentalService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private final RentalListingRepository listings;
    private final RentalImageRepository images;
    private final RentalBookingRepository bookings;
    private final PaymentRepository payments;
    private final PayoutRepository payouts;
    private final AppointmentRepository appointments;
    private final PlatformSettingsRepository settings;
    private final StorageService storage;
    private final NotificationService notify;
    @PersistenceContext private EntityManager entityManager;

    public RentalService(RentalListingRepository listings, RentalImageRepository images, RentalBookingRepository bookings, PaymentRepository payments,
            PayoutRepository payouts, AppointmentRepository appointments, PlatformSettingsRepository settings, StorageService storage, NotificationService notify) {
        this.listings = listings; this.images = images; this.bookings = bookings; this.payments = payments; this.payouts = payouts;
        this.appointments = appointments; this.settings = settings; this.storage = storage; this.notify = notify;
    }

    private static Pageable page(int n) { return PageRequest.of(Math.max(n, 0), 12, Sort.by("id").descending()); }

    public ListingView view(RentalListing l) {
        return new ListingView(l.id, l.name, l.category, l.description, l.condition, l.price, l.pricingUnit, l.availableFrom, l.availableUntil,
                l.status, l.rejectionReason, l.owner.id, l.owner.firstName + " " + l.owner.lastName,
                images.findByListingIdOrderById(l.id).stream().map(i -> new ImageView(i.id, i.warranty)).toList());
    }

    private static boolean canSee(RentalListing l, User u) {
        return l.status == ListingStatus.AVAILABLE || (u != null && (u.isAdmin() || u.id.equals(l.owner.id)));
    }

    public Page<ListingView> browse(ListingStatus status, String q, Category c, PricingUnit unit, BigDecimal min, BigDecimal max, LocalDate from, LocalDate to, int n) {
        if ((from == null) != (to == null) || (from != null && to.isBefore(from))) throw ApiException.bad("Choose both dates, in order");
        return listings.search(status, q, c, unit, min, max, from, to, page(n)).map(this::view);
    }
    public Page<ListingView> mine(User u, int n) { return listings.findByOwnerId(u.id, page(n)).map(this::view); }
    public ListingView get(Long id, User u) { return view(listings.findById(id).filter(l -> canSee(l, u)).orElseThrow(ApiException::notFound)); }

    public ListingView create(User u, RentalForm f, List<MultipartFile> photos, List<MultipartFile> warranty) {
        ProductService.requireActive(u);
        if (photos.isEmpty() || photos.size() > 5 || warranty.size() > 3) throw ApiException.bad("Add 1-5 photos and at most 3 warranty images");
        if (f.availableUntil().isBefore(f.availableFrom())) throw ApiException.bad("Available Until is before Available From");
        var l = new RentalListing();
        l.owner = u; l.name = f.name(); l.category = f.category(); l.description = f.description(); l.condition = f.condition();
        l.price = f.price(); l.pricingUnit = f.pricingUnit(); l.availableFrom = f.availableFrom(); l.availableUntil = f.availableUntil();
        l.status = ListingStatus.PENDING_APPROVAL;
        listings.save(l);
        save(l, photos, false);
        save(l, warranty, true);
        notify.admins("New rental listing to review: " + l.name);
        notify.send(u.id, "Listing submitted: " + l.name, "/dashboard");
        return view(l);
    }

    private void save(RentalListing l, List<MultipartFile> files, boolean warranty) {
        for (var file : files) {
            var s = storage.saveImage(file);
            var i = new RentalImage();
            i.listingId = l.id; i.path = s.path(); i.contentType = s.contentType(); i.warranty = warranty;
            images.save(i);
        }
    }

    public ProductService.File image(Long imageId, User u) {
        var i = images.findById(imageId).orElseThrow(ApiException::notFound);
        listings.findById(i.listingId).filter(l -> canSee(l, u)).orElseThrow(ApiException::notFound);
        return new ProductService.File(storage.read(i.path), i.contentType);
    }

    public void review(User admin, Long id, boolean approve, String reason) {
        var l = listings.lockById(id).orElseThrow(ApiException::notFound);
        if (l.status != ListingStatus.PENDING_APPROVAL) throw ApiException.conflict("This listing is not waiting for review");
        l.status = approve ? ListingStatus.AVAILABLE : ListingStatus.REJECTED;
        l.rejectionReason = approve ? null : reason;
        notify.send(l.owner.id, l.name + (approve ? " was approved" : " was rejected: " + reason), "/dashboard");
        notify.audit(admin, approve ? "APPROVE_RENTAL" : "REJECT_RENTAL", "listing:" + id);
    }

    private BigDecimal price(RentalListing l, DateRange p) {
        if (p.end().isBefore(p.start())) throw ApiException.bad("End date is before start date");
        if (p.start().isBefore(LocalDate.now(ZONE)) || p.start().isBefore(l.availableFrom) || p.end().isAfter(l.availableUntil))
            throw ApiException.bad("Dates are outside the available period");
        return Pricing.rental(p.start(), p.end(), l.pricingUnit.days, l.price);
    }

    public Quote quote(Long listingId, DateRange p) {
        var l = listings.findById(listingId).filter(x -> x.status == ListingStatus.AVAILABLE).orElseThrow(ApiException::notFound);
        var amount = price(l, p);
        return new Quote(bookings.overlapping(l.id, p.start(), p.end()) == 0, amount);
    }

    public BookingView book(User u, Long listingId, DateRange p) {
        ProductService.requireActive(u);
        var l = listings.lockById(listingId).filter(x -> x.status == ListingStatus.AVAILABLE).orElseThrow(ApiException::notFound);
        if (l.owner.id.equals(u.id)) throw ApiException.bad("You cannot rent your own item");
        var amount = price(l, p);
        if (bookings.overlapping(l.id, p.start(), p.end()) > 0) throw ApiException.conflict("Those dates are already booked");
        var b = new RentalBooking();
        b.listing = l; b.renter = u; b.startDate = p.start(); b.endDate = p.end(); b.amount = amount; b.status = BookingStatus.PAYMENT_PENDING;
        b.holdExpiresAt = Instant.now().plus(Duration.ofMinutes(settings.findById(1L).orElseThrow().reservationMinutes));
        return BookingView.of(bookings.save(b));
    }

    private RentalBooking locked(Long id) {
        var b = bookings.findById(id).orElseThrow(ApiException::notFound);
        listings.lockById(b.listing.id).orElseThrow(ApiException::notFound);
        entityManager.refresh(b);
        return b;
    }

    private RentalBooking own(User u, Long id) {
        var b = locked(id);
        if (!b.renter.id.equals(u.id)) throw ApiException.forbidden();
        return b;
    }

    /** Returns the payment; the caller turns it into a view. */
    public Payment pay(User u, Long bookingId, PaymentMethod method, String txnId, MultipartFile proof, PaymentProofRepository proofs) {
        var b = own(u, bookingId);
        if (b.status != BookingStatus.PAYMENT_PENDING || b.holdExpiresAt.isBefore(Instant.now())) throw ApiException.conflict("The hold ended or payment was already submitted");
        var pay = new Payment();
        pay.userId = u.id; pay.booking = b; pay.method = method; pay.amount = b.amount;
        if (method == PaymentMethod.UPI) {
            if (txnId == null || !txnId.matches("[A-Za-z0-9]{12,35}")) throw ApiException.bad("Enter a valid UPI transaction ID (12-35 letters or digits)");
            pay.txnId = txnId.toUpperCase();
            if (payments.existsByTxnId(pay.txnId)) throw ApiException.conflict("This transaction ID was already used");
            pay.status = PaymentStatus.UNDER_REVIEW;
        } else pay.status = PaymentStatus.CASH_PENDING;
        payments.save(pay);
        if (method == PaymentMethod.UPI && proof != null && !proof.isEmpty()) {
            var s = storage.saveImage(proof);
            var row = new PaymentProof();
            row.paymentId = pay.id; row.path = s.path(); row.contentType = s.contentType();
            proofs.save(row);
        }
        b.status = BookingStatus.PAYMENT_UNDER_REVIEW;
        b.holdExpiresAt = null;
        notify.admins("Rental payment to check for " + b.listing.name);
        return pay;
    }

    public void decide(User admin, Payment pay, boolean approve, String note) {
        var b = locked(pay.booking.id);
        entityManager.refresh(pay);
        var done = pay.method == PaymentMethod.UPI ? PaymentStatus.APPROVED : PaymentStatus.CASH_RECEIVED;
        if (pay.status == (approve ? done : PaymentStatus.REJECTED)) return;
        if (pay.status != PaymentStatus.UNDER_REVIEW && pay.status != PaymentStatus.CASH_PENDING) throw ApiException.conflict("This payment was already decided");
        pay.status = approve ? done : PaymentStatus.REJECTED;
        pay.adminNote = note;
        b.status = approve ? BookingStatus.CONFIRMED : BookingStatus.CANCELLED;
        notify.send(b.renter.id, "Rental payment " + (approve ? "approved" : "rejected") + " for " + b.listing.name, "/dashboard");
        if (approve) notify.send(b.listing.owner.id, b.listing.name + " was booked from " + b.startDate + " to " + b.endDate, "/dashboard");
        notify.audit(admin, approve ? "APPROVE_PAYMENT" : "REJECT_PAYMENT", "payment:" + pay.id);
    }

    public void cancel(User u, Long id) {
        var b = own(u, id);
        if (b.status != BookingStatus.PAYMENT_PENDING) throw ApiException.conflict("This booking can no longer be cancelled");
        b.status = BookingStatus.CANCELLED;
    }

    public void schedule(User admin, AppointmentForm f) {
        if (f.bookingId() == null) throw ApiException.bad("Booking is required");
        var b = locked(f.bookingId());
        boolean ok = switch (f.type()) {
            case CASH_MEETING -> b.status == BookingStatus.PAYMENT_UNDER_REVIEW;
            case RENTAL_COLLECTION -> b.status == BookingStatus.CONFIRMED;
            case RENTAL_RETURN -> b.status == BookingStatus.ACTIVE || b.status == BookingStatus.RETURN_REQUESTED || b.status == BookingStatus.OVERDUE;
            default -> false;
        };
        if (!ok) throw ApiException.conflict("That appointment type does not fit this booking");
        var a = new Appointment();
        a.userId = b.renter.id; a.otherUserId = f.type() == AppointmentType.CASH_MEETING ? null : b.listing.owner.id;
        a.type = f.type(); a.bookingId = b.id; a.location = f.location(); a.startsAt = f.startsAt(); a.instructions = f.instructions();
        appointments.save(a);
        notify.send(a.userId, "Appointment scheduled for " + b.listing.name, "/dashboard");
        if (a.otherUserId != null) notify.send(a.otherUserId, "Appointment scheduled for " + b.listing.name, "/dashboard");
        notify.audit(admin, "SCHEDULE", "booking:" + b.id);
    }

    public void requestReturn(User u, Long id) {
        var b = own(u, id);
        if (b.status != BookingStatus.ACTIVE && b.status != BookingStatus.OVERDUE) throw ApiException.conflict("This rental is not active");
        if (b.status == BookingStatus.ACTIVE) b.status = BookingStatus.RETURN_REQUESTED;
        notify.admins("Return requested for " + b.listing.name);
    }

    public void collected(User admin, Long id) {
        var b = locked(id);
        if (b.status != BookingStatus.CONFIRMED) throw ApiException.conflict("Only a confirmed booking can be collected");
        b.status = BookingStatus.ACTIVE;
        notify.audit(admin, "COLLECTED", "booking:" + id);
    }

    public void returned(User admin, Long id) {
        var b = locked(id);
        if (b.status != BookingStatus.ACTIVE && b.status != BookingStatus.RETURN_REQUESTED && b.status != BookingStatus.OVERDUE)
            throw ApiException.conflict("This rental is not out");
        b.status = BookingStatus.RETURNED;
        var out = new Payout();
        out.paymentId = payments.findByBookingId(id).orElseThrow().id; out.userId = b.listing.owner.id;
        out.amount = b.amount; out.status = PayoutStatus.PAYOUT_PENDING;
        payouts.save(out);
        notify.send(b.renter.id, "Return recorded for " + b.listing.name, "/dashboard");
        notify.audit(admin, "RETURNED", "booking:" + id);
    }

    public Page<BookingView> myBookings(User u, int n) { return bookings.findByRenterId(u.id, page(n)).map(BookingView::of); }
    public Page<BookingView> openBookings(int n) {
        return bookings.findByStatusIn(List.of(BookingStatus.CONFIRMED, BookingStatus.ACTIVE, BookingStatus.RETURN_REQUESTED, BookingStatus.OVERDUE), page(n)).map(BookingView::of);
    }

    @Scheduled(fixedDelay = 60_000)
    public void expireHolds() {
        for (var row : bookings.findByStatusAndHoldExpiresAtBefore(BookingStatus.PAYMENT_PENDING, Instant.now())) {
            var b = locked(row.id);
            if (b.status == BookingStatus.PAYMENT_PENDING) b.status = BookingStatus.CANCELLED;
        }
    }

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    public void remindAndMarkOverdue() {
        var today = LocalDate.now(ZONE);
        for (var b : bookings.findByStatusAndEndDate(BookingStatus.ACTIVE, today.plusDays(1)))
            notify.send(b.renter.id, "Return " + b.listing.name + " by tomorrow", "/dashboard");
        for (var row : bookings.findByStatusInAndEndDateBefore(List.of(BookingStatus.ACTIVE, BookingStatus.RETURN_REQUESTED), today)) {
            var b = locked(row.id);
            if (b.status != BookingStatus.ACTIVE && b.status != BookingStatus.RETURN_REQUESTED) continue;
            b.status = BookingStatus.OVERDUE;
            notify.send(b.renter.id, b.listing.name + " is overdue", "/dashboard");
            notify.admins("Overdue rental: " + b.listing.name);
        }
    }
}
