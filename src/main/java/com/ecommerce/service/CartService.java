package com.ecommerce.service;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartResponse;
import java.util.UUID;

public interface CartService {
    CartResponse getCart(UUID userId);
    CartResponse addItem(UUID userId, CartItemRequest request);
    CartResponse updateItem(UUID userId, UUID cartItemId, int quantity);
    CartResponse removeItem(UUID userId, UUID cartItemId);
    CartResponse applyCoupon(UUID userId, String couponCode);
    CartResponse removeCoupon(UUID userId);
    void clearCart(UUID userId);
}
