package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.MaterialStatus;
import com.aarudh.export_management.model.enums.MaterialType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record MaterialRequest(
        @NotNull MaterialType type,
        String artwork,
        String customerArtwork,
        String size,
        String quality,
        @DecimalMin("0.0") BigDecimal orderQuantity,
        String material,
        String shippingMark,
        String cartonColour,
        @NotNull MaterialStatus status
) {
}
