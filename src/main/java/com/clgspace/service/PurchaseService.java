package com.clgspace.service;

import com.clgspace.dto.Dtos.*;
import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.exception.ApiException;
import com.clgspace.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.multipart.MultipartFile;

/** Rule: every change to a purchase first locks its product row, so changes to one item run one at a time. */
@Service
@Transactional
public class PurchaseService {
    private final ProductRepository products;
    private final PurchaseRequestRepository purchases;
    private final PaymentRepository payments;
    private final PaymentProofRepository proofs;
    private final PayoutRepository payouts;
    private final AppointmentRepository appointments;
    private final PlatformSettingsRepository settings;
    private final StorageService storage;
    private final NotificationService notify;

    @org.springframework.beans.factory.annotation.Autowired
    private RentalService rentals;

    public PurchaseService(ProductRepository products, PurchaseRequestRepository purchases, PaymentRepository payments,
            PaymentProofRepository proofs, PayoutRepository payouts, AppointmentRepository appointments,
            PlatformSettingsRepository settings, StorageService storage, NotificationService notify) {
        this.products = products; this.purchases = purchases; this.payments = payments; this.proofs = proofs;
        this.payouts = payouts; this.appointments = appointments; this.settings = settings; this.storage = storage; this.notify = notify;
    }

    public PurchaseView buy(User buyer, Long productId) {
        ProductService.requireActive(buyer);
        var p = products.lockById(productId).filter(x -> !x.deleted).orElseThrow(ApiException::notFound);
        if (p.seller.id.equals(buyer.id)) throw ApiException.bad("You cannot buy your own item");
        if (p.status != ProductStatus.APPROVED) throw ApiException.conflict("This item is not available");
        p.status = ProductStatus.RESERVED;
        var r = new PurchaseRequest();
        r.product = p; r.buyer = buyer; r.amount = p.price; r.status = PurchaseStatus.PAYMENT_PENDING;
        r.expiresAt = Instant.now().plus(Duration.ofMinutes(settings.findById(1L).orElseThrow().reservationMinutes));
        return PurchaseView.of(purchases.save(r));
    }

    /** Locks the product, then returns the purchase. The first read fetches only to learn the product id. */
    private PurchaseRequest locked(Long purchaseId) {
        var r = purchases.findById(purchaseId).orElseThrow(ApiException::notFound);
        products.lockById(r.product.id).orElseThrow(ApiException::notFound);
        entityManager.refresh(r);
        entityManager.refresh(r.product);
        return r;
    }

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    private PurchaseRequest own(User u, Long id) {
        var r = locked(id);
        if (!r.buyer.id.equals(u.id)) throw ApiException.forbidden();
        return r;
    }

    public void cancel(User u, Long id) {
        var r = own(u, id);
        if (r.status != PurchaseStatus.PAYMENT_PENDING) throw ApiException.conflict("This purchase can no longer be cancelled");
        release(r);
    }

    private void release(PurchaseRequest r) {
        r.status = PurchaseStatus.CANCELLED;
        r.product.status = ProductStatus.APPROVED;
        products.save(r.product);
    }

    public PaymentView pay(User u, Long purchaseId, PaymentMethod method, String txnId, MultipartFile proof) {
        var r = own(u, purchaseId);
        if (r.status != PurchaseStatus.PAYMENT_PENDING) throw ApiException.conflict("Payment was already submitted or the reservation ended");
        if (r.expiresAt.isBefore(Instant.now())) throw ApiException.conflict("Your reservation expired");
        var pay = new Payment();
        pay.userId = u.id; pay.purchase = r; pay.method = method; pay.amount = r.amount;
        if (method == PaymentMethod.UPI) {
            if (txnId == null || !txnId.matches("[A-Za-z0-9]{12,35}")) throw ApiException.bad("Enter a valid UPI transaction ID (12-35 letters or digits)");
            txnId = txnId.toUpperCase();
            if (payments.existsByTxnId(txnId)) throw ApiException.conflict("This transaction ID was already used");
            pay.txnId = txnId;
            pay.status = PaymentStatus.UNDER_REVIEW;
        } else pay.status = PaymentStatus.CASH_PENDING;
        payments.save(pay);
        if (method == PaymentMethod.UPI && proof != null && !proof.isEmpty()) {
            var s = storage.saveImage(proof);
            var row = new PaymentProof();
            row.paymentId = pay.id; row.path = s.path(); row.contentType = s.contentType();
            proofs.save(row);
        }
        r.status = PurchaseStatus.PAYMENT_SUBMITTED;
        r.expiresAt = null;
        notify.admins("Payment to check for " + r.product.name);
        notify.send(u.id, "Payment submitted for " + r.product.name, "/dashboard");
        return view(pay);
    }

