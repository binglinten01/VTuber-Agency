package com.vtuberagency.ui;

import com.vtuberagency.controller.AuthController;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController implements Initializable {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private final AuthController auth = new AuthController();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        
    }

    @FXML
    private void handleLogin() {
        String result = auth.login(
            usernameField.getText(),
            passwordField.getText()
        );
        errorLabel.setText(result);
    }
}