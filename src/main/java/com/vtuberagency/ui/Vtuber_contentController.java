package com.vtuberagency.ui;

import com.vtuberagency.controller.ScheduleController;
import com.vtuberagency.model.Schedule;
import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.sql.Timestamp;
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
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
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

/** Frontend stream view; persistence awaits the backend contract in CREATOR-BACKEND-TODO.md. */
public class Vtuber_contentController implements Initializable {
    /** UI dependency contract; no default backend implementation is supplied here. */
    public interface StreamOperations {
        Result load() throws Exception;
        boolean add(String title, Timestamp start, String platform) throws Exception;
        boolean reschedule(int scheduleId, Timestamp start) throws Exception;
        boolean cancel(int scheduleId) throws Exception;
    }

    private enum StreamAction { CREATE, RESCHEDULE, CANCEL }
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
    @FXML private Button cancelEditingButton;
    @FXML private Label formTitleLabel;
    @FXML private Label creatorNameLabel;
    @FXML private Label creatorHeadingLabel;
    @FXML private Label creatorAvatarLabel;

    private List<Schedule> displayedStreams = new ArrayList<Schedule>();
    private final StreamOperations suppliedOperations;
    private StreamOperations operations;
    private User pageUser;
    private Task<?> activeTask;
    private Integer editingScheduleId;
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
            operations = suppliedOperations;
            if (operations == null) {
                showStreamsError("Saved streams are not available yet.");
                return;
            }
            refreshStreams();
        } catch (SecurityException ex) {
            showStreamsError("Sign in as a VTuber to manage your streams.");
        }
    }

    /**
     * Replaces rows with supplied display objects in caller order, copying list entries.
     * Call on the JavaFX thread after FXML loading. Supply non-null list/objects/title/platform/start
     * and unique schedule IDs. End timestamps and creator names may be null.
     * The caller selects this creator's streams.
     * Rendering does not mutate the supplied models or save changes.
     */
    public void showStreams(List<Schedule> streams) {
        displayedStreams = new ArrayList<Schedule>(streams);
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
        for (double width : new double[] {43, 32, 25}) {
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

        Button reschedule = new Button("Reschedule");
        reschedule.setId("rescheduleStream-" + stream.getScheduleId());
        reschedule.setWrapText(true);
        reschedule.setMinWidth(0);
        reschedule.setAccessibleText("Reschedule " + stream.getTitle());
        reschedule.setOnAction(new RescheduleHandler(stream.getScheduleId()));
        Button cancel = new Button("Cancel stream");
        cancel.setId("cancelStream-" + stream.getScheduleId());
        cancel.setWrapText(true);
        cancel.setMinWidth(0);
        cancel.getStyleClass().add("reject");
        cancel.setAccessibleText("Cancel stream " + stream.getTitle());
        cancel.setOnAction(new CancelStreamHandler(stream.getScheduleId()));
        VBox actions = new VBox(6, reschedule, cancel);
        actions.setMinWidth(0);
        row.add(actions, 2, 0);

        return row;
    }

    private static Timestamp toTimestamp(LocalDate date, LocalTime time) {
        return Timestamp.from(LocalDateTime.of(date, time).toInstant(ZoneOffset.UTC));
    }

    private Schedule findStream(int id) {
        for (Schedule stream : displayedStreams) {
            if (stream.getScheduleId() == id) {
                return stream;
            }
        }
        return null;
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
        streamTitleField.setDisable(disabled || editingScheduleId != null);
        platformComboBox.setDisable(disabled || editingScheduleId != null);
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
        StreamAction action = StreamAction.CREATE;
        int scheduleId = 0;
        if (editingScheduleId != null) {
            action = StreamAction.RESCHEDULE;
            scheduleId = editingScheduleId;
        }
        showFormFeedback("Saving stream…", false);
        start(new ChangeTask(operations, action, scheduleId, title, scheduledAt, platform));
    }

    private void clearForm() {
        editingScheduleId = null;
        formTitleLabel.setText("Schedule a stream");
        scheduleStreamButton.setText("+  Schedule stream");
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
        return hasCurrentSession() && operations != null && activeTask == null && !requiresRefresh;
    }

    private void updateControls() {
        boolean unavailable = operations == null || activeTask != null || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        streamRows.setDisable(unavailable || requiresRefresh);
        setFormDisabled(unavailable || requiresRefresh);
        cancelEditingButton.setDisable(unavailable);
        cancelEditingButton.setVisible(editingScheduleId != null);
        cancelEditingButton.setManaged(editingScheduleId != null);
    }

    public void refreshStreams() {
        if (!hasCurrentSession() || operations == null || activeTask != null) {
            return;
        }
        showStreamsLoading();
        start(new LoadTask(operations));
    }

    @FXML private void handleRefresh() { refreshStreams(); }
    @FXML private void handleCancelEditing() { clearForm(); }

    private void beginReschedule(int scheduleId) {
        if (!canWrite()) {
            return;
        }
        Schedule stream = findStream(scheduleId);
        if (stream == null) {
            return;
        }
        clearForm();
        editingScheduleId = scheduleId;
        formTitleLabel.setText("Reschedule stream");
        scheduleStreamButton.setText("Save new time");
        streamTitleField.setText(stream.getTitle());
        if (!platformComboBox.getItems().contains(stream.getPlatform())) {
            platformComboBox.getItems().add(stream.getPlatform());
        }
        platformComboBox.setValue(stream.getPlatform());
        LocalDateTime start = LocalDateTime.ofInstant(stream.getScheduledAt().toInstant(), ZoneOffset.UTC);
        streamDatePicker.setValue(start.toLocalDate());
        startTimeField.setText(start.toLocalTime().format(TIME_FORMAT));
        updateControls();
    }

    private void cancelStream(int scheduleId) {
        if (!canWrite()) {
            return;
        }
        Schedule stream = findStream(scheduleId);
        if (stream == null || !confirmCancellation(stream) || !canWrite()) {
            return;
        }
        showFormFeedback("Cancelling stream…", false);
        start(new ChangeTask(operations, StreamAction.CANCEL, scheduleId, null, null, null));
    }

    protected boolean confirmCancellation(Schedule stream) {
        ButtonType confirm = new ButtonType("Cancel stream", ButtonBar.ButtonData.OK_DONE);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove this stream from your saved schedule?", confirm, ButtonType.CANCEL);
        dialog.setTitle("Cancel stream");
        dialog.setHeaderText(stream.getTitle());
        if (streamRows.getScene() != null && streamRows.getScene().getWindow() != null) {
            dialog.initOwner(streamRows.getScene().getWindow());
        }
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == confirm;
    }

    private void start(Task<?> task) {
        activeTask = task;
        updateControls();
        FanRequestQueue.execute(task);
    }

    private boolean canComplete(Task<?> task) {
        if (closed || activeTask != task) {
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
        if (editingScheduleId != null) {
            Schedule editing = findStream(editingScheduleId);
            if (editing == null) {
                clearForm();
                showFormFeedback("The selected stream is no longer in your upcoming schedule.", false);
            } else {
                streamTitleField.setText(editing.getTitle());
                if (!platformComboBox.getItems().contains(editing.getPlatform())) {
                    platformComboBox.getItems().add(editing.getPlatform());
                }
                platformComboBox.setValue(editing.getPlatform());
            }
        }
    }

    private void deactivate() {
        closed = true;
        if (activeTask != null) {
            Task<?> task = activeTask;
            activeTask = null;
            task.cancel(false);
        }
        updateControls();
    }

    private class LoadTask extends Task<Result> {
        private final StreamOperations requestOperations;
        LoadTask(StreamOperations operations) { requestOperations = operations; }

        @Override protected Result call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            Result result = requestOperations.load();
            if (result == null) {
                throw new IllegalStateException("Stream results must not be null.");
            }
            return result;
        }
        @Override protected void succeeded() {
            if (canComplete(this)) {
                activeTask = null;
                applyResult(getValue());
            }
        }
        @Override protected void failed() {
            if (canComplete(this)) {
                activeTask = null;
                showStreamsError("Could not load your streams. Try Refresh.");
            }
        }
    }

    private class ChangeTask extends Task<ChangeResult> {
        private final StreamOperations requestOperations;
        private final StreamAction action;
        private final int scheduleId;
        private final String title;
        private final Timestamp start;
        private final String platform;

        ChangeTask(StreamOperations operations, StreamAction action, int scheduleId,
                String title, Timestamp start, String platform) {
            requestOperations = operations;
            this.action = action;
            this.scheduleId = scheduleId;
            this.title = title;
            this.start = start == null ? null : Timestamp.from(start.toInstant());
            this.platform = platform;
        }

        @Override protected ChangeResult call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            boolean confirmed;
            switch (action) {
                case CREATE:
                    confirmed = requestOperations.add(title, start, platform);
                    break;
                case RESCHEDULE:
                    confirmed = requestOperations.reschedule(scheduleId, start);
                    break;
                case CANCEL:
                    confirmed = requestOperations.cancel(scheduleId);
                    break;
                default:
                    throw new IllegalStateException("Unknown stream action.");
            }
            if (!confirmed || isCancelled()) {
                return new ChangeResult(confirmed, null);
            }
            try {
                return new ChangeResult(true, requestOperations.load());
            } catch (Exception ex) {
                return new ChangeResult(true, null);
            }
        }

        @Override protected void succeeded() {
            if (!canComplete(this)) {
                return;
            }
            activeTask = null;
            ChangeResult change = getValue();
            if (!change.isConfirmed()) {
                showUnconfirmedChange();
                return;
            }
            if (action != StreamAction.CANCEL || (editingScheduleId != null && editingScheduleId == scheduleId)) {
                clearForm();
            }
            String saved = "Stream saved.";
            if (action == StreamAction.RESCHEDULE) {
                saved = "Stream rescheduled.";
            } else if (action == StreamAction.CANCEL) {
                saved = "Stream cancelled.";
            }
            if (change.getResult() == null) {
                showStreamsError("Could not reload your streams. Try Refresh.");
                showFormFeedback(saved + " The list could not be refreshed. Refresh before making another change.", true);
            } else {
                applyResult(change.getResult());
                showFormFeedback(saved, false);
            }
        }

        @Override protected void failed() {
            if (canComplete(this)) {
                activeTask = null;
                showUnconfirmedChange();
            }
        }
    }

    private void showUnconfirmedChange() {
        requiresRefresh = true;
        updateControls();
        showFormFeedback("Change not confirmed. Your draft is kept. Refresh and check your saved streams before trying again.", true);
    }

    private class RescheduleHandler implements EventHandler<ActionEvent> {
        private final int scheduleId;
        RescheduleHandler(int scheduleId) { this.scheduleId = scheduleId; }
        @Override public void handle(ActionEvent event) { beginReschedule(scheduleId); }
    }

    private class CancelStreamHandler implements EventHandler<ActionEvent> {
        private final int scheduleId;
        CancelStreamHandler(int scheduleId) { this.scheduleId = scheduleId; }
        @Override public void handle(ActionEvent event) { cancelStream(scheduleId); }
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
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_polls.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_proposal.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new StreamLogoutAction());
    }

    private class StreamLogoutAction implements Runnable {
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

    public static class ChangeResult {
        private final boolean confirmed;
        private final Result result;

        public ChangeResult(boolean confirmed, Result result) {
            this.confirmed = confirmed;
            this.result = result;
        }

        public boolean isConfirmed() { return confirmed; }
        public Result getResult() { return result; }
    }

}
