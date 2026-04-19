package com.ecommerce.controller;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.ProductResponse;
import com.ecommerce.enums.ProductStatus;
import com.ecommerce.security.JwtAuthenticationFilter;
import com.ecommerce.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = ProductController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class))
@DisplayName("ProductController Integration Tests")
class ProductControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean  private ProductService productService;
    @MockBean  private com.ecommerce.security.CustomUserDetailsService customUserDetailsService;
    @MockBean  private com.ecommerce.security.JwtUtil jwtUtil;

    private ProductResponse sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = ProductResponse.builder()
                .id(UUID.randomUUID())
                .name("Samsung Galaxy S24")
                .price(new BigDecimal("650000"))
                .effectivePrice(new BigDecimal("599000"))
                .stockQuantity(30)
                .status(ProductStatus.ACTIVE)
                .vendorName("Tech Store")
                .build();
    }

    @Test
    @DisplayName("GET /api/v1/products → 200 OK (public)")
    void shouldReturnProductsPublicly() throws Exception {
        PageResponse<ProductResponse> page = PageResponse.<ProductResponse>builder()
                .content(List.of(sampleProduct)).page(0).size(20)
                .totalElements(1).totalPages(1).build();

        when(productService.getAllProducts(any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("Samsung Galaxy S24"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /api/v1/products/{id} → 200 OK")
    void shouldReturnProductById() throws Exception {
        UUID id = sampleProduct.getId();
        when(productService.getProductById(id)).thenReturn(sampleProduct);

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()));
    }

    @Test
    @DisplayName("GET /api/v1/products/search?q=samsung → 200 OK")
    void shouldSearchProducts() throws Exception {
        PageResponse<ProductResponse> page = PageResponse.<ProductResponse>builder()
                .content(List.of(sampleProduct)).page(0).size(20)
                .totalElements(1).totalPages(1).build();

        when(productService.searchProducts(eq("samsung"), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/products/search").param("q", "samsung"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @DisplayName("POST /api/v1/products → 401 when not authenticated")
    void shouldReturn401WhenCreatingProductWithoutAuth() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Test"); request.setPrice(BigDecimal.TEN); request.setStockQuantity(5);
        request.setDescription("Desc");

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "VENDOR")
    @DisplayName("POST /api/v1/products → 201 CREATED for VENDOR")
    void shouldCreateProductAsVendor() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("New Product"); request.setDescription("A great product");
        request.setPrice(new BigDecimal("10000")); request.setStockQuantity(100);

        when(productService.createProduct(any(), any())).thenReturn(sampleProduct);

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("POST /api/v1/products → 403 FORBIDDEN for CUSTOMER")
    void shouldReturn403ForCustomerCreatingProduct() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("X"); request.setDescription("X"); request.setPrice(BigDecimal.TEN); request.setStockQuantity(1);

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
