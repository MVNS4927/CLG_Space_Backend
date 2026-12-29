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
import org.springframework.web.multipart.MultipartFile;

/** Reads of a user's own data, plus admin user and settings management. */
@Service
@Transactional
public class AccountService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PurchaseRequestRepository purchases;
    private final PaymentRepository payments;
    private final PaymentProofRepository proofs;
    private final PayoutRepository payouts;
    private final AppointmentRepository appointments;
    private final NotificationRepository notifications;
    private final PlatformSettingsRepository settings;
    private final RefreshTokenRepository tokens;
    private final PurchaseService purchaseService;
    private final StorageService storage;
    private final NotificationService notify;

    public AccountService(UserRepository users, RoleRepository roles, PurchaseRequestRepository purchases, PaymentRepository payments,
            PaymentProofRepository proofs, PayoutRepository payouts, AppointmentRepository appointments, NotificationRepository notifications,
            PlatformSettingsRepository settings, RefreshTokenRepository tokens, PurchaseService purchaseService, StorageService storage, NotificationService notify) {
        this.users = users; this.roles = roles; this.purchases = purchases; this.payments = payments; this.proofs = proofs; this.payouts = payouts;
        this.appointments = appointments; this.notifications = notifications; this.settings = settings; this.tokens = tokens;
        this.purchaseService = purchaseService; this.storage = storage; this.notify = notify;
    }

    private static Pageable newest(int page) { return PageRequest.of(Math.max(page, 0), 20, Sort.by("id").descending()); }

    public Page<PurchaseView> purchases(User u, int page) { return purchases.findByBuyerId(u.id, newest(page)).map(PurchaseView::of); }
    public Page<PaymentView> payments(User u, int page) { return payments.findByUserId(u.id, newest(page)).map(purchaseService::view); }
    public Page<PaymentView> paymentsByStatus(PaymentStatus s, int page) { return payments.findByStatus(s, newest(page)).map(purchaseService::view); }
    public Page<PayoutView> payouts(User u, int page) { return payouts.findByUserId(u.id, newest(page)).map(PayoutView::of); }
    public Page<PayoutView> allPayouts(int page) { return payouts.findAll(newest(page)).map(PayoutView::of); }
    public Page<AppointmentView> appointments(User u, int page) { return appointments.mine(u.id, newest(page)).map(AppointmentView::of); }
    public Page<NotificationView> notifications(User u, int page) { return notifications.findByUserId(u.id, newest(page)).map(NotificationView::of); }
    public long unread(User u) { return notifications.countByUserIdAndReadFalse(u.id); }
    public void read(User u, Long id) {
        notifications.findById(id).filter(n -> n.userId.equals(u.id)).orElseThrow(ApiException::notFound).read = true;
    }
    public void readAll(User u) { notifications.readAll(u.id); }

    public ProductService.File proof(Long paymentId) {
        var p = proofs.findByPaymentId(paymentId).orElseThrow(ApiException::notFound);
        return new ProductService.File(storage.read(p.path), p.contentType);
    }
    public ProductService.File qr() {
        var s = settings.findById(1L).orElseThrow();
        if (s.qrPath == null) throw ApiException.notFound();
        return new ProductService.File(storage.read(s.qrPath), s.qrType);
    }

    public Page<Me> users(String q, int page) { return users.search(q, newest(page)).map(Me::of); }

    public void setStatus(User admin, Long id, UserStatus status) {
        var u = users.findById(id).orElseThrow(ApiException::notFound);
        if (status != UserStatus.ACTIVE && status != UserStatus.SUSPENDED) throw ApiException.bad("Status must be ACTIVE or SUSPENDED");
        if (u.isAdmin()) throw ApiException.forbidden();
        if (u.status == UserStatus.PENDING_EMAIL) throw ApiException.conflict("Email is not verified yet");
        u.status = status;
        if (status == UserStatus.SUSPENDED) tokens.revokeAll(id);
        notify.audit(admin, "USER_" + status, "user:" + id);
    }

    public void setAdmin(User actor, String email, boolean grant) {
        if (!actor.has("SUPERADMIN")) throw ApiException.forbidden();
        var u = users.findByEmailIgnoreCase(email).orElseThrow(ApiException::notFound);
        if (u.has("SUPERADMIN")) throw ApiException.forbidden();
        var role = roles.findByName("ADMIN");
        if (grant) {
            if (u.status == UserStatus.PENDING_EMAIL || u.status == UserStatus.SUSPENDED) throw ApiException.conflict("That account is not eligible");
            u.roles.add(role);
        } else u.roles.removeIf(r -> r.name.equals("ADMIN"));
        notify.audit(actor, grant ? "GRANT_ADMIN" : "REVOKE_ADMIN", "user:" + u.id);
    }

    public Settings settings() {
        var s = settings.findById(1L).orElseThrow();
        return new Settings(s.collegeName, s.allowedDomains, s.singleRate, s.doubleRate, s.reservationMinutes, s.offerHours);
    }
    public void save(User admin, Settings f) {
        var s = settings.findById(1L).orElseThrow();
        s.collegeName = f.collegeName(); s.allowedDomains = f.allowedDomains(); s.singleRate = f.singleRate();
        s.doubleRate = f.doubleRate(); s.reservationMinutes = f.reservationMinutes(); s.offerHours = f.offerHours();
        notify.audit(admin, "SETTINGS", "settings:1");
    }
    public void saveQr(User admin, MultipartFile file) {
        var stored = storage.saveImage(file);
        var s = settings.findById(1L).orElseThrow();
        s.qrPath = stored.path(); s.qrType = stored.contentType();
        notify.audit(admin, "QR_CHANGE", "settings:1");
    }
}
