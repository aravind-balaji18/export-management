package com.aarudh.export_management.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PurchaseInvoiceTotalsResponse(
        List<PurchaseInvoiceResponse> invoices,
        Map<String, BigDecimal> totalsByCurrency
) {
}
