package com.aarudh.export_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreatePurchaseOrderRequest(

        @NotBlank
        String poNumber,

        @NotNull
        LocalDate deliveryDate
) {
}
