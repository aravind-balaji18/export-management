package com.aarudh.export_management.repository;

import com.aarudh.export_management.model.MaterialItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MaterialItemRepository extends JpaRepository<MaterialItem, UUID> {
    List<MaterialItem> findByPurchaseOrderIdOrderByCreatedAtDesc(UUID purchaseOrderId);
}
