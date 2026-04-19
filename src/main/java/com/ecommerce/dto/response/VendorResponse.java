package com.ecommerce.dto.response;

import com.ecommerce.enums.VendorStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VendorResponse {
    private UUID id;
    private UUID userId;
    private String ownerName;
    private String ownerEmail;
    private String businessName;
    private String businessDescription;
    private String businessEmail;
    private String businessPhone;
    private String cacNumber;
    private String logoUrl;
    private VendorStatus status;
    private String rejectionReason;
    private Double totalSales;
    private Double rating;
    private Integer ratingCount;
    private LocalDateTime createdAt;
}
