package com.ecommerce.entity;

import com.ecommerce.enums.SpinPrizeType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "spin_results")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SpinResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "prize_name", nullable = false, length = 100)
    private String prizeName;

    @Enumerated(EnumType.STRING)
    @Column(name = "prize_type", nullable = false)
    private SpinPrizeType prizeType;

    @Column(name = "prize_value")
    private Double prizeValue;

    @Column(name = "coupon_code", length = 50)
    private String couponCode;

    @Column(name = "is_used")
    private boolean used = false;
}
