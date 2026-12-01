package com.aarudh.export_management.service;

import com.aarudh.export_management.model.MaterialItem;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.repository.MaterialItemRepository;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MaterialItemServiceTest {
    private final UUID materialId = UUID.randomUUID();
    private final MaterialItemRepository materialRepository = mock(MaterialItemRepository.class);
    private final PurchaseOrderRepository purchaseOrderRepository = mock(PurchaseOrderRepository.class);
    private final PurchaseOrder purchaseOrder = new PurchaseOrder();
    private final MaterialItem material = new MaterialItem();
    private MaterialItemService service;

    @BeforeEach
    void setUp(@TempDir Path storage) {
        purchaseOrder.setPoNumber("PO-123");
        material.setId(materialId);
        material.setPurchaseOrder(purchaseOrder);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(materialRepository.save(any(MaterialItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service = new MaterialItemService(purchaseOrderRepository, materialRepository);
        ReflectionTestUtils.setField(service, "storageLocation", storage.toString());
    }

    @Test
    void artworkAndCustomArtworkDocumentsAreStoredSeparately() throws Exception {
        byte[] artwork = {1, 2, 3};
        byte[] customArtwork = {4, 5, 6};

        service.uploadArtworkDocument(
                materialId, new MockMultipartFile("file", "artwork.pdf", "application/pdf", artwork));
        service.uploadCustomerArtworkDocument(
                materialId, new MockMultipartFile("file", "custom-artwork.pdf", "application/pdf", customArtwork));

        assertEquals("artwork.pdf", material.getArtworkFileName());
        assertEquals("custom-artwork.pdf", material.getCustomerArtworkFileName());
        assertArrayEquals(artwork, service.getArtworkDocument(materialId).getContentAsByteArray());
        assertArrayEquals(customArtwork, service.getCustomerArtworkDocument(materialId).getContentAsByteArray());
    }
}
