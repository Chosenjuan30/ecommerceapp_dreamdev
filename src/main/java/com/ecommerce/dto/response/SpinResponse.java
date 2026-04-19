package com.ecommerce.dto.response;

import com.ecommerce.enums.SpinPrizeType;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpinResponse {
    private UUID id;
    private String prizeName;
    private SpinPrizeType prizeType;
    private Double prizeValue;
    private String couponCode;
    private boolean canSpinAgain;
    private LocalDateTime nextSpinAvailableAt;
    private String message;
}
