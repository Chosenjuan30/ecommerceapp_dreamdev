package com.ecommerce.service.impl;

import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.UserResponse;
import com.ecommerce.entity.User;
import com.ecommerce.enums.Role;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponse getUserById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));
        return mapToResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        if (request.firstName()     != null) user.setFirstName(request.firstName());
        if (request.lastName()      != null) user.setLastName(request.lastName());
        if (request.phoneNumber()   != null) {
            if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
                throw new BadRequestException("Phone number already in use");
            }
            user.setPhoneNumber(request.phoneNumber());
        }
        if (request.profilePictureUrl() != null) user.setProfilePictureUrl(request.profilePictureUrl());

        user = userRepository.save(user);
        log.info("User {} updated", id);
        return mapToResponse(user);
    }

    @Override
    @Transactional
    public void deleteUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));
        user.setDeleted(true);
        user.setActive(false);
        userRepository.save(user);
        log.info("User {} soft-deleted", id);
    }

    @Override
    public PageResponse<UserResponse> getAllUsers(Role role, Pageable pageable) {
        Page<UserResponse> page;
        if (role != null) {
            page = userRepository.findByRoleAndDeletedFalse(role, pageable).map(this::mapToResponse);
        } else {
            page = userRepository.findAll(pageable).map(this::mapToResponse);
        }
        return PageResponse.from(page);
    }

    @Override
    @Transactional
    public UserResponse changeRole(UUID id, Role newRole) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));
        user.setRole(newRole);
        user = userRepository.save(user);
        log.info("User {} role changed to {}", id, newRole);
        return mapToResponse(user);
    }

    @Override
    @Transactional
    public void changePassword(UUID id, String currentPassword, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("User {} changed password", id);
    }

    public UserResponse mapToResponse(User u) {
        return UserResponse.builder()
                .id(u.getId())
                .firstName(u.getFirstName())
                .lastName(u.getLastName())
                .email(u.getEmail())
                .phoneNumber(u.getPhoneNumber())
                .role(u.getRole())
                .active(u.isActive())
                .emailVerified(u.isEmailVerified())
                .profilePictureUrl(u.getProfilePictureUrl())
                .walletBalance(u.getWalletBalance())
                .lastLoginAt(u.getLastLoginAt())
                .createdAt(u.getCreatedAt())
                .build();
    }
}
