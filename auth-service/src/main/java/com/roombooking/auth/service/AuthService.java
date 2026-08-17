package com.roombooking.auth.service;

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
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuthEventPublisher authEventPublisher;
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService,
            AuthEventPublisher authEventPublisher) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.authEventPublisher = authEventPublisher;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        validatePasswordByteLength(request.password());
        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(request.email(), passwordHash, request.name(), Set.of(Role.USER));
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new EmailAlreadyExistsException(request.email());
        }
        authEventPublisher.publishUserRegistered(user);
        return UserMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Optional<User> maybeUser = userRepository.findByEmail(request.email());
        String hashToCheck = maybeUser.map(User::getPasswordHash).orElse(dummyPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hashToCheck);

        if (maybeUser.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return tokenService.issueToken(maybeUser.get());
    }

    @Transactional(readOnly = true)
    public UserResponse findById(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        return UserMapper.toResponse(user);
    }

    private void validatePasswordByteLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new PasswordTooLongException(BCRYPT_MAX_PASSWORD_BYTES);
        }
    }
}
