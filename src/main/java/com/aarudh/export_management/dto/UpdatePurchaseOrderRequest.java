package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.PurchaseOrderStatus;
import com.aarudh.export_management.model.enums.OrderType;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdatePurchaseOrderRequest(
        String poNumber,
        LocalDate deliveryDate,
        PurchaseOrderStatus status,
        OrderType orderType,
        @DecimalMin("0.0") BigDecimal allocatedPurchaseAmount
) {
}
