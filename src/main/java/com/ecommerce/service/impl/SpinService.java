package com.ecommerce.service.impl;

import com.ecommerce.dto.response.SpinResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.entity.SpinResult;
import com.ecommerce.entity.User;
import com.ecommerce.enums.NotificationType;
import com.ecommerce.enums.SpinPrizeType;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CouponRepository;
import com.ecommerce.repository.SpinResultRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SpinService {

    private final UserRepository userRepository;
    private final SpinResultRepository spinResultRepository;
    private final CouponRepository couponRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Value("${spin.cooldown-hours:24}")
    private int cooldownHours;

    // Prize configuration (probability must sum to 1.0)
    private static final List<Map<String, Object>> PRIZES = List.of(
            Map.of("name", "10% Discount",   "type", SpinPrizeType.DISCOUNT,      "value", 10.0,  "probability", 0.30),
            Map.of("name", "Free Shipping",  "type", SpinPrizeType.FREE_SHIPPING,  "value", 0.0,   "probability", 0.25),
            Map.of("name", "₦500 Cashback",  "type", SpinPrizeType.CASHBACK,       "value", 500.0, "probability", 0.20),
            Map.of("name", "20% Discount",   "type", SpinPrizeType.DISCOUNT,       "value", 20.0,  "probability", 0.15),
            Map.of("name", "₦1000 Cashback", "type", SpinPrizeType.CASHBACK,       "value", 1000.0,"probability", 0.08),
            Map.of("name", "Try Again!",     "type", SpinPrizeType.TRY_AGAIN,      "value", 0.0,   "probability", 0.02)
    );

    @Transactional
    public SpinResponse spin(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        // Enforce 24-hour cooldown
        if (user.getLastSpinAt() != null) {
            LocalDateTime nextSpinTime = user.getLastSpinAt().plusHours(cooldownHours);
            if (LocalDateTime.now().isBefore(nextSpinTime)) {
                return SpinResponse.builder()
                        .canSpinAgain(false)
                        .nextSpinAvailableAt(nextSpinTime)
                        .message("You can spin again at " + nextSpinTime)
                        .build();
            }
        }

        // Pick a prize using weighted random
        Map<String, Object> prize = pickPrize();
        String prizeName    = (String) prize.get("name");
        SpinPrizeType type  = (SpinPrizeType) prize.get("type");
        Double value        = (Double) prize.get("value");

        // Generate coupon code for applicable prizes
        String couponCode = null;
        if (type != SpinPrizeType.TRY_AGAIN) {
            couponCode = generateCouponCode(user, type, value);
            createCouponInDB(couponCode, type, value);
        }

        // Reward cashback directly to wallet
        if (type == SpinPrizeType.CASHBACK) {
            user.setWalletBalance(user.getWalletBalance() + value);
        }

        // Update last spin time
        user.setLastSpinAt(LocalDateTime.now());
        userRepository.save(user);

        // Save spin result
        SpinResult spinResult = SpinResult.builder()
                .user(user)
                .prizeName(prizeName)
                .prizeType(type)
                .prizeValue(value)
                .couponCode(couponCode)
                .used(false)
                .build();
        spinResultRepository.save(spinResult);

        // Notify user
        notificationService.sendNotification(user,
                "🎰 You won: " + prizeName + "!",
                "Congratulations! You spun the wheel and won " + prizeName + "." +
                (couponCode != null ? " Use code: " + couponCode : ""),
                NotificationType.SPIN_WIN, spinResult.getId().toString());

        emailService.sendSpinWinEmail(user.getEmail(), user.getFirstName(), prizeName, couponCode);

        log.info("User {} spun the wheel and won: {}", userId, prizeName);

        return SpinResponse.builder()
                .id(spinResult.getId())
                .prizeName(prizeName)
                .prizeType(type)
                .prizeValue(value)
                .couponCode(couponCode)
                .canSpinAgain(false)
                .nextSpinAvailableAt(LocalDateTime.now().plusHours(cooldownHours))
                .message("Congratulations! You won: " + prizeName)
                .build();
    }

    public SpinResponse getSpinStatus(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        if (user.getLastSpinAt() == null) {
            return SpinResponse.builder()
                    .canSpinAgain(true)
                    .message("You can spin now!")
                    .build();
        }

        LocalDateTime nextSpinTime = user.getLastSpinAt().plusHours(cooldownHours);
        boolean canSpin = LocalDateTime.now().isAfter(nextSpinTime);

        return SpinResponse.builder()
                .canSpinAgain(canSpin)
                .nextSpinAvailableAt(canSpin ? null : nextSpinTime)
                .message(canSpin ? "You can spin now!" : "Next spin available at " + nextSpinTime)
                .build();
    }

    private Map<String, Object> pickPrize() {
        double random = new Random().nextDouble();
        double cumulative = 0.0;
        for (Map<String, Object> prize : PRIZES) {
            cumulative += (Double) prize.get("probability");
            if (random <= cumulative) return prize;
        }
        return PRIZES.get(0); // fallback
    }

    private String generateCouponCode(User user, SpinPrizeType type, Double value) {
        String prefix = switch (type) {
            case DISCOUNT     -> "DISC";
            case FREE_SHIPPING-> "SHIP";
            case CASHBACK     -> "CASH";
            default           -> "WIN";
        };
        return prefix + "-" + user.getId().toString().substring(0, 4).toUpperCase()
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private void createCouponInDB(String code, SpinPrizeType type, Double value) {
        Coupon.CouponBuilder builder = Coupon.builder()
                .code(code)
                .maxUses(1)
                .usedCount(0)
                .singleUse(true)
                .active(true)
                .expiresAt(LocalDateTime.now().plusDays(30));

        switch (type) {
            case DISCOUNT     -> builder.discountPercentage(value);
            case FREE_SHIPPING-> builder.discountAmount(BigDecimal.valueOf(500))
                                        .minOrderAmount(BigDecimal.ONE);
            case CASHBACK     -> builder.discountAmount(BigDecimal.valueOf(value));
            default           -> {}
        }

        couponRepository.save(builder.build());
    }
}
