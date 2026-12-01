package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.ProductionStage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ProductionLogResponse(
        UUID id,
        ProductionStage stage,
        LocalDate entryDate,
        String activity,
        BigDecimal quantity,
        String status,
        String notes
) {
}
