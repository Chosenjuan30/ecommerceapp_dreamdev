package com.ecommerce.service;

import com.ecommerce.dto.request.PaymentRequest;
import com.ecommerce.dto.response.PaymentResponse;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.Payment;
import com.ecommerce.enums.PaymentStatus;
import com.ecommerce.exception.PaymentException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.PaymentRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final OrderService orderService;
    private final RestTemplate restTemplate;

    @Value("${paystack.secret-key:sk_test_placeholder}")
    private String paystackSecretKey;

    private static final String PAYSTACK_BASE = "https://api.paystack.co";

    @Transactional
    public PaymentResponse initiatePayment(UUID userId, PaymentRequest request) {
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", request.getOrderId().toString()));

        if (!order.getUser().getId().equals(userId)) {
            throw new PaymentException("Unauthorized payment attempt");
        }

        if (paymentRepository.findByOrderId(order.getId()).isPresent()) {
            throw new PaymentException("Payment already initiated for this order");
        }

        String paymentRef = "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        Payment payment = Payment.builder()
                .order(order)
                .user(order.getUser())
                .paymentReference(paymentRef)
                .amount(order.getTotalAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .build();

        // Initiate with Paystack
        try {
            Map<String, Object> paystackResponse = initiatePaystackTransaction(
                    order.getUser().getEmail(),
                    order.getTotalAmount().multiply(java.math.BigDecimal.valueOf(100)).longValue(), // kobo
                    paymentRef,
                    request.getCallbackUrl()
            );

            if (paystackResponse != null && paystackResponse.containsKey("authorization_url")) {
                payment.setExternalReference((String) paystackResponse.get("reference"));
                payment = paymentRepository.save(payment);

                return PaymentResponse.builder()
                        .id(payment.getId())
                        .paymentReference(paymentRef)
                        .amount(order.getTotalAmount())
                        .paymentMethod(request.getPaymentMethod())
                        .status(PaymentStatus.PENDING)
                        .authorizationUrl((String) paystackResponse.get("authorization_url"))
                        .createdAt(payment.getCreatedAt())
                        .build();
            }
        } catch (Exception e) {
            log.warn("Paystack initiation failed, falling back: {}", e.getMessage());
        }

        payment = paymentRepository.save(payment);
        return PaymentResponse.builder()
                .id(payment.getId())
                .paymentReference(paymentRef)
                .amount(order.getTotalAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .createdAt(payment.getCreatedAt())
                .build();
    }

    @Transactional
    public PaymentResponse verifyPayment(String reference) {
        Payment payment = paymentRepository.findByPaymentReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + reference));

        // Verify with Paystack
        boolean verified = verifyWithPaystack(reference);

        if (verified) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now());
            payment.setGatewayResponse("Payment verified successfully");

            // Update order status
            orderService.updateOrderStatus(
                    payment.getOrder().getId(),
                    com.ecommerce.enums.OrderStatus.CONFIRMED,
                    "Payment received",
                    "SYSTEM"
            );

            notificationService.sendNotification(
                    payment.getUser(),
                    "Payment Successful ✅",
                    "Payment of ₦" + payment.getAmount() + " for order #" +
                    payment.getOrder().getOrderNumber() + " was successful.",
                    com.ecommerce.enums.NotificationType.PAYMENT_SUCCESS,
                    payment.getId().toString()
            );
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Payment verification failed");
        }

        payment = paymentRepository.save(payment);
        return mapToResponse(payment);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> initiatePaystackTransaction(String email, long amountKobo,
                                                             String reference, String callbackUrl) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(paystackSecretKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("amount", amountKobo);
        body.put("reference", reference);
        if (callbackUrl != null) body.put("callback_url", callbackUrl);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    PAYSTACK_BASE + "/transaction/initialize", entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                return data;
            }
        } catch (Exception e) {
            log.error("Paystack API error: {}", e.getMessage());
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private boolean verifyWithPaystack(String reference) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(paystackSecretKey);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    PAYSTACK_BASE + "/transaction/verify/" + reference,
                    HttpMethod.GET, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                return "success".equals(data.get("status"));
            }
        } catch (Exception e) {
            log.error("Paystack verify error: {}", e.getMessage());
        }
        return false;
    }

    private PaymentResponse mapToResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .paymentReference(p.getPaymentReference())
                .amount(p.getAmount())
                .paymentMethod(p.getPaymentMethod())
                .status(p.getStatus())
                .gatewayResponse(p.getGatewayResponse())
                .paidAt(p.getPaidAt())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
