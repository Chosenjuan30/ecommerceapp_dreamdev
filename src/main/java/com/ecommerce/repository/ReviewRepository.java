package com.ecommerce.repository;
import com.ecommerce.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByProductIdAndDeletedFalse(UUID productId, Pageable pageable);
    boolean existsByProductIdAndUserId(UUID productId, UUID userId);
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId AND r.deleted = false")
    Double getAverageRatingForProduct(UUID productId);
}
