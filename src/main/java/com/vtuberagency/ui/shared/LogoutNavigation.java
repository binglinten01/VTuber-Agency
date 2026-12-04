package com.vtuberagency.ui.shared;

import com.vtuberagency.controller.AuthController;
import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;

/** Shared sign-out navigation for workspace controllers, called on the JavaFX thread. */
public final class LogoutNavigation {
    private LogoutNavigation() {}

    public static void logout(ActionEvent event) {
        logout(event, () -> {});
    }

    /** Page cleanup runs only after Login has loaded successfully. */
    public static void logout(ActionEvent event, Runnable beforeLogout) {
        Scene scene = ((Node) event.getSource()).getScene();
        Parent login;
        try {
            login = FXMLLoader.load(LogoutNavigation.class.getResource("/fxml/login.fxml"));
        } catch (IOException | RuntimeException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Log out failed");
            alert.setHeaderText("Could not open Login");
            alert.setContentText("Log out did not complete. Please try again.");
            if (scene.getWindow() != null) {
                alert.initOwner(scene.getWindow());
            }
            alert.showAndWait();
            return;
        }

        beforeLogout.run();
        AuthController.logout();
        scene.setRoot(login);
    }
}
