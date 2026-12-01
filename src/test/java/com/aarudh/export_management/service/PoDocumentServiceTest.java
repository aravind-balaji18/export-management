package com.aarudh.export_management.service;

import com.aarudh.export_management.model.PoDocument;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.OrderType;
import com.aarudh.export_management.model.enums.PoDocumentStatus;
import com.aarudh.export_management.model.enums.PoDocumentType;
import com.aarudh.export_management.model.enums.PurchaseOrderStatus;
import com.aarudh.export_management.repository.PoDocumentRepository;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PoDocumentServiceTest {
    private final UUID poId = UUID.randomUUID();
    private final PurchaseOrderRepository purchaseOrderRepository = mock(PurchaseOrderRepository.class);
    private final PoDocumentRepository poDocumentRepository = mock(PoDocumentRepository.class);
    private final Map<PoDocumentType, PoDocument> uploadedDocuments = new EnumMap<>(PoDocumentType.class);
    private final PurchaseOrder purchaseOrder = new PurchaseOrder();
    private PoDocumentService service;

    @BeforeEach
    void setUp() {
        purchaseOrder.setId(poId);
        purchaseOrder.setOrderType(OrderType.DOMESTIC);
        purchaseOrder.setStatus(PurchaseOrderStatus.PROCESSING);
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(purchaseOrder));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(poDocumentRepository.findByPurchaseOrderIdAndDocumentType(eq(poId), any(PoDocumentType.class)))
                .thenAnswer(invocation -> Optional.ofNullable(
                        uploadedDocuments.get(invocation.getArgument(1))));
        service = new PoDocumentService(purchaseOrderRepository, poDocumentRepository);
    }

    @Test
    void domesticDispatchClosesOnlyAfterAllRequiredDocumentsAreUploaded() {
        service.startDispatch(poId);
        assertNotNull(purchaseOrder.getDispatchedAt());
        assertNull(purchaseOrder.getClosedAt());
        assertEquals(PurchaseOrderStatus.PROCESSING, purchaseOrder.getStatus());

        addUploaded(PoDocumentType.DOMESTIC_INVOICE);
        addUploaded(PoDocumentType.PACKING_LIST);
        service.startDispatch(poId);
        assertNull(purchaseOrder.getClosedAt());

        addUploaded(PoDocumentType.E_WAY_BILL);
        service.startDispatch(poId);
        assertNotNull(purchaseOrder.getClosedAt());
        assertEquals(PurchaseOrderStatus.COMPLETED, purchaseOrder.getStatus());
    }

    @Test
    void exportDispatchRequiresAllFiveExportDocuments() {
        purchaseOrder.setOrderType(OrderType.EXPORT);
        addUploaded(PoDocumentType.EXPORT_INVOICE);
        addUploaded(PoDocumentType.PACKING_LIST);
        addUploaded(PoDocumentType.SHIPPING_BILL);
        addUploaded(PoDocumentType.SEA_WAY_BILL);
        service.startDispatch(poId);
        assertNull(purchaseOrder.getClosedAt());

        addUploaded(PoDocumentType.BILL_OF_LADING);
        service.startDispatch(poId);
        assertNotNull(purchaseOrder.getClosedAt());
        assertEquals(PurchaseOrderStatus.COMPLETED, purchaseOrder.getStatus());
    }

    @Test
    void closedPurchaseOrderCannotBeDispatchedAgainOrChanged() {
        purchaseOrder.setClosedAt(java.time.LocalDateTime.now());
        assertThrows(IllegalStateException.class, () -> service.uploadDocument(
                poId, PoDocumentType.PO_SHEET, null, null));
    }

    private void addUploaded(PoDocumentType type) {
        PoDocument document = new PoDocument();
        document.setStatus(PoDocumentStatus.UPLOADED);
        uploadedDocuments.put(type, document);
    }
}
