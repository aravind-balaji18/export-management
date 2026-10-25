package com.aarudh.export_management.service;

import com.aarudh.export_management.dto.CreatePurchaseOrderRequest;
import com.aarudh.export_management.dto.DocumentResponse;
import com.aarudh.export_management.dto.PurchaseOrderResponse;
import com.aarudh.export_management.dto.UpdatePurchaseOrderRequest;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.PurchaseOrderStatus;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PurchaseOrderService {
    private final PurchaseOrderRepository purchaseOrderRepository;

    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    public List<PurchaseOrderResponse> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll()
                .stream()
                .map(purchaseOrder -> new PurchaseOrderResponse(
                        purchaseOrder.getId(),
                        purchaseOrder.getPoNumber(),
                        purchaseOrder.getDeliveryDate(),
                        purchaseOrder.getStatus(),
                        purchaseOrder.getDocuments()
                                .stream()
                                .map(document -> new DocumentResponse(
                                        document.getId(),
                                        document.getDocumentType(),
                                        document.getFileName(),
                                        document.getStatus(),
                                        document.getPendingReason()
                                ))
                                .toList()
                ))
                .toList();
    }

    public PurchaseOrder createPurchaseOrder( CreatePurchaseOrderRequest request) {

        if (purchaseOrderRepository.existsByPoNumber(request.poNumber())) {
            throw new IllegalArgumentException(
                    "Purchase order already exists: " + request.poNumber()
            );
        }

        PurchaseOrder purchaseOrder = new PurchaseOrder();

        purchaseOrder.setPoNumber(request.poNumber());
        purchaseOrder.setDeliveryDate(request.deliveryDate());
        purchaseOrder.setStatus(PurchaseOrderStatus.INITIATED);

        return purchaseOrderRepository.save(purchaseOrder);
    }

    public PurchaseOrder updatePurchaseOrder(UUID poId, UpdatePurchaseOrderRequest request) {

        PurchaseOrder purchaseOrder = purchaseOrderRepository
                .findById(poId)
                .orElseThrow(() ->
                        new IllegalArgumentException("PO not found: " + poId));
        purchaseOrder.setPoNumber(request.poNumber());
        purchaseOrder.setDeliveryDate(request.deliveryDate());
        purchaseOrder.setStatus(request.status());
        return purchaseOrderRepository.save(purchaseOrder);
    }
}
