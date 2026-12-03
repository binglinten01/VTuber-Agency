package com.vtuberagency.ui.manager;

import com.vtuberagency.controller.ManagerController;
import com.vtuberagency.model.TalentStatus;
import com.vtuberagency.model.User;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.ui.LogoutNavigation;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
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
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

/** Reads the manager roster through the existing business API. Membership writes await backend support. */
public class Manager_Manage_vtuberController implements Initializable {
    @FXML private GridPane vtuberRosterGrid;
    @FXML private Label vtuberCountLabel;
    @FXML private Label rosterSummaryLabel;
    @FXML private Label rosterFooterLabel;
    @FXML private Label emptyRosterLabel;
    @FXML private Label rosterFeedbackLabel;
    @FXML private TextField vtuberSearchField;
    @FXML private Button refreshButton;
    @FXML private Button clearSearchButton;
    @FXML private ProgressIndicator rosterProgress;
    @FXML private Label managerNameLabel;
    @FXML private Label managerAvatarLabel;

    private final Callable<List<Vtuber>> rosterLoader;
    private List<Vtuber> allVtubers = new ArrayList<>();
    private User pageUser;
    private Task<List<Vtuber>> activeLoad;
    private boolean closed;

    public Manager_Manage_vtuberController() {
        this(ManagerController::getManagedVTubers);
    }

    /** An alternate read source can supply the same Vtuber display models. */
    public Manager_Manage_vtuberController(Callable<List<Vtuber>> rosterLoader) {
        this.rosterLoader = Objects.requireNonNull(rosterLoader);
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        vtuberSearchField.textProperty().addListener(new RosterSearchListener());
        showVtubers(List.of());
        try {
            pageUser = SessionContext.requireManager();
            String name = pageUser.getUsername();
            managerNameLabel.setText(name == null || name.isBlank() ? "Manager" : name);
            managerAvatarLabel.setText(getInitials(managerNameLabel.getText()));
            refreshRoster();
        } catch (SecurityException ex) {
            showRosterError("Sign in as a manager to view your roster.");
            setControlsLoading(false);
        }
    }

    /** Renders already-loaded models without modifying database records or supplied objects. */
    public void showVtubers(List<Vtuber> vtubers) {
        allVtubers = new ArrayList<>(vtubers);
        renderVtubers();
    }

    private void renderVtubers() {
        vtuberRosterGrid.getChildren().clear();
        vtuberRosterGrid.getRowConstraints().clear();
        String query = vtuberSearchField.getText().trim().toLowerCase(Locale.ROOT);
        int gridRow = 0;
        for (Vtuber vtuber : allVtubers) {
            if (matchesSearch(vtuber, query)) addVtuberRow(vtuber, gridRow++);
        }
        vtuberCountLabel.setText("My VTubers · " + allVtubers.size());
        String creatorText = gridRow == 1 ? " creator" : " creators";
        rosterSummaryLabel.setText(gridRow + (query.isEmpty() ? "" : " matching") + creatorText);
        rosterFooterLabel.setText("Showing " + gridRow + " of " + allVtubers.size() + " VTubers");
        emptyRosterLabel.setText(allVtubers.isEmpty()
                ? "No VTubers are assigned to you yet." : "No VTubers match this search.");
        setShown(emptyRosterLabel, gridRow == 0);
    }

    private boolean matchesSearch(Vtuber vtuber, String query) {
        return getDisplayName(vtuber).toLowerCase(Locale.ROOT).contains(query)
                || getUsername(vtuber).toLowerCase(Locale.ROOT).contains(query)
                || getStatusText(vtuber).toLowerCase(Locale.ROOT).contains(query);
    }

    private String getDisplayName(Vtuber vtuber) {
        String name = vtuber.getStageName();
        return name == null || name.isBlank() ? getUsername(vtuber) : name.trim();
    }

    private String getUsername(Vtuber vtuber) {
        String username = vtuber.getUsername();
        return username == null || username.isBlank() ? "Account #" + vtuber.getUserId() : username;
    }

    private String getStatusText(Vtuber vtuber) {
        if (vtuber.getStatus() == null) return "Status unavailable";
        return switch (vtuber.getStatus()) {
            case ACTIVE -> "Active";
            case INACTIVE -> "Inactive";
            case SUSPENDED -> "Suspended";
        };
    }

