package com.apnaarea.service;

import com.apnaarea.domain.User;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface JwtTokenService {
    /**
     * Generates a JWT access token with 15 min expiry.
     */
    String generateAccessToken(User user);

    /**
     * Generates a 256-bit refresh token and stores it hashed with 7 days expiry.
     * Returns the plain token (to be stored in httpOnly cookie).
     */
    String generateRefreshToken(UUID userId);

    /**
     * Validates and returns the JWT claims if valid.
     */
    Jwt validateAndParseToken(String token);

    /**
     * Rotates a refresh token: revokes the old one and generates a new one.
     */
    String rotateRefreshToken(String oldTokenHash, UUID userId);

    /**
     * Revokes all refresh tokens for a user.
     */
    void revokeAllRefreshTokens(UUID userId);

    /**
     * Checks if a refresh token is valid and not revoked.
     */
    boolean isRefreshTokenValid(String tokenHash);

    /**
     * Returns the token hash by validating the plain token.
     */
    String hashRefreshToken(String plainToken);
}
