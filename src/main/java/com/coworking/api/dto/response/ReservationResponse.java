package com.coworking.api.dto.response;

import com.coworking.api.domain.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long spaceId,
        String spaceName,
        Long userId,
        String username,
        LocalDateTime startTime,
        LocalDateTime endTime,
        ReservationStatus status,
        BigDecimal totalCost,
        LocalDateTime createdAt
) {
}