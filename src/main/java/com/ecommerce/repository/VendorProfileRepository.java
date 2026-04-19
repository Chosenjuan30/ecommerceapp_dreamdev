package com.ecommerce.repository;
import com.ecommerce.entity.VendorProfile;
import com.ecommerce.enums.VendorStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VendorProfileRepository extends JpaRepository<VendorProfile, UUID> {
    Optional<VendorProfile> findByUserId(UUID userId);
    Page<VendorProfile> findByStatus(VendorStatus status, Pageable pageable);
    boolean existsByCacNumber(String cacNumber);
}
