package com.ecommerce.service.impl;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.ProductResponse;
import com.ecommerce.entity.Category;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.VendorProfile;
import com.ecommerce.enums.ProductStatus;
import com.ecommerce.enums.VendorStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ForbiddenException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.VendorProfileRepository;
import com.ecommerce.service.ProductService;
import com.ecommerce.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final VendorProfileRepository vendorProfileRepository;
    private final CategoryRepository categoryRepository;
    private final StorageService storageService;

    @Override
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse createProduct(ProductRequest request, UUID vendorUserId) {
        VendorProfile vendor = getApprovedVendor(vendorUserId);

        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId().toString()));
        }

        Product product = Product.builder()
                .vendor(vendor)
                .category(category)
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .discountPrice(request.getDiscountPrice())
                .stockQuantity(request.getStockQuantity())
                .brand(request.getBrand())
                .sku(request.getSku())
                .weight(request.getWeight())
                .dimensions(request.getDimensions())
                .status(ProductStatus.ACTIVE)
                .imageUrls(request.getImageUrls() != null ? request.getImageUrls() : new ArrayList<>())
                .tags(request.getTags() != null ? request.getTags() : new ArrayList<>())
                .build();

        if (product.getStockQuantity() == 0) {
            product.setStatus(ProductStatus.OUT_OF_STOCK);
        }

        product = productRepository.save(product);
        log.info("Product created: {} by vendor: {}", product.getId(), vendorUserId);
        return mapToResponse(product);
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse updateProduct(UUID productId, ProductRequest request, UUID vendorUserId) {
        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId.toString()));

        VendorProfile vendor = getApprovedVendor(vendorUserId);
        if (!product.getVendor().getId().equals(vendor.getId())) {
            throw new ForbiddenException("You can only update your own products");
        }

        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId().toString()));
            product.setCategory(category);
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setDiscountPrice(request.getDiscountPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setBrand(request.getBrand());
        product.setSku(request.getSku());
        product.setWeight(request.getWeight());
        product.setDimensions(request.getDimensions());

        if (request.getImageUrls() != null) product.setImageUrls(request.getImageUrls());
        if (request.getTags() != null) product.setTags(request.getTags());

        product.setStatus(request.getStockQuantity() == 0 ? ProductStatus.OUT_OF_STOCK : ProductStatus.ACTIVE);

        return mapToResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public void deleteProduct(UUID productId, UUID vendorUserId) {
        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId.toString()));

        VendorProfile vendor = getApprovedVendor(vendorUserId);
        if (!product.getVendor().getId().equals(vendor.getId())) {
            throw new ForbiddenException("You can only delete your own products");
        }

        product.setDeleted(true);
        product.setStatus(ProductStatus.DELETED);
        productRepository.save(product);
        log.info("Product soft-deleted: {}", productId);
    }

    @Override
    @Cacheable(value = "products", key = "#productId")
    public ProductResponse getProductById(UUID productId) {
        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId.toString()));
        return mapToResponse(product);
    }

    @Override
    public PageResponse<ProductResponse> getAllProducts(Pageable pageable) {
        Page<Product> page = productRepository.findByStatusAndDeletedFalse(ProductStatus.ACTIVE, pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    public PageResponse<ProductResponse> searchProducts(String query, Pageable pageable) {
        if (query == null || query.trim().length() < 2) {
            throw new BadRequestException("Search query must be at least 2 characters");
        }
        Page<Product> page = productRepository.searchProducts(query.trim(), pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    public PageResponse<ProductResponse> filterProducts(UUID categoryId, BigDecimal minPrice,
                                                         BigDecimal maxPrice, String brand, Pageable pageable) {
        Page<Product> page = productRepository.filterProducts(categoryId, minPrice, maxPrice, brand, pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    public PageResponse<ProductResponse> getVendorProducts(UUID vendorUserId, Pageable pageable) {
        VendorProfile vendor = vendorProfileRepository.findByUserId(vendorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor profile not found"));
        Page<Product> page = productRepository.findByVendorIdAndDeletedFalse(vendor.getId(), pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public List<String> uploadProductImages(UUID productId, List<MultipartFile> images, UUID vendorUserId) {
        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId.toString()));

        VendorProfile vendor = getApprovedVendor(vendorUserId);
        if (!product.getVendor().getId().equals(vendor.getId())) {
            throw new ForbiddenException("You can only upload images to your own products");
        }

        List<String> uploadedUrls = new ArrayList<>();
        for (MultipartFile image : images) {
            String url = storageService.uploadFile(image, "products/" + productId);
            uploadedUrls.add(url);
        }

        product.getImageUrls().addAll(uploadedUrls);
        productRepository.save(product);
        return uploadedUrls;
    }

    private VendorProfile getApprovedVendor(UUID userId) {
        VendorProfile vendor = vendorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor profile not found. Please register as a vendor first."));
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new ForbiddenException("Your vendor account is not approved yet");
        }
        return vendor;
    }

    private ProductResponse mapToResponse(Product p) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .discountPrice(p.getDiscountPrice())
                .effectivePrice(p.getEffectivePrice())
                .stockQuantity(p.getStockQuantity())
                .brand(p.getBrand())
                .sku(p.getSku())
                .status(p.getStatus())
                .averageRating(p.getAverageRating())
                .reviewCount(p.getReviewCount())
                .salesCount(p.getSalesCount())
                .imageUrls(p.getImageUrls())
                .tags(p.getTags())
                .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .vendorId(p.getVendor().getId())
                .vendorName(p.getVendor().getBusinessName())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
