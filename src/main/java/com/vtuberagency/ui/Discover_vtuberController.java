package com.vtuberagency.ui;

import com.vtuberagency.model.User;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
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
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Read-only creator list; typed backend loading is tracked in FAN-BACKEND-TODO.md. */
public class Discover_vtuberController implements Initializable {
    @FXML private Label fanNameLabel;
    @FXML private Label fanProfileNameLabel;
    @FXML private Label fanAvatarLabel;
    @FXML private VBox creatorRows;
    @FXML private Label creatorSummaryLabel;
    @FXML private VBox creatorsStatusBox;
    @FXML private Label creatorsStatusLabel;
    @FXML private ProgressIndicator creatorsProgress;
    @FXML private Button refreshButton;

    private final DiscoveryOperations suppliedOperations;
    private User pageUser;
    private List<Vtuber> allVtubers = new ArrayList<Vtuber>();
    private boolean busy;
    private boolean closed;

    public Discover_vtuberController() { this(null); }

    /** An alternate source supports verification without a live database. */
    public Discover_vtuberController(DiscoveryOperations operations) {
        this.suppliedOperations = operations;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showFanProfile(null);
        try {
            pageUser = SessionContext.requireFan();
            showFanProfile(pageUser.getUsername());
            if (suppliedOperations == null) {
                showVtubersError("The creator list is not available yet.");
                return;
            }
            refreshVtubers();
        } catch (SecurityException ex) {
            showVtubersError("Sign in as a fan to view creators.");
        }
    }

    public void showFanProfile(String displayName) {
        String name = displayName == null || displayName.isBlank() ? "Fan" : displayName.trim();
        fanNameLabel.setText(name);
        fanProfileNameLabel.setText(name);
        fanAvatarLabel.setText(getInitials(name));
    }

    /** Display only; a read source supplies all creators in display order. */
    public void showVtubers(List<Vtuber> vtubers) {
        if (vtubers == null) {
            throw new IllegalArgumentException("Creator results must not be null.");
        }
        ArrayList<Vtuber> copy = new ArrayList<Vtuber>();
        for (Vtuber vtuber : vtubers) {
            if (vtuber == null) {
                throw new IllegalArgumentException("Creator results must not contain null.");
            }
            copy.add(vtuber);
        }
        allVtubers = copy;
        renderVtubers();
    }

    private void renderVtubers() {
        creatorRows.getChildren().clear();
        for (Vtuber vtuber : allVtubers) {
            addCreatorRow(vtuber);
        }
        int count = allVtubers.size();
        creatorSummaryLabel.setText(count + (count == 1 ? " creator" : " creators"));
        boolean empty = count == 0;
        setShown(creatorRows, !empty);
        creatorsStatusLabel.getStyleClass().remove("error-text");
        creatorsStatusLabel.setText(empty ? "No VTubers to discover yet." : "");
        setShown(creatorsProgress, false);
        setShown(creatorsStatusBox, empty);
        updateControls();
    }

    private void addCreatorRow(Vtuber vtuber) {
        String name = getDisplayName(vtuber);
        Label avatar = new Label(getInitials(name));
        avatar.getStyleClass().addAll("avatar", "blue");
        avatar.setMinWidth(36);
        Label nameLabel = new Label(name);
        nameLabel.setMinWidth(0);
        nameLabel.setWrapText(true);
        nameLabel.getStyleClass().add("bold-label");
        Label username = new Label(vtuber.getUsername() == null ? "" : "@" + vtuber.getUsername());
        username.setMinWidth(0);
        username.setWrapText(true);
        username.getStyleClass().add("muted-text");
        VBox details = new VBox(4, nameLabel, username);
        details.setMinWidth(0);
        details.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox row = new HBox(12, avatar, details);
        row.setUserData(vtuber.getUserId());
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(76);
        row.setMinWidth(0);
        row.getStyleClass().add("stream-line");
        creatorRows.getChildren().add(row);
    }

    private String getDisplayName(Vtuber vtuber) {
        String name = vtuber.getStageName();
        if (name == null || name.isBlank()) name = vtuber.getUsername();
        return name == null || name.isBlank() ? "VTuber " + vtuber.getUserId() : name.trim();
    }

    private String getInitials(String name) {
        String[] words = name.trim().split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials += last.substring(0, last.offsetByCodePoints(0, 1));
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    /** Requests one read only; normal production loading awaits the typed backend method. */
    public void refreshVtubers() {
        if (busy || !hasCurrentSession() || suppliedOperations == null) {
            return;
        }
        busy = true;
        showVtubersLoading();
        try {
            requirePageSession();
            ArrayList<Vtuber> creators = suppliedOperations.load();
            if (canApplyResponse()) {
                showFanProfile(pageUser.getUsername());
                showVtubers(creators);
            }
        } catch (Exception ex) {
            if (canApplyResponse()) {
                showVtubersError("Could not load creators. Try Refresh.");
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    public void showVtubersLoading() {
        showVtubersStatus("Loading VTubers…", true, false);
    }

    public void showVtubersError(String message) {
        showVtubersStatus(message == null || message.isBlank()
                ? "Could not load VTubers. Try Refresh." : message, false, true);
    }

    private void showVtubersStatus(String message, boolean loading, boolean error) {
        allVtubers.clear();
        creatorRows.getChildren().clear();
        setShown(creatorRows, false);
        creatorSummaryLabel.setText("");
        creatorsStatusLabel.setText(message);
        creatorsStatusLabel.getStyleClass().remove("error-text");
        if (error) creatorsStatusLabel.getStyleClass().add("error-text");
        setShown(creatorsProgress, loading);
        setShown(creatorsStatusBox, true);
        updateControls();
    }

    private void updateControls() {
        refreshButton.setDisable(suppliedOperations == null || busy || !hasCurrentSession());
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private void requirePageSession() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Creator requests must run on the JavaFX thread.");
        }
        if (!hasCurrentSession()) {
            throw new SecurityException("The fan session changed.");
        }
    }

    private boolean canApplyResponse() {
        if (closed) {
            return false;
        }
        if (!hasCurrentSession()) {
            deactivate();
            showFanProfile(null);
            showVtubersError("Your session changed. Sign in as a fan to view creators.");
            return false;
        }
        return true;
    }

    private void deactivate() {
        closed = true;
        updateControls();
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    @FXML private void handleRefresh() { refreshVtubers(); }

    @FXML
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_stream_schedule.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new DiscoveryLogoutAction());
    }

    private class DiscoveryLogoutAction implements Runnable {
        @Override
        public void run() {
            deactivate();
        }
    }
}
