package com.aarudh.export_management.windows.ui;

import com.aarudh.export_management.dto.MaterialRequest;
import com.aarudh.export_management.dto.MaterialResponse;
import com.aarudh.export_management.model.enums.MaterialStatus;
import com.aarudh.export_management.model.enums.MaterialType;
import com.aarudh.export_management.windows.client.PurchaseOrderApiClient;
import com.aarudh.export_management.windows.dto.PurchaseOrderRow;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.stream.Collectors;

public class MaterialStatusController {
    @FXML private Label poLabel;
    @FXML private Label selectedTypeLabel;
    @FXML private TableView<MaterialResponse> materialTable;
    @FXML private TableColumn<MaterialResponse, String> artworkColumn;
    @FXML private TableColumn<MaterialResponse, String> sizeColumn;
    @FXML private TableColumn<MaterialResponse, String> qualityColumn;
    @FXML private TableColumn<MaterialResponse, String> quantityColumn;
    @FXML private TableColumn<MaterialResponse, String> materialColumn;
    @FXML private TableColumn<MaterialResponse, String> shippingMarkColumn;
    @FXML private TableColumn<MaterialResponse, String> colourColumn;
    @FXML private TableColumn<MaterialResponse, String> statusColumn;

    private PurchaseOrderRow purchaseOrder;
    private MaterialType selectedType = MaterialType.LABEL;
    private final PurchaseOrderApiClient apiClient = new PurchaseOrderApiClient();

    @FXML
    private void initialize() {
        artworkColumn.setCellValueFactory(cell -> value(artworkSummary(cell.getValue())));
        sizeColumn.setCellValueFactory(cell -> value(cell.getValue().size()));
        qualityColumn.setCellValueFactory(cell -> value(cell.getValue().quality()));
        quantityColumn.setCellValueFactory(cell -> value(cell.getValue().orderQuantity()));
        materialColumn.setCellValueFactory(cell -> value(cell.getValue().material()));
        shippingMarkColumn.setCellValueFactory(cell -> value(cell.getValue().shippingMark()));
        colourColumn.setCellValueFactory(cell -> value(cell.getValue().cartonColour()));
        statusColumn.setCellValueFactory(cell -> value(pretty(cell.getValue().status())));
    }

    public void setPurchaseOrder(PurchaseOrderRow purchaseOrder) {
        this.purchaseOrder = purchaseOrder;
        poLabel.setText("PO " + purchaseOrder.getPoNumber());
        showType(MaterialType.LABEL);
    }

    @FXML private void showLabels() { showType(MaterialType.LABEL); }
    @FXML private void showPackingMaterial() { showType(MaterialType.PACKING_MATERIAL); }
    @FXML private void showPolybags() { showType(MaterialType.POLYBAG); }
    @FXML private void showCartons() { showType(MaterialType.CARTON_BOX); }

