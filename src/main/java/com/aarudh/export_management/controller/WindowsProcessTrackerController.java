package com.aarudh.export_management.controller;

import com.aarudh.export_management.dto.CreatePurchaseOrderRequest;
import com.aarudh.export_management.dto.PurchaseOrderResponse;
import com.aarudh.export_management.dto.UpdatePurchaseOrderRequest;
import com.aarudh.export_management.model.PoDocument;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.PendingReason;
import com.aarudh.export_management.model.enums.PoDocumentType;
import com.aarudh.export_management.service.PoDocumentService;
import com.aarudh.export_management.service.PurchaseOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RequestMapping("/windows/po")
@RestController
@RequiredArgsConstructor
public class WindowsProcessTrackerController {

    private final PurchaseOrderService purchaseOrderService;
    private final PoDocumentService poDocumentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrder createPurchaseOrder(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        return purchaseOrderService.createPurchaseOrder(request);
    }

    @PutMapping("/{poId}")
    public PurchaseOrder updatePurchaseOrder(@PathVariable UUID poId,
            @Valid @RequestBody UpdatePurchaseOrderRequest request) {
        return purchaseOrderService.updatePurchaseOrder(poId, request);
    }

    @PostMapping("/{poId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public PoDocument uploadDocument(@PathVariable UUID poId, @RequestParam PoDocumentType documentType,
            @RequestParam(required = false) MultipartFile file, @RequestParam(required = false) PendingReason pendingReason) {
        return poDocumentService.uploadDocument(poId, documentType, file, pendingReason);
    }

    @GetMapping("/{poId}/documents/{documentType}")
    public ResponseEntity<Resource> getDocument(@PathVariable UUID poId, @PathVariable PoDocumentType documentType) {
        Resource resource = poDocumentService.getDocument(poId, documentType);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(resource);
    }

    @GetMapping("/documents/{documentId}")
    public ResponseEntity<Resource> getDocument(@PathVariable UUID documentId) {
        Resource resource = poDocumentService.getDocument(documentId);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(resource);
    }

    @GetMapping
    public List<PurchaseOrderResponse> getAllPurchaseOrders() {
        return purchaseOrderService.getAllPurchaseOrders();
    }

    @DeleteMapping("/{poId}/documents/{documentType}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDocument(
            @PathVariable UUID poId,
            @PathVariable PoDocumentType documentType) {
        poDocumentService.removeDocument(poId, documentType);
    }

    @DeleteMapping("/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDocument(@PathVariable UUID documentId) {
        poDocumentService.removeDocument(documentId);
    }

}
