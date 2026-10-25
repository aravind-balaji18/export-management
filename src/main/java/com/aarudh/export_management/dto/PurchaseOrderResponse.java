package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.PurchaseOrderStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse (
    UUID id,
    String poNumber,
    LocalDate deliveryDate,
    PurchaseOrderStatus status,
    List<DocumentResponse> documents
) { }