package com.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddressRequest {
    @NotBlank private String streetAddress;
    @NotBlank private String city;
    @NotBlank private String state;
    private String postalCode;
    @NotBlank private String country;
    private boolean defaultAddress;
    private String label;
}
