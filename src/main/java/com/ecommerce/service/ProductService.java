package com.ecommerce.service;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.ProductResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ProductService {
    ProductResponse createProduct(ProductRequest request, UUID vendorUserId);
    ProductResponse updateProduct(UUID productId, ProductRequest request, UUID vendorUserId);
    void deleteProduct(UUID productId, UUID vendorUserId);
    ProductResponse getProductById(UUID productId);
    PageResponse<ProductResponse> getAllProducts(Pageable pageable);
    PageResponse<ProductResponse> searchProducts(String query, Pageable pageable);
    PageResponse<ProductResponse> filterProducts(UUID categoryId, BigDecimal minPrice,
                                                  BigDecimal maxPrice, String brand, Pageable pageable);
    PageResponse<ProductResponse> getVendorProducts(UUID vendorUserId, Pageable pageable);
    List<String> uploadProductImages(UUID productId, List<MultipartFile> images, UUID vendorUserId);
}