    @FXML
    private void addMaterial() {
        MaterialEditorResult result = showEditor(null);
        if (result == null) return;
        try {
            MaterialResponse saved = apiClient.saveMaterial(
                    purchaseOrder.getPoId(), result.request(), null);
            uploadSelectedDocuments(saved.id(), result);
            reload();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void editMaterial() {
        MaterialResponse selected = materialTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        MaterialEditorResult result = showEditor(selected);
        if (result == null) return;
        try {
            MaterialResponse saved = apiClient.saveMaterial(
                    purchaseOrder.getPoId(), result.request(), selected.id());
            uploadSelectedDocuments(saved.id(), result);
            reload();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void removeMaterial() {
        MaterialResponse selected = materialTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        try {
            apiClient.deleteMaterial(selected.id());
            reload();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void uploadArtwork() {
        MaterialResponse selected = materialTable.getSelectionModel().getSelectedItem();
        if (selected != null) uploadArtworkIfSelected(selected.id());
    }

    @FXML
    private void openArtwork() {
        MaterialResponse selected = materialTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.ourArtworkFileName() == null) {
            showError("Select a material with uploaded our artwork.");
            return;
        }
        try {
            apiClient.openMaterialArtwork(selected.id(), selected.ourArtworkFileName());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private MaterialEditorResult showEditor(MaterialResponse existing) {
        Dialog<MaterialEditorResult> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add " + selectedType : "Edit " + selectedType);
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(save, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        File[] artworkFile = {null};
        File[] customerArtworkFile = {null};
        grid.addRow(0, new Label("Artwork document"), documentControls(
                dialog,
                existing == null ? null : existing.artworkFileName(),
                existing == null ? null : existing.id(),
                artworkFile,
                false));
        grid.addRow(1, new Label("Custom artwork document"), documentControls(
                dialog,
                existing == null ? null : existing.customerArtworkFileName(),
                existing == null ? null : existing.id(),
                customerArtworkFile,
                true));
        TextField size = field(existing == null ? null : existing.size());
        ComboBox<String> quality = new ComboBox<>();
        if (selectedType == MaterialType.LABEL) {
            quality.getItems().setAll("Taffeta", "Satin", "Woven");
        } else if (selectedType == MaterialType.CARTON_BOX) {
            quality.getItems().setAll("3 ply", "5 ply", "7 ply", "9 ply");
        }
        if (existing != null && existing.quality() != null) {
            quality.setValue(existing.quality());
        }
        TextField quantity = field(existing == null ? null : existing.orderQuantity());
        Control material;
        if (selectedType == MaterialType.POLYBAG) {
            ComboBox<String> materialChoice = new ComboBox<>();
            materialChoice.getItems().setAll("LD", "PP");
            if (existing != null) materialChoice.setValue(existing.material());
            material = materialChoice;
        } else {
            material = field(existing == null ? null : existing.material());
        }
        TextField shippingMark = field(existing == null ? null : existing.shippingMark());
        TextField colour = field(existing == null ? null : existing.cartonColour());
        ComboBox<MaterialStatus> status = new ComboBox<>(
                FXCollections.observableArrayList(statusesFor(selectedType)));
        status.setConverter(new StringConverter<>() {
            @Override
            public String toString(MaterialStatus value) {
                return pretty(value);
            }

            @Override
            public MaterialStatus fromString(String value) {
                return status.getItems().stream()
                        .filter(item -> pretty(item).equals(value))
                        .findFirst().orElse(null);
            }
        });
        status.setValue(existing == null ? statusesFor(selectedType).getFirst() : existing.status());
        String[] labels = {"Size", "Quality / ply", "Order quantity",
                "Material", "Shipping mark", "Carton colour", "Status"};
        Control[] controls = {size, quality, quantity, material, shippingMark, colour, status};
        for (int i = 0; i < labels.length; i++) {
            grid.addRow(i + 2, new Label(labels[i]), controls[i]);
        }
        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(button -> {
            if (button != save) return null;
            BigDecimal amount = quantity.getText().isBlank() ? null : new BigDecimal(quantity.getText().trim());
            String qualityValue = quality.getValue();
            String materialValue = material instanceof ComboBox<?> combo
                    ? (String) combo.getValue() : ((TextField) material).getText().trim();
            MaterialRequest request = new MaterialRequest(selectedType,
                    existing == null ? null : existing.artwork(),
                    existing == null ? null : existing.customerArtwork(),
                    blankToNull(size), qualityValue, amount, blankToNull(materialValue),
                    blankToNull(shippingMark), blankToNull(colour), status.getValue());
            return new MaterialEditorResult(request, artworkFile[0], customerArtworkFile[0]);
        });
        try {
            return dialog.showAndWait().orElse(null);
        } catch (RuntimeException e) {
            showError("Check the quantity and other entered values. " + e.getMessage());
            return null;
        }
    }

    private HBox documentControls(
            Dialog<?> dialog,
            String existingFileName,
            java.util.UUID materialId,
            File[] selectedFile,
            boolean customerArtwork) {
        Label fileName = new Label(existingFileName == null ? "No document uploaded" : existingFileName);
        Button choose = new Button("Choose file");
        Button open = new Button("Open");
        open.setDisable(materialId == null || existingFileName == null);
        choose.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(customerArtwork ? "Choose custom artwork" : "Choose artwork");
            File file = chooser.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (file != null) {
                selectedFile[0] = file;
                fileName.setText(file.getName());
                open.setDisable(true);
            }
        });
        open.setOnAction(event -> {
            try {
                if (customerArtwork) {
                    apiClient.openCustomerArtworkDocument(materialId, existingFileName);
                } else {
                    apiClient.openArtworkDocument(materialId, existingFileName);
                }
            } catch (Exception e) {
                showError(e.getMessage());
            }
        });
        return new HBox(8, choose, fileName, open);
    }

    private void uploadSelectedDocuments(java.util.UUID materialId, MaterialEditorResult result)
            throws Exception {
        if (result.artworkFile() != null) {
            apiClient.uploadArtworkDocument(materialId, result.artworkFile());
        }
        if (result.customerArtworkFile() != null) {
            apiClient.uploadCustomerArtworkDocument(materialId, result.customerArtworkFile());
        }
    }

    private String artworkSummary(MaterialResponse material) {
        return java.util.stream.Stream.of(
                        material.artworkFileName() == null ? material.artwork() : material.artworkFileName(),
                        material.customerArtworkFileName() == null
                                ? material.customerArtwork() : material.customerArtworkFileName(),
                        material.ourArtworkFileName())
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(", "));
    }

    private void uploadArtworkIfSelected(java.util.UUID materialId) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select artwork (optional)");
        File file = chooser.showOpenDialog(materialTable.getScene().getWindow());
        if (file == null) return;
        try {
            apiClient.uploadMaterialArtwork(materialId, file);
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void showType(MaterialType type) {
        selectedType = type;
        selectedTypeLabel.setText(type.toString().replace('_', ' '));
        reload();
    }

    private void reload() {
        try {
            materialTable.getItems().setAll(apiClient.getMaterials(purchaseOrder.getPoId()).stream()
                    .filter(item -> item.type() == selectedType).toList());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private java.util.List<MaterialStatus> statusesFor(MaterialType type) {
        return switch (type) {
            case LABEL -> java.util.List.of(MaterialStatus.AWAITING_SIZE_CONFIRMATION,
                    MaterialStatus.AWAITING_FOR_APPROVAL, MaterialStatus.DESIGNING,
                    MaterialStatus.ORDERED, MaterialStatus.RECEIVED);
            case PACKING_MATERIAL -> java.util.List.of(MaterialStatus.CUSTOMER_PENDING,
                    MaterialStatus.OUR_ARTWORK_PENDING, MaterialStatus.AWAITING_FOR_APPROVAL,
                    MaterialStatus.CORRECTIONS);
            case POLYBAG, CARTON_BOX -> java.util.List.of(MaterialStatus.AWAITING_SIZE_CONFIRMATION,
                    MaterialStatus.ORDERED, MaterialStatus.RECEIVED);
        };
    }

    private TextField field(Object value) {
        return new TextField(value == null ? "" : value.toString());
    }

    private String blankToNull(TextField field) {
        return field.getText().isBlank() ? null : field.getText().trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record MaterialEditorResult(
            MaterialRequest request,
            File artworkFile,
            File customerArtworkFile) {
    }

    private ReadOnlyObjectWrapper<String> value(Object value) {
        return new ReadOnlyObjectWrapper<>(value == null ? "" : value.toString());
    }

    private String pretty(Object value) {
        if (value == null) return "";
        String text = value.toString().replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
        StringBuilder formatted = new StringBuilder(text.length());
        boolean capitalize = true;
        for (char character : text.toCharArray()) {
            formatted.append(capitalize ? Character.toUpperCase(character) : character);
            capitalize = character == ' ';
        }
        return formatted.toString();
    }

    @FXML
    private void back() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/aarudh/export_management/po/production.fxml"));
            Parent root = loader.load();
            ProductionController controller = loader.getController();
            controller.setPurchaseOrder(purchaseOrder);
            Stage stage = (Stage) poLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Aarudh Export - Production Status");
        } catch (IOException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
