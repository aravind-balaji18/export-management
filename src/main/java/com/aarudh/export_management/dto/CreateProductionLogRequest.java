package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.ProductionStage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateProductionLogRequest(
        @NotNull ProductionStage stage,
        LocalDate entryDate,
        @NotBlank String activity,
        @DecimalMin("0.0") BigDecimal quantity,
        String status,
        String notes
) {
}
