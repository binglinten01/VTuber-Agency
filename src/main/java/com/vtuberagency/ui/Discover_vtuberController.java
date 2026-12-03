package com.vtuberagency.ui;

import com.vtuberagency.model.User;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.ui.DiscoveryOperations.Snapshot;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import javafx.concurrent.Task;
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
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Frontend discovery view; saved follows await FAN-BACKEND-TODO.md. */
public class Discover_vtuberController implements Initializable {
    @FXML private Label fanNameLabel;
    @FXML private Label fanProfileNameLabel;
    @FXML private Label fanAvatarLabel;
    @FXML private VBox creatorRows;
    @FXML private Label creatorSummaryLabel;
    @FXML private VBox creatorsStatusBox;
    @FXML private Label creatorsStatusLabel;
    @FXML private ProgressIndicator creatorsProgress;
    @FXML private TextField creatorSearchField;
    @FXML private Button searchButton;
    @FXML private Button clearSearchButton;
    @FXML private Button refreshButton;
    @FXML private Label discoveryFeedbackLabel;

    private final DiscoveryOperations suppliedOperations;
    private DiscoveryOperations operations;
    private User pageUser;
    private List<Vtuber> allVtubers = new ArrayList<>();
    private Set<Integer> followedVtuberIds = new HashSet<>();
    private Task<?> activeTask;
    private String loadedQuery = "";
    private boolean requiresReload = true;
    private boolean closed;

    public Discover_vtuberController() { this(null); }

    /** An alternate source supports verification without a live database. */
    public Discover_vtuberController(DiscoveryOperations operations) {
        this.suppliedOperations = operations;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showFanProfile(null);
        creatorSearchField.textProperty().addListener((observable, oldText, newText) -> {
            if (newText.isBlank() && oldText != null && !oldText.isBlank() && activeTask == null) {
                refreshVtubers();
            }
        });
        try {
            pageUser = SessionContext.requireFan();
            showFanProfile(pageUser.getUsername());
            operations = suppliedOperations;
            if (operations == null) {
                showVtubersError("Discovery and saved follows are not available yet.");
                return;
            }
            refreshVtubers();
        } catch (SecurityException ex) {
            showVtubersError("Sign in as a fan to discover and follow VTubers.");
        }
    }

    public void showFanProfile(String displayName) {
        String name = displayName == null || displayName.isBlank() ? "Fan" : displayName.trim();
        fanNameLabel.setText(name);
        fanProfileNameLabel.setText(name);
        fanAvatarLabel.setText(getInitials(name));
    }

    /** Display only; requests supply the authenticated fan's saved follow IDs. */
    public void showVtubers(List<Vtuber> vtubers, List<Integer> followedIds) {
        allVtubers = new ArrayList<>(vtubers);
        followedVtuberIds = new HashSet<>(followedIds);
        renderVtubers();
    }

