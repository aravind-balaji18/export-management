package com.aarudh.export_management.repository;

import com.aarudh.export_management.model.PoDocument;
import com.aarudh.export_management.model.enums.PoDocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PoDocumentRepository extends JpaRepository<PoDocument, UUID> {

    Optional<PoDocument> findByPurchaseOrderIdAndDocumentType(
            UUID purchaseOrderId,
            PoDocumentType documentType
    );
}
