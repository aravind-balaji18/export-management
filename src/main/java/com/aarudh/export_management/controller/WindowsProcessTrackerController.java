package com.aarudh.export_management.controller;

import com.aarudh.export_management.dto.CreatePurchaseOrderRequest;
import com.aarudh.export_management.dto.CreateProductionLogRequest;
import com.aarudh.export_management.dto.DocumentResponse;
import com.aarudh.export_management.dto.MaterialRequest;
import com.aarudh.export_management.dto.MaterialResponse;
import com.aarudh.export_management.dto.ProductionLogResponse;
import com.aarudh.export_management.dto.PurchaseInvoiceResponse;
import com.aarudh.export_management.dto.PurchaseInvoiceTotalsResponse;
import com.aarudh.export_management.dto.PurchaseOrderResponse;
import com.aarudh.export_management.dto.UpdatePurchaseOrderRequest;
import com.aarudh.export_management.model.PoDocument;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.PendingReason;
import com.aarudh.export_management.model.enums.PoDocumentType;
import com.aarudh.export_management.model.enums.ProductionStage;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.service.MaterialItemService;
import com.aarudh.export_management.service.ProductionLogService;
import com.aarudh.export_management.service.PurchaseInvoiceService;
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
import java.math.BigDecimal;

@RequestMapping("/windows/po")
@RestController
@RequiredArgsConstructor
public class WindowsProcessTrackerController {

    private final PurchaseOrderService purchaseOrderService;
    private final PoDocumentService poDocumentService;
    private final ProductionLogService productionLogService;
    private final MaterialItemService materialItemService;
    private final PurchaseInvoiceService purchaseInvoiceService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse createPurchaseOrder(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        return purchaseOrderService.createPurchaseOrder(request);
    }

    @PutMapping("/{poId}")
    public PurchaseOrderResponse updatePurchaseOrder(@PathVariable UUID poId,
            @Valid @RequestBody UpdatePurchaseOrderRequest request) {
        return purchaseOrderService.updatePurchaseOrder(poId, request);
    }

    @PostMapping("/{poId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse uploadDocument(@PathVariable UUID poId, @RequestParam PoDocumentType documentType,
            @RequestParam(required = false) MultipartFile file, @RequestParam(required = false) PendingReason pendingReason) {
        PoDocument document = poDocumentService.uploadDocument(poId, documentType, file, pendingReason);
        return new DocumentResponse(document.getId(), document.getDocumentType(), document.getFileName(),
                document.getStatus(), document.getPendingReason());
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

    @PostMapping("/{poId}/dispatch")
    public PurchaseOrderResponse startDispatch(@PathVariable UUID poId) {
        poDocumentService.startDispatch(poId);
        return purchaseOrderService.getPurchaseOrder(poId);
    }

    @GetMapping("/{poId}/production-logs")
    public List<ProductionLogResponse> getProductionLogs(
            @PathVariable UUID poId,
            @RequestParam ProductionStage stage) {
        return productionLogService.getLogs(poId, stage);
    }

    @PostMapping("/{poId}/production-logs")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductionLogResponse addProductionLog(
            @PathVariable UUID poId,
            @Valid @RequestBody CreateProductionLogRequest request) {
        return productionLogService.addLog(poId, request);
    }

    @DeleteMapping("/production-logs/{logId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProductionLog(@PathVariable UUID logId) {
        productionLogService.deleteLog(logId);
    }

    @GetMapping("/{poId}/materials")
    public List<MaterialResponse> getMaterials(@PathVariable UUID poId) {
        return materialItemService.getMaterials(poId);
    }

    @PostMapping("/{poId}/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse createMaterial(
            @PathVariable UUID poId,
            @Valid @RequestBody MaterialRequest request) {
        return materialItemService.create(poId, request);
    }

    @PutMapping("/materials/{materialId}")
    public MaterialResponse updateMaterial(
            @PathVariable UUID materialId,
            @Valid @RequestBody MaterialRequest request) {
        return materialItemService.update(materialId, request);
    }

    @PostMapping("/materials/{materialId}/artwork")
    public MaterialResponse uploadMaterialArtwork(
            @PathVariable UUID materialId,
            @RequestParam MultipartFile file) {
        return materialItemService.uploadArtwork(materialId, file);
    }

    @PostMapping("/materials/{materialId}/artwork-document")
    public MaterialResponse uploadArtworkDocument(
            @PathVariable UUID materialId,
            @RequestParam MultipartFile file) {
        return materialItemService.uploadArtworkDocument(materialId, file);
    }

    @GetMapping("/materials/{materialId}/artwork-document")
    public ResponseEntity<Resource> getArtworkDocument(@PathVariable UUID materialId) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(materialItemService.getArtworkDocument(materialId));
    }

    @PostMapping("/materials/{materialId}/customer-artwork-document")
    public MaterialResponse uploadCustomerArtworkDocument(
            @PathVariable UUID materialId,
            @RequestParam MultipartFile file) {
        return materialItemService.uploadCustomerArtworkDocument(materialId, file);
    }

    @GetMapping("/materials/{materialId}/customer-artwork-document")
    public ResponseEntity<Resource> getCustomerArtworkDocument(@PathVariable UUID materialId) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(materialItemService.getCustomerArtworkDocument(materialId));
    }

    @GetMapping("/materials/{materialId}/artwork")
    public ResponseEntity<Resource> getMaterialArtwork(@PathVariable UUID materialId) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(materialItemService.getArtworkFile(materialId));
    }

    @DeleteMapping("/materials/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMaterial(@PathVariable UUID materialId) {
        materialItemService.delete(materialId);
    }

    @GetMapping("/{poId}/invoices")
    public PurchaseInvoiceTotalsResponse getPurchaseInvoices(@PathVariable UUID poId) {
        return purchaseInvoiceService.getInvoices(poId);
    }

    @PostMapping("/{poId}/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseInvoiceResponse uploadPurchaseInvoice(
            @PathVariable UUID poId,
            @RequestParam BigDecimal amount,
            @RequestParam String currencyCode,
            @RequestParam MultipartFile file) {
        return purchaseInvoiceService.addInvoice(poId, amount, currencyCode, file);
    }

    @GetMapping("/invoices/{invoiceId}/file")
    public ResponseEntity<Resource> getPurchaseInvoiceFile(@PathVariable UUID invoiceId) {
        Resource resource = purchaseInvoiceService.getInvoiceFile(invoiceId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @DeleteMapping("/invoices/{invoiceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePurchaseInvoice(@PathVariable UUID invoiceId) {
        purchaseInvoiceService.deleteInvoice(invoiceId);
    }

}
