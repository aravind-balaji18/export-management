package com.aarudh.export_management;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class JavaFxApplication extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        com.aarudh.export_management.windows.ui.MorningReminder.start();
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/aarudh/export_management/po/po-tracking.fxml"));
        Scene scene = new Scene(loader.load());
        stage.setTitle("Aarudh Export - PO Tracking");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}