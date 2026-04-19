package com.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VendorRegisterRequest {

    @NotBlank(message = "Business name is required")
    @Size(min = 2, max = 200)
    private String businessName;

    private String businessDescription;

    private String businessEmail;

    private String businessPhone;

    @NotBlank(message = "CAC number is required")
    private String cacNumber;

    @NotBlank(message = "Bank account number is required")
    private String bankAccountNumber;

    @NotBlank(message = "Bank name is required")
    private String bankName;

    @NotBlank(message = "Account name is required")
    private String accountName;
}
