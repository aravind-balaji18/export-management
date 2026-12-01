package com.aarudh.export_management.service;

import com.aarudh.export_management.model.PoDocument;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.PendingReason;
import com.aarudh.export_management.model.enums.PoDocumentStatus;
import com.aarudh.export_management.model.enums.PoDocumentType;
import com.aarudh.export_management.model.enums.OrderType;
import com.aarudh.export_management.model.enums.PurchaseOrderStatus;
import com.aarudh.export_management.repository.PoDocumentRepository;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PoDocumentService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PoDocumentRepository poDocumentRepository;

    @Value("${file.storage.location}")
    private String storageLocation;

    public PoDocument uploadDocument(UUID poId,PoDocumentType documentType,
            MultipartFile file, PendingReason pendingReason) {

        PurchaseOrder purchaseOrder = purchaseOrderRepository
                .findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("PO not found: " + poId));
        ensureOpen(purchaseOrder);
        // Case 1: Document is being uploaded
        if (file != null && !file.isEmpty()) {
            try {
                Path poDirectory = Paths.get(storageLocation, purchaseOrder.getPoNumber());
                Files.createDirectories(poDirectory);
                String fileName = purchaseOrder.getPoNumber() + "_" + documentType.name() + ".pdf";
                Path filePath = poDirectory.resolve(fileName);
                Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
                String relativePath = Paths.get(purchaseOrder.getPoNumber(), fileName).toString();
                PoDocument document = poDocumentRepository
                        .findByPurchaseOrderIdAndDocumentType(poId, documentType)
                        .orElseGet(PoDocument::new);
                document.setPurchaseOrder(purchaseOrder);
                document.setDocumentType(documentType);
                document.setFileName(fileName);
                document.setFilePath(relativePath);
                document.setUploadedAt(LocalDateTime.now());
                document.setStatus(PoDocumentStatus.UPLOADED);
                document.setPendingReason(null);
                PoDocument savedDocument =
                        poDocumentRepository.save(document);
                // PO Sheet upload moves PO from INITIATED → PROCESSING
                if (documentType == PoDocumentType.PO_SHEET
                        && purchaseOrder.getStatus()
                        == PurchaseOrderStatus.INITIATED) {

                    purchaseOrder.setStatus(PurchaseOrderStatus.PROCESSING);
                    purchaseOrderRepository.save(purchaseOrder);
                }
                closeIfDispatchDocumentsComplete(purchaseOrder);
                return savedDocument;
            } catch (IOException e) {
                throw new RuntimeException("Failed to store file", e);
            }

        }
        // Case 2: Document is not available, so reason is provided
        if (pendingReason != null) {
//            if (documentType != PoDocumentType.LABEL_ARTWORK && documentType
//                    != PoDocumentType.PACKING_MATERIAL_ARTWORK) {
//
//                throw new IllegalArgumentException("Pending reason is only applicable to Label Artwork "
//                                + "and Packing Material Artwork");
//            }
            PoDocument document = poDocumentRepository
                    .findByPurchaseOrderIdAndDocumentType(poId, documentType)
                    .orElseGet(PoDocument::new);
            document.setPurchaseOrder(purchaseOrder);
            document.setDocumentType(documentType);
            document.setFileName(null);
            document.setFilePath(null);
            document.setUploadedAt(null);
            document.setStatus(PoDocumentStatus.PENDING);
            document.setPendingReason(pendingReason);
            return poDocumentRepository.save(document);
        }
        // Neither file nor reason was provided
        throw new IllegalArgumentException("Either a file or a pending reason must be provided");
    }

    public PurchaseOrder startDispatch(UUID poId) {
        PurchaseOrder purchaseOrder = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("PO not found: " + poId));
        if (purchaseOrder.getDispatchedAt() == null) {
            purchaseOrder.setDispatchedAt(LocalDateTime.now());
        }
        closeIfDispatchDocumentsComplete(purchaseOrder);
        return purchaseOrderRepository.save(purchaseOrder);
    }

    private void closeIfDispatchDocumentsComplete(PurchaseOrder purchaseOrder) {
        if (purchaseOrder.getDispatchedAt() == null || purchaseOrder.getClosedAt() != null) {
            return;
        }
        PoDocumentType[] requiredTypes = purchaseOrder.getOrderType() == OrderType.EXPORT
                ? new PoDocumentType[] {
                        PoDocumentType.EXPORT_INVOICE,
                        PoDocumentType.PACKING_LIST,
                        PoDocumentType.SHIPPING_BILL,
                        PoDocumentType.SEA_WAY_BILL,
                        PoDocumentType.BILL_OF_LADING
                }
                : new PoDocumentType[] {
                        PoDocumentType.DOMESTIC_INVOICE,
                        PoDocumentType.PACKING_LIST,
                        PoDocumentType.E_WAY_BILL
                };
        boolean complete = java.util.Arrays.stream(requiredTypes).allMatch(type ->
                poDocumentRepository.findByPurchaseOrderIdAndDocumentType(purchaseOrder.getId(), type)
                        .filter(document -> document.getStatus() == PoDocumentStatus.UPLOADED)
                        .isPresent());
        if (complete) {
            purchaseOrder.setClosedAt(LocalDateTime.now());
            purchaseOrder.setStatus(PurchaseOrderStatus.COMPLETED);
            purchaseOrderRepository.save(purchaseOrder);
        }
    }

    public Resource getDocument(UUID poId, PoDocumentType documentType) {
        PoDocument document = poDocumentRepository
                .findByPurchaseOrderIdAndDocumentType(poId, documentType)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));
        if (document.getStatus() != PoDocumentStatus.UPLOADED) {
            throw new IllegalArgumentException("Document has not been uploaded");
        }
        Path filePath = Paths.get(storageLocation,document.getFilePath());
        if (!Files.exists(filePath)) {
            throw new IllegalArgumentException("Document file not found");
        }
        return new FileSystemResource(filePath);
    }

    public Resource getDocument(UUID documentId) {
        PoDocument document = poDocumentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException(
                                "Document not found: " + documentId));
        Path filePath = Paths.get(storageLocation,document.getFilePath());
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalArgumentException("Document file not found: " + documentId);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Invalid document path: " + documentId,e);
        }
    }

    public void removeDocument(UUID poId, PoDocumentType documentType) {
        PoDocument document = poDocumentRepository
                .findByPurchaseOrderIdAndDocumentType(poId, documentType)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));
        ensureOpen(document.getPurchaseOrder());
        if (document.getStatus() != PoDocumentStatus.UPLOADED) {
            throw new IllegalArgumentException("Document has not been uploaded");
        }
        if (document.getFilePath() != null) {
            try {
                Path filePath = Paths.get(storageLocation, document.getFilePath());
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                throw new RuntimeException("Failed to remove document file", e);
            }
        }
        poDocumentRepository.delete(document);
    }

    public void removeDocument(UUID documentId) {
        PoDocument document = poDocumentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));
        ensureOpen(document.getPurchaseOrder());
        if (document.getStatus() != PoDocumentStatus.UPLOADED) {
            throw new IllegalArgumentException("Document has not been uploaded");
        }
        if (document.getFilePath() != null) {
            try {
                Path filePath = Paths.get(storageLocation, document.getFilePath());
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                throw new RuntimeException("Failed to remove document file", e);
            }
        }
        poDocumentRepository.delete(document);
    }

    private void ensureOpen(PurchaseOrder purchaseOrder) {
        if (purchaseOrder.getClosedAt() != null) {
            throw new IllegalStateException("Documents on a closed purchase order cannot be changed");
        }
    }

}