    private void renderVtubers() {
        creatorRows.getChildren().clear();
        for (boolean following : new boolean[] {true, false}) {
            for (Vtuber vtuber : allVtubers) {
                if (followedVtuberIds.contains(vtuber.getUserId()) == following) addCreatorRow(vtuber);
            }
        }
        int count = allVtubers.size();
        creatorSummaryLabel.setText(count + (count == 1 ? " creator" : " creators")
                + (loadedQuery.isBlank() ? "" : " matching your search")
                + " · " + followedVtuberIds.size() + " following in total");
        boolean empty = count == 0;
        setShown(creatorRows, !empty);
        creatorsStatusLabel.getStyleClass().remove("error-text");
        creatorsStatusLabel.setText(empty ? loadedQuery.isBlank()
                ? "No VTubers to discover yet." : "No VTubers match this stage name. Try another search." : "");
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

        boolean following = followedVtuberIds.contains(vtuber.getUserId());
        Button followButton = new Button(following ? "Following" : "Follow");
        followButton.setId("followVtuber-" + vtuber.getUserId());
        followButton.setMinHeight(36);
        followButton.setMinWidth(100);
        followButton.setAccessibleText((following ? "Unfollow " : "Follow ") + name);
        followButton.setAccessibleHelp(following ? "Stop following this creator." : "Save this creator to your follows.");
        if (following) followButton.getStyleClass().add("soft-action");
        followButton.setOnAction(event -> changeFollowing(vtuber.getUserId()));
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

    public void refreshVtubers() {
        if (activeTask != null || !hasCurrentSession() || operations == null) return;
        String query = creatorSearchField.getText().trim();
        showFeedback(null, false);
        showVtubersLoading();
        start(new LoadTask(query));
    }

    private void changeFollowing(int vtuberId) {
        if (operations == null || activeTask != null || requiresReload || !hasCurrentSession()) return;
        boolean following = !followedVtuberIds.contains(vtuberId);
        showFeedback(null, false);
        creatorsStatusLabel.getStyleClass().remove("error-text");
        creatorsStatusLabel.setText(following ? "Saving follow…" : "Saving unfollow…");
        setShown(creatorsProgress, true);
        setShown(creatorsStatusBox, true);
        // Read back the same search, even if the input contains an unsubmitted edit.
        start(new FollowTask(vtuberId, following, loadedQuery));
    }

    public void showVtubersLoading() {
        showVtubersStatus("Loading VTubers…", true, false);
    }

    public void showVtubersError(String message) {
        showVtubersStatus(message == null || message.isBlank()
                ? "Could not load VTubers. Try Refresh." : message, false, true);
    }

    private void showVtubersStatus(String message, boolean loading, boolean error) {
        requiresReload = true;
        allVtubers.clear();
        followedVtuberIds.clear();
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

    private void showFeedback(String message, boolean error) {
        discoveryFeedbackLabel.setText(message);
        discoveryFeedbackLabel.getStyleClass().remove("error-text");
        if (error) discoveryFeedbackLabel.getStyleClass().add("error-text");
        setShown(discoveryFeedbackLabel, message != null && !message.isBlank());
    }

    private void updateControls() {
        boolean disabled = operations == null || activeTask != null || !hasCurrentSession();
        creatorSearchField.setDisable(disabled);
        searchButton.setDisable(disabled);
        clearSearchButton.setDisable(disabled);
        refreshButton.setDisable(disabled);
        for (Node row : creatorRows.getChildren()) row.setDisable(disabled || requiresReload);
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canComplete(Task<?> task) {
        if (activeTask != task || closed) return false;
        if (!hasCurrentSession()) {
            deactivate();
            return false;
        }
        return true;
    }

    private void start(Task<?> task) {
        activeTask = task;
        updateControls();
        FanRequestQueue.execute(task);
    }

    private void applySnapshot(Snapshot snapshot, String query) {
        loadedQuery = query;
        requiresReload = false;
        showFanProfile(snapshot.fanName());
        showVtubers(snapshot.creators(), new ArrayList<>(snapshot.followedIds()));
    }

    private void deactivate() {
        closed = true;
        if (activeTask != null) {
            Task<?> task = activeTask;
            activeTask = null;
            // A running operation may still finish; cancellation discards this page's result.
            task.cancel(false);
        }
        updateControls();
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private class LoadTask extends Task<Snapshot> {
        private final String query;
        LoadTask(String query) { this.query = query; }
        @Override protected Snapshot call() throws Exception {
            if (isCancelled()) return null;
            return operations.load(query);
        }
        @Override protected void succeeded() {
            if (!canComplete(this)) return;
            activeTask = null;
            applySnapshot(getValue(), query);
        }
        @Override protected void failed() {
            if (!canComplete(this)) return;
            activeTask = null;
            showVtubersError("Could not load VTubers and saved follows. Try Refresh.");
        }
    }

    private record FollowResult(boolean confirmed, Snapshot snapshot) {}

    private class FollowTask extends Task<FollowResult> {
        private final int vtuberId;
        private final boolean following;
        private final String query;
        FollowTask(int vtuberId, boolean following, String query) {
            this.vtuberId = vtuberId;
            this.following = following;
            this.query = query;
        }
        @Override protected FollowResult call() throws Exception {
            if (isCancelled()) return null;
            boolean saved = operations.setFollowing(vtuberId, following);
            if (isCancelled()) return null;
            Snapshot snapshot = null;
            try { snapshot = operations.load(query); } catch (Exception ex) { /* Keep the action outcome. */ }
            return new FollowResult(saved, snapshot);
        }
        @Override protected void succeeded() {
            if (!canComplete(this)) return;
            activeTask = null;
            FollowResult result = getValue();
            if (result.snapshot() != null) applySnapshot(result.snapshot(), query);
            else {
                requiresReload = true;
                setShown(creatorsProgress, false);
                setShown(creatorsStatusBox, false);
            }
            if (result.confirmed()) {
                String message = following ? "Follow saved." : "Unfollow saved.";
                if (result.snapshot() == null) message += " The list could not refresh. Refresh before another change.";
                showFeedback(message, result.snapshot() == null);
            } else {
                requiresReload = true;
                showFeedback("Change not confirmed. Refresh before trying again.", true);
            }
            updateControls();
            Node button = creatorRows.lookup("#followVtuber-" + vtuberId);
            if (button != null && !requiresReload) button.requestFocus();
        }
        @Override protected void failed() {
            if (!canComplete(this)) return;
            activeTask = null;
            requiresReload = true;
            setShown(creatorsProgress, false);
            setShown(creatorsStatusBox, false);
            showFeedback("The change may have been saved, but its result could not be loaded. Refresh before trying again.", true);
            updateControls();
        }
    }

    @FXML private void handleSearch() { refreshVtubers(); }
    @FXML private void handleRefresh() { refreshVtubers(); }
    @FXML private void handleClearSearch() {
        creatorSearchField.clear();
        refreshVtubers();
    }

    @FXML
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_stream_schedule.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_polls.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML private void handleLogout(ActionEvent event) { LogoutNavigation.logout(event, this::deactivate); }
}
