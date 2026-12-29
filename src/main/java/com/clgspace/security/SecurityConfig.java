package com.clgspace.security;

import com.clgspace.enums.Enums.UserStatus;
import com.clgspace.repository.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean SecurityFilterChain chain(HttpSecurity http, JwtService jwt, UserRepository users, @Value("${app.cors-origin}") String origin) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origin));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-CSRF-Token"));
        cors.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);

        // CSRF: normal calls use a Bearer header. The two cookie calls (refresh, logout) check their own token.
        return http.csrf(c -> c.disable()).cors(c -> c.configurationSource(source))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/**", "/error").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/products/mine", "/api/rentals/mine").authenticated()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/products", "/api/products/*", "/api/files/products/*", "/api/rentals", "/api/rentals/*", "/api/files/rentals/*").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, x) -> write(res, 401, "Please log in"))
                .accessDeniedHandler((req, res, x) -> write(res, 403, "You are not allowed to do this")))
            .addFilterBefore(new RateLimit(), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new OncePerRequestFilter() {
                @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain next) throws ServletException, IOException {
                    String h = req.getHeader("Authorization");
                    if (h != null && h.startsWith("Bearer ")) {
                        try {
                            // Loaded on every request so suspension and role revocation apply at once.
                            users.findById(jwt.userId(h.substring(7))).filter(u -> u.status != UserStatus.SUSPENDED).ifPresent(u ->
                                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u, null,
                                    List.of(new SimpleGrantedAuthority(u.isAdmin() ? "ROLE_ADMIN" : "ROLE_STUDENT")))));
                        } catch (RuntimeException ignored) { /* bad or expired token: stays anonymous */ }
                    }
                    next.doFilter(req, res);
                }
            }, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    private static void write(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.getWriter().write("{\"status\":" + status + ",\"message\":\"" + message + "\"}");
    }

    /** 20 auth POSTs per IP per minute. In memory, so it is per server instance. */
    static class RateLimit extends OncePerRequestFilter {
        private final Map<String, int[]> hits = new ConcurrentHashMap<>();
        private volatile long window;
        @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain next) throws ServletException, IOException {
            if (req.getMethod().equals("POST") && req.getRequestURI().startsWith("/api/auth/")) {
                long now = System.currentTimeMillis() / 60000;
                if (now != window) { window = now; hits.clear(); }
                int[] n = hits.computeIfAbsent(req.getRemoteAddr(), k -> new int[1]);
                synchronized (n) { if (++n[0] > 20) { write(res, 429, "Too many attempts. Try again in a minute."); return; } }
            }
            next.doFilter(req, res);
        }
    }
}
