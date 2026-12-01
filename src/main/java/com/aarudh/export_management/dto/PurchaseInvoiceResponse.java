package com.aarudh.export_management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PurchaseInvoiceResponse(
        UUID id,
        BigDecimal amount,
        String currencyCode,
        String fileName,
        LocalDateTime uploadedAt
) {
}
