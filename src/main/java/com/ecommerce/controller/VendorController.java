package com.ecommerce.controller;

import com.ecommerce.dto.request.VendorRegisterRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.VendorResponse;
import com.ecommerce.security.UserPrincipal;
import com.ecommerce.service.VendorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vendor")
@RequiredArgsConstructor
@Tag(name = "Vendor", description = "DreamDev: Vendor profile create, read, update")
@SecurityRequirement(name = "bearerAuth")
public class VendorController {

    private final VendorService vendorService;

    @PostMapping("/register")
    @Operation(summary = "Register as a vendor (submit for admin review)")
    public ResponseEntity<ApiResponse<VendorResponse>> register(
            @Valid @RequestBody VendorRegisterRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        vendorService.registerVendor(principal.getId(), request),
                        "Vendor application submitted. You'll be notified after review."));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get my vendor profile")
    public ResponseEntity<ApiResponse<VendorResponse>> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getVendorProfile(principal.getId())));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update my vendor profile")
    public ResponseEntity<ApiResponse<VendorResponse>> updateProfile(
            @Valid @RequestBody VendorRegisterRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                vendorService.updateVendorProfile(principal.getId(), request),
                "Profile updated successfully"));
    }

    @GetMapping("/{vendorId}")
    @Operation(summary = "Get public vendor profile by ID")
    public ResponseEntity<ApiResponse<VendorResponse>> getVendor(@PathVariable UUID vendorId) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getVendorById(vendorId)));
    }
}
