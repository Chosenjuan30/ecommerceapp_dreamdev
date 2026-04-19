package com.ecommerce.controller;

import com.ecommerce.dto.request.AddressRequest;
import com.ecommerce.dto.response.AddressResponse;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.entity.Address;
import com.ecommerce.entity.User;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@Tag(name = "Addresses", description = "DreamDev: Address create, read, update, delete")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {

    private final UserRepository userRepository;

    @GetMapping
    @Operation(summary = "Get all addresses for current user")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> getAddresses(
            @AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal.getId());
        List<AddressResponse> list = user.getAddresses().stream()
                .filter(a -> !a.isDeleted())
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @PostMapping
    @Operation(summary = "Add a new address")
    @Transactional
    public ResponseEntity<ApiResponse<AddressResponse>> addAddress(
            @Valid @RequestBody AddressRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal.getId());

        if (request.isDefaultAddress()) {
            user.getAddresses().forEach(a -> a.setDefaultAddress(false));
        }

        Address address = Address.builder()
                .user(user)
                .streetAddress(request.getStreetAddress())
                .city(request.getCity())
                .state(request.getState())
                .postalCode(request.getPostalCode())
                .country(request.getCountry())
                .defaultAddress(request.isDefaultAddress())
                .label(request.getLabel())
                .build();

        user.getAddresses().add(address);
        userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(mapToResponse(address), "Address added successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an address")
    @Transactional
    public ResponseEntity<ApiResponse<AddressResponse>> updateAddress(
            @PathVariable UUID id,
            @Valid @RequestBody AddressRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal.getId());
        Address address = user.getAddresses().stream()
                .filter(a -> a.getId().equals(id) && !a.isDeleted())
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Address", id.toString()));

        if (request.isDefaultAddress()) {
            user.getAddresses().forEach(a -> a.setDefaultAddress(false));
        }

        address.setStreetAddress(request.getStreetAddress());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
        address.setDefaultAddress(request.isDefaultAddress());
        address.setLabel(request.getLabel());

        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success(mapToResponse(address), "Address updated"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an address")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal.getId());
        Address address = user.getAddresses().stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Address", id.toString()));
        address.setDeleted(true);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success(null, "Address deleted"));
    }

    private User getUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));
    }

    private AddressResponse mapToResponse(Address a) {
        return AddressResponse.builder()
                .id(a.getId())
                .streetAddress(a.getStreetAddress())
                .city(a.getCity())
                .state(a.getState())
                .postalCode(a.getPostalCode())
                .country(a.getCountry())
                .defaultAddress(a.isDefaultAddress())
                .label(a.getLabel())
                .build();
    }
}
