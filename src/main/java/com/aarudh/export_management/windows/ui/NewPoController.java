package com.aarudh.export_management.windows.ui;

import com.aarudh.export_management.windows.client.PurchaseOrderApiClient;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class NewPoController {

    @FXML
    private TextField poNumberField;

    @FXML
    private DatePicker deliveryDatePicker;

    private final PurchaseOrderApiClient apiClient =
            new PurchaseOrderApiClient();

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
        if (poNumber.isEmpty()) {
            System.out.println("PO Number is required");
            return;
        }
        try {
            apiClient.createPurchaseOrder(poNumber,
                    deliveryDate != null ? deliveryDate.toString() : null);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("PO: "+ poNumber +"is created.");
            alert.setHeaderText(null);
            alert.setContentText("Purchase Order created successfully.");
            alert.showAndWait();
            showPoTrackingScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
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