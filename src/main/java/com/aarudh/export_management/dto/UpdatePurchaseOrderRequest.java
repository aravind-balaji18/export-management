package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.PurchaseOrderStatus;

import java.time.LocalDate;

public record UpdatePurchaseOrderRequest(
        String poNumber,
        LocalDate deliveryDate,
        PurchaseOrderStatus status
) {
}
