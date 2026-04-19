package com.ecommerce.service;

import com.ecommerce.dto.request.VendorRegisterRequest;
import com.ecommerce.dto.response.VendorResponse;
import com.ecommerce.entity.User;
import com.ecommerce.entity.VendorProfile;
import com.ecommerce.enums.Role;
import com.ecommerce.enums.VendorStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.repository.VendorProfileRepository;
import com.ecommerce.service.impl.VendorServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VendorService TDD Tests")
class VendorServiceImplTest {

    @Mock private VendorProfileRepository vendorProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;
    @Mock private NotificationService notificationService;

    @InjectMocks private VendorServiceImpl vendorService;

    private UUID userId;
    private User testUser;
    private VendorRegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        userId   = UUID.randomUUID();
        testUser = spy(User.builder()
                .email("vendor@example.com").firstName("Vendor").lastName("Owner")
                .role(Role.CUSTOMER).build());
        when(testUser.getId()).thenReturn(userId);

        registerRequest = new VendorRegisterRequest();
        registerRequest.setBusinessName("My Store Ltd");
        registerRequest.setBusinessDescription("We sell everything");
        registerRequest.setCacNumber("RC123456");
        registerRequest.setBankAccountNumber("0123456789");
        registerRequest.setBankName("First Bank");
        registerRequest.setAccountName("My Store Ltd");
    }

    @Nested
    @DisplayName("registerVendor()")
    class RegisterVendorTests {

        @Test
        @DisplayName("✅ Should register vendor and upgrade user role")
        void shouldRegisterVendor() {
            VendorProfile saved = spy(VendorProfile.builder()
                    .user(testUser).businessName("My Store Ltd")
                    .status(VendorStatus.PENDING).build());
            when(saved.getId()).thenReturn(UUID.randomUUID());

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(vendorProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());
            when(vendorProfileRepository.existsByCacNumber("RC123456")).thenReturn(false);
            when(vendorProfileRepository.save(any())).thenReturn(saved);
            when(userRepository.save(any())).thenReturn(testUser);
            doNothing().when(notificationService).sendNotification(any(), any(), any(), any(), any());

            VendorResponse response = vendorService.registerVendor(userId, registerRequest);

            assertThat(response.getStatus()).isEqualTo(VendorStatus.PENDING);
            assertThat(response.getBusinessName()).isEqualTo("My Store Ltd");

            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            assertThat(userCaptor.getValue().getRole()).isEqualTo(Role.VENDOR);
        }

        @Test
        @DisplayName("❌ Should throw ConflictException when vendor already exists")
        void shouldThrowWhenAlreadyVendor() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(vendorProfileRepository.findByUserId(userId))
                    .thenReturn(Optional.of(new VendorProfile()));

            assertThatThrownBy(() -> vendorService.registerVendor(userId, registerRequest))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("already have a vendor profile");
        }

        @Test
        @DisplayName("❌ Should throw ConflictException for duplicate CAC number")
        void shouldThrowForDuplicateCac() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(vendorProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());
            when(vendorProfileRepository.existsByCacNumber("RC123456")).thenReturn(true);

            assertThatThrownBy(() -> vendorService.registerVendor(userId, registerRequest))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("CAC number already registered");
        }
    }

    @Nested
    @DisplayName("approveVendor()")
    class ApproveVendorTests {

        @Test
        @DisplayName("✅ Should approve pending vendor")
        void shouldApproveVendor() {
            UUID vendorId = UUID.randomUUID();
            VendorProfile vendor = spy(VendorProfile.builder()
                    .user(testUser).status(VendorStatus.PENDING).businessName("My Store").build());
            when(vendor.getId()).thenReturn(vendorId);

            when(vendorProfileRepository.findById(vendorId)).thenReturn(Optional.of(vendor));
            when(vendorProfileRepository.save(any())).thenReturn(vendor);
            doNothing().when(emailService).sendVendorApprovalEmail(any(), any(), anyBoolean(), any());
            doNothing().when(notificationService).sendNotification(any(), any(), any(), any(), any());

            VendorResponse response = vendorService.approveVendor(vendorId, "admin@test.com");

            assertThat(response.getStatus()).isEqualTo(VendorStatus.APPROVED);
            verify(emailService).sendVendorApprovalEmail(anyString(), anyString(), eq(true), isNull());
        }

        @Test
        @DisplayName("❌ Should throw when vendor is already approved")
        void shouldThrowWhenAlreadyApproved() {
            UUID vendorId = UUID.randomUUID();
            VendorProfile vendor = spy(VendorProfile.builder()
                    .user(testUser).status(VendorStatus.APPROVED).build());
            when(vendor.getId()).thenReturn(vendorId);

            when(vendorProfileRepository.findById(vendorId)).thenReturn(Optional.of(vendor));

            assertThatThrownBy(() -> vendorService.approveVendor(vendorId, "admin"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already approved");
        }

        @Test
        @DisplayName("✅ Should reject vendor and downgrade role")
        void shouldRejectVendor() {
            UUID vendorId = UUID.randomUUID();
            testUser.setRole(Role.VENDOR);
            VendorProfile vendor = spy(VendorProfile.builder()
                    .user(testUser).status(VendorStatus.PENDING).build());
            when(vendor.getId()).thenReturn(vendorId);

            when(vendorProfileRepository.findById(vendorId)).thenReturn(Optional.of(vendor));
            when(vendorProfileRepository.save(any())).thenReturn(vendor);
            when(userRepository.save(any())).thenReturn(testUser);
            doNothing().when(emailService).sendVendorApprovalEmail(any(), any(), anyBoolean(), any());
            doNothing().when(notificationService).sendNotification(any(), any(), any(), any(), any());

            vendorService.rejectVendor(vendorId, "Invalid documents", "admin");

            assertThat(vendor.getStatus()).isEqualTo(VendorStatus.REJECTED);
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getRole()).isEqualTo(Role.CUSTOMER);
        }
    }
}
