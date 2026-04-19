package com.ecommerce.service;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.ProductResponse;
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
import com.ecommerce.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService TDD Tests")
class ProductServiceImplTest {

    @Mock private ProductRepository productRepository;
    @Mock private VendorProfileRepository vendorProfileRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private StorageService storageService;

    @InjectMocks private ProductServiceImpl productService;

    private UUID vendorUserId;
    private UUID productId;
    private VendorProfile approvedVendor;
    private Product testProduct;
    private ProductRequest productRequest;

    @BeforeEach
    void setUp() {
        vendorUserId = UUID.randomUUID();
        productId    = UUID.randomUUID();

        approvedVendor = VendorProfile.builder()
                .businessName("Test Store")
                .status(VendorStatus.APPROVED)
                .build();
        approvedVendor = spy(approvedVendor);
        when(approvedVendor.getId()).thenReturn(UUID.randomUUID());

        testProduct = Product.builder()
                .name("iPhone 15 Pro")
                .description("Latest Apple iPhone")
                .price(new BigDecimal("850000"))
                .stockQuantity(50)
                .status(ProductStatus.ACTIVE)
                .vendor(approvedVendor)
                .imageUrls(new ArrayList<>())
                .tags(new ArrayList<>())
                .salesCount(0)
                .reviewCount(0)
                .averageRating(0.0)
                .build();
        testProduct = spy(testProduct);
        when(testProduct.getId()).thenReturn(productId);

        productRequest = new ProductRequest();
        productRequest.setName("iPhone 15 Pro");
        productRequest.setDescription("Latest Apple iPhone");
        productRequest.setPrice(new BigDecimal("850000"));
        productRequest.setStockQuantity(50);
        productRequest.setImageUrls(List.of("https://img.url/1.jpg"));
        productRequest.setTags(List.of("phone", "apple"));
    }

    // ─── CREATE ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createProduct()")
    class CreateProductTests {

        @Test
        @DisplayName("✅ Should create product for approved vendor")
        void shouldCreateProduct() {
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.of(approvedVendor));
            when(productRepository.save(any(Product.class))).thenReturn(testProduct);

            ProductResponse response = productService.createProduct(productRequest, vendorUserId);

            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("iPhone 15 Pro");
            assertThat(response.getPrice()).isEqualTo(new BigDecimal("850000"));
            verify(productRepository).save(any(Product.class));
        }

        @Test
        @DisplayName("❌ Should throw ForbiddenException for pending vendor")
        void shouldThrowForPendingVendor() {
            approvedVendor.setStatus(VendorStatus.PENDING);
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.of(approvedVendor));

            assertThatThrownBy(() -> productService.createProduct(productRequest, vendorUserId))
                    .isInstanceOf(ForbiddenException.class)
                    .hasMessageContaining("not approved");
        }

        @Test
        @DisplayName("✅ Should set status to OUT_OF_STOCK when quantity is 0")
        void shouldSetOutOfStockWhenZeroQuantity() {
            productRequest.setStockQuantity(0);
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.of(approvedVendor));

            ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
            when(productRepository.save(captor.capture())).thenReturn(testProduct);

            productService.createProduct(productRequest, vendorUserId);

            assertThat(captor.getValue().getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        }

        @Test
        @DisplayName("❌ Should throw when vendor profile not found")
        void shouldThrowWhenVendorNotFound() {
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.createProduct(productRequest, vendorUserId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ─── READ ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getProductById()")
    class GetProductTests {

        @Test
        @DisplayName("✅ Should return product by ID")
        void shouldReturnProduct() {
            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));

            ProductResponse response = productService.getProductById(productId);

            assertThat(response.getId()).isEqualTo(productId);
            assertThat(response.getName()).isEqualTo("iPhone 15 Pro");
        }

        @Test
        @DisplayName("❌ Should throw ResourceNotFoundException for unknown ID")
        void shouldThrowForUnknownId() {
            UUID unknownId = UUID.randomUUID();
            when(productRepository.findByIdAndDeletedFalse(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getProductById(unknownId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("✅ Should return paginated product list")
        void shouldReturnPaginatedProducts() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Product> page = new PageImpl<>(List.of(testProduct), pageable, 1);
            when(productRepository.findByStatusAndDeletedFalse(ProductStatus.ACTIVE, pageable)).thenReturn(page);

            PageResponse<ProductResponse> response = productService.getAllProducts(pageable);

            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getTotalElements()).isEqualTo(1);
        }
    }

    // ─── UPDATE ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateProduct()")
    class UpdateProductTests {

        @Test
        @DisplayName("✅ Should update product by owner vendor")
        void shouldUpdateProduct() {
            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.of(approvedVendor));
            when(testProduct.getVendor().getId()).thenReturn(approvedVendor.getId());
            when(productRepository.save(any())).thenReturn(testProduct);

            productRequest.setName("Updated iPhone");
            ProductResponse response = productService.updateProduct(productId, productRequest, vendorUserId);

            assertThat(response).isNotNull();
            verify(productRepository).save(any());
        }

        @Test
        @DisplayName("❌ Should throw ForbiddenException when updating another vendor's product")
        void shouldThrowWhenUpdatingOtherVendorProduct() {
            VendorProfile otherVendor = spy(VendorProfile.builder()
                    .status(VendorStatus.APPROVED).businessName("Other Store").build());
            when(otherVendor.getId()).thenReturn(UUID.randomUUID()); // different ID

            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.of(otherVendor));
            // testProduct.vendor.id != otherVendor.id → should throw
            when(testProduct.getVendor().getId()).thenReturn(approvedVendor.getId());

            assertThatThrownBy(() -> productService.updateProduct(productId, productRequest, vendorUserId))
                    .isInstanceOf(ForbiddenException.class)
                    .hasMessageContaining("your own products");
        }
    }

    // ─── SEARCH ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("searchProducts()")
    class SearchTests {

        @Test
        @DisplayName("✅ Should search products by keyword")
        void shouldSearchProducts() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Product> page = new PageImpl<>(List.of(testProduct));
            when(productRepository.searchProducts("iphone", pageable)).thenReturn(page);

            PageResponse<ProductResponse> response = productService.searchProducts("iphone", pageable);

            assertThat(response.getContent()).hasSize(1);
            verify(productRepository).searchProducts("iphone", pageable);
        }

        @Test
        @DisplayName("❌ Should throw BadRequestException for short query")
        void shouldThrowForShortQuery() {
            assertThatThrownBy(() -> productService.searchProducts("a", PageRequest.of(0, 10)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("at least 2 characters");
        }
    }

    // ─── DELETE ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteProduct()")
    class DeleteProductTests {

        @Test
        @DisplayName("✅ Should soft-delete product")
        void shouldSoftDeleteProduct() {
            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));
            when(vendorProfileRepository.findByUserId(vendorUserId)).thenReturn(Optional.of(approvedVendor));
            when(testProduct.getVendor().getId()).thenReturn(approvedVendor.getId());
            when(productRepository.save(any())).thenReturn(testProduct);

            productService.deleteProduct(productId, vendorUserId);

            assertThat(testProduct.isDeleted()).isTrue();
            assertThat(testProduct.getStatus()).isEqualTo(ProductStatus.DELETED);
        }
    }
}
