package com.aarudh.export_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import com.aarudh.export_management.model.enums.OrderType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePurchaseOrderRequest(

        @NotBlank
        String poNumber,

        @NotNull
        LocalDate deliveryDate,

        OrderType orderType,

        @DecimalMin("0.0") BigDecimal allocatedPurchaseAmount
) {
}
