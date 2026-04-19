package com.ecommerce.controller;

import com.ecommerce.dto.response.*;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.enums.VendorStatus;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.security.UserPrincipal;
import com.ecommerce.service.OrderService;
import com.ecommerce.service.VendorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "DreamDev Admin: vendor approval CRUD, order status CRUD, user management")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final VendorService vendorService;
    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    // ── Dashboard Metrics ────────────────────────────────────────────────────

    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard summary metrics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        long totalUsers    = userRepository.count();
        long totalProducts = productRepository.count();
        long totalOrders   = orderRepository.count();
        Double totalRevenue = orderRepository.getTotalRevenue();

        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "totalUsers",    totalUsers,
                "totalProducts", totalProducts,
                "totalOrders",   totalOrders,
                "totalRevenue",  totalRevenue != null ? totalRevenue : 0.0,
                "pendingVendors", vendorService.getAllVendors(VendorStatus.PENDING,
                        PageRequest.of(0, 1)).getTotalElements()
        )));
    }

    // ── Vendor Management ────────────────────────────────────────────────────

    @GetMapping("/vendors")
    @Operation(summary = "List all vendors, optionally filtered by status")
    public ResponseEntity<ApiResponse<PageResponse<VendorResponse>>> getVendors(
            @RequestParam(required = false) VendorStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(vendorService.getAllVendors(status, pageable)));
    }

    @PostMapping("/vendors/{vendorId}/approve")
    @Operation(summary = "Approve a vendor application")
    public ResponseEntity<ApiResponse<VendorResponse>> approveVendor(
            @PathVariable UUID vendorId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                vendorService.approveVendor(vendorId, principal.getUsername()),
                "Vendor approved successfully"));
    }

    @PostMapping("/vendors/{vendorId}/reject")
    @Operation(summary = "Reject a vendor application with a reason")
    public ResponseEntity<ApiResponse<VendorResponse>> rejectVendor(
            @PathVariable UUID vendorId,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                vendorService.rejectVendor(vendorId, body.get("reason"), principal.getUsername()),
                "Vendor rejected"));
    }

    @PostMapping("/vendors/{vendorId}/suspend")
    @Operation(summary = "Suspend an active vendor")
    public ResponseEntity<ApiResponse<VendorResponse>> suspendVendor(
            @PathVariable UUID vendorId,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(
                vendorService.suspendVendor(vendorId, body.get("reason")),
                "Vendor suspended"));
    }

    // ── Order Management ─────────────────────────────────────────────────────

    @GetMapping("/orders")
    @Operation(summary = "Get all orders, optionally filtered by status")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> getAllOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(orderService.getAllOrders(status, pageable)));
    }

    @PatchMapping("/orders/{orderId}/status")
    @Operation(summary = "Update order status (CONFIRMED → PROCESSING → SHIPPED → DELIVERED)")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable UUID orderId,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        OrderStatus newStatus = OrderStatus.valueOf(body.get("status").toUpperCase());
        return ResponseEntity.ok(ApiResponse.success(
                orderService.updateOrderStatus(orderId, newStatus,
                        body.getOrDefault("note", "Status updated by admin"),
                        principal.getUsername()),
                "Order status updated to " + newStatus));
    }

    // ── User Management ──────────────────────────────────────────────────────

    @GetMapping("/users")
    @Operation(summary = "Get all registered users (paginated)")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> getUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        var usersPage = userRepository.findAll(pageable)
                .map(u -> UserResponse.builder()
                        .id(u.getId())
                        .firstName(u.getFirstName())
                        .lastName(u.getLastName())
                        .email(u.getEmail())
                        .phoneNumber(u.getPhoneNumber())
                        .role(u.getRole())
                        .active(u.isActive())
                        .emailVerified(u.isEmailVerified())
                        .walletBalance(u.getWalletBalance())
                        .lastLoginAt(u.getLastLoginAt())
                        .createdAt(u.getCreatedAt())
                        .build());
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(usersPage)));
    }
}
