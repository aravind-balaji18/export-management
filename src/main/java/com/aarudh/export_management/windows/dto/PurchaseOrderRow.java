package com.aarudh.export_management.windows.dto;

import com.aarudh.export_management.dto.DocumentResponse;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class PurchaseOrderRow {

    private final UUID poId;

    private final StringProperty poNumber = new SimpleStringProperty();

    private final ObjectProperty<LocalDate> deliveryDate =
            new SimpleObjectProperty<>();

    private final StringProperty status = new SimpleStringProperty();

    private final List<DocumentResponse> documents;

    public PurchaseOrderRow(UUID poId, String poNumber, LocalDate deliveryDate, String status, List<DocumentResponse> documents) {
        this.poId = poId;
        this.poNumber.set(poNumber);
        this.deliveryDate.set(deliveryDate);
        this.status.set(status);
        this.documents = documents;
    }

    public UUID getPoId() {
        return poId;
    }

    public String getPoNumber() {
        return poNumber.get();
    }

    public StringProperty poNumberProperty() {
        return poNumber;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate.get();
    }

    public ObjectProperty<LocalDate> deliveryDateProperty() {
        return deliveryDate;
    }

    public String getStatus() {
        return status.get();
    }

    public StringProperty statusProperty() {
        return status;
    }

    public List<DocumentResponse> getDocuments() {
        return documents;
    }
}
