package com.ecommerce.service;

import com.ecommerce.dto.request.VendorRegisterRequest;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.dto.response.VendorResponse;
import com.ecommerce.enums.VendorStatus;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface VendorService {
    VendorResponse registerVendor(UUID userId, VendorRegisterRequest request);
    VendorResponse getVendorProfile(UUID userId);
    VendorResponse getVendorById(UUID vendorId);
    VendorResponse updateVendorProfile(UUID userId, VendorRegisterRequest request);
    PageResponse<VendorResponse> getAllVendors(VendorStatus status, Pageable pageable);
    VendorResponse approveVendor(UUID vendorId, String approvedBy);
    VendorResponse rejectVendor(UUID vendorId, String reason, String rejectedBy);
    VendorResponse suspendVendor(UUID vendorId, String reason);
}
