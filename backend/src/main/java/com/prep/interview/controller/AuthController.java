package com.prep.interview.controller;

import com.prep.interview.dto.request.LoginRequestDto;
import com.prep.interview.dto.request.RegisterRequestDto;
import com.prep.interview.dto.response.AuthResponseDto;
import com.prep.interview.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Endpoints for user registration and authentication")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new authenticated candidate account")
    public ResponseEntity<AuthResponseDto> register(@Valid @RequestBody RegisterRequestDto request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in an existing candidate account")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update candidate display username")
    public ResponseEntity<AuthResponseDto> updateProfile(@RequestBody Map<String, String> body) {
        String newName = body.get("fullName");
        String userIdStr = body.get("userId");
        if (newName != null && !newName.isBlank() && userIdStr != null) {
            try {
                UUID uid = UUID.fromString(userIdStr);
                return authService.updateDisplayName(uid, newName)
                        .map(u -> ResponseEntity.ok(AuthResponseDto.builder()
                                .userId(u.getId())
                                .fullName(u.getFullName())
                                .email(u.getEmail())
                                .isGuest(false)
                                .build()))
                        .orElse(ResponseEntity.notFound().build());
            } catch (IllegalArgumentException ignored) {}
        }
        return ResponseEntity.badRequest().build();
    }
}
