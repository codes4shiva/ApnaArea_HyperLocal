package com.apnaarea.service;

import com.apnaarea.domain.RefreshToken;
import com.apnaarea.domain.User;
import com.apnaarea.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class JwtTokenServiceImpl implements JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private static final int ACCESS_TOKEN_EXPIRY_MINUTES = 15;
    private static final int REFRESH_TOKEN_EXPIRY_DAYS = 7;
    private static final int REFRESH_TOKEN_BYTES = 32; // 256-bit
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    public String generateAccessToken(User user) {
        // Validate JWT secret at startup
        if (jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 characters");
        }

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(user.getId().toString())
            .claim("email", user.getEmail())
            .claim("name", user.getName())
            .claim("role", user.getRole().toString())
            .issuedAt(now)
            .expiresAt(now.plus(ACCESS_TOKEN_EXPIRY_MINUTES, ChronoUnit.MINUTES))
            .build();

        JwsHeader header = JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
        JwtEncoderParameters encoderParameters = JwtEncoderParameters.from(header, claims);

        return jwtEncoder.encode(encoderParameters).getTokenValue();
    }

    @Override
    public String generateRefreshToken(UUID userId) {
        // Generate 256-bit token
        byte[] tokenBytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String plainToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);

        // Store hashed token
        String tokenHash = hashRefreshToken(plainToken);
        RefreshToken refreshToken = RefreshToken.builder()
            .user(User.builder().id(userId).build())
            .tokenHash(tokenHash)
            .expiresAt(Instant.now().plus(REFRESH_TOKEN_EXPIRY_DAYS, ChronoUnit.DAYS))
            .revoked(false)
            .build();

        refreshTokenRepository.save(refreshToken);

        return plainToken;
    }

    @Override
    public Jwt validateAndParseToken(String token) {
        try {
            return jwtDecoder.decode(token);
        } catch (Exception e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public String rotateRefreshToken(String oldTokenHash, UUID userId) {
        // Revoke old token
        refreshTokenRepository.findByTokenHash(oldTokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });

        // Generate new token
        return generateRefreshToken(userId);
    }

    @Override
    public void revokeAllRefreshTokens(UUID userId) {
        List<RefreshToken> tokens = refreshTokenRepository.findAll().stream()
            .filter(t -> t.getUser().getId().equals(userId) && !t.getRevoked())
            .toList();

        for (RefreshToken token : tokens) {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        }
    }

    @Override
    public boolean isRefreshTokenValid(String tokenHash) {
        return refreshTokenRepository.findByTokenHash(tokenHash)
            .map(token -> !token.getRevoked() && token.getExpiresAt().isAfter(Instant.now()))
            .orElse(false);
    }

    @Override
    public String hashRefreshToken(String plainToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(plainToken.getBytes());
            return bytesToHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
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
