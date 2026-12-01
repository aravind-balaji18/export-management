package com.aarudh.export_management.windows.ui;

import com.aarudh.export_management.dto.CreateProductionLogRequest;
import com.aarudh.export_management.dto.DocumentResponse;
import com.aarudh.export_management.dto.PurchaseInvoiceTotalsResponse;
import com.aarudh.export_management.dto.PurchaseOrderResponse;
import com.aarudh.export_management.model.enums.OrderType;
import com.aarudh.export_management.model.enums.PoDocumentStatus;
import com.aarudh.export_management.model.enums.PoDocumentType;
import com.aarudh.export_management.model.enums.ProductionStage;
import com.aarudh.export_management.windows.client.PurchaseOrderApiClient;
import com.aarudh.export_management.windows.dto.PurchaseOrderRow;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ProductionController {
    @FXML private Label poHeading;
    @FXML private Label countdownLabel;
    @FXML private TextArea logArea;
    @FXML private Button yarnButton;
    @FXML private Button weavingButton;
    @FXML private Button materialsButton;

    private PurchaseOrderRow purchaseOrder;
    private final PurchaseOrderApiClient apiClient = new PurchaseOrderApiClient();
    private Timeline countdown;

    @FXML
    private void initialize() {
        logArea.setEditable(false);
    }

    public void setPurchaseOrder(PurchaseOrderRow purchaseOrder) {
        this.purchaseOrder = purchaseOrder;
        poHeading.setText(purchaseOrder.getPoNumber() + "  |  " + purchaseOrder.getOrderType());
        updateCountdown();
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), event -> updateCountdown()));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
        MorningReminder.highlight(yarnButton, weavingButton, materialsButton);
    }

    @FXML private void yarnDespatched() { openProductionLog(ProductionStage.YARN_DESPATCHED); }
    @FXML private void weavingProduction() { openProductionLog(ProductionStage.WEAVING_PRODUCTION); }
    @FXML private void stitchingStatus() { openProductionLog(ProductionStage.STITCHING_STATUS); }
    @FXML private void packingStatus() { openProductionLog(ProductionStage.PACKING_STATUS); }

    @FXML
    private void materialStatus() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/aarudh/export_management/po/material-status.fxml"));
            Parent root = loader.load();
            MaterialStatusController controller = loader.getController();
            controller.setPurchaseOrder(purchaseOrder);
            Stage stage = (Stage) poHeading.getScene().getWindow();
            stopCountdown();
            stage.setScene(new Scene(root));
            stage.setTitle("Aarudh Export - Material Status");
        } catch (IOException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void invoices() {
        try {
            while (true) {
                PurchaseInvoiceTotalsResponse data = apiClient.getPurchaseInvoices(purchaseOrder.getPoId());
                String totals = data.totalsByCurrency().entrySet().stream()
                        .map(entry -> entry.getKey() + " " + entry.getValue().toPlainString())
                        .reduce((a, b) -> a + "\n" + b).orElse("No invoices uploaded");
                BigDecimal allocated = purchaseOrder.getAllocatedPurchaseAmount() == null
                        ? BigDecimal.ZERO : purchaseOrder.getAllocatedPurchaseAmount();
                BigDecimal spentInr = data.totalsByCurrency().getOrDefault("INR", BigDecimal.ZERO);
                String budgetCheck = spentInr.compareTo(allocated) > 0
                        ? "\nOVER BUDGET by INR " + spentInr.subtract(allocated).toPlainString()
                        : "\nINR budget remaining: " + allocated.subtract(spentInr).toPlainString();
                ListView<String> invoiceList = new ListView<>();
                data.invoices().forEach(invoice -> invoiceList.getItems().add(
                        invoice.fileName() + " — " + invoice.currencyCode() + " "
                                + invoice.amount().toPlainString()));
                Dialog<ButtonType> dialog = new Dialog<>();
                dialog.setTitle("Purchase Invoices");
                dialog.setHeaderText("Purchased to date: " + totals
                        + "\nAllocated (INR): " + allocated + budgetCheck);
                dialog.getDialogPane().setContent(invoiceList);
                ButtonType add = new ButtonType("Upload Invoice", ButtonBar.ButtonData.OTHER);
                ButtonType open = new ButtonType("Open Selected", ButtonBar.ButtonData.OTHER);
                dialog.getDialogPane().getButtonTypes().setAll(add, open, ButtonType.CLOSE);
                Optional<ButtonType> result = dialog.showAndWait();
                if (result.isEmpty() || result.get() == ButtonType.CLOSE) {
                    return;
                }
                if (result.get() == open) {
                    int selectedIndex = invoiceList.getSelectionModel().getSelectedIndex();
                    if (selectedIndex < 0) {
                        showError("Select an invoice to open.");
                    } else {
                        var invoice = data.invoices().get(selectedIndex);
                        apiClient.openPurchaseInvoice(invoice.id(), invoice.fileName());
                    }
                    continue;
                }
                if (result.get() != add) return;
                uploadInvoice();
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void uploadInvoice() throws Exception {
        TextInputDialog amountDialog = new TextInputDialog();
        amountDialog.setTitle("Purchase Invoice");
        amountDialog.setHeaderText("Enter the invoice amount");
        Optional<String> amountValue = amountDialog.showAndWait();
        if (amountValue.isEmpty()) return;
        BigDecimal amount = new BigDecimal(amountValue.get().trim());

        TextInputDialog currencyDialog = new TextInputDialog("INR");
        currencyDialog.setTitle("Purchase Invoice");
        currencyDialog.setHeaderText("Enter the three-letter currency code");
        Optional<String> currency = currencyDialog.showAndWait();
        if (currency.isEmpty()) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select purchase invoice");
        File file = chooser.showOpenDialog(poHeading.getScene().getWindow());
        if (file != null) {
            apiClient.uploadPurchaseInvoice(purchaseOrder.getPoId(), amount, currency.get().trim(), file);
        }
    }

    @FXML
    private void dispatch() {
        try {
            apiClient.startDispatch(purchaseOrder.getPoId());
            refreshPurchaseOrder();
            List<PoDocumentType> required = purchaseOrder.getOrderType() == OrderType.EXPORT
                    ? List.of(PoDocumentType.EXPORT_INVOICE, PoDocumentType.PACKING_LIST,
                            PoDocumentType.SHIPPING_BILL, PoDocumentType.SEA_WAY_BILL,
                            PoDocumentType.BILL_OF_LADING)
                    : List.of(PoDocumentType.DOMESTIC_INVOICE, PoDocumentType.PACKING_LIST,
                            PoDocumentType.E_WAY_BILL);
            for (PoDocumentType type : required) {
                if (isUploaded(type)) continue;
                Alert prompt = new Alert(Alert.AlertType.CONFIRMATION);
                prompt.setTitle("Dispatch Documents");
                prompt.setHeaderText("Upload " + type + "?");
                prompt.setContentText("The PO closes after all required documents are uploaded.");
                if (prompt.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) break;
                FileChooser chooser = new FileChooser();
                chooser.setTitle("Select " + type);
                chooser.getExtensionFilters().add(
                        new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
                File file = chooser.showOpenDialog(poHeading.getScene().getWindow());
                if (file == null) break;
                apiClient.uploadDocument(purchaseOrder.getPoId(), type, file);
                refreshPurchaseOrder();
            }
            showInfo("Dispatch recorded. Upload any remaining required documents to close this PO.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private boolean isUploaded(PoDocumentType type) {
        return purchaseOrder.getDocuments().stream().anyMatch(document ->
                document.documentType() == type && document.status() == PoDocumentStatus.UPLOADED);
    }

    private void refreshPurchaseOrder() throws Exception {
        PurchaseOrderResponse refreshed = apiClient.getAllPurchaseOrders().stream()
                .filter(po -> po.id().equals(purchaseOrder.getPoId()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("PO no longer exists"));
        purchaseOrder = new PurchaseOrderRow(refreshed.id(), refreshed.poNumber(), refreshed.deliveryDate(),
                refreshed.status().name(), refreshed.documents(), refreshed.orderType(),
                refreshed.allocatedPurchaseAmount());
        poHeading.setText(purchaseOrder.getPoNumber() + "  |  " + purchaseOrder.getOrderType());
    }

    private void openProductionLog(ProductionStage stage) {
        try {
            refreshLogs(stage);
            TextInputDialog activityDialog = new TextInputDialog();
            activityDialog.setTitle(stage.toString().replace('_', ' '));
            activityDialog.setHeaderText("Enter activity or production description");
            Optional<String> activity = activityDialog.showAndWait();
            if (activity.isEmpty() || activity.get().isBlank()) return;

            TextInputDialog quantityDialog = new TextInputDialog();
            quantityDialog.setTitle("Production quantity");
            quantityDialog.setHeaderText("Quantity (leave blank if not applicable)");
            Optional<String> quantityText = quantityDialog.showAndWait();
            if (quantityText.isEmpty()) return;
            BigDecimal quantity = quantityText.get().isBlank()
                    ? null : new BigDecimal(quantityText.get().trim());

            TextInputDialog statusDialog = new TextInputDialog();
            statusDialog.setTitle("Production status");
            statusDialog.setHeaderText("Status");
            Optional<String> status = statusDialog.showAndWait();
            if (status.isEmpty()) return;

            TextInputDialog notesDialog = new TextInputDialog();
            notesDialog.setTitle("Production notes");
            notesDialog.setHeaderText("Notes");
            Optional<String> notes = notesDialog.showAndWait();
            if (notes.isEmpty()) return;

            apiClient.addProductionLog(purchaseOrder.getPoId(), new CreateProductionLogRequest(
                    stage, LocalDate.now(), activity.get().trim(), quantity, status.get().trim(), notes.get().trim()));
            refreshLogs(stage);
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void refreshLogs(ProductionStage stage) throws Exception {
        var logs = apiClient.getProductionLogs(purchaseOrder.getPoId(), stage);
        logArea.setText(logs.isEmpty() ? "No entries for " + stage + "."
                : logs.stream().map(log -> log.entryDate() + " | " + log.activity()
                        + (log.quantity() == null ? "" : " | Qty " + log.quantity())
                        + (log.status() == null ? "" : " | " + log.status())
                        + (log.notes() == null ? "" : " | " + log.notes()))
                        .reduce((a, b) -> a + "\n" + b).orElse(""));
    }

    private void updateCountdown() {
        if (purchaseOrder == null || purchaseOrder.getDeliveryDate() == null) {
            countdownLabel.setText("Delivery date not set");
            return;
        }
        LocalDateTime deadline = purchaseOrder.getDeliveryDate().plusDays(1).atStartOfDay();
        java.time.Duration remaining = java.time.Duration.between(LocalDateTime.now(), deadline);
        if (remaining.isNegative()) {
            countdownLabel.setText("OVERDUE");
            return;
        }
        long days = remaining.toDays();
        long hours = remaining.toHoursPart();
        long minutes = remaining.toMinutesPart();
        long seconds = remaining.toSecondsPart();
        countdownLabel.setText(String.format("%d days %02d:%02d:%02d remaining", days, hours, minutes, seconds));
    }

    @FXML
    private void backToTracking() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/aarudh/export_management/po/po-tracking.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) poHeading.getScene().getWindow();
            stopCountdown();
            stage.setScene(new Scene(root));
            stage.setTitle("Aarudh Export - PO Tracking");
        } catch (IOException e) {
            showError(e.getMessage());
        }
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void stopCountdown() {
        if (countdown != null) countdown.stop();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Operation failed");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
