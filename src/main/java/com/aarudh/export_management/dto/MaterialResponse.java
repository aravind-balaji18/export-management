package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.MaterialStatus;
import com.aarudh.export_management.model.enums.MaterialType;

import java.math.BigDecimal;
import java.util.UUID;

public record MaterialResponse(
        UUID id,
        MaterialType type,
        String artwork,
        String customerArtwork,
        String artworkFileName,
        String customerArtworkFileName,
        String ourArtworkFileName,
        String size,
        String quality,
        BigDecimal orderQuantity,
        String material,
        String shippingMark,
        String cartonColour,
        MaterialStatus status
) {
}
