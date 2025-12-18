package com.example.customerportal.service;

import com.example.customerportal.domain.User;
import com.example.customerportal.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles failed authentication - increments failed attempts and locks accounts.
 */
@Component
public class CustomAuthenticationFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private static final Logger logger =
        LoggerFactory.getLogger(CustomAuthenticationFailureHandler.class);

    private final UserRepository userRepository;
    private final AuditService auditService;
    private final int maxFailedAttempts;
    private final int lockoutDurationMinutes;

    public CustomAuthenticationFailureHandler(
            UserRepository userRepository,
            AuditService auditService,
            @Value("${app.security.max-failed-attempts:5}") int maxFailedAttempts,
            @Value("${app.security.lockout-duration-minutes:15}") int lockoutDurationMinutes) {
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutDurationMinutes = lockoutDurationMinutes;
        setDefaultFailureUrl("/login?error");
    }

    @Override
    @Transactional
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception)
            throws IOException, ServletException {

        String username = request.getParameter("username");
        logger.warn("Failed login attempt for user: {}", username);

        if (exception instanceof LockedException) {
            setDefaultFailureUrl("/login?locked");
            super.onAuthenticationFailure(request, response, exception);
            return;
        }

        if (username != null) {
            userRepository.findByUsername(username).ifPresent(user -> {
                user.incrementFailedAttempts();

                if (user.getFailedLoginAttempts() >= maxFailedAttempts) {
                    user.setLockoutUntil(
                        Instant.now().plus(lockoutDurationMinutes, ChronoUnit.MINUTES)
                    );
                    logger.warn("User {} locked out after {} failed attempts",
                        username, maxFailedAttempts);

                    auditService.logAction(
                        null,
                        username,
                        "ACCOUNT_LOCKED",
                        "User",
                        user.getId(),
                        "Account locked after " + maxFailedAttempts +
                            " failed login attempts from IP: " + getClientIp(request)
                    );
                }

                userRepository.save(user);

                auditService.logAction(
                    null,
                    username,
                    "LOGIN_FAILED",
                    "User",
                    user.getId(),
                    "Failed login attempt #" + user.getFailedLoginAttempts() +
                        " from IP: " + getClientIp(request)
                );
            });
        }

        super.onAuthenticationFailure(request, response, exception);
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
