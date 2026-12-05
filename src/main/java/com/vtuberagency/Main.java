package com.vtuberagency;

import java.io.IOException;
import java.sql.Connection;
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
    private Connection startupConnection;
    private SQLException startupConnectionError;

    @Override
    public void init() {
        try {
            startupConnection = connect.getConnection();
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

        Parent root = FXMLLoader.load(Main.class.getResource("/fxml/login.fxml"));

        stage.setTitle("VTuber Agency");
        stage.setScene(new Scene(root, 1280, 800));
        stage.show();
    }

    @Override
    public void stop() throws SQLException {
        if (startupConnection != null && !startupConnection.isClosed()) {
            startupConnection.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
