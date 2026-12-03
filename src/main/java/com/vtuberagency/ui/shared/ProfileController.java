package com.vtuberagency.ui.shared;

import com.vtuberagency.ui.shared.LogoutNavigation;
import com.vtuberagency.controller.FanController;
import com.vtuberagency.controller.ManagerController;
import com.vtuberagency.controller.VtuberController;
import com.vtuberagency.model.Fan;
import com.vtuberagency.model.Manager;
import com.vtuberagency.model.User;
import com.vtuberagency.model.UserRole;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Read-only profile view using the existing role-specific business methods. */
public class ProfileController implements Initializable {
    @FXML private Label workspaceLabel;
    @FXML private Label profileNameLabel;
    @FXML private Label profileRoleLabel;
    @FXML private Label profileAvatarLabel;
    @FXML private VBox profileFields;
    @FXML private Label profileStatusLabel;
    @FXML private Button refreshButton;
    @FXML private Button backButton;

    private User pageUser;
    private String returnPath;
    private boolean busy;
    private boolean closed;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        pageUser = SessionContext.getUser();
        if (pageUser == null || pageUser.getRole() == null) {
            pageUser = null;
            showStatus("Sign in to view your profile.", true);
        } else {
            returnPath = defaultWorkspace(pageUser.getRole());
            showIdentity(pageUser);
            showStatus("Press Refresh to load your profile.", false);
        }
        updateControls();
    }

    /** Load the view first, retire the previous page, then call the session-replacing profile API. */
    public static void open(ActionEvent event, String returnPath, Runnable beforeOpen) throws IOException {
        FXMLLoader loader = new FXMLLoader(ProfileController.class.getResource("/fxml/profile.fxml"));
        Parent root = loader.load();
        ProfileController controller = loader.getController();
        controller.returnPath = returnPath;
        Node source = (Node) event.getSource();
        beforeOpen.run();
        source.getScene().setRoot(root);
        controller.refreshProfile();
    }

    public void refreshProfile() {
        if (busy || !canUsePage()) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Profile requests must run on the JavaFX thread.");
        }
        busy = true;
        profileFields.getChildren().clear();
        setShown(profileFields, false);
        showStatus("Loading profile...", false);
        updateControls();
        try {
            User previousUser = pageUser;
            User profile = requestProfile(previousUser.getRole());
            if (closed) {
                return;
            }
            // Each existing getProfile method intentionally replaces SessionContext's user object.
            if (profile == null || SessionContext.getUser() != profile
                    || profile.getUserId() != previousUser.getUserId()
                    || profile.getRole() != previousUser.getRole()) {
                sessionChanged();
                return;
            }
            pageUser = profile;
            showIdentity(profile);
            showProfile(profile);
            setShown(profileStatusLabel, false);
        } catch (Exception ex) {
            if (canUsePage()) {
                profileFields.getChildren().clear();
                setShown(profileFields, false);
                showStatus("Could not load your profile. Try Refresh.", true);
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    private User requestProfile(UserRole role) {
        switch (role) {
            case FAN:
                return FanController.getProfile();
            case VTUBER:
                return VtuberController.getProfile();
            case MANAGER:
                return ManagerController.getProfile();
            default:
                throw new SecurityException("Unsupported account role.");
        }
    }

    private void showProfile(User profile) {
        addField("Account ID", Integer.toString(profile.getUserId()));
        addField("Username", profile.getUsername());
        addField("Role", roleName(profile.getRole()));
        switch (profile.getRole()) {
            case FAN:
                Fan fan = (Fan) profile;
                addField("Display name", fan.getDisplayName());
                break;
            case VTUBER:
                Vtuber vtuber = (Vtuber) profile;
                addField("Stage name", vtuber.getStageName());
                addField("Talent status", vtuber.getStatus() == null ? null : vtuber.getStatus().name());
                addField("Debut date", formatDate(vtuber.getDebutDate()));
                addField("Followers", numberText(vtuber.getFollowerCount()));
                addField("Assigned manager ID", vtuber.getManagerId() == null
                        ? "Not assigned" : vtuber.getManagerId().toString());
                break;
            case MANAGER:
                Manager manager = (Manager) profile;
                addField("Hire date", formatDate(manager.getHireDate()));
                addField("Salary", manager.getSalary() == null ? null
                        : String.format(Locale.ENGLISH, "%,.2f", manager.getSalary()));
                addField("Assigned talents", numberText(manager.getNumberOfTalents()));
                break;
        }
        setShown(profileFields, true);
    }

    private void addField(String name, String value) {
        Label caption = new Label(name);
        caption.setMinWidth(170);
        caption.setPrefWidth(170);
        caption.setWrapText(true);
        caption.getStyleClass().add("muted-text");
        Label detail = new Label(textOr(value, "Not provided"));
        detail.setMinWidth(0);
        detail.setMaxWidth(Double.MAX_VALUE);
        detail.setWrapText(true);
        detail.getStyleClass().add("bold-label");
        HBox.setHgrow(detail, Priority.ALWAYS);
        HBox row = new HBox(20, caption, detail);
        row.setUserData(name);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(54);
        row.getStyleClass().add("stream-line");
        profileFields.getChildren().add(row);
    }

    private void showIdentity(User user) {
        String name = textOr(user.getUsername(), "Account");
        profileNameLabel.setText(name);
        profileRoleLabel.setText(roleName(user.getRole()));
        workspaceLabel.setText(roleName(user.getRole()).toUpperCase(Locale.ROOT) + " WORKSPACE");
        profileAvatarLabel.setText(name.substring(0, name.offsetByCodePoints(0, 1))
                .toUpperCase(Locale.ROOT));
    }

    private String formatDate(Date date) {
        // These are calendar dates, including java.sql.Date values returned by the existing backend.
        return date == null ? null : new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).format(date);
    }

    private String numberText(Number number) {
        return number == null ? null : number.toString();
    }

    private String textOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String roleName(UserRole role) {
        switch (role) {
            case FAN: return "Fan";
            case VTUBER: return "VTuber";
            case MANAGER: return "Manager";
            default: return "Account";
        }
    }

    private String defaultWorkspace(UserRole role) {
        switch (role) {
            case FAN: return "/fxml/fan_discover_vtuber.fxml";
            case VTUBER: return "/fxml/vtuber_proposal.fxml";
            case MANAGER: return "/fxml/Manager-Review-proposals.fxml";
            default: throw new SecurityException("Unsupported account role.");
        }
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canUsePage() {
        if (closed || pageUser == null) {
            return false;
        }
        if (!hasCurrentSession()) {
            sessionChanged();
            return false;
        }
        return true;
    }

    private void sessionChanged() {
        closed = true;
        profileFields.getChildren().clear();
        setShown(profileFields, false);
        profileNameLabel.setText("Account");
        profileRoleLabel.setText("");
        profileAvatarLabel.setText("A");
        workspaceLabel.setText("ACCOUNT");
        showStatus("Your session changed. Sign in again to view your profile.", true);
        updateControls();
    }

    private void showStatus(String message, boolean error) {
        profileStatusLabel.setText(message);
        profileStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            profileStatusLabel.getStyleClass().add("error-text");
        }
        setShown(profileStatusLabel, true);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private void updateControls() {
        boolean unavailable = busy || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        backButton.setDisable(unavailable || returnPath == null);
    }

    private void deactivate() {
        closed = true;
        updateControls();
    }

    @FXML private void handleRefresh() { refreshProfile(); }

    @FXML
    private void handleBack(ActionEvent event) {
        if (busy || !canUsePage()) {
            return;
        }
        try {
            Parent root = FXMLLoader.load(getClass().getResource(returnPath));
            deactivate();
            ((Node) event.getSource()).getScene().setRoot(root);
        } catch (IOException | RuntimeException ex) {
            showStatus("Could not reopen your workspace. Try Back again.", true);
        }
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        if (!busy) {
            LogoutNavigation.logout(event, new PageExitAction());
        }
    }

    private class PageExitAction implements Runnable {
        @Override
        public void run() {
            deactivate();
        }
    }
}
