package com.example.customerportal.service;

import com.example.customerportal.domain.Role;
import com.example.customerportal.domain.User;
import com.example.customerportal.dto.PasswordChangeForm;
import com.example.customerportal.dto.UserForm;
import com.example.customerportal.exception.NotFoundException;
import com.example.customerportal.repository.UserRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for user management operations.
 */
@Service
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<User> findAll(Pageable pageable) {
        return userRepository.findAllByOrderByUsernameAsc(pageable);
    }

    @Transactional(readOnly = true)
    public User findById(UUID id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("User not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new NotFoundException("User not found: " + username));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public User create(UserForm form, UUID actorId, String actorUsername) {
        logger.info("Creating user: {}", form.getUsername());

        if (userRepository.existsByUsername(form.getUsername())) {
            throw new IllegalArgumentException("Username already exists: " + form.getUsername());
        }

        User user = new User();
        user.setUsername(form.getUsername().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setRole(form.getRole());
        user.setEnabled(form.isEnabled());
        user = userRepository.save(user);

        auditService.logAction(
            actorId,
            actorUsername,
            "USER_CREATED",
            "User",
            user.getId(),
            "User created: " + user.getUsername() + " with role " + user.getRole()
        );

        return user;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public User update(UUID id, UserForm form, UUID actorId, String actorUsername) {
        logger.info("Updating user: {}", id);

        User user = findById(id);
        Role oldRole = user.getRole();
        boolean wasEnabled = user.isEnabled();

        user.setRole(form.getRole());
        user.setEnabled(form.isEnabled());
        user = userRepository.save(user);

        StringBuilder details = new StringBuilder("User updated: " + user.getUsername());
        if (oldRole != form.getRole()) {
            details.append(". Role changed from ").append(oldRole)
                   .append(" to ").append(form.getRole());
        }
        if (wasEnabled != form.isEnabled()) {
            details.append(". Enabled changed from ").append(wasEnabled)
                   .append(" to ").append(form.isEnabled());
        }

        auditService.logAction(
            actorId,
            actorUsername,
            "USER_UPDATED",
            "User",
            user.getId(),
            details.toString()
        );

        return user;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void resetPassword(UUID id, String newPassword, UUID actorId, String actorUsername) {
        logger.info("Resetting password for user: {}", id);

        User user = findById(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.resetFailedAttempts();
        userRepository.save(user);

        auditService.logAction(
            actorId,
            actorUsername,
            "PASSWORD_RESET",
            "User",
            user.getId(),
            "Password reset for user: " + user.getUsername()
        );
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void unlockUser(UUID id, UUID actorId, String actorUsername) {
        logger.info("Unlocking user: {}", id);

        User user = findById(id);
        user.resetFailedAttempts();
        userRepository.save(user);

        auditService.logAction(
            actorId,
            actorUsername,
            "USER_UNLOCKED",
            "User",
            user.getId(),
            "User account unlocked: " + user.getUsername()
        );
    }

    @Transactional
    public void changePassword(String username, PasswordChangeForm form,
                               UUID actorId, String actorUsername) {
        logger.info("Changing password for user: {}", username);

        User user = findByUsername(username);

        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        userRepository.save(user);

        auditService.logAction(
            actorId,
            actorUsername,
            "PASSWORD_CHANGED",
            "User",
            user.getId(),
            "User changed their password"
        );
    }

    @Transactional(readOnly = true)
    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username.toLowerCase());
    }

    public UserForm toForm(User user) {
        UserForm form = new UserForm();
        form.setId(user.getId());
        form.setUsername(user.getUsername());
        form.setRole(user.getRole());
        form.setEnabled(user.isEnabled());
        return form;
    }
}
