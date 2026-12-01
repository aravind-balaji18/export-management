package com.aarudh.export_management.service;

import com.aarudh.export_management.dto.PurchaseInvoiceResponse;
import com.aarudh.export_management.dto.PurchaseInvoiceTotalsResponse;
import com.aarudh.export_management.model.PurchaseInvoice;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.repository.PurchaseInvoiceRepository;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseInvoiceService {
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseInvoiceRepository purchaseInvoiceRepository;

    @Value("${file.storage.location}")
    private String storageLocation;

    public PurchaseInvoiceTotalsResponse getInvoices(UUID poId) {
        if (!purchaseOrderRepository.existsById(poId)) {
            throw new IllegalArgumentException("PO not found: " + poId);
        }
        List<PurchaseInvoice> invoices = purchaseInvoiceRepository.findByPurchaseOrderIdOrderByUploadedAtDesc(poId);
        List<PurchaseInvoiceResponse> invoiceResponses = invoices.stream().map(this::toResponse).toList();
        Map<String, BigDecimal> totals = invoices.stream().collect(Collectors.groupingBy(
                PurchaseInvoice::getCurrencyCode,
                Collectors.mapping(PurchaseInvoice::getAmount,
                        Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        return new PurchaseInvoiceTotalsResponse(invoiceResponses, totals);
    }

    public PurchaseInvoiceResponse addInvoice(UUID poId, BigDecimal amount, String currencyCode, MultipartFile file) {
        if (amount == null || amount.signum() < 0) {
            throw new IllegalArgumentException("Invoice amount must be zero or greater");
        }
        if (currencyCode == null || !currencyCode.trim().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter code");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Invoice file is required");
        }
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("PO not found: " + poId));
        ensureOpen(po);
        String originalName = file.getOriginalFilename();
        String extension = safeExtension(originalName);
        String storedFileName = UUID.randomUUID() + extension;
        Path directory = Paths.get(storageLocation, po.getPoNumber(), "invoices");
        try {
            Files.createDirectories(directory);
            Files.copy(file.getInputStream(), directory.resolve(storedFileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store purchase invoice", e);
        }
        PurchaseInvoice invoice = new PurchaseInvoice();
        invoice.setPurchaseOrder(po);
        invoice.setAmount(amount);
        invoice.setCurrencyCode(currencyCode.trim().toUpperCase(Locale.ROOT));
        invoice.setFileName(originalName == null || originalName.isBlank() ? storedFileName : originalName);
        invoice.setFilePath(Paths.get(po.getPoNumber(), "invoices", storedFileName).toString());
        return toResponse(purchaseInvoiceRepository.save(invoice));
    }

    public void deleteInvoice(UUID invoiceId) {
        PurchaseInvoice invoice = purchaseInvoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase invoice not found: " + invoiceId));
        ensureOpen(invoice.getPurchaseOrder());
        try {
            Files.deleteIfExists(Paths.get(storageLocation, invoice.getFilePath()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to remove purchase invoice file", e);
        }
        purchaseInvoiceRepository.delete(invoice);
    }

    public org.springframework.core.io.Resource getInvoiceFile(UUID invoiceId) {
        PurchaseInvoice invoice = purchaseInvoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase invoice not found: " + invoiceId));
        Path path = Paths.get(storageLocation, invoice.getFilePath());
        org.springframework.core.io.FileSystemResource resource = new org.springframework.core.io.FileSystemResource(path);
        if (!resource.exists() || !resource.isReadable()) {
            throw new IllegalArgumentException("Purchase invoice file not found: " + invoiceId);
        }
        return resource;
    }

    private PurchaseInvoiceResponse toResponse(PurchaseInvoice invoice) {
        return new PurchaseInvoiceResponse(invoice.getId(), invoice.getAmount(),
                invoice.getCurrencyCode(), invoice.getFileName(), invoice.getUploadedAt());
    }

    private String safeExtension(String originalName) {
        if (originalName == null) {
            return "";
        }
        String baseName = originalName.substring(Math.max(originalName.lastIndexOf('/'), originalName.lastIndexOf('\\')) + 1);
        int dot = baseName.lastIndexOf('.');
        return dot >= 0 ? baseName.substring(dot) : "";
    }

    private void ensureOpen(PurchaseOrder purchaseOrder) {
        if (purchaseOrder.getClosedAt() != null) {
            throw new IllegalStateException("Purchase invoices on a closed purchase order cannot be changed");
        }
    }
}
