package com.clgspace.service;

import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.repository.*;
import com.clgspace.exception.ApiException;
import java.security.SecureRandom;
import java.time.*;
import org.slf4j.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtpService {
    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private final SecureRandom random = new SecureRandom();
    private final OtpVerificationRepository otps;
    private final PasswordEncoder encoder;
    private final ObjectProvider<JavaMailSender> mail;
    private final boolean logOtp;
    private final String smtpHost;

    public OtpService(OtpVerificationRepository otps, PasswordEncoder encoder, ObjectProvider<JavaMailSender> mail,
            @Value("${app.log-otp}") boolean logOtp, @Value("${spring.mail.host:}") String smtpHost) {
        this.otps = otps; this.encoder = encoder; this.mail = mail; this.logOtp = logOtp; this.smtpHost = smtpHost;
    }

    @Transactional
    public void issue(User user, OtpPurpose purpose) {
        var last = otps.findFirstByUserIdAndPurposeOrderByIdDesc(user.id, purpose);
        if (last.isPresent() && last.get().expiresAt.isAfter(Instant.now().plus(Duration.ofMinutes(9))))
            throw ApiException.bad("Wait a minute before asking for another code");
        String code = String.format("%06d", random.nextInt(1_000_000));
        var otp = new OtpVerification();
        otp.userId = user.id; otp.purpose = purpose; otp.codeHash = encoder.encode(code);
        otp.expiresAt = Instant.now().plus(Duration.ofMinutes(10));
        otps.save(otp);
        if (!smtpHost.isBlank()) {
            var m = new SimpleMailMessage();
            m.setTo(user.email); m.setSubject("CLG Space verification code");
            m.setText("Your code is " + code + ". It expires in 10 minutes.");
            mail.getObject().send(m);
        } else if (logOtp) {
            log.warn("DEV ONLY: OTP for {} is {}", user.email, code);
        } else throw new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Email is not configured");
    }

    /** noRollbackFor keeps the failed-attempt count when we throw. */
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(Long userId, OtpPurpose purpose, String code) {
        var otp = otps.findFirstByUserIdAndPurposeOrderByIdDesc(userId, purpose).orElseThrow(() -> ApiException.bad("Invalid or expired code"));
        if (otp.consumed || otp.attempts >= 5 || otp.expiresAt.isBefore(Instant.now())) throw ApiException.bad("Invalid or expired code");
        if (!encoder.matches(code, otp.codeHash)) { otp.attempts++; throw ApiException.bad("Invalid or expired code"); }
        otp.consumed = true;
    }
}
