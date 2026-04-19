package com.ecommerce.dto.response;

import com.ecommerce.enums.ProductStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductResponse {
    private UUID id;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal discountPrice;
    private BigDecimal effectivePrice;
    private Integer stockQuantity;
    private String brand;
    private String sku;
    private ProductStatus status;
    private Double averageRating;
    private Integer reviewCount;
    private Integer salesCount;
    private List<String> imageUrls;
    private List<String> tags;
    private String categoryName;
    private UUID categoryId;
    private String vendorName;
    private UUID vendorId;
    private LocalDateTime createdAt;
}
