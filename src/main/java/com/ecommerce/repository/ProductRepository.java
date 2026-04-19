package com.ecommerce.repository;
import com.ecommerce.entity.Product;
import com.ecommerce.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {
    Page<Product> findByStatusAndDeletedFalse(ProductStatus status, Pageable pageable);
    Page<Product> findByVendorIdAndDeletedFalse(UUID vendorId, Pageable pageable);
    Page<Product> findByCategoryIdAndStatusAndDeletedFalse(UUID categoryId, ProductStatus status, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.deleted = false AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Product> searchProducts(@Param("query") String query, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.deleted = false AND (:categoryId IS NULL OR p.category.id = :categoryId) AND (:minPrice IS NULL OR p.price >= :minPrice) AND (:maxPrice IS NULL OR p.price <= :maxPrice) AND (:brand IS NULL OR LOWER(p.brand) = LOWER(:brand))")
    Page<Product> filterProducts(@Param("categoryId") UUID categoryId, @Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice, @Param("brand") String brand, Pageable pageable);
    Optional<Product> findByIdAndDeletedFalse(UUID id);
}
