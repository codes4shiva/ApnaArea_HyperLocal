package com.apnaarea.service;

import com.apnaarea.domain.OtpPurpose;
import com.apnaarea.domain.OtpToken;
import com.apnaarea.repository.OtpTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceImplTest {

    @Mock
    private OtpTokenRepository otpTokenRepository;

    @InjectMocks
    private OtpServiceImpl otpService;

    private String testEmail;
    private OtpPurpose testPurpose;

    @BeforeEach
    void setUp() {
        testEmail = "test@example.com";
        testPurpose = OtpPurpose.SIGNUP;
        // Set OTP logging to false for tests
        ReflectionTestUtils.setField(otpService, "logOtpToConsole", false);
    }

    @Test
    void testGenerateAndStoreOtp_Success() {
        // Arrange
        when(otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            eq(testEmail), eq(testPurpose), any(Instant.class))).thenReturn(new ArrayList<>());
        when(otpTokenRepository.save(any(OtpToken.class))).thenReturn(null);

        // Act
        String otp = otpService.generateAndStoreOtp(testEmail, testPurpose);

        // Assert
        assertNotNull(otp);
        assertEquals(6, otp.length());
        assertTrue(otp.matches("\\d{6}"));
        verify(otpTokenRepository, times(2)).findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            any(String.class), eq(testPurpose), any(Instant.class));
        verify(otpTokenRepository, times(1)).save(any(OtpToken.class));
    }

    @Test
    void testGenerateAndStoreOtp_CooldownEnforced() {
        // Arrange - simulate recent OTP
        OtpToken recentOtp = OtpToken.builder()
            .id(java.util.UUID.randomUUID())
            .email(testEmail)
            .otpHash("somehash")
            .purpose(testPurpose)
            .expiresAt(Instant.now().plusSeconds(600))
            .attempts(0)
            .consumed(false)
            .createdAt(Instant.now())
            .build();

        when(otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            eq(testEmail), eq(testPurpose), any(Instant.class)))
            .thenReturn(List.of(recentOtp));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> otpService.generateAndStoreOtp(testEmail, testPurpose));
        verify(otpTokenRepository, never()).save(any(OtpToken.class));
    }

    @Test
    void testVerifyOtp_ValidOtp() {
        // Arrange
        String plainOtp = "123456";
        String otpHash = hashOtp(plainOtp);

        OtpToken validOtp = OtpToken.builder()
            .id(java.util.UUID.randomUUID())
            .email(testEmail.toLowerCase())
            .otpHash(otpHash)
            .purpose(testPurpose)
            .expiresAt(Instant.now().plusSeconds(600))
            .attempts(0)
            .consumed(false)
            .createdAt(Instant.now())
            .build();

        when(otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            eq(testEmail.toLowerCase()), eq(testPurpose), any(Instant.class)))
            .thenReturn(List.of(validOtp));

        // Act
        boolean result = otpService.verifyOtp(testEmail, plainOtp, testPurpose);

        // Assert
        assertTrue(result);
    }

    @Test
    void testVerifyOtp_InvalidOtp() {
        // Arrange
        String otpHash = hashOtp("123456");

        OtpToken storedOtp = OtpToken.builder()
            .id(java.util.UUID.randomUUID())
            .email(testEmail.toLowerCase())
            .otpHash(otpHash)
            .purpose(testPurpose)
            .expiresAt(Instant.now().plusSeconds(600))
            .attempts(0)
            .consumed(false)
            .createdAt(Instant.now())
            .build();

        when(otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            eq(testEmail.toLowerCase()), eq(testPurpose), any(Instant.class)))
            .thenReturn(List.of(storedOtp));

        // Act
        boolean result = otpService.verifyOtp(testEmail, "999999", testPurpose);

        // Assert
        assertFalse(result);
        verify(otpTokenRepository, times(1)).save(any(OtpToken.class));
    }

    @Test
    void testVerifyOtp_MaxAttemptsExceeded() {
        // Arrange
        String otpHash = hashOtp("123456");

        OtpToken failedOtp = OtpToken.builder()
            .id(java.util.UUID.randomUUID())
            .email(testEmail.toLowerCase())
            .otpHash(otpHash)
            .purpose(testPurpose)
            .expiresAt(Instant.now().plusSeconds(600))
            .attempts(5) // Max attempts
            .consumed(false)
            .createdAt(Instant.now())
            .build();

        when(otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            eq(testEmail.toLowerCase()), eq(testPurpose), any(Instant.class)))
            .thenReturn(List.of(failedOtp));

        // Act
        boolean result = otpService.verifyOtp(testEmail, "999999", testPurpose);

        // Assert
        assertFalse(result);
    }

    @Test
    void testConsumeOtp() {
        // Arrange
        OtpToken otp = OtpToken.builder()
            .id(java.util.UUID.randomUUID())
            .email(testEmail.toLowerCase())
            .otpHash("hash")
            .purpose(testPurpose)
            .expiresAt(Instant.now().plusSeconds(600))
            .attempts(0)
            .consumed(false)
            .createdAt(Instant.now())
            .build();

        when(otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            eq(testEmail.toLowerCase()), eq(testPurpose), any(Instant.class)))
            .thenReturn(List.of(otp));

        // Act
        otpService.consumeOtp(testEmail, testPurpose);

        // Assert
        verify(otpTokenRepository, times(1)).save(any(OtpToken.class));
    }

    private String hashOtp(String otp) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(otp.getBytes());
            return bytesToHex(hash);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
