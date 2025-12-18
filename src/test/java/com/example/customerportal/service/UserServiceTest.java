package com.example.customerportal.service;

import com.example.customerportal.domain.Role;
import com.example.customerportal.domain.User;
import com.example.customerportal.dto.PasswordChangeForm;
import com.example.customerportal.dto.UserForm;
import com.example.customerportal.exception.NotFoundException;
import com.example.customerportal.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserForm testForm;
    private UUID testId;
    private UUID actorId;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        actorId = UUID.randomUUID();

        testUser = new User();
        testUser.setId(testId);
        testUser.setUsername("testuser");
        testUser.setPasswordHash("hashedPassword");
        testUser.setRole(Role.STAFF);
        testUser.setEnabled(true);

        testForm = new UserForm();
        testForm.setUsername("newuser");
        testForm.setPassword("password123");
        testForm.setRole(Role.STAFF);
        testForm.setEnabled(true);
    }

    @Test
    void findById_existingUser_returnsUser() {
        when(userRepository.findById(testId)).thenReturn(Optional.of(testUser));

        User result = userService.findById(testId);

        assertThat(result).isEqualTo(testUser);
    }

    @Test
    void findById_nonExistingUser_throwsNotFoundException() {
        when(userRepository.findById(testId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(testId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining(testId.toString());
    }

    @Test
    void findByUsername_existingUser_returnsUser() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        User result = userService.findByUsername("testuser");

        assertThat(result).isEqualTo(testUser);
    }

    @Test
    void findByUsername_nonExistingUser_throwsNotFoundException() {
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findByUsername("nonexistent"))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("nonexistent");
    }

    @Test
    void create_newUser_savesAndAudits() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(testId);
            return u;
        });

        User result = userService.create(testForm, actorId, "admin");

        assertThat(result.getUsername()).isEqualTo("newuser");
        assertThat(result.getPasswordHash()).isEqualTo("encodedPassword");
        assertThat(result.getRole()).isEqualTo(Role.STAFF);

        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("USER_CREATED"),
            eq("User"),
            any(UUID.class),
            any(String.class)
        );
    }

    @Test
    void create_existingUsername_throwsIllegalArgumentException() {
        when(userRepository.existsByUsername("newuser")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(testForm, actorId, "admin"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("already exists");
    }

    @Test
    void update_validForm_updatesAndAudits() {
        testForm.setRole(Role.ADMIN);
        when(userRepository.findById(testId)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User result = userService.update(testId, testForm, actorId, "admin");

        assertThat(result.getRole()).isEqualTo(Role.ADMIN);
        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("USER_UPDATED"),
            eq("User"),
            eq(testId),
            any(String.class)
        );
    }

    @Test
    void resetPassword_validUser_resetsAndAudits() {
        when(userRepository.findById(testId)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.encode("newPassword")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.resetPassword(testId, "newPassword", actorId, "admin");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertThat(saved.getPasswordHash()).isEqualTo("newEncodedPassword");
        assertThat(saved.getFailedLoginAttempts()).isZero();
        assertThat(saved.getLockoutUntil()).isNull();

        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("PASSWORD_RESET"),
            eq("User"),
            eq(testId),
            any(String.class)
        );
    }

    @Test
    void unlockUser_lockedUser_unlocksAndAudits() {
        testUser.setFailedLoginAttempts(5);
        testUser.setLockoutUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
        when(userRepository.findById(testId)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.unlockUser(testId, actorId, "admin");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertThat(saved.getFailedLoginAttempts()).isZero();
        assertThat(saved.getLockoutUntil()).isNull();

        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("USER_UNLOCKED"),
            eq("User"),
            eq(testId),
            any(String.class)
        );
    }

    @Test
    void changePassword_correctCurrentPassword_changesAndAudits() {
        PasswordChangeForm form = new PasswordChangeForm();
        form.setCurrentPassword("currentPass");
        form.setNewPassword("newPass123");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("currentPass", "hashedPassword")).thenReturn(true);
        when(passwordEncoder.encode("newPass123")).thenReturn("newHashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.changePassword("testuser", form, actorId, "testuser");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        assertThat(captor.getValue().getPasswordHash()).isEqualTo("newHashedPassword");

        verify(auditService).logAction(
            eq(actorId),
            eq("testuser"),
            eq("PASSWORD_CHANGED"),
            eq("User"),
            eq(testId),
            any(String.class)
        );
    }

    @Test
    void changePassword_incorrectCurrentPassword_throwsIllegalArgumentException() {
        PasswordChangeForm form = new PasswordChangeForm();
        form.setCurrentPassword("wrongPass");
        form.setNewPassword("newPass123");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongPass", "hashedPassword")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword("testuser", form, actorId, "testuser"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("incorrect");
    }

    @Test
    void isUsernameTaken_existingUsername_returnsTrue() {
        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        boolean result = userService.isUsernameTaken("testuser");

        assertThat(result).isTrue();
    }

    @Test
    void toForm_convertsEntityToForm() {
        UserForm form = userService.toForm(testUser);

        assertThat(form.getId()).isEqualTo(testUser.getId());
        assertThat(form.getUsername()).isEqualTo(testUser.getUsername());
        assertThat(form.getRole()).isEqualTo(testUser.getRole());
        assertThat(form.isEnabled()).isEqualTo(testUser.isEnabled());
    }
}
