package com.apnaarea.service;

import com.apnaarea.domain.OtpPurpose;
import com.apnaarea.domain.User;
import com.apnaarea.domain.UserRole;
import com.apnaarea.dto.AuthDtos;
import com.apnaarea.dto.AuthDtos.AuthResponse;
import com.apnaarea.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final JwtTokenService jwtTokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    public void register(String name, String email, String password) {
        // Normalize email
        email = email.trim().toLowerCase();

        // Validate password length in UTF-8 bytes
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password exceeds maximum byte length");
        }

        // Check if verified user exists
        User existingUser = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existingUser != null && existingUser.getEmailVerified()) {
            // User already verified; return generic success (no user enumeration, no OTP sent)
            log.debug("Signup attempt for already-verified email: {}", email);
            return;
        }

        // Create or update unverified user
        if (existingUser != null) {
            // Update unverified user: name and password
            existingUser.setName(name);
            existingUser.setPasswordHash(passwordEncoder.encode(password));
            userRepository.save(existingUser);
        } else {
            // Create new unverified user
            User newUser = User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .emailVerified(false)
                .isDemo(false)
                .role(UserRole.USER)
                .build();
            userRepository.save(newUser);
        }

        // Generate and send OTP (only for unverified users)
        String otp = otpService.generateAndStoreOtp(email, OtpPurpose.SIGNUP);
        emailService.sendSignupOtp(email, otp);
    }

    @Override
    public AuthResponse verifyOtp(String email, String otp) {
        email = email.trim().toLowerCase();

        // Verify OTP
        if (!otpService.verifyOtp(email, otp, OtpPurpose.SIGNUP)) {
            throw new IllegalArgumentException("Invalid or expired OTP");
        }

        // Find user and mark as verified
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setEmailVerified(true);
        userRepository.save(user);

        // Consume OTP
        otpService.consumeOtp(email, OtpPurpose.SIGNUP);

        // Generate tokens
        String accessToken = jwtTokenService.generateAccessToken(user);
        String refreshToken = jwtTokenService.generateRefreshToken(user.getId());

        // Store refresh token for cookie (handled in controller)
        // Return response
        return AuthDtos.AuthResponse.builder()
            .accessToken(accessToken)
            .user(toUserResponse(user))
            .build();
    }

    @Override
    public void resendOtp(String email, String purpose) {
        email = email.trim().toLowerCase();

        // Check if user exists
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            // Generic response (no user enumeration)
            log.debug("Resend OTP attempt for non-existent email: {}", email);
            return;
        }

        // Generate and send OTP
        try {
            String otp = otpService.generateAndStoreOtp(email, OtpPurpose.valueOf(purpose));
            emailService.sendResendOtp(email, otp);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid OTP purpose: {}", purpose);
        }
    }

    @Override
    public AuthResponse login(String email, String password) {
        email = email.trim().toLowerCase();

        // Find user
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        // Check if verified
        if (!user.getEmailVerified()) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        // Verify password
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        // Generate tokens
        String accessToken = jwtTokenService.generateAccessToken(user);
        String refreshToken = jwtTokenService.generateRefreshToken(user.getId());

        return AuthDtos.AuthResponse.builder()
            .accessToken(accessToken)
            .user(toUserResponse(user))
            .build();
    }

    @Override
    public void forgotPassword(String email) {
        email = email.trim().toLowerCase();

        // Check if user exists (generic response always)
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            log.debug("Forgot password attempt for non-existent email: {}", email);
            return;
        }

        // Generate and send RESET OTP
        String otp = otpService.generateAndStoreOtp(email, OtpPurpose.RESET);
        emailService.sendResetOtp(email, otp);
    }

    @Override
    public void resetPassword(String email, String otp, String newPassword) {
        email = email.trim().toLowerCase();

        // Validate password length
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password exceeds maximum byte length");
        }

        // Verify RESET OTP
        if (!otpService.verifyOtp(email, otp, OtpPurpose.RESET)) {
            throw new IllegalArgumentException("Invalid or expired OTP");
        }

        // Find user
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Update password
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Consume OTP
        otpService.consumeOtp(email, OtpPurpose.RESET);

        // Revoke all refresh tokens
        jwtTokenService.revokeAllRefreshTokens(user.getId());
    }

    @Override
    public User getUserById(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Override
    public AuthDtos.UserResponse toUserResponse(User user) {
        return AuthDtos.UserResponse.builder()
            .id(user.getId())
            .name(user.getName())
            .email(user.getEmail())
            .avatarUrl(user.getAvatarUrl())
            .bio(user.getBio())
            .role(user.getRole())
            .emailVerified(user.getEmailVerified())
            .build();
    }
}
