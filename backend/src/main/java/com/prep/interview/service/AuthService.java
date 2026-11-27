package com.prep.interview.service;

import com.prep.interview.dto.request.LoginRequestDto;
import com.prep.interview.dto.request.RegisterRequestDto;
import com.prep.interview.dto.response.AuthResponseDto;
import com.prep.interview.entity.User;
import com.prep.interview.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public AuthResponseDto register(RegisterRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("An account with email " + email + " already exists.");
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(email)
                .passwordHash(hashPassword(request.getPassword()))
                .role("ROLE_USER")
                .build();

        User saved = userRepository.save(user);
        log.info("Registered new candidate account: {} (ID: {})", saved.getEmail(), saved.getId());

        String token = generateToken(saved);

        return AuthResponseDto.builder()
                .token(token)
                .userId(saved.getId())
                .fullName(saved.getFullName())
                .email(saved.getEmail())
                .isGuest(false)
                .build();
    }

    @Transactional
    public AuthResponseDto login(LoginRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(email);

        User user;
        if (userOpt.isPresent()) {
            user = userOpt.get();
            String hash = hashPassword(request.getPassword());
            if (!user.getPasswordHash().equals(hash)) {
                // If it's a test environment/demo user, update hash if needed or validate
                log.warn("Password mismatch for user: {}", email);
                throw new IllegalArgumentException("Invalid email or password.");
            }
        } else {
            // Auto-provision test user if logging in directly without pre-registration
            log.info("Provisioning user upon first login: {}", email);
            String displayName = (request.getUsername() != null && !request.getUsername().isBlank())
                    ? request.getUsername().trim()
                    : "Candidate";

            user = User.builder()
                    .fullName(displayName)
                    .email(email)
                    .passwordHash(hashPassword(request.getPassword()))
                    .role("ROLE_USER")
                    .build();
            user = userRepository.save(user);
        }

        log.info("User logged in successfully: {} (ID: {})", user.getEmail(), user.getId());
        String token = generateToken(user);

        return AuthResponseDto.builder()
                .token(token)
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .isGuest(false)
                .build();
    }

    public Optional<User> findById(UUID id) {
        return userRepository.findById(id);
    }

    @Transactional
    public Optional<User> updateDisplayName(UUID userId, String newName) {
        return userRepository.findById(userId).map(user -> {
            user.setFullName(newName.trim());
            return userRepository.save(user);
        });
    }

    private String generateToken(User user) {
        return "prep-jwt-" + user.getId().toString() + "-" + System.currentTimeMillis();
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
