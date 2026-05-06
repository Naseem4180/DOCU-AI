package com.docuai.service;

import com.docuai.model.User;
import com.docuai.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private User testUser;

    @BeforeEach
    @SuppressWarnings("null")
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();

        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret",
                "test-secret-key-for-testing-only-256-bits-long-enough");
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpiration", 86400000L);

        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("password")
                .role(User.Role.USER)
                .build();
    }

    @Test
    void generateToken_ReturnsNonNullToken() {
        String token = jwtTokenProvider.generateToken(testUser);
        assertThat(token).isNotNull().isNotBlank();
    }

    @Test
    void extractUsername_FromValidToken_ReturnsCorrectUsername() {
        String token = jwtTokenProvider.generateToken(testUser);
        String username = jwtTokenProvider.extractUsername(token);
        assertThat(username).isEqualTo("testuser");
    }

    @Test
    void isTokenValid_WithValidToken_ReturnsTrue() {
        String token = jwtTokenProvider.generateToken(testUser);
        assertThat(jwtTokenProvider.isTokenValid(token, testUser)).isTrue();
    }

    @Test
    void isTokenValid_WithExpiredToken_ReturnsFalse() {
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpiration", -1000L);

        String token = jwtTokenProvider.generateToken(testUser);

        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpiration", 86400000L);

        assertThat(jwtTokenProvider.isTokenValid(token, testUser)).isFalse();
    }

    @Test
    void isTokenValid_WithWrongUser_ReturnsFalse() {
        String token = jwtTokenProvider.generateToken(testUser);

        User otherUser = User.builder()
                .id(2L)
                .username("otheruser")
                .build();

        assertThat(jwtTokenProvider.isTokenValid(token, otherUser)).isFalse();
    }

    @Test
    void extractExpiration_FromValidToken_ReturnsDate() {
        String token = jwtTokenProvider.generateToken(testUser);

        assertThat(jwtTokenProvider.extractExpiration(token)).isNotNull();
        assertThat(jwtTokenProvider.extractExpiration(token).getTime())
                .isGreaterThan(System.currentTimeMillis());
    }
}