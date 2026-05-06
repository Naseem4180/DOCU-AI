package com.docuai.service;

import com.docuai.dto.AuthDto;
import com.docuai.model.RefreshToken;
import com.docuai.model.User;
import com.docuai.repository.RefreshTokenRepository;
import com.docuai.repository.UserRepository;
import com.docuai.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", 86400000L);
        ReflectionTestUtils.setField(authService, "refreshExpiration", 604800000L);

        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("encodedPassword")
                .role(User.Role.USER)
                .build();
    }

    @Test
    @SuppressWarnings("null")
    void register_WithValidRequest_ReturnsAuthResponse() {
        AuthDto.RegisterRequest request = AuthDto.RegisterRequest.builder()
                .username("newuser")
                .email("new@example.com")
                .password("password123")
                .build();

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPass");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtTokenProvider.generateToken(any())).thenReturn("jwt-token");
        when(refreshTokenRepository.save(any())).thenReturn(
                RefreshToken.builder().token("refresh-token")
                        .expiryDate(Instant.now().plusSeconds(600)).user(testUser).build());

        AuthDto.AuthResponse response = authService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @SuppressWarnings("null")
    void register_WithDuplicateUsername_ThrowsException() {
        AuthDto.RegisterRequest request = AuthDto.RegisterRequest.builder()
                .username("testuser").email("other@example.com").password("pass").build();

        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Username already taken");
    }

    @Test
    @SuppressWarnings("null")
    void register_WithDuplicateEmail_ThrowsException() {
        AuthDto.RegisterRequest request = AuthDto.RegisterRequest.builder()
                .username("newuser").email("test@example.com").password("pass").build();

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email already registered");
    }

    @Test
    @SuppressWarnings("null")
    void login_WithValidCredentials_ReturnsAuthResponse() {
        AuthDto.LoginRequest request = AuthDto.LoginRequest.builder()
                .usernameOrEmail("testuser").password("password").build();

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(jwtTokenProvider.generateToken(any())).thenReturn("jwt-token");
        when(refreshTokenRepository.save(any())).thenReturn(
                RefreshToken.builder().token("refresh-token")
                        .expiryDate(Instant.now().plusSeconds(600)).user(testUser).build());

        AuthDto.AuthResponse response = authService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
    }

    @Test
    @SuppressWarnings("null")
    void refreshToken_WithExpiredToken_ThrowsException() {
        RefreshToken expiredToken = RefreshToken.builder()
                .token("expired-token")
                .expiryDate(Instant.now().minusSeconds(3600))
                .user(testUser)
                .build();

        when(refreshTokenRepository.findByToken("expired-token"))
                .thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> authService.refreshToken("expired-token"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Refresh token expired");
    }

    @Test
    @SuppressWarnings("null")
    void refreshToken_WithInvalidToken_ThrowsException() {
        when(refreshTokenRepository.findByToken("invalid")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshToken("invalid"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid refresh token");
    }

    @Test
    @SuppressWarnings("null")
    void logout_DeletesRefreshToken() {
        authService.logout(1L);
        verify(refreshTokenRepository).deleteByUserId(1L);
    }

    @Test
    void getCurrentUser_WithValidUsername_ReturnsUser() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        var result = authService.getCurrentUser("testuser");

        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
    }
}
