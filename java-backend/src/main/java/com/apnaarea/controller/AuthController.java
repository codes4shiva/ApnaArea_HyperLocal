package com.apnaarea.controller;

import com.apnaarea.domain.RefreshToken;
import com.apnaarea.dto.AuthDtos;
import com.apnaarea.repository.RefreshTokenRepository;
import com.apnaarea.service.AuthService;
import com.apnaarea.service.JwtTokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.cookie.secure:true}")
    private boolean cookieSecure;

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.GenericResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        authService.register(request.getName(), request.getEmail(), request.getPassword());
        return ResponseEntity.ok(AuthDtos.GenericResponse.builder()
            .message("Registration successful. Please check your email for the verification code.")
            .build());
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthDtos.AuthResponse> verifyOtp(
        @Valid @RequestBody AuthDtos.VerifyOtpRequest request,
        HttpServletResponse response) {

        AuthDtos.AuthResponse authResponse = authService.verifyOtp(request.getEmail(), request.getOtp());

        // Generate refresh token and set as httpOnly cookie
        String refreshToken = jwtTokenService.generateRefreshToken(authResponse.getUser().getId());
        setRefreshTokenCookie(response, refreshToken);

        return ResponseEntity.ok(authResponse);
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<AuthDtos.GenericResponse> resendOtp(@Valid @RequestBody AuthDtos.ResendOtpRequest request) {
        authService.resendOtp(request.getEmail(), request.getPurpose());
        return ResponseEntity.ok(AuthDtos.GenericResponse.builder()
            .message("If the account exists, a new verification code has been sent.")
            .build());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.AuthResponse> login(
        @Valid @RequestBody AuthDtos.LoginRequest request,
        HttpServletResponse response) {

        AuthDtos.AuthResponse authResponse = authService.login(request.getEmail(), request.getPassword());

        // Generate refresh token and set as httpOnly cookie
        String refreshToken = jwtTokenService.generateRefreshToken(authResponse.getUser().getId());
        setRefreshTokenCookie(response, refreshToken);

        return ResponseEntity.ok(authResponse);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<AuthDtos.GenericResponse> forgotPassword(@Valid @RequestBody AuthDtos.ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok(AuthDtos.GenericResponse.builder()
            .message("If the account exists, a password reset code has been sent.")
            .build());
    }

    @PostMapping("/reset-password")
    public ResponseEntity<AuthDtos.GenericResponse> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        authService.resetPassword(request.getEmail(), request.getOtp(), request.getNewPassword());
        return ResponseEntity.ok(AuthDtos.GenericResponse.builder()
            .message("Password reset successful. Please log in with your new password.")
            .build());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthDtos.AuthResponse> refresh(
        HttpServletRequest request,
        HttpServletResponse response) {

        // Extract refresh token from httpOnly cookie
        String refreshToken = extractRefreshTokenFromCookie(request);
        if (refreshToken == null) {
            throw new IllegalArgumentException("Refresh token not found");
        }

        // Validate and get refresh token from DB
        String tokenHash = jwtTokenService.hashRefreshToken(refreshToken);
        RefreshToken dbToken = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (dbToken.getRevoked()) {
            // Reuse of revoked token: revoke all user's tokens
            jwtTokenService.revokeAllRefreshTokens(dbToken.getUser().getId());
            throw new IllegalArgumentException("Invalid refresh token");
        }

        UUID userId = dbToken.getUser().getId();

        // Rotate refresh token
        String newRefreshToken = jwtTokenService.rotateRefreshToken(tokenHash, userId);
        setRefreshTokenCookie(response, newRefreshToken);

        // Generate new access token
        AuthDtos.AuthResponse authResponse = AuthDtos.AuthResponse.builder()
            .accessToken(jwtTokenService.generateAccessToken(authService.getUserById(userId)))
            .user(authService.toUserResponse(authService.getUserById(userId)))
            .build();

        return ResponseEntity.ok(authResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthDtos.GenericResponse> logout(
        HttpServletRequest request,
        HttpServletResponse response) {

        String refreshToken = extractRefreshTokenFromCookie(request);
        if (refreshToken != null) {
            String tokenHash = jwtTokenService.hashRefreshToken(refreshToken);
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }

        // Clear cookie
        clearRefreshTokenCookie(response);

        return ResponseEntity.ok(AuthDtos.GenericResponse.builder()
            .message("Logout successful.")
            .build());
    }

    @GetMapping("/me")
    public ResponseEntity<AuthDtos.UserResponse> getMe(Authentication authentication) {
        String userId = authentication.getName();
        return ResponseEntity.ok(authService.toUserResponse(
            authService.getUserById(UUID.fromString(userId))
        ));
    }

    private void setRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie("refreshToken", refreshToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/api/v1/auth");
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7 days
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie("refreshToken", "");
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/api/v1/auth");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if ("refreshToken".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
