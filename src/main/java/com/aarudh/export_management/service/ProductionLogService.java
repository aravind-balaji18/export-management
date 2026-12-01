package com.aarudh.export_management.service;

import com.aarudh.export_management.dto.CreateProductionLogRequest;
import com.aarudh.export_management.dto.ProductionLogResponse;
import com.aarudh.export_management.model.ProductionLog;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.ProductionStage;
import com.aarudh.export_management.repository.ProductionLogRepository;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductionLogService {
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ProductionLogRepository productionLogRepository;

    public List<ProductionLogResponse> getLogs(UUID poId, ProductionStage stage) {
        if (!purchaseOrderRepository.existsById(poId)) {
            throw new IllegalArgumentException("PO not found: " + poId);
        }
        return productionLogRepository.findByPurchaseOrderIdAndStageOrderByEntryDateDesc(poId, stage)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductionLogResponse addLog(UUID poId, CreateProductionLogRequest request) {
        if (request.quantity() != null && request.quantity().signum() < 0) {
            throw new IllegalArgumentException("Production quantity must be zero or greater");
        }
        PurchaseOrder purchaseOrder = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("PO not found: " + poId));
        ensureOpen(purchaseOrder);
        ProductionLog log = new ProductionLog();
        log.setPurchaseOrder(purchaseOrder);
        log.setStage(request.stage());
        log.setEntryDate(request.entryDate() != null ? request.entryDate() : LocalDate.now());
        log.setActivity(request.activity());
        log.setQuantity(request.quantity());
        log.setStatus(request.status());
        log.setNotes(request.notes());
        return toResponse(productionLogRepository.save(log));
    }

    public void deleteLog(UUID logId) {
        if (!productionLogRepository.existsById(logId)) {
            throw new IllegalArgumentException("Production log not found: " + logId);
        }
        ProductionLog log = productionLogRepository.findById(logId).orElseThrow();
        ensureOpen(log.getPurchaseOrder());
        productionLogRepository.deleteById(logId);
    }

    private void ensureOpen(PurchaseOrder purchaseOrder) {
        if (purchaseOrder.getClosedAt() != null) {
            throw new IllegalStateException("Production logs on a closed purchase order cannot be changed");
        }
    }

    private ProductionLogResponse toResponse(ProductionLog log) {
        return new ProductionLogResponse(log.getId(), log.getStage(), log.getEntryDate(),
                log.getActivity(), log.getQuantity(), log.getStatus(), log.getNotes());
    }
}
