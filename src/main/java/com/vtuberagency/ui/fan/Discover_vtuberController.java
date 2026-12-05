package com.vtuberagency.ui.fan;

import com.vtuberagency.ui.fan.DiscoveryOperations;
import com.vtuberagency.controller.FanController;
import com.vtuberagency.model.User;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.ui.shared.LogoutNavigation;
import com.vtuberagency.ui.shared.ProfileController;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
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

/** Creator discovery and follow/unfollow actions using the existing fan business methods. */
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
    @FXML private Button viewProfileButton;
    @FXML private Label followFeedbackLabel;

    private final DiscoveryOperations suppliedOperations;
    private User pageUser;
    private List<Vtuber> allVtubers = new ArrayList<Vtuber>();
    private List<Integer> followedVtuberIds = new ArrayList<Integer>();
    private boolean followStateLoaded;
    private boolean requiresRefresh;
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

        Button followButton = new Button("Follow");
        followButton.setUserData(vtuber.getUserId());
        followButton.setAccessibleHelp("Creator: " + name + ". Follow to add, or unfollow to remove, this creator from Stream schedule.");
        followButton.setMinWidth(90);
        followButton.setOnAction(new FollowStatusAction());

        HBox row = new HBox(12, avatar, details, followButton);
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

    /** Reload creators and saved following status through the existing business methods. */
    public void refreshVtubers() {
        if (busy || !canApplyResponse()) {
            return;
        }
        busy = true;
        followStateLoaded = false;
        followedVtuberIds.clear();
        setShown(followFeedbackLabel, false);
        showVtubersLoading();
        try {
            requirePageSession();
            ArrayList<Vtuber> creators;
            ArrayList<Vtuber> followed = new ArrayList<Vtuber>();
            if (suppliedOperations == null) {
                creators = FanController.getAllVTubers();
                if (!canApplyResponse()) {
                    return;
                }
                followed = FanController.getFollowedVTubers();
            } else {
                // Alternate list-only sources do not enable real follow/unfollow writes.
                creators = suppliedOperations.load();
            }
            if (canApplyResponse()) {
                for (Vtuber creator : followed) {
                    followedVtuberIds.add(creator.getUserId());
                }
                followStateLoaded = suppliedOperations == null;
                requiresRefresh = false;
                showFanProfile(pageUser.getUsername());
                showVtubers(creators);
            }
        } catch (Exception ex) {
            if (canApplyResponse()) {
                followStateLoaded = false;
                showVtubersError("Could not load creators and following status. Try Refresh.");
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
        boolean unavailable = busy || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        viewProfileButton.setDisable(unavailable);
        for (Node node : creatorRows.getChildren()) {
            HBox row = (HBox) node;
            for (Node child : row.getChildren()) {
                if (child instanceof Button) {
                    Button button = (Button) child;
                    int creatorId = (Integer) button.getUserData();
                    boolean following = followedVtuberIds.contains(creatorId);
                    button.setText(following ? "Unfollow" : "Follow");
                    button.setDisable(unavailable || !followStateLoaded || requiresRefresh);
                }
            }
        }
    }

    private void changeFollowStatus(int vtuberId) {
        if (busy || !canApplyResponse() || !followStateLoaded || requiresRefresh) {
            return;
        }
        Vtuber selected = null;
        for (Vtuber creator : allVtubers) {
            if (creator.getUserId() == vtuberId) {
                selected = creator;
                break;
            }
        }
        if (selected == null) {
            return;
        }
        boolean unfollowing = followedVtuberIds.contains(vtuberId);
        busy = true;
        setShown(followFeedbackLabel, false);
        updateControls();
        try {
            requirePageSession();
            boolean saved;
            if (unfollowing) {
                saved = FanController.unfollowVTuber(vtuberId);
            } else {
                saved = FanController.followVTuber(vtuberId);
            }
            if (!canApplyResponse()) {
                return;
            }
            if (saved) {
                if (unfollowing) {
                    followedVtuberIds.remove(Integer.valueOf(vtuberId));
                    showFollowFeedback("You have unfollowed " + getDisplayName(selected)
                            + ". Open or Refresh Stream schedule to update your creator choices.", false);
                } else {
                    followedVtuberIds.add(vtuberId);
                    showFollowFeedback("You are now following " + getDisplayName(selected)
                            + ". Open Stream schedule to view their upcoming streams.", false);
                }
            } else {
                showUnconfirmedChange(unfollowing);
            }
        } catch (Exception ex) {
            if (canApplyResponse()) {
                showUnconfirmedChange(unfollowing);
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    private void showUnconfirmedChange(boolean unfollowing) {
        // A failed response does not confirm the saved state.
        // Require a fresh read before allowing another attempt; never repeat the write automatically.
        requiresRefresh = true;
        String action = "Follow";
        if (unfollowing) {
            action = "Unfollow";
        }
        showFollowFeedback(action + " could not be confirmed. Refresh to check your following list before trying again.", true);
    }

    private void showFollowFeedback(String message, boolean error) {
        followFeedbackLabel.setText(message);
        followFeedbackLabel.getStyleClass().remove("error-text");
        if (error) {
            followFeedbackLabel.getStyleClass().add("error-text");
        }
        setShown(followFeedbackLabel, true);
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
            followStateLoaded = false;
            followedVtuberIds.clear();
            setShown(followFeedbackLabel, false);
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
    private void handleOpenProfile(ActionEvent event) throws IOException {
        if (busy || !hasCurrentSession()) {
            return;
        }
        ProfileController.open(event, "/fxml/fan_discover_vtuber.fxml", new PageExitAction());
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new PageExitAction());
    }

    private class PageExitAction implements Runnable {
        @Override
        public void run() {
            deactivate();
        }
    }

    private class FollowStatusAction implements EventHandler<ActionEvent> {
        @Override
        public void handle(ActionEvent event) {
            Button clickedButton = (Button) event.getSource();
            int vtuberId = (Integer) clickedButton.getUserData();
            changeFollowStatus(vtuberId);
        }
    }
}
