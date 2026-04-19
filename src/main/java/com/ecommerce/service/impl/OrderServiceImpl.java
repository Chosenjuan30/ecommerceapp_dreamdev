package com.ecommerce.service.impl;

import com.ecommerce.dto.request.CheckoutRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.entity.*;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ForbiddenException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.CartService;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.NotificationService;
import com.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CartService cartService;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public OrderResponse checkout(UUID userId, CheckoutRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cannot checkout with an empty cart");
        }

        // Find the shipping address
        Address shippingAddress = user.getAddresses().stream()
                .filter(a -> a.getId().equals(request.getShippingAddressId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Shipping address not found"));

        // Validate stock and build order items
        List<OrderItem> orderItems = cart.getItems().stream().map(cartItem -> {
            Product product = cartItem.getProduct();
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new BadRequestException("Insufficient stock for: " + product.getName()
                        + ". Available: " + product.getStockQuantity());
            }
            return OrderItem.builder()
                    .productName(product.getName())
                    .productImageUrl(product.getImageUrls().isEmpty() ? null : product.getImageUrls().get(0))
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .unitPrice(cartItem.getUnitPrice())
                    .totalPrice(cartItem.getSubtotal())
                    .vendorId(product.getVendor().getId().toString())
                    .vendorName(product.getVendor().getBusinessName())
                    .build();
        }).collect(Collectors.toList());

        BigDecimal subtotal = orderItems.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal shippingFee = calculateShippingFee(subtotal);
        BigDecimal discount = cart.getDiscountAmount() != null ? cart.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal total = subtotal.add(shippingFee).subtract(discount);

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .status(OrderStatus.PENDING)
                .shippingAddress(shippingAddress)
                .subtotal(subtotal)
                .shippingFee(shippingFee)
                .discountAmount(discount)
                .totalAmount(total)
                .couponCode(cart.getCouponCode())
                .deliveryNotes(request.getDeliveryNotes())
                .estimatedDelivery(LocalDateTime.now().plusDays(3))
                .build();

        order = orderRepository.save(order);

        // Set the order reference on each item
        final Order savedOrder = order;
        orderItems.forEach(item -> item.setOrder(savedOrder));
        order.setItems(orderItems);
        order = orderRepository.save(order);

        // Deduct stock
        cart.getItems().forEach(cartItem -> {
            Product product = cartItem.getProduct();
            product.setSalesCount(product.getSalesCount() + cartItem.getQuantity());
            product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
            if (product.getStockQuantity() == 0) {
                product.setStatus(com.ecommerce.enums.ProductStatus.OUT_OF_STOCK);
            }
            productRepository.save(product);
        });

        // Record status history
        addStatusHistory(order, null, OrderStatus.PENDING, "Order placed", user.getEmail());

        // Clear cart
        cartService.clearCart(userId);

        // Send notifications
        final Order finalOrder = order;
        emailService.sendOrderConfirmationEmail(
                user.getEmail(), user.getFirstName(),
                order.getOrderNumber(), total.toString()
        );
        notificationService.sendOrderNotification(user, finalOrder, OrderStatus.PENDING);

        log.info("Order created: {} for user: {}", order.getOrderNumber(), userId);
        return mapToResponse(order);
    }

    @Override
    public OrderResponse getOrderById(UUID orderId, UUID userId) {
        Order order = orderRepository.findByIdAndUserIdAndDeletedFalse(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId.toString()));
        return mapToResponse(order);
    }

    @Override
    public OrderResponse getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndDeletedFalse(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        return mapToResponse(order);
    }

    @Override
    public PageResponse<OrderResponse> getUserOrders(UUID userId, Pageable pageable) {
        Page<Order> page = orderRepository.findByUserIdAndDeletedFalse(userId, pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    public PageResponse<OrderResponse> getAllOrders(OrderStatus status, Pageable pageable) {
        Page<Order> page = (status != null)
                ? orderRepository.findByStatusAndDeletedFalse(status, pageable)
                : orderRepository.findAll(pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(UUID orderId, OrderStatus newStatus, String note, String changedBy) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId.toString()));

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(newStatus);

        if (newStatus == OrderStatus.DELIVERED) {
            order.setDeliveredAt(LocalDateTime.now());
        }

        addStatusHistory(order, previousStatus, newStatus, note, changedBy);
        order = orderRepository.save(order);

        // Send email + in-app notification
        User user = order.getUser();
        String statusMsg = buildStatusMessage(order.getOrderNumber(), newStatus);
        emailService.sendOrderStatusEmail(user.getEmail(), user.getFirstName(),
                order.getOrderNumber(), newStatus.name(), statusMsg);
        notificationService.sendOrderNotification(user, order, newStatus);

        return mapToResponse(order);
    }

    @Override
    @Transactional
    public void cancelOrder(UUID orderId, UUID userId, String reason) {
        Order order = orderRepository.findByIdAndUserIdAndDeletedFalse(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId.toString()));

        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new BadRequestException("Cannot cancel an order that has already been shipped or delivered");
        }

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        order.setCancellationReason(reason);

        // Restore stock
        order.getItems().forEach(item -> {
            Product product = item.getProduct();
            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            product.setSalesCount(Math.max(0, product.getSalesCount() - item.getQuantity()));
            productRepository.save(product);
        });

        addStatusHistory(order, previous, OrderStatus.CANCELLED, reason, userId.toString());
        orderRepository.save(order);
        log.info("Order {} cancelled by user {}", orderId, userId);
    }

    private void addStatusHistory(Order order, OrderStatus prev, OrderStatus next, String note, String by) {
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .previousStatus(prev)
                .newStatus(next)
                .note(note)
                .changedBy(by)
                .changedAt(LocalDateTime.now())
                .build();
        order.getStatusHistory().add(history);
    }

    private String generateOrderNumber() {
        return "ECO-" + System.currentTimeMillis() + "-" +
                UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private BigDecimal calculateShippingFee(BigDecimal subtotal) {
        if (subtotal.compareTo(BigDecimal.valueOf(10000)) >= 0) return BigDecimal.ZERO; // Free above ₦10,000
        return BigDecimal.valueOf(500); // ₦500 flat fee
    }

    private String buildStatusMessage(String orderNumber, OrderStatus status) {
        return switch (status) {
            case CONFIRMED -> "Your order #" + orderNumber + " has been confirmed and is being prepared.";
            case PROCESSING -> "Your order #" + orderNumber + " is being processed.";
            case SHIPPED -> "Great news! Your order #" + orderNumber + " has been shipped and is on the way.";
            case DELIVERED -> "Your order #" + orderNumber + " has been delivered. Enjoy your purchase!";
            case CANCELLED -> "Your order #" + orderNumber + " has been cancelled.";
            default -> "Your order #" + orderNumber + " status has been updated to " + status.name();
        };
    }

    private OrderResponse mapToResponse(Order o) {
        List<OrderResponse.OrderItemResponse> items = o.getItems().stream()
                .map(i -> OrderResponse.OrderItemResponse.builder()
                        .id(i.getId())
                        .productId(i.getProduct().getId())
                        .productName(i.getProductName())
                        .productImageUrl(i.getProductImageUrl())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .totalPrice(i.getTotalPrice())
                        .vendorName(i.getVendorName())
                        .build())
                .collect(Collectors.toList());

        List<OrderResponse.OrderStatusHistoryResponse> history = o.getStatusHistory().stream()
                .map(h -> OrderResponse.OrderStatusHistoryResponse.builder()
                        .previousStatus(h.getPreviousStatus())
                        .newStatus(h.getNewStatus())
                        .note(h.getNote())
                        .changedAt(h.getChangedAt())
                        .build())
                .collect(Collectors.toList());

        OrderResponse.AddressResponse addr = null;
        if (o.getShippingAddress() != null) {
            addr = OrderResponse.AddressResponse.builder()
                    .id(o.getShippingAddress().getId())
                    .streetAddress(o.getShippingAddress().getStreetAddress())
                    .city(o.getShippingAddress().getCity())
                    .state(o.getShippingAddress().getState())
                    .country(o.getShippingAddress().getCountry())
                    .postalCode(o.getShippingAddress().getPostalCode())
                    .build();
        }

        OrderResponse.PaymentSummaryResponse paymentSummary = null;
        if (o.getPayment() != null) {
            paymentSummary = OrderResponse.PaymentSummaryResponse.builder()
                    .paymentReference(o.getPayment().getPaymentReference())
                    .status(o.getPayment().getStatus().name())
                    .paymentMethod(o.getPayment().getPaymentMethod().name())
                    .amount(o.getPayment().getAmount())
                    .paidAt(o.getPayment().getPaidAt())
                    .build();
        }

        return OrderResponse.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .status(o.getStatus())
                .items(items)
                .subtotal(o.getSubtotal())
                .shippingFee(o.getShippingFee())
                .discountAmount(o.getDiscountAmount())
                .totalAmount(o.getTotalAmount())
                .couponCode(o.getCouponCode())
                .trackingNumber(o.getTrackingNumber())
                .estimatedDelivery(o.getEstimatedDelivery())
                .deliveredAt(o.getDeliveredAt())
                .deliveryNotes(o.getDeliveryNotes())
                .shippingAddress(addr)
                .payment(paymentSummary)
                .statusHistory(history)
                .createdAt(o.getCreatedAt())
                .build();
    }
}
