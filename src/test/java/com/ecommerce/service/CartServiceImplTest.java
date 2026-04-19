package com.ecommerce.service;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartResponse;
import com.ecommerce.entity.*;
import com.ecommerce.enums.ProductStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.impl.CartServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartService TDD Tests")
class CartServiceImplTest {

    @Mock private CartRepository cartRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private CartServiceImpl cartService;

    private UUID userId;
    private UUID productId;
    private User testUser;
    private Product testProduct;
    private Cart testCart;

    @BeforeEach
    void setUp() {
        userId    = UUID.randomUUID();
        productId = UUID.randomUUID();

        testUser = spy(User.builder().email("test@example.com").build());
        when(testUser.getId()).thenReturn(userId);

        testProduct = spy(Product.builder()
                .name("Test Product")
                .price(new BigDecimal("5000"))
                .stockQuantity(20)
                .status(ProductStatus.ACTIVE)
                .imageUrls(new ArrayList<>())
                .build());
        when(testProduct.getId()).thenReturn(productId);
        when(testProduct.getEffectivePrice()).thenReturn(new BigDecimal("5000"));

        testCart = Cart.builder()
                .user(testUser)
                .discountAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();
        testCart = spy(testCart);
        when(testCart.getId()).thenReturn(UUID.randomUUID());
    }

    // ─── GET CART ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getCart()")
    class GetCartTests {

        @Test
        @DisplayName("✅ Should return existing cart for user")
        void shouldReturnExistingCart() {
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));

            CartResponse response = cartService.getCart(userId);

            assertThat(response).isNotNull();
            assertThat(response.getItems()).isEmpty();
        }

        @Test
        @DisplayName("✅ Should create new cart when none exists")
        void shouldCreateCartWhenNoneExists() {
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(cartRepository.save(any(Cart.class))).thenReturn(testCart);

            CartResponse response = cartService.getCart(userId);

            assertThat(response).isNotNull();
            verify(cartRepository).save(any(Cart.class));
        }
    }

    // ─── ADD ITEM ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("addItem()")
    class AddItemTests {

        @Test
        @DisplayName("✅ Should add new item to cart")
        void shouldAddItemToCart() {
            CartItemRequest request = new CartItemRequest();
            request.setProductId(productId);
            request.setQuantity(2);

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));
            when(cartRepository.save(any())).thenReturn(testCart);

            CartResponse response = cartService.addItem(userId, request);

            assertThat(response).isNotNull();
            verify(cartRepository).save(any(Cart.class));
        }

        @Test
        @DisplayName("❌ Should throw when requested quantity exceeds stock")
        void shouldThrowWhenInsufficientStock() {
            CartItemRequest request = new CartItemRequest();
            request.setProductId(productId);
            request.setQuantity(100); // more than 20 available

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));

            assertThatThrownBy(() -> cartService.addItem(userId, request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Insufficient stock");
        }

        @Test
        @DisplayName("✅ Should increment quantity when item already in cart")
        void shouldIncrementExistingCartItem() {
            CartItemRequest request = new CartItemRequest();
            request.setProductId(productId);
            request.setQuantity(2);

            // Pre-populate cart with the item
            CartItem existing = CartItem.builder()
                    .product(testProduct)
                    .quantity(3)
                    .unitPrice(new BigDecimal("5000"))
                    .cart(testCart)
                    .build();
            testCart.getItems().add(existing);

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(productRepository.findByIdAndDeletedFalse(productId)).thenReturn(Optional.of(testProduct));
            when(cartRepository.save(any())).thenReturn(testCart);

            cartService.addItem(userId, request);

            assertThat(existing.getQuantity()).isEqualTo(5); // 3 + 2
        }

        @Test
        @DisplayName("❌ Should throw when product not found")
        void shouldThrowWhenProductNotFound() {
            CartItemRequest request = new CartItemRequest();
            request.setProductId(UUID.randomUUID());
            request.setQuantity(1);

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(productRepository.findByIdAndDeletedFalse(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartService.addItem(userId, request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ─── REMOVE ITEM ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("removeItem()")
    class RemoveItemTests {

        @Test
        @DisplayName("✅ Should remove item from cart")
        void shouldRemoveItem() {
            UUID itemId = UUID.randomUUID();
            CartItem item = spy(CartItem.builder()
                    .product(testProduct).quantity(1)
                    .unitPrice(BigDecimal.TEN).cart(testCart).build());
            when(item.getId()).thenReturn(itemId);
            testCart.getItems().add(item);

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(cartRepository.save(any())).thenReturn(testCart);

            cartService.removeItem(userId, itemId);

            assertThat(testCart.getItems()).isEmpty();
        }
    }

    // ─── APPLY COUPON ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("applyCoupon()")
    class ApplyCouponTests {

        @Test
        @DisplayName("✅ Should apply valid percentage coupon")
        void shouldApplyPercentageCoupon() {
            // Add item worth 10000 to cart
            CartItem item = CartItem.builder()
                    .product(testProduct).quantity(2)
                    .unitPrice(new BigDecimal("5000")).cart(testCart).build();
            testCart.getItems().add(item);

            Coupon coupon = Coupon.builder()
                    .code("SAVE10")
                    .discountPercentage(10.0)
                    .active(true)
                    .expiresAt(LocalDateTime.now().plusDays(30))
                    .build();

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(couponRepository.findByCodeAndActiveTrue("SAVE10")).thenReturn(Optional.of(coupon));
            when(cartRepository.save(any())).thenReturn(testCart);

            CartResponse response = cartService.applyCoupon(userId, "SAVE10");

            assertThat(testCart.getCouponCode()).isEqualTo("SAVE10");
            assertThat(testCart.getDiscountAmount()).isEqualByComparingTo(new BigDecimal("1000")); // 10% of 10000
        }

        @Test
        @DisplayName("❌ Should throw for invalid coupon code")
        void shouldThrowForInvalidCoupon() {
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(couponRepository.findByCodeAndActiveTrue("BADCODE")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartService.applyCoupon(userId, "BADCODE"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Invalid or expired coupon");
        }

        @Test
        @DisplayName("❌ Should throw when order below minimum amount")
        void shouldThrowWhenBelowMinOrder() {
            CartItem item = CartItem.builder()
                    .product(testProduct).quantity(1)
                    .unitPrice(new BigDecimal("500")).cart(testCart).build();
            testCart.getItems().add(item);

            Coupon coupon = Coupon.builder()
                    .code("SAVE20")
                    .discountPercentage(20.0)
                    .minOrderAmount(new BigDecimal("5000"))
                    .active(true)
                    .expiresAt(LocalDateTime.now().plusDays(10))
                    .build();

            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(couponRepository.findByCodeAndActiveTrue("SAVE20")).thenReturn(Optional.of(coupon));

            assertThatThrownBy(() -> cartService.applyCoupon(userId, "SAVE20"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Minimum order amount");
        }
    }
}
