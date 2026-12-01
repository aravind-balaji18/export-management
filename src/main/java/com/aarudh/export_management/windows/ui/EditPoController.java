package com.aarudh.export_management.windows.ui;

import com.aarudh.export_management.dto.DocumentResponse;
import com.aarudh.export_management.model.enums.PendingReason;
import com.aarudh.export_management.model.enums.PoDocumentStatus;
import com.aarudh.export_management.model.enums.PoDocumentType;
import com.aarudh.export_management.model.enums.OrderType;
import com.aarudh.export_management.windows.client.PurchaseOrderApiClient;
import com.aarudh.export_management.windows.dto.PurchaseOrderRow;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;

public class EditPoController {

    @FXML
    private TextField poNumberField;

    @FXML
    private DatePicker deliveryDatePicker;

    @FXML
    private ComboBox<OrderType> orderTypeComboBox;

    @FXML
    private TextField allocatedAmountField;

    @FXML
    private ComboBox<String> statusComboBox;

    @FXML
    private Label poSheetStatusLabel;

    @FXML
    private Button poSheetButton;

    @FXML
    private Label designSheetStatusLabel;

    @FXML
    private Button designSheetButton;

    @FXML
    private Label labelArtworkStatusLabel;

    @FXML
    private Button labelArtworkButton;

    @FXML
    private Label packingMaterialArtworkStatusLabel;

    @FXML
    private Button packingMaterialArtworkButton;

    @FXML
    private Button saveButton;

    @FXML
    private Button cancelButton;

    @FXML
    private ComboBox<PendingReason> poSheetPendingReasonComboBox;

    @FXML
    private ComboBox<PendingReason> designSheetPendingReasonComboBox;

    @FXML
    private ComboBox<PendingReason> labelArtworkPendingReasonComboBox;

    @FXML
    private ComboBox<PendingReason> packingMaterialArtworkPendingReasonComboBox;

    @FXML
    private Button poSheetRemoveButton;

    @FXML
    private Button designSheetRemoveButton;

    @FXML
    private Button labelArtworkRemoveButton;

    @FXML
    private Button packingMaterialArtworkRemoveButton;

    private PurchaseOrderRow purchaseOrder;

    @FXML
    private void initialize() {
        orderTypeComboBox.getItems().setAll(OrderType.values());
        saveButton.setOnAction(event -> savePurchaseOrder());
        cancelButton.setOnAction(event -> goBack());
        poSheetButton.setOnAction(event ->
                uploadDocument(PoDocumentType.PO_SHEET));
        designSheetButton.setOnAction(event ->
                uploadDocument(PoDocumentType.DESIGN_SHEET));
        labelArtworkButton.setOnAction(event ->
                uploadDocument(PoDocumentType.LABEL_ARTWORK));
        packingMaterialArtworkButton.setOnAction(event ->
                uploadDocument(PoDocumentType.PACKING_MATERIAL_ARTWORK));
        poSheetRemoveButton.setOnAction(event ->
                removeDocument(PoDocumentType.PO_SHEET));
        designSheetRemoveButton.setOnAction(event ->
                removeDocument(PoDocumentType.DESIGN_SHEET));
        labelArtworkRemoveButton.setOnAction(event ->
                removeDocument(PoDocumentType.LABEL_ARTWORK));
        packingMaterialArtworkRemoveButton.setOnAction(event ->
                removeDocument(PoDocumentType.PACKING_MATERIAL_ARTWORK));
        PendingReason[] reasons = PendingReason.values();
        poSheetPendingReasonComboBox.getItems().setAll(reasons);
        designSheetPendingReasonComboBox.getItems().setAll(reasons);
        labelArtworkPendingReasonComboBox.getItems().setAll(reasons);
        packingMaterialArtworkPendingReasonComboBox.getItems().setAll(reasons);
    }

