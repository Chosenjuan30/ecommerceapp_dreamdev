package com.ecommerce.repository;
import com.ecommerce.entity.Order;
import com.ecommerce.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    Page<Order> findByUserIdAndDeletedFalse(UUID userId, Pageable pageable);
    Page<Order> findByStatusAndDeletedFalse(OrderStatus status, Pageable pageable);
    Optional<Order> findByOrderNumberAndDeletedFalse(String orderNumber);
    Optional<Order> findByIdAndUserIdAndDeletedFalse(UUID id, UUID userId);
    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.status = 'DELIVERED'")
    Double getTotalRevenue();
}
