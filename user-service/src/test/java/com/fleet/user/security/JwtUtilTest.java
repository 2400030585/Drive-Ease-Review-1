package com.fleet.user.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    @Test
    @DisplayName("Should generate valid JWT token with correct claims")
    void shouldGenerateValidToken() {
        String token = JwtUtil.generateToken("fleetadmin", "ADMIN");

        assertThat(token).isNotBlank();
        assertThat(JwtUtil.validateToken(token, "fleetadmin")).isTrue();
        assertThat(JwtUtil.extractUsername(token)).isEqualTo("fleetadmin");
        assertThat(JwtUtil.extractRole(token)).isEqualTo("ADMIN");
        assertThat(JwtUtil.isTokenExpired(token)).isFalse();
    }

    @Test
    @DisplayName("Should validate token successfully without username argument")
    void shouldValidateTokenDirectly() {
        String token = JwtUtil.generateToken("driver123", "USER");

        assertThat(JwtUtil.validateToken(token)).isTrue();
        assertThat(JwtUtil.extractUsername(token)).isEqualTo("driver123");
        assertThat(JwtUtil.extractRole(token)).isEqualTo("USER");
    }

    @Test
    @DisplayName("Should reject invalid or tampered token")
    void shouldRejectInvalidToken() {
        String invalidToken = "invalid.bearer.token";

        assertThat(JwtUtil.validateToken(invalidToken)).isFalse();
        assertThat(JwtUtil.validateToken(invalidToken, "driver123")).isFalse();
    }
}
