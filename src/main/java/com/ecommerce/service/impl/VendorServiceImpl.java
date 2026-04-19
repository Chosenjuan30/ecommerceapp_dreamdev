package com.ecommerce.service.impl;

import com.ecommerce.dto.request.VendorRegisterRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.VendorResponse;
import com.ecommerce.entity.User;
import com.ecommerce.entity.VendorProfile;
import com.ecommerce.enums.Role;
import com.ecommerce.enums.VendorStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.repository.VendorProfileRepository;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.NotificationService;
import com.ecommerce.service.VendorService;
import com.ecommerce.enums.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VendorServiceImpl implements VendorService {

    private final VendorProfileRepository vendorProfileRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public VendorResponse registerVendor(UUID userId, VendorRegisterRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        if (vendorProfileRepository.findByUserId(userId).isPresent()) {
            throw new ConflictException("You already have a vendor profile");
        }
        if (vendorProfileRepository.existsByCacNumber(request.getCacNumber())) {
            throw new ConflictException("CAC number already registered");
        }

        VendorProfile vendor = VendorProfile.builder()
                .user(user)
                .businessName(request.getBusinessName())
                .businessDescription(request.getBusinessDescription())
                .businessEmail(request.getBusinessEmail())
                .businessPhone(request.getBusinessPhone())
                .cacNumber(request.getCacNumber())
                .bankAccountNumber(request.getBankAccountNumber())
                .bankName(request.getBankName())
                .accountName(request.getAccountName())
                .status(VendorStatus.PENDING)
                .totalSales(0.0)
                .rating(0.0)
                .ratingCount(0)
                .build();

        vendor = vendorProfileRepository.save(vendor);

        // Upgrade user role
        user.setRole(Role.VENDOR);
        userRepository.save(user);

        notificationService.sendNotification(user,
                "Vendor Application Submitted",
                "Your vendor application has been submitted and is under review. We'll notify you within 24-48 hours.",
                NotificationType.VENDOR_APPROVED,
                vendor.getId().toString());

        log.info("Vendor registered: {} by user: {}", request.getBusinessName(), userId);
        return mapToResponse(vendor);
    }

    @Override
    public VendorResponse getVendorProfile(UUID userId) {
        VendorProfile vendor = vendorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor profile not found"));
        return mapToResponse(vendor);
    }

    @Override
    public VendorResponse getVendorById(UUID vendorId) {
        VendorProfile vendor = vendorProfileRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", vendorId.toString()));
        return mapToResponse(vendor);
    }

    @Override
    @Transactional
    public VendorResponse updateVendorProfile(UUID userId, VendorRegisterRequest request) {
        VendorProfile vendor = vendorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor profile not found"));

        vendor.setBusinessName(request.getBusinessName());
        vendor.setBusinessDescription(request.getBusinessDescription());
        vendor.setBusinessEmail(request.getBusinessEmail());
        vendor.setBusinessPhone(request.getBusinessPhone());
        vendor.setBankAccountNumber(request.getBankAccountNumber());
        vendor.setBankName(request.getBankName());
        vendor.setAccountName(request.getAccountName());

        return mapToResponse(vendorProfileRepository.save(vendor));
    }

    @Override
    public PageResponse<VendorResponse> getAllVendors(VendorStatus status, Pageable pageable) {
        Page<VendorProfile> page = (status != null)
                ? vendorProfileRepository.findByStatus(status, pageable)
                : vendorProfileRepository.findAll(pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public VendorResponse approveVendor(UUID vendorId, String approvedBy) {
        VendorProfile vendor = vendorProfileRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", vendorId.toString()));

        if (vendor.getStatus() == VendorStatus.APPROVED) {
            throw new BadRequestException("Vendor is already approved");
        }

        vendor.setStatus(VendorStatus.APPROVED);
        vendor.setRejectionReason(null);
        vendor = vendorProfileRepository.save(vendor);

        emailService.sendVendorApprovalEmail(
                vendor.getUser().getEmail(), vendor.getUser().getFirstName(), true, null);
        notificationService.sendNotification(vendor.getUser(),
                "🎉 Vendor Account Approved!",
                "Congratulations! Your vendor account for " + vendor.getBusinessName() + " has been approved. Start listing your products!",
                NotificationType.VENDOR_APPROVED, vendor.getId().toString());

        log.info("Vendor {} approved by {}", vendorId, approvedBy);
        return mapToResponse(vendor);
    }

    @Override
    @Transactional
    public VendorResponse rejectVendor(UUID vendorId, String reason, String rejectedBy) {
        VendorProfile vendor = vendorProfileRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", vendorId.toString()));

        vendor.setStatus(VendorStatus.REJECTED);
        vendor.setRejectionReason(reason);
        vendor = vendorProfileRepository.save(vendor);

        // Downgrade role back
        User user = vendor.getUser();
        user.setRole(Role.CUSTOMER);
        userRepository.save(user);

        emailService.sendVendorApprovalEmail(user.getEmail(), user.getFirstName(), false, reason);
        notificationService.sendNotification(user,
                "Vendor Application Update",
                "Your vendor application was not approved. Reason: " + reason,
                NotificationType.VENDOR_REJECTED, vendor.getId().toString());

        log.info("Vendor {} rejected by {} — reason: {}", vendorId, rejectedBy, reason);
        return mapToResponse(vendor);
    }

    @Override
    @Transactional
    public VendorResponse suspendVendor(UUID vendorId, String reason) {
        VendorProfile vendor = vendorProfileRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", vendorId.toString()));

        vendor.setStatus(VendorStatus.SUSPENDED);
        vendor.setRejectionReason(reason);
        vendor = vendorProfileRepository.save(vendor);

        notificationService.sendNotification(vendor.getUser(),
                "Vendor Account Suspended",
                "Your vendor account has been suspended. Reason: " + reason + ". Please contact support.",
                NotificationType.VENDOR_REJECTED, vendor.getId().toString());

        log.info("Vendor {} suspended — reason: {}", vendorId, reason);
        return mapToResponse(vendor);
    }

    private VendorResponse mapToResponse(VendorProfile v) {
        return VendorResponse.builder()
                .id(v.getId())
                .userId(v.getUser().getId())
                .ownerName(v.getUser().getFullName())
                .ownerEmail(v.getUser().getEmail())
                .businessName(v.getBusinessName())
                .businessDescription(v.getBusinessDescription())
                .businessEmail(v.getBusinessEmail())
                .businessPhone(v.getBusinessPhone())
                .cacNumber(v.getCacNumber())
                .logoUrl(v.getLogoUrl())
                .status(v.getStatus())
                .rejectionReason(v.getRejectionReason())
                .totalSales(v.getTotalSales())
                .rating(v.getRating())
                .ratingCount(v.getRatingCount())
                .createdAt(v.getCreatedAt())
                .build();
    }
}
