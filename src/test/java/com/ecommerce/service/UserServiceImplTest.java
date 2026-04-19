package com.ecommerce.service;

import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.UserResponse;
import com.ecommerce.entity.User;
import com.ecommerce.enums.Role;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.impl.UserServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService CRUD Tests — DreamDev ECommerce")
class UserServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private UserServiceImpl userService;

    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        testUser = spy(User.builder()
                .firstName("Jane").lastName("Doe")
                .email("jane@dreamdev.com")
                .password("encoded-pass")
                .role(Role.CUSTOMER)
                .active(true).emailVerified(true)
                .walletBalance(0.0).build());
        when(testUser.getId()).thenReturn(userId);
    }

    @Nested
    @DisplayName("READ — getUserById()")
    class ReadTests {

        @Test
        @DisplayName("✅ Should return user by ID")
        void shouldReturnUser() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            UserResponse response = userService.getUserById(userId);
            assertThat(response.getEmail()).isEqualTo("jane@dreamdev.com");
            assertThat(response.getRole()).isEqualTo(Role.CUSTOMER);
        }

        @Test
        @DisplayName("❌ Should throw ResourceNotFoundException for unknown user")
        void shouldThrowForUnknownUser() {
            UUID unknown = UUID.randomUUID();
            when(userRepository.findById(unknown)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> userService.getUserById(unknown))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("✅ Should return paginated user list")
        void shouldReturnPaginatedUsers() {
            var pageable = PageRequest.of(0, 10);
            var page = new PageImpl<>(List.of(testUser), pageable, 1);
            when(userRepository.findAll(pageable)).thenReturn(page);
            PageResponse<UserResponse> response = userService.getAllUsers(null, pageable);
            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getTotalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("✅ Should filter users by role")
        void shouldFilterByRole() {
            var pageable = PageRequest.of(0, 10);
            var page = new PageImpl<>(List.of(testUser), pageable, 1);
            when(userRepository.findByRoleAndDeletedFalse(Role.CUSTOMER, pageable)).thenReturn(page);
            PageResponse<UserResponse> response = userService.getAllUsers(Role.CUSTOMER, pageable);
            assertThat(response.getContent()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("UPDATE — updateUser() and changeRole()")
    class UpdateTests {

        @Test
        @DisplayName("✅ Should update user first name and last name")
        void shouldUpdateUser() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any())).thenReturn(testUser);
            var req = new UserService.UpdateUserRequest("John", "Smith", null, null);
            userService.updateUser(userId, req);
            assertThat(testUser.getFirstName()).isEqualTo("John");
            assertThat(testUser.getLastName()).isEqualTo("Smith");
            verify(userRepository).save(testUser);
        }

        @Test
        @DisplayName("❌ Should throw BadRequestException when new phone is taken")
        void shouldThrowForDuplicatePhone() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.existsByPhoneNumber("+2348000000001")).thenReturn(true);
            var req = new UserService.UpdateUserRequest(null, null, "+2348000000001", null);
            assertThatThrownBy(() -> userService.updateUser(userId, req))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already in use");
        }

        @Test
        @DisplayName("✅ Should change user role")
        void shouldChangeRole() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any())).thenReturn(testUser);
            userService.changeRole(userId, Role.VENDOR);
            assertThat(testUser.getRole()).isEqualTo(Role.VENDOR);
        }
    }

    @Nested
    @DisplayName("DELETE — deleteUser()")
    class DeleteTests {

        @Test
        @DisplayName("✅ Should soft-delete user")
        void shouldSoftDeleteUser() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any())).thenReturn(testUser);
            userService.deleteUser(userId);
            assertThat(testUser.isDeleted()).isTrue();
            assertThat(testUser.isActive()).isFalse();
            verify(userRepository).save(testUser);
        }

        @Test
        @DisplayName("❌ Should throw ResourceNotFoundException when deleting unknown user")
        void shouldThrowWhenDeletingUnknownUser() {
            UUID unknown = UUID.randomUUID();
            when(userRepository.findById(unknown)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> userService.deleteUser(unknown))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("UPDATE — changePassword()")
    class PasswordTests {

        @Test
        @DisplayName("✅ Should change password successfully")
        void shouldChangePassword() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("old-pass", "encoded-pass")).thenReturn(true);
            when(passwordEncoder.matches("new-pass", "encoded-pass")).thenReturn(false);
            when(passwordEncoder.encode("new-pass")).thenReturn("new-encoded");
            when(userRepository.save(any())).thenReturn(testUser);

            userService.changePassword(userId, "old-pass", "new-pass");
            assertThat(testUser.getPassword()).isEqualTo("new-encoded");
        }

        @Test
        @DisplayName("❌ Should throw when current password is wrong")
        void shouldThrowForWrongCurrentPassword() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("wrong", "encoded-pass")).thenReturn(false);
            assertThatThrownBy(() -> userService.changePassword(userId, "wrong", "new-pass"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("incorrect");
        }

        @Test
        @DisplayName("❌ Should throw when new password equals current")
        void shouldThrowWhenSamePassword() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("same", "encoded-pass")).thenReturn(true);
            assertThatThrownBy(() -> userService.changePassword(userId, "same", "same"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("different");
        }
    }
}
