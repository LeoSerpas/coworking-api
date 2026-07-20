package com.coworking.api.dto.response;

import java.math.BigDecimal;

public record OccupancyReportEntry(
        Long spaceId,
        String spaceName,
        BigDecimal reservedHours,
        BigDecimal availableHours,
        BigDecimal occupancyPercentage
) {
}