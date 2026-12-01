package com.aarudh.export_management.repository;

import com.aarudh.export_management.model.PurchaseInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseInvoiceRepository extends JpaRepository<PurchaseInvoice, UUID> {
    List<PurchaseInvoice> findByPurchaseOrderIdOrderByUploadedAtDesc(UUID purchaseOrderId);
}
