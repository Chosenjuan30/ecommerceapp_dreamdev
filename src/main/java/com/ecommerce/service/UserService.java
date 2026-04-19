package com.ecommerce.service;

import com.ecommerce.dto.request.RegisterRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.UserResponse;
import com.ecommerce.enums.Role;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {
    UserResponse getUserById(UUID id);
    UserResponse updateUser(UUID id, UpdateUserRequest request);
    void deleteUser(UUID id);
    PageResponse<UserResponse> getAllUsers(Role role, Pageable pageable);
    UserResponse changeRole(UUID id, Role newRole);
    void changePassword(UUID id, String currentPassword, String newPassword);

    record UpdateUserRequest(
            String firstName,
            String lastName,
            String phoneNumber,
            String profilePictureUrl
    ) {}
}
