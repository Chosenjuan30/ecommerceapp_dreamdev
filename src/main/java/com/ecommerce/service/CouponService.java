package com.ecommerce.service;

import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CouponService {

    private final CouponRepository couponRepository;

    // ── CREATE ────────────────────────────────────────────────────────────

    @Transactional
    public Coupon createCoupon(CreateCouponRequest req) {
        if (couponRepository.findByCodeAndActiveTrue(req.code()).isPresent()) {
            throw new ConflictException("Coupon code '" + req.code() + "' already exists");
        }
        if (req.discountPercentage() == null && req.discountAmount() == null) {
            throw new BadRequestException("Either discountPercentage or discountAmount must be set");
        }

        Coupon coupon = Coupon.builder()
                .code(req.code().toUpperCase().trim())
                .discountPercentage(req.discountPercentage())
                .discountAmount(req.discountAmount())
                .minOrderAmount(req.minOrderAmount())
                .maxUses(req.maxUses())
                .usedCount(0)
                .expiresAt(req.expiresAt())
                .active(true)
                .singleUse(Boolean.TRUE.equals(req.singleUse()))
                .build();

        coupon = couponRepository.save(coupon);
        log.info("Coupon created: {}", req.code());
        return coupon;
    }

    // ── READ ──────────────────────────────────────────────────────────────

    public Coupon getCouponById(UUID id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id.toString()));
    }

    public Coupon getCouponByCode(String code) {
        return couponRepository.findByCodeAndActiveTrue(code.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found or inactive: " + code));
    }

    public PageResponse<Coupon> getAllCoupons(Pageable pageable) {
        Page<Coupon> page = couponRepository.findAll(pageable);
        return PageResponse.from(page);
    }

    // ── UPDATE ────────────────────────────────────────────────────────────

    @Transactional
    public Coupon updateCoupon(UUID id, UpdateCouponRequest req) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id.toString()));

        if (req.discountPercentage() != null) coupon.setDiscountPercentage(req.discountPercentage());
        if (req.discountAmount()     != null) coupon.setDiscountAmount(req.discountAmount());
        if (req.minOrderAmount()     != null) coupon.setMinOrderAmount(req.minOrderAmount());
        if (req.maxUses()            != null) coupon.setMaxUses(req.maxUses());
        if (req.expiresAt()          != null) coupon.setExpiresAt(req.expiresAt());
        if (req.active()             != null) coupon.setActive(req.active());

        coupon = couponRepository.save(coupon);
        log.info("Coupon {} updated", id);
        return coupon;
    }

    // ── DELETE ────────────────────────────────────────────────────────────

    @Transactional
    public void deleteCoupon(UUID id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id.toString()));
        coupon.setActive(false);
        coupon.setDeleted(true);
        couponRepository.save(coupon);
        log.info("Coupon {} deactivated", id);
    }

    // ── Records ───────────────────────────────────────────────────────────

    public record CreateCouponRequest(
            String code,
            Double discountPercentage,
            BigDecimal discountAmount,
            BigDecimal minOrderAmount,
            Integer maxUses,
            LocalDateTime expiresAt,
            Boolean singleUse
    ) {}

    public record UpdateCouponRequest(
            Double discountPercentage,
            BigDecimal discountAmount,
            BigDecimal minOrderAmount,
            Integer maxUses,
            LocalDateTime expiresAt,
            Boolean active
    ) {}
}
