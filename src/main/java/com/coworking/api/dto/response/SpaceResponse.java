package com.coworking.api.dto.response;

import com.coworking.api.domain.SpaceType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SpaceResponse(
        Long id,
        String name,
        SpaceType type,
        Integer capacity,
        String location,
        BigDecimal hourlyRate,
        boolean active,
        LocalDateTime createdAt
) {
}