    private void addVtuberRow(Vtuber vtuber, int gridRow) {
        RowConstraints rowSize = new RowConstraints();
        rowSize.setMinHeight(82);
        vtuberRosterGrid.getRowConstraints().add(rowSize);
        Region background = new Region();
        background.getStyleClass().add("roster-row-background");
        vtuberRosterGrid.add(background, 0, gridRow, 3, 1);

        Label avatar = new Label(getInitials(getDisplayName(vtuber)));
        avatar.setMaxHeight(36);
        avatar.getStyleClass().addAll("avatar", "blue");
        Label name = new Label(getDisplayName(vtuber));
        name.setWrapText(true);
        name.getStyleClass().add("bold-label");
        int followers = vtuber.getFollowerCount() == null ? 0 : vtuber.getFollowerCount();
        Label followerCount = new Label(followers + (followers == 1 ? " follower" : " followers"));
        followerCount.getStyleClass().add("muted-text");
        VBox creatorDetails = new VBox(4, name, followerCount);
        HBox nameCell = new HBox(10, avatar, creatorDetails);
        nameCell.setAlignment(Pos.CENTER_LEFT);
        nameCell.getStyleClass().add("roster-cell");
        nameCell.setMinWidth(0);
        nameCell.setUserData(vtuber.getUserId());

        Label username = new Label(getUsername(vtuber));
        username.setWrapText(true);
        username.getStyleClass().add("muted-text");
        Label status = new Label(getStatusText(vtuber));
        status.getStyleClass().add(vtuber.getStatus() == TalentStatus.ACTIVE ? "green-chip" : "pending-chip");
        VBox accountCell = new VBox(5, username, status);
        accountCell.setAlignment(Pos.CENTER_LEFT);
        accountCell.getStyleClass().add("roster-cell");
        accountCell.setMinWidth(0);

        Button removeButton = new Button("Remove");
        removeButton.setId("removeVtuber-" + vtuber.getUserId());
        removeButton.getStyleClass().add("reject");
        removeButton.setDisable(true);
        removeButton.setTooltip(new Tooltip("Removing creators from your roster is not available yet."));
        removeButton.setAccessibleText("Remove " + getDisplayName(vtuber) + " — currently unavailable");
        HBox actionCell = new HBox(removeButton);
        actionCell.setAlignment(Pos.CENTER_LEFT);
        actionCell.getStyleClass().add("roster-cell");
        vtuberRosterGrid.add(nameCell, 0, gridRow);
        vtuberRosterGrid.add(accountCell, 1, gridRow);
        vtuberRosterGrid.add(actionCell, 2, gridRow);
    }

    private String getInitials(String displayName) {
        String[] words = displayName.trim().split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials += last.substring(0, last.offsetByCodePoints(0, 1));
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    public void refreshRoster() {
        if (activeLoad != null || !hasCurrentSession()) return;
        showVtubers(List.of());
        setShown(emptyRosterLabel, false);
        vtuberCountLabel.setText("");
        rosterSummaryLabel.setText("");
        rosterFooterLabel.setText("");
        rosterFeedbackLabel.getStyleClass().remove("error-text");
        rosterFeedbackLabel.setText("Loading your VTubers…");
        setShown(rosterFeedbackLabel, true);
        setShown(rosterProgress, true);
        setControlsLoading(true);
        RosterLoadTask task = new RosterLoadTask();
        activeLoad = task;
        Thread thread = new Thread(task, "manager-roster-load");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML private void handleRefresh() { refreshRoster(); }
    @FXML private void handleClearSearch() { vtuberSearchField.clear(); }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private void setControlsLoading(boolean loading) {
        boolean unavailable = loading || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        vtuberSearchField.setDisable(unavailable);
        clearSearchButton.setDisable(unavailable);
    }

    private void showRosterError(String message) {
        showVtubers(List.of());
        setShown(emptyRosterLabel, false);
        vtuberCountLabel.setText("");
        rosterSummaryLabel.setText("");
        rosterFooterLabel.setText("");
        rosterFeedbackLabel.setText(message);
        if (!rosterFeedbackLabel.getStyleClass().contains("error-text"))
            rosterFeedbackLabel.getStyleClass().add("error-text");
        setShown(rosterFeedbackLabel, true);
        setShown(rosterProgress, false);
        setControlsLoading(false);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private void deactivate() {
        closed = true;
        if (activeLoad != null) {
            Task<?> previous = activeLoad;
            activeLoad = null;
            previous.cancel();
        }
    }

    private class RosterLoadTask extends Task<List<Vtuber>> {
        @Override protected List<Vtuber> call() throws Exception {
            if (isCancelled()) return List.of();
            if (!hasCurrentSession()) throw new SecurityException("Manager session changed.");
            return List.copyOf(rosterLoader.call());
        }
        private boolean canComplete() {
            if (activeLoad != this || closed) return false;
            if (!hasCurrentSession()) {
                deactivate();
                return false;
            }
            return true;
        }
        @Override protected void succeeded() {
            if (!canComplete()) return;
            activeLoad = null;
            showVtubers(getValue());
            setShown(rosterFeedbackLabel, false);
            setShown(rosterProgress, false);
            setControlsLoading(false);
        }
        @Override protected void failed() {
            if (!canComplete()) return;
            activeLoad = null;
            showRosterError("Could not load your VTubers. Try Refresh.");
        }
    }

    private class RosterSearchListener implements InvalidationListener {
        @Override public void invalidated(Observable observable) { renderVtubers(); }
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/Manager-Review-proposals.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/Manager_Stream_schedule.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML private void handleLogout(ActionEvent event) { LogoutNavigation.logout(event, this::deactivate); }
}
