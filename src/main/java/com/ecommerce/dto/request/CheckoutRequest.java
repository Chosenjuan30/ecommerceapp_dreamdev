package com.ecommerce.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CheckoutRequest {

    @NotNull(message = "Shipping address is required")
    private UUID shippingAddressId;

    private String couponCode;
    private String deliveryNotes;
}
