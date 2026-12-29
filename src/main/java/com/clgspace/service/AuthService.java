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
import com.clgspace.security.JwtService;
import java.security.*;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class AuthService {
    public record Session(Token token, String refresh, boolean remember) {}
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository tokens;
    private final PlatformSettingsRepository settings;
    private final PasswordEncoder encoder;
    private final OtpService otp;
    private final JwtService jwt;

    @org.springframework.beans.factory.annotation.Value("${REQUIRE_OTP:true}")
    private boolean requireOtp;

    public AuthService(UserRepository users, RoleRepository roles, RefreshTokenRepository tokens, PlatformSettingsRepository settings,
            PasswordEncoder encoder, OtpService otp, JwtService jwt) {
        this.users = users; this.roles = roles; this.tokens = tokens; this.settings = settings; this.encoder = encoder; this.otp = otp; this.jwt = jwt;
    }

    @Transactional
    public boolean register(Register r) {
        if (!r.password().equals(r.confirmPassword())) throw ApiException.bad("Passwords do not match");
        if (users.existsByEmailIgnoreCase(r.email())) throw ApiException.conflict("Email is already registered");
        if (users.existsByCollegeIdIgnoreCase(r.collegeId())) throw ApiException.conflict("College ID is already registered");
        if (users.existsByMobile(r.mobile())) throw ApiException.conflict("Mobile number is already registered");
        var u = new User();
        u.firstName = r.firstName(); u.lastName = r.lastName(); u.collegeId = r.collegeId(); u.department = r.department();
        u.mobile = r.mobile(); u.email = r.email().toLowerCase(); u.passwordHash = encoder.encode(r.password());
        u.status = UserStatus.PENDING_EMAIL;
        u.roles.add(roles.findByName("STUDENT"));
        if (!requireOtp) u.status = statusAfterVerification(u.email);
        users.save(u);
        if (requireOtp) otp.issue(u, OtpPurpose.REGISTER);
        return requireOtp;
    }

    public void resend(String email) {
        users.findByEmailIgnoreCase(email).filter(u -> u.status == UserStatus.PENDING_EMAIL).ifPresent(u -> otp.issue(u, OtpPurpose.REGISTER));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void verify(Verify v) {
        var u = users.findByEmailIgnoreCase(v.email()).filter(x -> x.status == UserStatus.PENDING_EMAIL)
                .orElseThrow(() -> ApiException.bad("Invalid or expired code"));
        otp.verify(u.id, OtpPurpose.REGISTER, v.code());
        u.status = statusAfterVerification(u.email);
    }

    /** Students outside the allowed email domains wait for an admin to check their College ID. */
    private UserStatus statusAfterVerification(String email) {
        String domain = email.substring(email.indexOf('@') + 1);
        boolean allowed = Arrays.stream(settings.findById(1L).orElseThrow().allowedDomains.split(","))
                .anyMatch(d -> d.trim().equalsIgnoreCase(domain));
        return allowed ? UserStatus.ACTIVE : UserStatus.PENDING_VERIFICATION;
    }

    public void forgot(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(u -> otp.issue(u, OtpPurpose.RESET));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void reset(Reset r) {
        var u = users.findByEmailIgnoreCase(r.email()).orElseThrow(() -> ApiException.bad("Invalid or expired code"));
        otp.verify(u.id, OtpPurpose.RESET, r.code());
        u.passwordHash = encoder.encode(r.password());
        tokens.revokeAll(u.id);
    }

    @Transactional
    public Session login(Login l) {
        var u = users.findByEmailIgnoreCaseOrCollegeIdIgnoreCase(l.identifier(), l.identifier())
                .filter(x -> encoder.matches(l.password(), x.passwordHash))
                .orElseThrow(() -> ApiException.bad("Wrong ID, email or password"));
        if (u.status == UserStatus.SUSPENDED) throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "Your account is suspended");
        if (u.status == UserStatus.PENDING_EMAIL) throw ApiException.bad("Verify your email first");
        return session(u, l.remember());
    }

    /** Rotation: each refresh token works once. */
    @Transactional(noRollbackFor = ApiException.class)
    public Session refresh(String raw) {
        var t = tokens.findByTokenHash(hash(raw)).orElseThrow(AuthService::expired);
        if (t.revoked) { tokens.revokeAll(t.userId); throw expired(); }
        var u = users.findById(t.userId).orElseThrow(AuthService::expired);
        if (t.expiresAt.isBefore(Instant.now()) || u.status == UserStatus.SUSPENDED) throw expired();
        t.revoked = true;
        return session(u, t.remember);
    }

    @Transactional
    public void logout(String raw) { tokens.findByTokenHash(hash(raw)).ifPresent(t -> t.revoked = true); }

    private Session session(User u, boolean remember) {
        String raw = UUID.randomUUID() + "-" + UUID.randomUUID();
        var t = new RefreshToken();
        t.userId = u.id; t.tokenHash = hash(raw); t.remember = remember;
        t.expiresAt = Instant.now().plus(Duration.ofDays(remember ? 30 : 1));
        tokens.save(t);
        return new Session(new Token(jwt.create(u.id), Me.of(u)), raw, remember);
    }

    private static ApiException expired() { return new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Session expired"); }

    private static String hash(String s) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}