package com.clgspace.controller;

import com.clgspace.dto.Dtos.*;
import com.clgspace.exception.ApiException;
import com.clgspace.service.AuthService;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final boolean secure;
    public AuthController(AuthService auth, @Value("${app.cookie-secure}") boolean secure) { this.auth = auth; this.secure = secure; }

    @PostMapping("/register") Map<String, String> register(@Valid @RequestBody Register r) { auth.register(r); return msg("Check your email for the code"); }
    @PostMapping("/resend") Map<String, String> resend(@Valid @RequestBody EmailOnly r) { auth.resend(r.email()); return msg("If the account needs it, a code was sent"); }
    @PostMapping("/verify") Map<String, String> verify(@Valid @RequestBody Verify r) { auth.verify(r); return msg("Email verified. You can log in."); }
    @PostMapping("/forgot") Map<String, String> forgot(@Valid @RequestBody EmailOnly r) { auth.forgot(r.email()); return msg("If that email exists, a code was sent"); }
    @PostMapping("/reset") Map<String, String> reset(@Valid @RequestBody Reset r) { auth.reset(r); return msg("Password changed"); }
    @PostMapping("/login") ResponseEntity<Token> login(@Valid @RequestBody Login r) { return respond(auth.login(r)); }

    @PostMapping("/refresh")
    ResponseEntity<Token> refresh(@CookieValue(required = false) String refresh, @CookieValue(required = false) String csrf,
            @RequestHeader(value = "X-CSRF-Token", required = false) String header) {
        check(refresh, csrf, header);
        return respond(auth.refresh(refresh));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(required = false) String refresh, @CookieValue(required = false) String csrf,
            @RequestHeader(value = "X-CSRF-Token", required = false) String header) {
        check(refresh, csrf, header);
        auth.logout(refresh);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("refresh", "", true, "/api/auth", Duration.ZERO))
                .header(HttpHeaders.SET_COOKIE, cookie("csrf", "", false, "/", Duration.ZERO)).build();
    }

    private void check(String refresh, String csrf, String header) {
        if (refresh == null || csrf == null || !csrf.equals(header)) throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired");
    }
    private ResponseEntity<Token> respond(AuthService.Session s) {
        Duration age = s.remember() ? Duration.ofDays(30) : null;
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie("refresh", s.refresh(), true, "/api/auth", age))
                .header(HttpHeaders.SET_COOKIE, cookie("csrf", UUID.randomUUID().toString(), false, "/", age))
                .body(s.token());
    }
    private String cookie(String name, String value, boolean httpOnly, String path, Duration age) {
        var c = ResponseCookie.from(name, value).httpOnly(httpOnly).secure(secure).sameSite("Strict").path(path);
        if (age != null) c.maxAge(age);
        return c.build().toString();
    }
    private static Map<String, String> msg(String m) { return Map.of("message", m); }
}
