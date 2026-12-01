package com.aarudh.export_management.windows.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.util.Duration;

import java.awt.Toolkit;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.lang.ref.WeakReference;

public final class MorningReminder {
    private static LocalDate lastReminderDate;
    private static Timeline timeline;
    private static final List<WeakReference<Button>> reminderButtons = new ArrayList<>();

    private MorningReminder() {
    }

    public static void start() {
        if (timeline != null) return;
        timeline = new Timeline(new KeyFrame(Duration.minutes(1), event -> check()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
        check();
    }

    public static boolean hasFiredToday() {
        return LocalDate.now().equals(lastReminderDate);
    }

    public static void highlight(Button... buttons) {
        for (Button button : buttons) {
            boolean registered = reminderButtons.stream().anyMatch(reference -> reference.get() == button);
            if (!registered) reminderButtons.add(new WeakReference<>(button));
        }
        if (!hasFiredToday()) return;
        applyHighlight();
    }

    private static void applyHighlight() {
        String style = "-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold;";
        reminderButtons.removeIf(reference -> reference.get() == null);
        for (WeakReference<Button> reference : reminderButtons) {
            reference.get().setStyle(style);
        }
    }

    private static void check() {
        LocalDate today = LocalDate.now();
        if (LocalDateTime.now().toLocalTime().isBefore(LocalTime.of(9, 0))
                || today.equals(lastReminderDate)) return;
        lastReminderDate = today;
        applyHighlight();
        Toolkit.getDefaultToolkit().beep();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Morning Production Reminder");
        alert.setHeaderText("Production updates are due");
        alert.setContentText("Review Yarn Despatched, Weaving Production, and Material Status.");
        alert.show();
    }
}
