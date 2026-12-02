package com.vtuberagency.ui;

import com.vtuberagency.controller.ScheduleController;
import com.vtuberagency.model.Schedule;
import com.vtuberagency.model.ScheduleStatus;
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

/** My streams display and local scheduling preview. No database operations. */
public class Vtuber_contentController implements Initializable {
    private static final int PREVIEW_VTUBER_ID = 1;
    private static final String PREVIEW_VTUBER_NAME = "Luna Vale";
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
    @FXML private TextField endTimeField;
    @FXML private Button scheduleStreamButton;
    @FXML private Label formFeedbackLabel;

    private List<Schedule> displayedStreams = new ArrayList<Schedule>();
    private int nextPreviewId = -1;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        streamDatePicker.setConverter(new StreamDateConverter());
        platformComboBox.getItems().addAll("YouTube", "Twitch");
        LocalDate firstDate = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        List<Schedule> streams = new ArrayList<Schedule>();
        streams.add(new Schedule(1, PREVIEW_VTUBER_ID, "Cozy co-op night",
                toTimestamp(firstDate, LocalTime.of(19, 0)), "YouTube", PREVIEW_VTUBER_NAME,
                toTimestamp(firstDate, LocalTime.of(21, 0)), ScheduleStatus.UPCOMING));
        streams.add(new Schedule(2, PREVIEW_VTUBER_ID, "Pixel quest: chapter two",
                toTimestamp(firstDate.plusDays(1), LocalTime.of(20, 0)), "Twitch", PREVIEW_VTUBER_NAME,
                toTimestamp(firstDate.plusDays(1), LocalTime.of(22, 0)), ScheduleStatus.UPCOMING));
        streams.add(new Schedule(3, PREVIEW_VTUBER_ID, "Sunday sketchbook",
                toTimestamp(firstDate.plusDays(2), LocalTime.of(16, 0)), "YouTube", PREVIEW_VTUBER_NAME,
                toTimestamp(firstDate.plusDays(2), LocalTime.of(18, 0)), ScheduleStatus.UPCOMING));
        showStreams(streams);
    }

    /**
     * Replaces rows with supplied display objects in caller order, copying list entries.
     * Call on the JavaFX thread after FXML loading. Supply non-null list/objects/title/platform/start/status
     * and unique schedule IDs. End timestamps and creator names may be null.
     * The caller selects this creator's streams; enum statuses are formatted here.
     * Form additions remain local preview changes, even when actual results are displayed.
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
        setFormDisabled(false);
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
        for (double width : new double[] {44, 34, 22}) {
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

        Label status = new Label(formatStatus(stream.getStatus()));
        status.setMinWidth(0);
        status.setWrapText(true);
        if (stream.getStatus() == ScheduleStatus.UPCOMING) {
            status.getStyleClass().add("youtube-chip");
        } else if (stream.getStatus() == ScheduleStatus.LIVE) {
            status.getStyleClass().add("green-chip");
        } else if (stream.getStatus() == ScheduleStatus.CANCELLED) {
            status.getStyleClass().add("red-chip");
        } else {
            status.getStyleClass().add("muted-text");
        }
        row.add(status, 2, 0);
        return row;
    }

    private String formatStatus(ScheduleStatus status) {
        if (status == ScheduleStatus.LIVE) {
            return "Live";
        } else if (status == ScheduleStatus.CANCELLED) {
            return "Cancelled";
        } else {
            return "Scheduled";
        }
    }

    private static Timestamp toTimestamp(LocalDate date, LocalTime time) {
        return Timestamp.from(LocalDateTime.of(date, time).toInstant(ZoneOffset.UTC));
    }

    private boolean hasScheduleId(int id) {
        for (Schedule stream : displayedStreams) {
            if (stream.getScheduleId() == id) {
                return true;
            }
        }
        return false;
    }

    private String formatTimeRange(Schedule stream) {
        String text = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC).format(TIME_FORMAT);
        if (stream.getEndsAt() != null) {
            text = text + "–" + stream.getEndsAt().toInstant().atZone(ZoneOffset.UTC).format(TIME_FORMAT);
        }
        return text + " UTC";
    }

    public void showStreamsLoading() {
        showStreamStatus("Loading your streams…", true, false);
    }

    public void showStreamsError(String message) {
        showStreamStatus(message, false, true);
    }

    private void showStreamStatus(String message, boolean loading, boolean error) {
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
        setFormDisabled(loading || error);
    }

    private void setFormDisabled(boolean disabled) {
        streamTitleField.setDisable(disabled);
        platformComboBox.setDisable(disabled);
        streamDatePicker.setDisable(disabled);
        startTimeField.setDisable(disabled);
        endTimeField.setDisable(disabled);
        scheduleStreamButton.setDisable(disabled);
    }

    @FXML
    private void handleScheduleStream() {
        if (scheduleStreamButton.isDisabled()) {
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
        LocalTime endTime;
        try {
            startTime = LocalTime.parse(startTimeField.getText().trim(), TIME_FORMAT);
            endTime = LocalTime.parse(endTimeField.getText().trim(), TIME_FORMAT);
        } catch (DateTimeParseException exception) {
            showFormFeedback("Enter both times in 24-hour HH:mm, from 00:00 to 23:59 (UTC).", true);
            return;
        }
        LocalDateTime startsAt = LocalDateTime.of(date, startTime);
        Timestamp scheduledAt = Timestamp.from(startsAt.toInstant(ZoneOffset.UTC));
        List<String> errors = ScheduleController.validateScheduleInput(title, scheduledAt, platform);
        if (!errors.isEmpty()) {
            showFormFeedback(String.join("\n", errors), true);
            return;
        }
        if (!platformComboBox.getItems().contains(platform)) {
            showFormFeedback("Choose a platform from the list.", true);
            return;
        }
        if (!endTime.isAfter(startTime)) {
            showFormFeedback("End time must be later than start time on the same day.", true);
            return;
        }
        if (!startsAt.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            showFormFeedback("Choose a future start date and time (UTC).", true);
            return;
        }
        while (hasScheduleId(nextPreviewId)) {
            nextPreviewId--;
        }
        Schedule stream = new Schedule(nextPreviewId, PREVIEW_VTUBER_ID, title,
                scheduledAt, platform, PREVIEW_VTUBER_NAME, toTimestamp(date, endTime), ScheduleStatus.UPCOMING);
        nextPreviewId--;
        displayedStreams.add(stream);
        showStreams(displayedStreams);
        clearForm();
        showFormFeedback("Added to this preview. The stream has not been saved to your calendar.", false);
    }

    private void clearForm() {
        streamTitleField.clear();
        platformComboBox.setValue(null);
        streamDatePicker.setValue(null);
        streamDatePicker.getEditor().clear();
        startTimeField.clear();
        endTimeField.clear();
        clearFormFeedback();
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
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_proposal.fxml"));
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }
}
