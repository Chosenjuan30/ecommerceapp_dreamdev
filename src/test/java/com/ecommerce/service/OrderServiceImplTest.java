package com.ecommerce.service;

import com.ecommerce.dto.request.CheckoutRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.*;
import com.ecommerce.entity.Order;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.enums.ProductStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.repository.*;
import com.ecommerce.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService TDD Tests")
class OrderServiceImplTest {

    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private CartRepository cartRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CartService cartService;
    @Mock private EmailService emailService;
    @Mock private NotificationService notificationService;

    @InjectMocks private OrderServiceImpl orderService;

    private UUID userId;
    private UUID addressId;
    private User testUser;
    private Cart testCart;
    private Product testProduct;
    private Address shippingAddress;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        addressId = UUID.randomUUID();

        shippingAddress = Address.builder()
                .streetAddress("12 Lagos Street")
                .city("Lagos")
                .state("Lagos")
                .country("Nigeria")
                .build();

        testUser = User.builder()
                .email("customer@example.com")
                .firstName("Jane")
                .lastName("Smith")
                .addresses(List.of(shippingAddress))
                .build();

        testProduct = Product.builder()
                .name("Laptop")
                .price(new BigDecimal("250000"))
                .stockQuantity(10)
                .status(ProductStatus.ACTIVE)
                .build();

        CartItem cartItem = CartItem.builder()
                .product(testProduct)
                .quantity(1)
                .unitPrice(new BigDecimal("250000"))
                .build();

        testCart = Cart.builder()
                .user(testUser)
                .items(new ArrayList<>(List.of(cartItem)))
                .discountAmount(BigDecimal.ZERO)
                .build();
    }

    @Nested
    class CheckoutTests {

        @Test
        void shouldCreateOrder() {
            CheckoutRequest request = new CheckoutRequest();
            request.setShippingAddressId(addressId);

            Order savedOrder = Order.builder()
                    .orderNumber("ECO-123456")
                    .status(OrderStatus.PENDING)
                    .totalAmount(new BigDecimal("250000"))
                    .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));
            when(orderRepository.save(any())).thenReturn(savedOrder);

            OrderResponse response = orderService.checkout(userId, request);

            assertThat(response).isNotNull();
            assertThat(response.getOrderNumber()).isEqualTo("ECO-123456");

            verify(cartService).clearCart(userId);
        }

        @Test
        void shouldThrowWhenCartEmpty() {
            testCart.getItems().clear();

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));

            assertThatThrownBy(() -> orderService.checkout(userId, new CheckoutRequest()))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        void shouldThrowWhenOutOfStock() {
            testProduct.setStockQuantity(0);

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(testCart));

            assertThatThrownBy(() -> orderService.checkout(userId, new CheckoutRequest()))
                    .isInstanceOf(BadRequestException.class);
        }
    }

    @Nested
    class CancelOrderTests {

        @Test
        void shouldCancelPendingOrder() {
            UUID orderId = UUID.randomUUID();

            Order order = Order.builder()
                    .status(OrderStatus.PENDING)
                    .items(new ArrayList<>())
                    .build();

            when(orderRepository.findByIdAndUserIdAndDeletedFalse(orderId, userId))
                    .thenReturn(Optional.of(order));

            orderService.cancelOrder(orderId, userId, "Changed mind");

            assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
            verify(orderRepository).save(order);
        }

        @Test
        void shouldThrowWhenCancellingDeliveredOrder() {
            UUID orderId = UUID.randomUUID();

            Order order = Order.builder()
                    .status(OrderStatus.DELIVERED)
                    .items(new ArrayList<>())
                    .build();

            when(orderRepository.findByIdAndUserIdAndDeletedFalse(orderId, userId))
                    .thenReturn(Optional.of(order));

            assertThatThrownBy(() ->
                    orderService.cancelOrder(orderId, userId, "Too late"))
                    .isInstanceOf(BadRequestException.class);
        }
    }
}