    public PaymentView payBooking(User u, Long bookingId, PaymentMethod method, String txnId, MultipartFile proof) {
        return view(rentals.pay(u, bookingId, method, txnId, proof, proofs));
    }

    public PaymentView view(Payment p) {
        boolean rent = p.booking != null;
        return new PaymentView(p.id, p.userId, rent ? null : p.purchase.id, rent ? p.booking.id : null,
                rent ? p.booking.listing.name : p.purchase.product.name, p.method, p.status, p.amount, p.txnId,
                p.adminNote, p.createdAt, proofs.findByPaymentId(p.id).isPresent());
    }

    /** Only an admin moves money status. Repeating the same decision is harmless. */
    public void decide(User admin, Long paymentId, boolean approve, String note) {
        var pay = payments.findById(paymentId).orElseThrow(ApiException::notFound);
        if (pay.booking != null) { rentals.decide(admin, pay, approve, note); return; }
        var r = locked(pay.purchase.id);
        entityManager.refresh(pay);
        var done = pay.method == PaymentMethod.UPI ? PaymentStatus.APPROVED : PaymentStatus.CASH_RECEIVED;
        if (pay.status == (approve ? done : PaymentStatus.REJECTED)) return;
        if (pay.status != PaymentStatus.UNDER_REVIEW && pay.status != PaymentStatus.CASH_PENDING) throw ApiException.conflict("This payment was already decided");
        pay.status = approve ? done : PaymentStatus.REJECTED;
        pay.adminNote = note;
        if (approve) {
            r.status = PurchaseStatus.CONFIRMED;
            notify.admins("Schedule a handover for purchase #" + r.id);
            notify.send(r.product.seller.id, r.product.name + " has been bought. Handover details will follow.", "/dashboard");
        } else release(r);
        notify.send(r.buyer.id, "Payment " + (approve ? "approved" : "rejected") + " for " + r.product.name, "/dashboard");
        notify.audit(admin, approve ? "APPROVE_PAYMENT" : "REJECT_PAYMENT", "payment:" + paymentId);
    }

    public void schedule(User admin, AppointmentForm f) {
        if (f.bookingId() != null) { rentals.schedule(admin, f); return; }
        if (f.purchaseId() == null) throw ApiException.bad("Purchase or booking is required");
        var r = locked(f.purchaseId());
        boolean cash = f.type() == AppointmentType.CASH_MEETING && r.status == PurchaseStatus.PAYMENT_SUBMITTED;
        boolean handover = f.type() == AppointmentType.PURCHASE_HANDOVER && r.status == PurchaseStatus.CONFIRMED;
        if (!cash && !handover) throw ApiException.conflict("That appointment type does not fit this purchase");
        var a = new Appointment();
        a.userId = r.buyer.id; a.otherUserId = handover ? r.product.seller.id : null; a.type = f.type(); a.purchaseId = r.id;
        a.location = f.location(); a.startsAt = f.startsAt(); a.instructions = f.instructions();
        appointments.save(a);
        notify.send(a.userId, "Appointment scheduled for " + r.product.name, "/dashboard");
        if (a.otherUserId != null) notify.send(a.otherUserId, "Handover scheduled for " + r.product.name, "/dashboard");
        notify.audit(admin, "SCHEDULE", "purchase:" + r.id);
    }

    public void handover(User admin, Long purchaseId) {
        var r = locked(purchaseId);
        if (r.status != PurchaseStatus.CONFIRMED) throw ApiException.conflict("Only a confirmed purchase can be completed");
        r.status = PurchaseStatus.COMPLETED;
        r.product.status = ProductStatus.SOLD;
        products.save(r.product);
        var out = new Payout();
        out.paymentId = payments.findByPurchaseId(r.id).orElseThrow().id; out.userId = r.product.seller.id;
        out.amount = r.amount; out.status = PayoutStatus.PAYOUT_PENDING;
        payouts.save(out);
        notify.audit(admin, "HANDOVER", "purchase:" + r.id);
    }

    public void paidOut(User admin, Long payoutId, String reference) {
        var p = payouts.findById(payoutId).orElseThrow(ApiException::notFound);
        if (p.status == PayoutStatus.PAID_OUT) return;
        p.status = PayoutStatus.PAID_OUT; p.reference = reference;
        notify.send(p.userId, "Your payout of ₹" + p.amount + " was sent", "/dashboard");
        notify.audit(admin, "PAYOUT", "payout:" + payoutId);
    }

    @Scheduled(fixedDelay = 60_000)
    public void expire() {
        for (var r : purchases.findByStatusAndExpiresAtBefore(PurchaseStatus.PAYMENT_PENDING, Instant.now())) {
            var x = locked(r.id);
            if (x.status == PurchaseStatus.PAYMENT_PENDING) release(x);
        }
    }
}
