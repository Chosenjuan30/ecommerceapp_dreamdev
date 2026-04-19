package com.ecommerce.service;

import com.ecommerce.dto.request.LoginRequest;
import com.ecommerce.dto.request.RegisterRequest;
import com.ecommerce.dto.response.AuthResponse;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.User;
import com.ecommerce.enums.Role;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.security.JwtUtil;
import com.ecommerce.security.CustomUserDetailsService;
import com.ecommerce.security.UserPrincipal;
import com.ecommerce.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService TDD Tests")
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private CartRepository cartRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private CustomUserDetailsService userDetailsService;
    @Mock private EmailService emailService;

    @InjectMocks private AuthServiceImpl authService;

    private RegisterRequest validRegisterRequest;
    private User savedUser;

    @BeforeEach
    void setUp() {
        validRegisterRequest = new RegisterRequest();
        validRegisterRequest.setFirstName("John");
        validRegisterRequest.setLastName("Doe");
        validRegisterRequest.setEmail("john@example.com");
        validRegisterRequest.setPassword("Password@123");
        validRegisterRequest.setPhoneNumber("+2348012345678");

        savedUser = User.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john@example.com")
                .password("encoded-password")
                .role(Role.CUSTOMER)
                .active(false)
                .emailVerified(false)
                .walletBalance(0.0)
                .build();
        // Set UUID via reflection substitute
        savedUser = spy(savedUser);
        when(savedUser.getId()).thenReturn(UUID.randomUUID());
    }

    // ─── REGISTER ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("register()")
    class RegisterTests {

        @Test
        @DisplayName("✅ Should register new user and return tokens")
        void shouldRegisterNewUser() {
            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(userRepository.existsByPhoneNumber(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
            when(userRepository.save(any(User.class))).thenReturn(savedUser);
            when(cartRepository.save(any(Cart.class))).thenReturn(new Cart());
            when(jwtUtil.generateAccessToken(any(), any(), anyString())).thenReturn("access-token");
            when(jwtUtil.generateRefreshToken(any(), any())).thenReturn("refresh-token");
            when(jwtUtil.getJwtExpiration()).thenReturn(86400000L);
            doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyString());

            AuthResponse response = authService.register(validRegisterRequest);

            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("access-token");
            assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
            assertThat(response.getUser()).isNotNull();
            assertThat(response.getUser().getEmail()).isEqualTo("john@example.com");

            verify(userRepository).save(any(User.class));
            verify(cartRepository).save(any(Cart.class));
            verify(emailService).sendVerificationEmail(eq("john@example.com"), eq("John"), anyString());
        }

        @Test
        @DisplayName("❌ Should throw ConflictException when email already exists")
        void shouldThrowWhenEmailAlreadyExists() {
            when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(validRegisterRequest))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("Email already registered");

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("❌ Should throw ConflictException when phone already exists")
        void shouldThrowWhenPhoneAlreadyExists() {
            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(userRepository.existsByPhoneNumber(anyString())).thenReturn(true);

            assertThatThrownBy(() -> authService.register(validRegisterRequest))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("Phone number already registered");
        }

        @Test
        @DisplayName("✅ Should encode password before saving")
        void shouldEncodePassword() {
            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(userRepository.existsByPhoneNumber(anyString())).thenReturn(false);
            when(passwordEncoder.encode("Password@123")).thenReturn("$2a$12$hashedpassword");
            when(userRepository.save(any(User.class))).thenReturn(savedUser);
            when(cartRepository.save(any())).thenReturn(new Cart());
            when(jwtUtil.generateAccessToken(any(), any(), any())).thenReturn("t");
            when(jwtUtil.generateRefreshToken(any(), any())).thenReturn("r");
            doNothing().when(emailService).sendVerificationEmail(any(), any(), any());

            authService.register(validRegisterRequest);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getPassword()).isEqualTo("$2a$12$hashedpassword");
        }

        @Test
        @DisplayName("✅ New user should have CUSTOMER role and be inactive")
        void newUserShouldBeInactiveCustomer() {
            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(userRepository.existsByPhoneNumber(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("encoded");
            when(userRepository.save(any(User.class))).thenReturn(savedUser);
            when(cartRepository.save(any())).thenReturn(new Cart());
            when(jwtUtil.generateAccessToken(any(), any(), any())).thenReturn("t");
            when(jwtUtil.generateRefreshToken(any(), any())).thenReturn("r");
            doNothing().when(emailService).sendVerificationEmail(any(), any(), any());

            authService.register(validRegisterRequest);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getRole()).isEqualTo(Role.CUSTOMER);
            assertThat(captor.getValue().isActive()).isFalse();
            assertThat(captor.getValue().isEmailVerified()).isFalse();
        }
    }

    // ─── LOGIN ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("login()")
    class LoginTests {

        @Test
        @DisplayName("✅ Should login successfully and return tokens")
        void shouldLoginSuccessfully() {
            LoginRequest request = new LoginRequest();
            request.setEmail("john@example.com");
            request.setPassword("Password@123");

            when(authenticationManager.authenticate(any())).thenReturn(
                    new UsernamePasswordAuthenticationToken("john@example.com", "Password@123"));
            when(userRepository.findByEmailAndDeletedFalse("john@example.com"))
                    .thenReturn(Optional.of(savedUser));
            when(jwtUtil.generateAccessToken(any(), any(), any())).thenReturn("access-token");
            when(jwtUtil.generateRefreshToken(any(), any())).thenReturn("refresh-token");
            when(jwtUtil.getJwtExpiration()).thenReturn(86400000L);
            doNothing().when(userRepository).updateLastLogin(any(), any());

            AuthResponse response = authService.login(request);

            assertThat(response.getAccessToken()).isEqualTo("access-token");
            assertThat(response.getUser().getEmail()).isEqualTo("john@example.com");
            verify(userRepository).updateLastLogin(any(), any(LocalDateTime.class));
        }

        @Test
        @DisplayName("❌ Should throw when credentials are invalid")
        void shouldThrowOnBadCredentials() {
            LoginRequest request = new LoginRequest();
            request.setEmail("john@example.com");
            request.setPassword("wrongpassword");

            when(authenticationManager.authenticate(any()))
                    .thenThrow(new BadCredentialsException("Bad credentials"));

            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(BadCredentialsException.class);
        }
    }

    // ─── EMAIL VERIFICATION ─────────────────────────────────────────────────

    @Nested
    @DisplayName("verifyEmail()")
    class VerifyEmailTests {

        @Test
        @DisplayName("✅ Should verify email and activate account")
        void shouldVerifyEmail() {
            String token = "valid-token-123";
            savedUser.setVerificationToken(token);

            when(userRepository.findByVerificationToken(token)).thenReturn(Optional.of(savedUser));
            when(userRepository.save(any())).thenReturn(savedUser);
            doNothing().when(emailService).sendWelcomeEmail(anyString(), anyString());

            authService.verifyEmail(token);

            assertThat(savedUser.isEmailVerified()).isTrue();
            assertThat(savedUser.isActive()).isTrue();
            assertThat(savedUser.getVerificationToken()).isNull();
            verify(emailService).sendWelcomeEmail(anyString(), anyString());
        }

        @Test
        @DisplayName("❌ Should throw BadRequestException for invalid token")
        void shouldThrowForInvalidToken() {
            when(userRepository.findByVerificationToken("bad-token")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.verifyEmail("bad-token"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Invalid or expired verification token");
        }
    }

    // ─── FORGOT / RESET PASSWORD ───────────────────────────────────────────

    @Nested
    @DisplayName("forgotPassword() and resetPassword()")
    class PasswordResetTests {

        @Test
        @DisplayName("✅ Should send reset email when user exists")
        void shouldSendResetEmail() {
            when(userRepository.findByEmailAndDeletedFalse("john@example.com"))
                    .thenReturn(Optional.of(savedUser));
            when(userRepository.save(any())).thenReturn(savedUser);
            doNothing().when(emailService).sendPasswordResetEmail(anyString(), anyString(), anyString());

            authService.forgotPassword("john@example.com");

            verify(emailService).sendPasswordResetEmail(eq("john@example.com"), anyString(), anyString());
        }

        @Test
        @DisplayName("✅ Should not throw when user does not exist (prevent enumeration)")
        void shouldNotThrowForUnknownEmail() {
            when(userRepository.findByEmailAndDeletedFalse("unknown@x.com")).thenReturn(Optional.empty());

            assertThatNoException().isThrownBy(() -> authService.forgotPassword("unknown@x.com"));
        }

        @Test
        @DisplayName("✅ Should reset password with valid token")
        void shouldResetPassword() {
            String token = "reset-token";
            savedUser.setResetPasswordToken(token);
            savedUser.setResetTokenExpiry(LocalDateTime.now().plusHours(1));

            when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.of(savedUser));
            when(passwordEncoder.encode("NewPass@123")).thenReturn("new-encoded");
            when(userRepository.save(any())).thenReturn(savedUser);

            authService.resetPassword(token, "NewPass@123");

            assertThat(savedUser.getPassword()).isEqualTo("new-encoded");
            assertThat(savedUser.getResetPasswordToken()).isNull();
        }

        @Test
        @DisplayName("❌ Should throw when reset token is expired")
        void shouldThrowForExpiredToken() {
            String token = "expired-token";
            savedUser.setResetPasswordToken(token);
            savedUser.setResetTokenExpiry(LocalDateTime.now().minusHours(1)); // expired

            when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.of(savedUser));

            assertThatThrownBy(() -> authService.resetPassword(token, "NewPass@123"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("expired");
        }
    }
}
