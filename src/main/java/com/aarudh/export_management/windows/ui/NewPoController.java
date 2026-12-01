package com.aarudh.export_management.windows.ui;

import com.aarudh.export_management.windows.client.PurchaseOrderApiClient;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.stage.Stage;
import com.aarudh.export_management.model.enums.OrderType;

import java.math.BigDecimal;

public class NewPoController {

    @FXML
    private TextField poNumberField;

    @FXML
    private DatePicker deliveryDatePicker;

    @FXML
    private ComboBox<OrderType> orderTypeComboBox;

    @FXML
    private TextField allocatedAmountField;

    private final PurchaseOrderApiClient apiClient =
            new PurchaseOrderApiClient();

    @FXML
    private void initialize() {
        orderTypeComboBox.getItems().setAll(OrderType.values());
        orderTypeComboBox.setValue(OrderType.DOMESTIC);
        allocatedAmountField.setText("0");
    }

    @FXML
    private void cancel() throws Exception {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/aarudh/export_management/po/po-tracking.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) poNumberField.getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.setTitle("Aarudh Export - PO Tracking");
    }

    @FXML
    private void createPo() {
        String poNumber = poNumberField.getText().trim();
        var deliveryDate = deliveryDatePicker.getValue();
        if (poNumber.isEmpty() || deliveryDate == null) {
            showError("PO number and delivery date are required.");
            return;
        }
        try {
            apiClient.createPurchaseOrder(poNumber,
                    deliveryDate.toString(),
                    orderTypeComboBox.getValue(),
                    new BigDecimal(allocatedAmountField.getText().trim()));

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("PO: "+ poNumber +"is created.");
            alert.setHeaderText(null);
            alert.setContentText("Purchase Order created successfully.");
            alert.showAndWait();
            showPoTrackingScreen();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Unable to create PO");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showPoTrackingScreen() throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/aarudh/export_management/po/po-tracking.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) poNumberField.getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.setTitle("Aarudh Export - PO Tracking");
    }
}