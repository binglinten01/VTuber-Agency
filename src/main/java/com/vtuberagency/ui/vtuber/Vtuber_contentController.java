package com.vtuberagency.ui.vtuber;

import com.vtuberagency.controller.ScheduleController;
import com.vtuberagency.controller.VtuberController;
import com.vtuberagency.model.Schedule;
import com.vtuberagency.model.User;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.ui.shared.LogoutNavigation;
import com.vtuberagency.ui.shared.ProfileController;
import java.io.IOException;
import java.net.URL;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Creator stream screen using the existing ScheduleController business methods. */
public class Vtuber_contentController implements Initializable {
    /** Optional typed UI source for controlled checks; normal loading calls ScheduleController. */
    public interface StreamOperations {
        Result load() throws Exception;
        boolean add(String title, Timestamp start, String platform) throws Exception;
    }

    private static final DateTimeFormatter DATE_INPUT = DateTimeFormatter
            .ofPattern("MM/dd/uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE_DISPLAY = DateTimeFormatter
            .ofPattern("MMM d, uuuu", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
            .ofPattern("HH:mm", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);

    @FXML private GridPane streamHeader;
    @FXML private VBox streamRows;
    @FXML private Label streamSummaryLabel;
    @FXML private VBox streamsStatusBox;
    @FXML private Label streamsStatusLabel;
    @FXML private ProgressIndicator streamsProgress;
    @FXML private TextField streamTitleField;
    @FXML private ComboBox<String> platformComboBox;
    @FXML private DatePicker streamDatePicker;
    @FXML private TextField startTimeField;
    @FXML private Button scheduleStreamButton;
    @FXML private Label formFeedbackLabel;
    @FXML private Button refreshButton;
    @FXML private Button viewProfileButton;
    @FXML private Label creatorNameLabel;
    @FXML private Label creatorHeadingLabel;
    @FXML private Label creatorAvatarLabel;

    private List<Schedule> displayedStreams = new ArrayList<Schedule>();
    private final StreamOperations suppliedOperations;
    private User pageUser;
    private boolean busy;
    private boolean requiresRefresh = true;
    private boolean closed;

    public Vtuber_contentController() { this(null); }

    public Vtuber_contentController(StreamOperations operations) {
        suppliedOperations = operations;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        streamDatePicker.setConverter(new StreamDateConverter());
        platformComboBox.getItems().addAll("YouTube", "Twitch");
        showCreatorName(null);
        try {
            pageUser = SessionContext.requireVtuber();
            showCreatorName(pageUser.getUsername());
            refreshStreams();
        } catch (SecurityException ex) {
            showStreamsError("Sign in as a VTuber to manage your streams.");
        }
    }

    /**
     * Replaces rows with supplied display objects in caller order, copying list entries.
     * Call on the JavaFX thread after FXML loading. Supply non-null list/objects/title/platform/start
     * and unique schedule IDs. End timestamps and creator names may be null.
     * The caller selects this creator's streams; this view displays future starts only.
     * Rendering does not mutate the supplied models or save changes.
     */
    public void showStreams(List<Schedule> streams) {
        displayedStreams = new ArrayList<Schedule>();
        Instant now = Instant.now();
        for (Schedule stream : streams) {
            if (stream.getScheduledAt().toInstant().isAfter(now)) {
                displayedStreams.add(stream);
            }
        }
        streamRows.getChildren().clear();
        clearFormFeedback();
        if (displayedStreams.isEmpty()) {
            showStreamStatus("No upcoming streams scheduled.", false, false);
            return;
        }
        streamsStatusBox.setVisible(false);
        streamsStatusBox.setManaged(false);
        streamsProgress.setVisible(false);
        streamsProgress.setManaged(false);
        streamHeader.setVisible(true);
        streamHeader.setManaged(true);
        streamRows.setVisible(true);
        streamRows.setManaged(true);
        updateControls();
        String streamWord = " streams";
        if (displayedStreams.size() == 1) {
            streamWord = " stream";
        }
        streamSummaryLabel.setText(displayedStreams.size() + streamWord);
        for (Schedule stream : displayedStreams) {
            if (!streamRows.getChildren().isEmpty()) {
                Region divider = new Region();
                divider.setMinHeight(1);
                divider.setPrefHeight(1);
                divider.setMaxHeight(1);
                divider.getStyleClass().add("divider");
                streamRows.getChildren().add(divider);
            }
            streamRows.getChildren().add(createStreamRow(stream));
        }
    }

    private GridPane createStreamRow(Schedule stream) {
        GridPane row = new GridPane();
        row.setMinWidth(0);
        row.setMinHeight(88);
        row.setHgap(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16, 8, 16, 8));
        for (double width : new double[] {55, 45}) {
            ColumnConstraints column = new ColumnConstraints();
            column.setMinWidth(0);
            column.setPercentWidth(width);
            row.getColumnConstraints().add(column);
        }
        Label title = new Label(stream.getTitle());
        title.setWrapText(true);
        title.setMinWidth(0);
        title.getStyleClass().add("bold-label");
        Label platform = new Label(stream.getPlatform());
        platform.setWrapText(true);
        platform.getStyleClass().add("muted-text");
        VBox information = new VBox(4, title, platform);
        information.setMinWidth(0);
        row.add(information, 0, 0);

        Label date = new Label(stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC).format(DATE_DISPLAY));
        date.setWrapText(true);
        Label times = new Label(formatTimeRange(stream));
        times.setWrapText(true);
        times.getStyleClass().add("muted-text");
        VBox schedule = new VBox(4, date, times);
        schedule.setMinWidth(0);
        row.add(schedule, 1, 0);

        return row;
    }

