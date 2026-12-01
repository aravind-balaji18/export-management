package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.PurchaseOrderStatus;
import com.aarudh.export_management.model.enums.OrderType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse (
    UUID id,
    String poNumber,
    LocalDate deliveryDate,
    PurchaseOrderStatus status,
    List<DocumentResponse> documents,
    OrderType orderType,
    BigDecimal allocatedPurchaseAmount,
    LocalDateTime dispatchedAt,
    LocalDateTime closedAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) { }