package com.vtuberagency.ui.manager;

import com.vtuberagency.controller.ScheduleController;
import com.vtuberagency.model.Schedule;
import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.ui.shared.LogoutNavigation;
import com.vtuberagency.ui.shared.ProfileController;
import java.io.IOException;
import java.net.URL;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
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
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Read-only manager view of one VTuber's upcoming saved streams. */
public class Manager_Stream_scheduleController implements Initializable {
    private static final DateTimeFormatter STREAM_DATE =
            DateTimeFormatter.ofPattern("EEE, MMM d, uuuu", Locale.ENGLISH);
    private static final DateTimeFormatter STREAM_TIME =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

    @FXML private Label managerNameLabel;
    @FXML private Label managerAvatarLabel;
    @FXML private TextField vtuberIdField;
    @FXML private Button loadScheduleButton;
    @FXML private Button refreshButton;
    @FXML private Button viewProfileButton;
    @FXML private Label inputErrorLabel;
    @FXML private Label selectedCreatorLabel;
    @FXML private Label scheduleSummaryLabel;
    @FXML private VBox streamRows;
    @FXML private Label scheduleStatusLabel;

    private User pageUser;
    private Integer selectedVtuberId;
    private boolean busy;
    private boolean closed;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showManagerName("Manager");
        try {
            pageUser = SessionContext.requireManager();
            showManagerName(pageUser.getUsername());
            showStatus("Enter a VTuber ID to view upcoming streams.", false);
        } catch (SecurityException ex) {
            showStatus("Sign in as a manager to view stream schedules.", true);
        }
        updateControls();
    }

    @FXML
    private void handleLoadSchedule() {
        if (busy || !canApplyResponse()) {
            return;
        }
        String text = vtuberIdField.getText().trim();
        int vtuberId;
        try {
            if (!text.matches("[0-9]+")) {
                throw new NumberFormatException();
            }
            vtuberId = Integer.parseInt(text);
            if (vtuberId < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            inputErrorLabel.setText("Enter a positive whole-number VTuber ID.");
            setShown(inputErrorLabel, true);
            return;
        }
        loadSchedules(vtuberId);
    }

    @FXML
    private void handleRefresh() {
        if (busy || !canApplyResponse() || selectedVtuberId == null) {
            return;
        }
        // Refresh the displayed creator, even if the input contains an unsubmitted edit.
        loadSchedules(selectedVtuberId);
    }

    private void loadSchedules(int vtuberId) {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Schedule requests must run on the JavaFX thread.");
        }
        busy = true;
        selectedVtuberId = vtuberId;
        vtuberIdField.setText(Integer.toString(vtuberId));
        setShown(inputErrorLabel, false);
        selectedCreatorLabel.setText("Upcoming streams for VTuber #" + vtuberId);
        showStatus("Loading streams...", false);
        updateControls();
        try {
            // The existing business method owns the query and Schedule object mapping.
            ArrayList<Schedule> schedules = requestSchedules(vtuberId);
            if (!canApplyResponse()) {
                return;
            }
            List<Schedule> upcoming = new ArrayList<Schedule>();
            Instant now = Instant.now();
            for (Schedule schedule : schedules) {
                if (schedule == null || schedule.getScheduledAt() == null) {
                    throw new IllegalStateException("A saved stream start time is required.");
                }
                if (schedule.getScheduledAt().toInstant().isAfter(now)) {
                    upcoming.add(schedule);
                }
            }
            showStreams(upcoming);
        } catch (Exception ex) {
            if (canApplyResponse()) {
                showStatus("Could not load this VTuber's streams. Try Refresh.", true);
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    /** Delegates to the unchanged business API; overridable for controlled UI checks. */
    protected ArrayList<Schedule> requestSchedules(int vtuberId) {
        return ScheduleController.getSchedules(vtuberId);
    }

    private void showStreams(List<Schedule> streams) {
        streamRows.getChildren().clear();
        for (Schedule stream : streams) {
            addStreamRow(stream);
        }
        int count = streams.size();
        scheduleSummaryLabel.setText(count + (count == 1 ? " stream" : " streams"));
        scheduleStatusLabel.getStyleClass().remove("error-text");
        scheduleStatusLabel.setText("No upcoming streams returned for this VTuber ID.");
        setShown(scheduleStatusLabel, streams.isEmpty());
        setShown(streamRows, !streams.isEmpty());
    }

    private void addStreamRow(Schedule stream) {
        Label title = rowLabel(textOr(stream.getTitle(), "Untitled stream"), "bold-label");
        Label creator = rowLabel("VTuber #" + selectedVtuberId + " · "
                + textOr(stream.getPlatform(), "Platform to be confirmed"), "muted-text");
        VBox details = new VBox(4, title, creator);
        details.setMinWidth(0);
        HBox.setHgrow(details, Priority.ALWAYS);

        ZonedDateTime start = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC);
        Label date = rowLabel(start.format(STREAM_DATE) + "\n"
                + start.format(STREAM_TIME) + " UTC", "muted-text");
        date.setMinWidth(170);
        date.setPrefWidth(170);
        HBox row = new HBox(12, details, date);
        row.setUserData(stream);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(84);
        row.getStyleClass().add("stream-line");
        streamRows.getChildren().add(row);
    }

    private Label rowLabel(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().add(style);
        return label;
    }

    private void showStatus(String text, boolean error) {
        streamRows.getChildren().clear();
        setShown(streamRows, false);
        scheduleSummaryLabel.setText("");
        scheduleStatusLabel.setText(text);
        scheduleStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            scheduleStatusLabel.getStyleClass().add("error-text");
        }
        setShown(scheduleStatusLabel, true);
    }

    private void showManagerName(String username) {
        String name = textOr(username, "Manager");
        managerNameLabel.setText(name);
        managerAvatarLabel.setText(name.substring(0, name.offsetByCodePoints(0, 1))
                .toUpperCase(Locale.ROOT));
    }

    private String textOr(String text, String fallback) {
        return text == null || text.isBlank() ? fallback : text.trim();
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canApplyResponse() {
        if (closed) {
            return false;
        }
        if (!hasCurrentSession()) {
            closed = true;
            selectedVtuberId = null;
            selectedCreatorLabel.setText("Upcoming streams");
            showManagerName("Manager");
            setShown(inputErrorLabel, false);
            showStatus("Your session changed. Sign in as a manager to view schedules.", true);
            updateControls();
            return false;
        }
        return true;
    }

    private void updateControls() {
        boolean unavailable = busy || !hasCurrentSession();
        vtuberIdField.setDisable(unavailable);
        loadScheduleButton.setDisable(unavailable);
        refreshButton.setDisable(unavailable || selectedVtuberId == null);
        viewProfileButton.setDisable(unavailable);
    }

    private void deactivate() {
        closed = true;
        updateControls();
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/Manager-Review-proposals.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenProfile(ActionEvent event) throws IOException {
        if (busy || !hasCurrentSession()) {
            return;
        }
        ProfileController.open(event, "/fxml/Manager_Stream_schedule.fxml", new PageExitAction());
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
}