    private static Timestamp toTimestamp(LocalDate date, LocalTime time) {
        return Timestamp.from(LocalDateTime.of(date, time).toInstant(ZoneOffset.UTC));
    }

    private String formatTimeRange(Schedule stream) {
        String text = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC).format(TIME_FORMAT);
        return text + " UTC";
    }

    public void showStreamsLoading() {
        showStreamStatus("Loading your streams…", true, false);
    }

    public void showStreamsError(String message) {
        showStreamStatus(message, false, true);
    }

    private void showStreamStatus(String message, boolean loading, boolean error) {
        if (loading || error) {
            requiresRefresh = true;
        }
        displayedStreams = new ArrayList<Schedule>();
        streamRows.getChildren().clear();
        streamSummaryLabel.setText("");
        clearFormFeedback();
        streamHeader.setVisible(false);
        streamHeader.setManaged(false);
        streamRows.setVisible(false);
        streamRows.setManaged(false);
        streamsStatusLabel.setText(message);
        streamsStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            streamsStatusLabel.getStyleClass().add("error-text");
        }
        streamsProgress.setVisible(loading);
        streamsProgress.setManaged(loading);
        streamsStatusBox.setVisible(true);
        streamsStatusBox.setManaged(true);
        updateControls();
    }

    private void setFormDisabled(boolean disabled) {
        streamTitleField.setDisable(disabled);
        platformComboBox.setDisable(disabled);
        streamDatePicker.setDisable(disabled);
        startTimeField.setDisable(disabled);
        scheduleStreamButton.setDisable(disabled);
    }

    @FXML
    private void handleScheduleStream() {
        if (scheduleStreamButton.isDisabled() || !canWrite()) {
            return;
        }
        String title = streamTitleField.getText().trim();
        String platform = platformComboBox.getValue();
        LocalDate date;
        try {
            // Commit typed text, so an invalid edit cannot reuse an older valid date.
            streamDatePicker.commitValue();
            date = streamDatePicker.getValue();
        } catch (DateTimeParseException exception) {
            showFormFeedback("Enter a valid date in MM/DD/YYYY or use the calendar.", true);
            return;
        }
        if (date == null) {
            showFormFeedback("Choose a stream date.", true);
            return;
        }
        LocalTime startTime;
        try {
            startTime = LocalTime.parse(startTimeField.getText().trim(), TIME_FORMAT);
        } catch (DateTimeParseException exception) {
            showFormFeedback("Enter a start time in 24-hour HH:mm, from 00:00 to 23:59 (UTC).", true);
            return;
        }
        LocalDateTime startsAt = LocalDateTime.of(date, startTime);
        Timestamp scheduledAt = toTimestamp(date, startTime);
        List<String> errors = ScheduleController.validateScheduleInput(title, scheduledAt, platform);
        if (!errors.isEmpty()) {
            showFormFeedback(String.join("\n", errors), true);
            return;
        }
        if (!platformComboBox.getItems().contains(platform)) {
            showFormFeedback("Choose a platform from the list.", true);
            return;
        }
        if (!startsAt.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            showFormFeedback("Choose a future start date and time (UTC).", true);
            return;
        }
        busy = true;
        updateControls();
        showFormFeedback("Saving stream…", false);
        try {
            boolean saved = requestAddition(title, scheduledAt, platform);
            if (!canApplyResponse()) {
                return;
            }
            if (!saved) {
                showUnconfirmedAddition();
                return;
            }
            clearForm();
            try {
                Result result = requestStreams();
                if (!canApplyResponse()) {
                    return;
                }
                applyResult(result);
                showFormFeedback("Stream saved.", false);
            } catch (Exception ex) {
                if (canApplyResponse()) {
                    showStreamsError("Could not reload your streams. Try Refresh.");
                    showFormFeedback("Stream saved, but the list could not be refreshed. Refresh before scheduling another stream.", true);
                }
            }
        } catch (Exception ex) {
            if (canApplyResponse()) {
                showUnconfirmedAddition();
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    private void clearForm() {
        streamTitleField.clear();
        platformComboBox.setValue(null);
        platformComboBox.getItems().setAll("YouTube", "Twitch");
        streamDatePicker.setValue(null);
        streamDatePicker.getEditor().clear();
        startTimeField.clear();
        clearFormFeedback();
        updateControls();
    }

    private void showFormFeedback(String message, boolean error) {
        formFeedbackLabel.setText(message);
        formFeedbackLabel.getStyleClass().remove("error-text");
        if (error) {
            formFeedbackLabel.getStyleClass().add("error-text");
        }
        formFeedbackLabel.setVisible(true);
        formFeedbackLabel.setManaged(true);
    }

    private void clearFormFeedback() {
        formFeedbackLabel.setText("");
        formFeedbackLabel.getStyleClass().remove("error-text");
        formFeedbackLabel.setVisible(false);
        formFeedbackLabel.setManaged(false);
    }

    private void showCreatorName(String name) {
        if (name == null || name.isBlank()) {
            name = "Creator";
        }
        name = name.trim();
        creatorNameLabel.setText(name);
        creatorHeadingLabel.setText(name);
        String[] words = name.split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials += last.substring(0, last.offsetByCodePoints(0, 1));
        }
        creatorAvatarLabel.setText(initials.toUpperCase(Locale.ROOT));
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canWrite() {
        return hasCurrentSession() && !busy && !requiresRefresh;
    }

    private void updateControls() {
        boolean unavailable = busy || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        viewProfileButton.setDisable(unavailable);
        setFormDisabled(unavailable || requiresRefresh);
    }

    /** Synchronous business calls stay on the UI thread, like Login and Content proposals. */
    public void refreshStreams() {
        if (!hasCurrentSession() || busy) {
            return;
        }
        busy = true;
        showStreamsLoading();
        try {
            Result result = requestStreams();
            if (canApplyResponse()) {
                applyResult(result);
            }
        } catch (Exception ex) {
            if (canApplyResponse()) {
                showStreamsError("Could not load your streams. Try Refresh.");
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    @FXML
    private void handleRefresh() {
        refreshStreams();
    }

    private Result requestStreams() throws Exception {
        requirePageSession();
        Result result;
        if (suppliedOperations == null) {
            User previousUser = pageUser;
            Vtuber profile = VtuberController.getProfile();
            // The existing profile method replaces the session object; keep this page on that reference.
            if (closed || profile == null || SessionContext.getUser() != profile
                    || profile.getUserId() != previousUser.getUserId()
                    || profile.getRole() != previousUser.getRole()) {
                throw new SecurityException("The creator session changed.");
            }
            pageUser = profile;
            String stageName = profile.getStageName();
            if (stageName == null || stageName.isBlank()) {
                throw new IllegalStateException("A saved stage name is required to load streams.");
            }
            result = new Result(pageUser.getUsername(), ScheduleController.getSchedules(stageName));
        } else {
            result = suppliedOperations.load();
        }
        if (result == null) {
            throw new IllegalStateException("Stream results must not be null.");
        }
        return result;
    }

    private boolean requestAddition(String title, Timestamp start, String platform) throws Exception {
        requirePageSession();
        if (suppliedOperations == null) {
            return ScheduleController.addSchedule(title, start, platform);
        }
        return suppliedOperations.add(title, start, platform);
    }

    private void requirePageSession() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Stream requests must run on the JavaFX thread.");
        }
        if (!hasCurrentSession()) {
            throw new SecurityException("The creator session changed.");
        }
    }

    private boolean canApplyResponse() {
        if (closed) {
            return false;
        }
        if (!hasCurrentSession()) {
            deactivate();
            showCreatorName(null);
            showStreamsError("Your session changed. Sign in as a VTuber to manage streams.");
            return false;
        }
        return true;
    }

    private void applyResult(Result result) {
        requiresRefresh = false;
        showCreatorName(result.getCreatorName());
        showStreams(result.getStreams());
    }

    private void deactivate() {
        closed = true;
        updateControls();
    }

    private void showUnconfirmedAddition() {
        requiresRefresh = true;
        updateControls();
        showFormFeedback("Submission not confirmed. Your draft is kept. Refresh and check your saved streams before trying again.", true);
    }

    /** Strict calendar text conversion shared by the editor and submit handler. */
    private static class StreamDateConverter extends StringConverter<LocalDate> {
        @Override
        public String toString(LocalDate date) {
            if (date == null) {
                return "";
            }
            return date.format(DATE_INPUT);
        }

        @Override
        public LocalDate fromString(String text) {
            if (text == null || text.isBlank()) {
                return null;
            }
            return LocalDate.parse(text.trim(), DATE_INPUT);
        }
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_proposal.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenProfile(ActionEvent event) throws IOException {
        if (busy || !hasCurrentSession()) {
            return;
        }
        ProfileController.open(event, "/fxml/vtuber_content.fxml", new PageExitAction());
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new PageExitAction());
    }

    private class PageExitAction implements Runnable {
        @Override public void run() { deactivate(); }
    }

    // UI data and presentation outcomes only. No JDBC, persistence, or business-rule implementation.
    public static class Result {
        private final String creatorName;
        private final ArrayList<Schedule> streams;

        public Result(String creatorName, List<Schedule> streams) {
            if (streams == null) {
                throw new IllegalArgumentException("Stream results must not be null.");
            }
            this.creatorName = creatorName;
            this.streams = new ArrayList<Schedule>();
            for (Schedule stream : streams) {
                if (stream == null || stream.getScheduleId() <= 0 || stream.getScheduledAt() == null) {
                    throw new IllegalArgumentException("Saved stream IDs and start times are required.");
                }
                this.streams.add(stream);
            }
        }

        public String getCreatorName() { return creatorName; }
        public ArrayList<Schedule> getStreams() { return new ArrayList<Schedule>(streams); }
    }


}
