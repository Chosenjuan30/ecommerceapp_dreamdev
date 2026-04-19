package com.ecommerce.controller;

import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
@Tag(name = "Coupons — CRUD", description = "DreamDev: Coupon create, read, update, delete")
@SecurityRequirement(name = "bearerAuth")
public class CouponController {

    private final CouponService couponService;

    // ── CREATE ────────────────────────────────────────────────────────────

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "CREATE — admin creates a new coupon")
    public ResponseEntity<ApiResponse<Coupon>> createCoupon(
            @RequestBody CouponService.CreateCouponRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(couponService.createCoupon(request), "Coupon created"));
    }

    // ── READ ──────────────────────────────────────────────────────────────

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "READ — list all coupons (admin only)")
    public ResponseEntity<ApiResponse<PageResponse<Coupon>>> getAllCoupons(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                couponService.getAllCoupons(PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "READ — get a coupon by ID (admin only)")
    public ResponseEntity<ApiResponse<Coupon>> getCouponById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(couponService.getCouponById(id)));
    }

    @GetMapping("/validate/{code}")
    @Operation(summary = "READ — validate a coupon code (any authenticated user)")
    public ResponseEntity<ApiResponse<Coupon>> validateCoupon(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success(couponService.getCouponByCode(code), "Coupon is valid"));
    }

    // ── UPDATE ────────────────────────────────────────────────────────────

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "UPDATE — edit a coupon (admin only)")
    public ResponseEntity<ApiResponse<Coupon>> updateCoupon(
            @PathVariable UUID id,
            @RequestBody CouponService.UpdateCouponRequest request) {
        return ResponseEntity.ok(ApiResponse.success(couponService.updateCoupon(id, request), "Coupon updated"));
    }

    // ── DELETE ────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "DELETE — deactivate a coupon (admin only)")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable UUID id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Coupon deactivated"));
    }
}
