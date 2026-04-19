package com.ecommerce.security;

import com.ecommerce.entity.User;
import com.ecommerce.enums.Role;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.Mockito;

@ExtendWith(MockitoExtension.class)
@DisplayName("JWT Security Tests")
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private UserPrincipal principal;
    private UUID userId;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        // Same secret used in application.yml
        ReflectionTestUtils.setField(jwtUtil, "secretKey",
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration",     86400000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpiration", 604800000L);

        userId = UUID.randomUUID();
        User user = spy(User.builder()
                .email("jwt@example.com").password("pass")
                .role(Role.CUSTOMER).active(true).build());
        when(user.getId()).thenReturn(userId);
        principal = new UserPrincipal(user);
    }

    @Test
    @DisplayName("✅ Should generate a valid access token")
    void shouldGenerateAccessToken() {
        String token = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3); // JWT has 3 parts
    }

    @Test
    @DisplayName("✅ Should extract correct email from token")
    void shouldExtractUsername() {
        String token = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");

        String extracted = jwtUtil.extractUsername(token);
        assertThat(extracted).isEqualTo("jwt@example.com");
    }

    @Test
    @DisplayName("✅ Should extract correct userId from token")
    void shouldExtractUserId() {
        String token = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");

        UUID extracted = jwtUtil.extractUserId(token);
        assertThat(extracted).isEqualTo(userId);
    }

    @Test
    @DisplayName("✅ Should extract correct role from token")
    void shouldExtractRole() {
        String token = jwtUtil.generateAccessToken(principal, userId, "VENDOR");

        String role = jwtUtil.extractRole(token);
        assertThat(role).isEqualTo("VENDOR");
    }

    @Test
    @DisplayName("✅ Access token should be valid for same user")
    void accessTokenShouldBeValid() {
        String token = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");

        assertThat(jwtUtil.isTokenValid(token, principal)).isTrue();
    }

    @Test
    @DisplayName("✅ Refresh token should be identified as refresh type")
    void shouldIdentifyRefreshToken() {
        String refresh = jwtUtil.generateRefreshToken(principal, userId);

        assertThat(jwtUtil.isRefreshToken(refresh)).isTrue();
    }

    @Test
    @DisplayName("✅ Access token should NOT be identified as refresh token")
    void accessTokenShouldNotBeRefreshToken() {
        String access = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");

        assertThat(jwtUtil.isRefreshToken(access)).isFalse();
    }

    @Test
    @DisplayName("✅ Token should not be expired immediately after generation")
    void tokenShouldNotBeExpired() {
        String token = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");

        assertThat(jwtUtil.isTokenExpired(token)).isFalse();
    }

    @Test
    @DisplayName("❌ Tampered token should fail validation")
    void tamperedTokenShouldFail() {
        String token = jwtUtil.generateAccessToken(principal, userId, "CUSTOMER");
        String tampered = token + "tampered";

        assertThatThrownBy(() -> jwtUtil.isTokenValid(tampered, principal))
                .isInstanceOf(Exception.class);
    }
}
