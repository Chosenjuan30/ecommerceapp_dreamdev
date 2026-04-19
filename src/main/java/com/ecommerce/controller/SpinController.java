package com.ecommerce.controller;

import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.SpinResponse;
import com.ecommerce.security.UserPrincipal;
import com.ecommerce.service.impl.SpinService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/spin")
@RequiredArgsConstructor
@Tag(name = "Free Spin", description = "DreamDev: Free Spin — create (spin), read (status)")
@SecurityRequirement(name = "bearerAuth")
public class SpinController {

    private final SpinService spinService;

    @PostMapping
    @Operation(summary = "Spin the wheel (once every 24 hours)")
    public ResponseEntity<ApiResponse<SpinResponse>> spin(
            @AuthenticationPrincipal UserPrincipal principal) {
        SpinResponse result = spinService.spin(principal.getId());
        String message = result.getCouponCode() != null
                ? "🎉 You won: " + result.getPrizeName() + "! Coupon: " + result.getCouponCode()
                : result.getMessage();
        return ResponseEntity.ok(ApiResponse.success(result, message));
    }

    @GetMapping("/status")
    @Operation(summary = "Check if user can spin right now")
    public ResponseEntity<ApiResponse<SpinResponse>> getStatus(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(spinService.getSpinStatus(principal.getId())));
    }
}
