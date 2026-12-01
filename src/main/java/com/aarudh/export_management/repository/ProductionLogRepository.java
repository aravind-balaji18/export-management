package com.aarudh.export_management.repository;

import com.aarudh.export_management.model.ProductionLog;
import com.aarudh.export_management.model.enums.ProductionStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProductionLogRepository extends JpaRepository<ProductionLog, UUID> {
    List<ProductionLog> findByPurchaseOrderIdAndStageOrderByEntryDateDesc(UUID purchaseOrderId, ProductionStage stage);
}
