package com.apnaarea.service;

import com.apnaarea.domain.User;
import com.apnaarea.dto.AuthDtos;
import com.apnaarea.dto.AuthDtos.AuthResponse;

import java.util.UUID;

public interface AuthService {
    /**
     * Registers a user (creates or updates unverified user) and sends OTP.
     */
    void register(String name, String email, String password);

    /**
     * Verifies OTP and marks user as email_verified.
     */
    AuthResponse verifyOtp(String email, String otp);

    /**
     * Resends OTP with 60s cooldown.
     */
    void resendOtp(String email, String purpose);

    /**
     * Authenticates user with email/password (only verified users).
     */
    AuthResponse login(String email, String password);

    /**
     * Initiates forgot password flow (sends RESET OTP).
     */
    void forgotPassword(String email);

    /**
     * Resets password with RESET OTP and revokes all refresh tokens.
     */
    void resetPassword(String email, String otp, String newPassword);

    /**
     * Returns user by ID.
     */
    User getUserById(UUID userId);

    /**
     * Converts user to response DTO.
     */
    AuthDtos.UserResponse toUserResponse(User user);
}
