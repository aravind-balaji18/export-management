package com.aarudh.export_management.dto;

import com.aarudh.export_management.model.enums.PendingReason;
import com.aarudh.export_management.model.enums.PoDocumentStatus;
import com.aarudh.export_management.model.enums.PoDocumentType;

import java.util.UUID;

public record DocumentResponse(
        UUID id,
        PoDocumentType documentType,
        String fileName,
        PoDocumentStatus status,
        PendingReason pendingReason
) {}
