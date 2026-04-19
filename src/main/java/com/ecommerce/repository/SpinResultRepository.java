package com.ecommerce.repository;
import com.ecommerce.entity.SpinResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpinResultRepository extends JpaRepository<SpinResult, UUID> {
    List<SpinResult> findByUserIdAndUsedFalse(UUID userId);
    Optional<SpinResult> findByCouponCode(String couponCode);
}