    private void removeDocument(PoDocumentType documentType) {

        DocumentResponse document = purchaseOrder.getDocuments()
                .stream()
                .filter(doc -> doc.documentType() == documentType)
                .findFirst()
                .orElse(null);

        if (document == null || document.status() != PoDocumentStatus.UPLOADED) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Remove Document");
        confirmation.setHeaderText(null);
        confirmation.setContentText("Are you sure you want to remove " + documentType + "?"
        );

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isEmpty() ||
                result.get() != ButtonType.OK) {
            return;
        }
        try {
            PurchaseOrderApiClient apiClient = new PurchaseOrderApiClient();
            apiClient.removeDocument(document.id());
            updateDocumentAfterRemoval(documentType);
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Document Removed");
            alert.setHeaderText(null);
            alert.setContentText(documentType + " removed successfully.");
            alert.showAndWait();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Remove Failed");
            alert.setHeaderText(null);
            alert.setContentText("Failed to remove " + documentType + ".\n\n" + e.getMessage());
            alert.showAndWait();
        }
    }

    private void updateDocumentAfterRemoval(PoDocumentType documentType) {

        switch (documentType) {

            case PO_SHEET -> {
                poSheetStatusLabel.setText("Not Uploaded");
                poSheetButton.setText("Upload");
                poSheetRemoveButton.setDisable(true);
                poSheetPendingReasonComboBox.setDisable(false);
                poSheetPendingReasonComboBox.getSelectionModel()
                        .clearSelection();
            }

            case DESIGN_SHEET -> {
                designSheetStatusLabel.setText("Not Uploaded");
                designSheetButton.setText("Upload");
                designSheetRemoveButton.setDisable(true);
                designSheetPendingReasonComboBox.setDisable(false);
                designSheetPendingReasonComboBox.getSelectionModel()
                        .clearSelection();
            }

            case LABEL_ARTWORK -> {
                labelArtworkStatusLabel.setText("Not Uploaded");
                labelArtworkButton.setText("Upload");
                labelArtworkRemoveButton.setDisable(true);
                labelArtworkPendingReasonComboBox.setDisable(false);
                labelArtworkPendingReasonComboBox.getSelectionModel()
                        .clearSelection();
            }

            case PACKING_MATERIAL_ARTWORK -> {
                packingMaterialArtworkStatusLabel.setText("Not Uploaded");
                packingMaterialArtworkButton.setText("Upload");
                packingMaterialArtworkRemoveButton.setDisable(true);
                packingMaterialArtworkPendingReasonComboBox.setDisable(false);
                packingMaterialArtworkPendingReasonComboBox.getSelectionModel()
                        .clearSelection();
            }
        }
    }

    private void uploadDocument(PoDocumentType documentType) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select " + documentType + " PDF");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PDF Files",
                        "*.pdf"
                ));
        Window window = saveButton.getScene().getWindow();
        File file = fileChooser.showOpenDialog(window);
        if (file == null) {
            return;
        }
        try {
            PurchaseOrderApiClient apiClient = new PurchaseOrderApiClient();
            apiClient.uploadDocument(purchaseOrder.getPoId(), documentType, file);
            updateDocumentStatus(documentType);
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Upload Successful");
            alert.setHeaderText(null);
            alert.setContentText(documentType + " uploaded successfully.");
            alert.showAndWait();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Upload Failed");
            alert.setHeaderText(null);
            alert.setContentText("Failed to upload " + documentType + ".\n\n" + e.getMessage());
            alert.showAndWait();
        }
    }

    private void updateDocumentStatus(PoDocumentType documentType) {
        switch (documentType) {
            case PO_SHEET -> {
                poSheetStatusLabel.setText("✓ Uploaded");
                poSheetButton.setText("Update");
                poSheetPendingReasonComboBox.setDisable(true);
                poSheetPendingReasonComboBox.getSelectionModel().clearSelection();
            }
            case DESIGN_SHEET -> {
                designSheetStatusLabel.setText("✓ Uploaded");
                designSheetButton.setText("Update");
                designSheetPendingReasonComboBox.setDisable(true);
                designSheetPendingReasonComboBox.getSelectionModel().clearSelection();
            }
            case LABEL_ARTWORK -> {
                labelArtworkStatusLabel.setText("✓ Uploaded");
                labelArtworkButton.setText("Update");
                labelArtworkPendingReasonComboBox.setDisable(true);
                labelArtworkPendingReasonComboBox.getSelectionModel().clearSelection();
            }
            case PACKING_MATERIAL_ARTWORK -> {
                packingMaterialArtworkStatusLabel.setText("✓ Uploaded");
                packingMaterialArtworkButton.setText("Update");
                packingMaterialArtworkPendingReasonComboBox.setDisable(true);
                packingMaterialArtworkPendingReasonComboBox.getSelectionModel().clearSelection();
            }
        }
    }

    private void savePurchaseOrder() {
        try {
            PurchaseOrderApiClient apiClient =
                    new PurchaseOrderApiClient();
            apiClient.updatePurchaseOrder(
                    purchaseOrder.getPoId(),
                    poNumberField.getText(),
                    deliveryDatePicker.getValue().toString(),
                    statusComboBox.getValue(),
                    orderTypeComboBox.getValue(),
                    new java.math.BigDecimal(allocatedAmountField.getText().trim())
            );
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Update Successful");
            alert.setHeaderText(null);
            alert.setContentText(
                    "Purchase order updated successfully."
            );
            alert.showAndWait();
            goBack();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Update Failed");
            alert.setHeaderText(null);
            alert.setContentText(
                    "Failed to update purchase order.\n\n"
                            + e.getMessage()
            );
            alert.showAndWait();
        }
    }

    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                            "/com/aarudh/export_management/po/po-tracking.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Aarudh Export - PO Tracking");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadDocumentStatus() {

        DocumentResponse poSheetDocument = findDocument(
                PoDocumentType.PO_SHEET
        );

        DocumentResponse designSheetDocument = findDocument(
                PoDocumentType.DESIGN_SHEET
        );

        DocumentResponse labelArtworkDocument = findDocument(
                PoDocumentType.LABEL_ARTWORK
        );

        DocumentResponse packingMaterialDocument = findDocument(
                PoDocumentType.PACKING_MATERIAL_ARTWORK
        );


        // PO Sheet
        updateDocumentUI(
                poSheetDocument,
                poSheetStatusLabel,
                poSheetButton,
                poSheetRemoveButton,
                poSheetPendingReasonComboBox
        );

        // Design Sheet
        updateDocumentUI(
                designSheetDocument,
                designSheetStatusLabel,
                designSheetButton,
                designSheetRemoveButton,
                designSheetPendingReasonComboBox
        );

        // Label Artwork
        updateDocumentUI(
                labelArtworkDocument,
                labelArtworkStatusLabel,
                labelArtworkButton,
                labelArtworkRemoveButton,
                labelArtworkPendingReasonComboBox
        );

        // Packing Material Artwork
        updateDocumentUI(
                packingMaterialDocument,
                packingMaterialArtworkStatusLabel,
                packingMaterialArtworkButton,
                packingMaterialArtworkRemoveButton,
                packingMaterialArtworkPendingReasonComboBox
        );
    }

    private DocumentResponse findDocument(PoDocumentType documentType) {

        return purchaseOrder.getDocuments()
                .stream()
                .filter(document ->
                        document.documentType() == documentType)
                .findFirst()
                .orElse(null);
    }

    private void updateDocumentUI(
            DocumentResponse document,
            Label statusLabel,
            Button uploadButton,
            Button removeButton,
            ComboBox<PendingReason> pendingReasonComboBox) {

        if (document == null) {

            statusLabel.setText("Not Uploaded");
            uploadButton.setText("Upload");

            removeButton.setDisable(true);

            pendingReasonComboBox.setDisable(false);
            pendingReasonComboBox.getSelectionModel()
                    .clearSelection();

            return;
        }

        if (document.status() == PoDocumentStatus.UPLOADED) {

            statusLabel.setText("✓ Uploaded");
            uploadButton.setText("Update");

            removeButton.setDisable(false);

            pendingReasonComboBox.setDisable(true);
            pendingReasonComboBox.getSelectionModel().clearSelection();
            return;
        }
        if (document.status() == PoDocumentStatus.PENDING) {
            statusLabel.setText(formatPendingReason(document.pendingReason()));
            uploadButton.setText("Upload");
            removeButton.setDisable(true);
            pendingReasonComboBox.setDisable(false);
            pendingReasonComboBox.setValue(
                    document.pendingReason()
            );
        }
    }

    private String formatPendingReason(PendingReason reason) {
        if (reason == null) {
            return "Pending";
        }
        return switch (reason) {
            case CUSTOMER_NOT_ISSUED -> "Customer Not Issued";
            case DESIGNER_NOT_ISSUED -> "Designer Not Issued";
            case CUSTOMER_NOT_YET_APPROVED -> "Customer Not Yet Approved";
        };
    }

    public void setPurchaseOrder(PurchaseOrderRow purchaseOrder) {
        this.purchaseOrder = purchaseOrder;
        poNumberField.setText(purchaseOrder.getPoNumber());
        deliveryDatePicker.setValue(purchaseOrder.getDeliveryDate());
        orderTypeComboBox.setValue(purchaseOrder.getOrderType());
        allocatedAmountField.setText(purchaseOrder.getAllocatedPurchaseAmount().toPlainString());
        statusComboBox.getItems().setAll(
                "INITIATED",
                "PROCESSING",
                "COMPLETED"
        );
        statusComboBox.setValue(purchaseOrder.getStatus());
        loadDocumentStatus();
    }
}