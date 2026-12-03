package com.vtuberagency.ui.auth;

import com.vtuberagency.controller.AuthController;
import com.vtuberagency.model.UserRole;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Frontend adapter for the existing synchronous registration API. */
public class RegisterController implements Initializable {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<UserRole> roleComboBox;
    @FXML private Label errorLabel;
    @FXML private Label successLabel;
    @FXML private Button registerButton;
    @FXML private Hyperlink loginLink;

    private boolean submitting;
    private boolean registered;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        roleComboBox.getItems().setAll(UserRole.values());
        roleComboBox.setValue(UserRole.FAN);
        registered = false;
        errorLabel.setText("");
        successLabel.setText("");
        successLabel.setVisible(false);
        successLabel.setManaged(false);
        setSubmitting(false);
    }

    @FXML
    private void handleRegister() {
        if (submitting || registered) {
            return;
        }
        String username = usernameField.getText();
        String password = passwordField.getText();
        UserRole role = roleComboBox.getValue();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            showRegistrationError("Enter a username and password.");
            return;
        }
        if (role == null) {
            showRegistrationError("Choose an account role.");
            return;
        }
        if (usernameField.getScene() == null) {
            showRegistrationError("Registration is not attached to a window.");
            return;
        }
        errorLabel.setText("");
        setSubmitting(true);
        try {
            String message = requestRegistration(username, password, role);
            showRegistrationResult(message);
        } catch (RuntimeException ex) {
            showRegistrationError("Could not confirm registration. Try logging in before registering again.");
        } finally {
            passwordField.clear();
            setSubmitting(false);
        }
    }

    /** Delegates account creation to the backend; tests may override this boundary. */
    protected String requestRegistration(String username, String password, UserRole role) {
        return AuthController.register(username, password, role);
    }

    private void showRegistrationResult(String message) {
        // The current backend reports success through this exact String.
        if ("Registered successfully.".equals(message)) {
            registered = true;
            errorLabel.setText("");
            successLabel.setText("Account created. Select Log in to sign in.");
            successLabel.setVisible(true);
            successLabel.setManaged(true);
        } else {
            showRegistrationError(message);
        }
    }

    private void setSubmitting(boolean value) {
        submitting = value;
        usernameField.setDisable(value || registered);
        passwordField.setDisable(value || registered);
        roleComboBox.setDisable(value || registered);
        registerButton.setDisable(value || registered);
        loginLink.setDisable(value);
    }

    private void showRegistrationError(String message) {
        if (message == null || message.isBlank()) {
            message = "Registration failed. Please try again.";
        }
        errorLabel.setText(message);
        passwordField.clear();
    }

    @FXML
    private void handleOpenLogin() {
        if (submitting) {
            return;
        }
        Scene currentScene = usernameField.getScene();
        if (currentScene == null) {
            showRegistrationError("Registration is not attached to a window.");
            return;
        }
        try {
            Parent root = loadLogin();
            currentScene.setRoot(root);
            passwordField.clear();
        } catch (IOException | RuntimeException ex) {
            if (registered) {
                showRegistrationError("Your account is created, but Login could not be opened. Try Log in again.");
            } else {
                showRegistrationError("Could not open Login. Please try the link again.");
            }
        }
    }

    /** Load before replacing Register so a missing/broken Login page can recover. */
    protected Parent loadLogin() throws IOException {
        URL resource = getClass().getResource("/fxml/login.fxml");
        if (resource == null) {
            throw new IOException("Login resource is missing.");
        }
        return FXMLLoader.load(resource);
    }
}
