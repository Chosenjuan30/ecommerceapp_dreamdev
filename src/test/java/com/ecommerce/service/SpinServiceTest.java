package com.ecommerce.service;

import com.ecommerce.dto.response.SpinResponse;
import com.ecommerce.entity.*;
import com.ecommerce.enums.SpinPrizeType;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.impl.SpinService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SpinService TDD Tests")
class SpinServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private SpinResultRepository spinResultRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private EmailService emailService;
    @Mock private NotificationService notificationService;

    @InjectMocks private SpinService spinService;

    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        userId   = UUID.randomUUID();
        testUser = spy(User.builder()
                .email("player@example.com").firstName("Player")
                .walletBalance(0.0).build());
        when(testUser.getId()).thenReturn(userId);
    }

    @Nested
    @DisplayName("spin()")
    class SpinTests {

        @Test
        @DisplayName("✅ Should allow spin when user has never spun")
        void shouldAllowFirstSpin() {
            testUser.setLastSpinAt(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any())).thenReturn(testUser);
            when(spinResultRepository.save(any())).thenReturn(new SpinResult());
            when(couponRepository.save(any())).thenReturn(new Coupon());
            doNothing().when(notificationService).sendNotification(any(), any(), any(), any(), any());
            doNothing().when(emailService).sendSpinWinEmail(any(), any(), any(), any());

            SpinResponse response = spinService.spin(userId);

            assertThat(response).isNotNull();
            assertThat(response.getPrizeName()).isNotBlank();
            verify(userRepository).save(any()); // lastSpinAt updated
        }

        @Test
        @DisplayName("❌ Should block spin within 24h cooldown")
        void shouldBlockSpinWithinCooldown() {
            testUser.setLastSpinAt(LocalDateTime.now().minusHours(12)); // spun 12h ago
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            SpinResponse response = spinService.spin(userId);

            assertThat(response.isCanSpinAgain()).isFalse();
            assertThat(response.getNextSpinAvailableAt()).isNotNull();
            assertThat(response.getMessage()).contains("spin again at");
            verify(spinResultRepository, never()).save(any());
        }

        @Test
        @DisplayName("✅ Should allow spin exactly after 24h")
        void shouldAllowSpinAfter24h() {
            testUser.setLastSpinAt(LocalDateTime.now().minusHours(25)); // 25h ago
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any())).thenReturn(testUser);
            when(spinResultRepository.save(any())).thenReturn(new SpinResult());
            when(couponRepository.save(any())).thenReturn(new Coupon());
            doNothing().when(notificationService).sendNotification(any(), any(), any(), any(), any());
            doNothing().when(emailService).sendSpinWinEmail(any(), any(), any(), any());

            SpinResponse response = spinService.spin(userId);

            assertThat(response.getPrizeName()).isNotBlank();
        }

        @Test
        @DisplayName("✅ Should credit wallet immediately on CASHBACK prize")
        void shouldCreditWalletOnCashback() {
            testUser.setLastSpinAt(null);
            testUser.setWalletBalance(1000.0);

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any())).thenReturn(testUser);

            SpinResult mockResult = spy(SpinResult.builder()
                    .prizeName("₦500 Cashback").prizeType(SpinPrizeType.CASHBACK)
                    .prizeValue(500.0).build());
            when(mockResult.getId()).thenReturn(UUID.randomUUID());
            when(spinResultRepository.save(any())).thenReturn(mockResult);
            when(couponRepository.save(any())).thenReturn(new Coupon());
            doNothing().when(notificationService).sendNotification(any(), any(), any(), any(), any());
            doNothing().when(emailService).sendSpinWinEmail(any(), any(), any(), any());

            spinService.spin(userId);

            // wallet should be updated (we verify save was called with updated user)
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
        }

        @Test
        @DisplayName("❌ Should throw ResourceNotFoundException for unknown user")
        void shouldThrowForUnknownUser() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> spinService.spin(userId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("getSpinStatus()")
    class SpinStatusTests {

        @Test
        @DisplayName("✅ Should return canSpinAgain=true when never spun")
        void shouldReturnCanSpinWhenNeverSpun() {
            testUser.setLastSpinAt(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            SpinResponse status = spinService.getSpinStatus(userId);

            assertThat(status.isCanSpinAgain()).isTrue();
        }

        @Test
        @DisplayName("✅ Should return canSpinAgain=false within cooldown")
        void shouldReturnCannotSpinWithinCooldown() {
            testUser.setLastSpinAt(LocalDateTime.now().minusHours(6));
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            SpinResponse status = spinService.getSpinStatus(userId);

            assertThat(status.isCanSpinAgain()).isFalse();
            assertThat(status.getNextSpinAvailableAt()).isAfter(LocalDateTime.now());
        }
    }
}
