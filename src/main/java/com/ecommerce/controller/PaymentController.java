package com.ecommerce.controller;

import com.ecommerce.dto.request.PaymentRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.PaymentResponse;
import com.ecommerce.security.UserPrincipal;
import com.ecommerce.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "DreamDev: Payment create (initiate), read (verify)")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Initiate payment for an order (returns Paystack checkout URL)")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiatePayment(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.initiatePayment(principal.getId(), request),
                "Payment initiated. Redirect user to authorizationUrl."));
    }

    @GetMapping("/verify/{reference}")
    @Operation(summary = "Verify payment after Paystack callback")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(@PathVariable String reference) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.verifyPayment(reference), "Payment verification complete"));
    }

    @GetMapping("/callback")
    @Operation(summary = "Paystack redirect callback (GET)")
    public ResponseEntity<ApiResponse<PaymentResponse>> paystackCallback(
            @RequestParam String reference) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.verifyPayment(reference), "Payment processed"));
    }
}
