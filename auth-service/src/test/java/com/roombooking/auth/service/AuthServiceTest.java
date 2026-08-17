package com.roombooking.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.roombooking.auth.api.dto.LoginRequest;
import com.roombooking.auth.api.dto.LoginResponse;
import com.roombooking.auth.api.dto.RegisterRequest;
import com.roombooking.auth.api.dto.UserResponse;
import com.roombooking.auth.domain.Role;
import com.roombooking.auth.domain.User;
import com.roombooking.auth.event.AuthEventPublisher;
import com.roombooking.auth.exception.EmailAlreadyExistsException;
import com.roombooking.auth.exception.InvalidCredentialsException;
import com.roombooking.auth.exception.PasswordTooLongException;
import com.roombooking.auth.exception.UserNotFoundException;
import com.roombooking.auth.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TokenService tokenService;

    @Mock
    private AuthEventPublisher authEventPublisher;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        authService = new AuthService(userRepository, passwordEncoder, tokenService, authEventPublisher);
    }

    @Test
    void registersUserWithUserRoleAndPublishesEvent() {
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = authService.register(new RegisterRequest("user@example.com", "password123", "Alice"));

        assertThat(response.email()).isEqualTo("user@example.com");
        assertThat(response.name()).isEqualTo("Alice");
        assertThat(response.roles()).containsExactly(Role.USER);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(savedUser.capture());
        assertThat(passwordEncoder.matches("password123", savedUser.getValue().getPasswordHash())).isTrue();
        verify(authEventPublisher).publishUserRegistered(any(User.class));
    }

    @Test
    void rejectsRegistrationWithDuplicateEmail() {
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("dup@example.com", "password123", "Alice")))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void rejectsPasswordLongerThanSeventyTwoBytes() {
        String tooLongPassword = "a".repeat(73);

        assertThatThrownBy(
                        () -> authService.register(new RegisterRequest("user@example.com", tooLongPassword, "Alice")))
                .isInstanceOf(PasswordTooLongException.class);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void loginSucceedsWithCorrectPasswordAndIssuesToken() {
        User user = new User(
                "user@example.com", passwordEncoder.encode("correct-password"), "Alice", Set.of(Role.USER));
        user.setId(UUID.randomUUID());
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        LoginResponse expectedResponse = new LoginResponse("token-value", Instant.parse("2026-06-02T00:00:00Z"));
        when(tokenService.issueToken(user)).thenReturn(expectedResponse);

        LoginResponse response = authService.login(new LoginRequest("user@example.com", "correct-password"));

        assertThat(response).isEqualTo(expectedResponse);
    }

    @Test
    void loginWithWrongPasswordAndLoginWithUnknownEmailProduceIdenticalErrors() {
        User user = new User(
                "user@example.com", passwordEncoder.encode("correct-password"), "Alice", Set.of(Role.USER));
        user.setId(UUID.randomUUID());
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        InvalidCredentialsException wrongPasswordException = catchInvalidCredentialsException(
                () -> authService.login(new LoginRequest("user@example.com", "wrong-password")));
        InvalidCredentialsException unknownEmailException = catchInvalidCredentialsException(
                () -> authService.login(new LoginRequest("unknown@example.com", "any-password")));

        assertThat(wrongPasswordException.getMessage()).isEqualTo(unknownEmailException.getMessage());
        assertThat(wrongPasswordException.httpStatus()).isEqualTo(unknownEmailException.httpStatus());
        assertThat(wrongPasswordException.errorCode()).isEqualTo(unknownEmailException.errorCode());
    }

    @Test
    void findByIdThrowsWhenUserDoesNotExist() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.findById(userId)).isInstanceOf(UserNotFoundException.class);
    }

    private InvalidCredentialsException catchInvalidCredentialsException(Runnable action) {
        try {
            action.run();
        } catch (InvalidCredentialsException exception) {
            return exception;
        }
        throw new AssertionError("Expected InvalidCredentialsException to be thrown");
    }
}
