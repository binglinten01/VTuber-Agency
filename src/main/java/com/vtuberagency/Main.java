package com.vtuberagency;

import java.io.IOException;
import java.sql.SQLException;
import com.vtuberagency.database.connect;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class Main extends Application {
    private SQLException startupConnectionError;
    private boolean uiPreview;

    @Override
    public void init() {
        uiPreview = getParameters().getRaw().contains("--ui-preview"); //run this when you dont want to connect the db
        if (uiPreview) {
            return;
        }
        try {
            connect.getConnection();
        } catch (SQLException e) {
            startupConnectionError = e;
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        if (startupConnectionError != null) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database connection failed");
            alert.setHeaderText("Unable to connect to PostgreSQL");
            alert.setContentText("Check that PostgreSQL is running and your .env settings are correct, then restart the app.");
            alert.showAndWait();
            Platform.exit();
            return;
        }

        Parent root = FXMLLoader.load(
            Main.class.getResource(uiPreview
                    ? "/fxml/Manager-Review-proposals.fxml"
                    : "/fxml/login.fxml")
        );

        if (uiPreview) {
            stage.setTitle("VTuber Agency · UI preview");
        } else {
            stage.setTitle("VTuber Agency");
        }
        stage.setScene(new Scene(root, 1280, 800));
        stage.show();
    }

    @Override
    public void stop() throws SQLException {
        if (!uiPreview) {
            connect.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
