package com.ecommerce.service;

import com.ecommerce.dto.request.CheckoutRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.enums.OrderStatus;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface OrderService {
    OrderResponse checkout(UUID userId, CheckoutRequest request);
    OrderResponse getOrderById(UUID orderId, UUID userId);
    OrderResponse getOrderByNumber(String orderNumber);
    PageResponse<OrderResponse> getUserOrders(UUID userId, Pageable pageable);
    PageResponse<OrderResponse> getAllOrders(OrderStatus status, Pageable pageable);
    OrderResponse updateOrderStatus(UUID orderId, OrderStatus newStatus, String note, String changedBy);
    void cancelOrder(UUID orderId, UUID userId, String reason);
}
