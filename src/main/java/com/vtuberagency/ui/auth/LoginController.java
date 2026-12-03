package com.vtuberagency.ui.auth;

import com.vtuberagency.controller.AuthController;
import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Frontend adapter for the existing synchronous, session-writing login API. */
public class LoginController implements Initializable {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private Hyperlink registerLink;

    private boolean submitting;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        errorLabel.setText("");
        setSubmitting(false);
    }

    @FXML
    private void handleLogin() {
        if (submitting) {
            return;
        }
        SessionContext.clear();
        String username = usernameField.getText();
        String password = passwordField.getText();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            showLoginError("Enter your username and password.");
            return;
        }
        Scene scene = usernameField.getScene();
        if (scene == null) {
            showLoginError("Login is not attached to a window.");
            return;
        }
        setSubmitting(true);
        errorLabel.setText("");
        try {
            String message = requestLogin(username, password);
            User user = SessionContext.getUser();
            if (user == null) {
                showLoginError(message);
                return;
            }
            Parent root = loadWorkspace(user);
            scene.setRoot(root);
            passwordField.clear();
        } catch (IOException | RuntimeException ex) {
            SessionContext.clear();
            showLoginError("Could not complete sign-in. Please try again.");
        } finally {
            setSubmitting(false);
        }
    }

    /** Delegates authentication to the backend; protected allows controlled UI tests. */
    protected String requestLogin(String username, String password) {
        return AuthController.login(username, password);
    }

    /** Load before replacing Login so a missing/broken page can recover on this screen. */
    protected Parent loadWorkspace(User user) throws IOException {
        if (user == null || user.getRole() == null) {
            throw new IllegalArgumentException("A verified user and role are required.");
        }
        String path;
        switch (user.getRole()) {
            case FAN:
                path = "/fxml/fan_discover_vtuber.fxml";
                break;
            case VTUBER:
                path = "/fxml/vtuber_proposal.fxml";
                break;
            case MANAGER:
                path = "/fxml/Manager-Review-proposals.fxml";
                break;
            default:
                throw new IllegalArgumentException("Unsupported role.");
        }
        URL resource = getClass().getResource(path);
        if (resource == null) {
            throw new IOException("Workspace resource is missing.");
        }
        return FXMLLoader.load(resource);
    }

    private void setSubmitting(boolean value) {
        submitting = value;
        usernameField.setDisable(value);
        passwordField.setDisable(value);
        loginButton.setDisable(value);
        registerLink.setDisable(value);
    }

    private void showLoginError(String message) {
        if (message == null || message.isBlank()) {
            message = "Sign-in failed. Please try again.";
        }
        errorLabel.setText(message);
        passwordField.clear();
        if (usernameField.getText() == null || usernameField.getText().isBlank()) {
            usernameField.requestFocus();
        } else {
            passwordField.requestFocus();
        }
    }

    @FXML
    private void handleOpenRegister(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/Register.fxml"));
        SessionContext.clear();
        Node clickedButton = (Node) event.getSource();
        Scene currentScene = clickedButton.getScene();
        currentScene.setRoot(root);
    }
}
