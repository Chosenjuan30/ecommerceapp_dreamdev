package com.ecommerce.controller;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartResponse;
import com.ecommerce.security.JwtAuthenticationFilter;
import com.ecommerce.service.CartService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = CartController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class))
@DisplayName("CartController Integration Tests")
class CartControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  CartService cartService;
    @MockBean  com.ecommerce.security.CustomUserDetailsService customUserDetailsService;
    @MockBean  com.ecommerce.security.JwtUtil jwtUtil;

    private CartResponse emptyCart;

    @BeforeEach
    void setUp() {
        emptyCart = CartResponse.builder()
                .id(UUID.randomUUID()).items(List.of())
                .totalItems(0).subtotal(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO).totalAmount(BigDecimal.ZERO)
                .build();
    }

    @Test
    @DisplayName("GET /cart → 401 when not authenticated")
    void shouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("GET /cart → 200 OK with empty cart")
    void shouldReturnEmptyCart() throws Exception {
        when(cartService.getCart(any())).thenReturn(emptyCart);

        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalItems").value(0));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("POST /cart/items → 200 OK when adding item")
    void shouldAddItemToCart() throws Exception {
        CartItemRequest request = new CartItemRequest();
        request.setProductId(UUID.randomUUID());
        request.setQuantity(2);

        when(cartService.addItem(any(), any())).thenReturn(emptyCart);

        mockMvc.perform(post("/api/v1/cart/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("POST /cart/items → 400 when quantity is 0")
    void shouldReturn400WhenQtyIsZero() throws Exception {
        CartItemRequest request = new CartItemRequest();
        request.setProductId(UUID.randomUUID());
        request.setQuantity(0); // invalid

        mockMvc.perform(post("/api/v1/cart/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("DELETE /cart → 200 OK clears cart")
    void shouldClearCart() throws Exception {
        mockMvc.perform(delete("/api/v1/cart").with(csrf()))
                .andExpect(status().isOk());
    }
}
