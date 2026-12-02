package com.vtuberagency.ui.manager;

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
import javafx.fxml.Initializable;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;



public class Manager_Stream_scheduleController implements Initializable {

    private static final DateTimeFormatter STREAM_DATE =
            DateTimeFormatter.ofPattern("EEE, MMM d, uuuu", Locale.ENGLISH);
    private static final DateTimeFormatter STREAM_TIME =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT);

    @FXML
    private VBox streamRows;

    @FXML
    private Label emptyScheduleLabel;

    @FXML
    private Label scheduleSummaryLabel;

    @FXML
    private TextField streamTitleField;

    @FXML
    private ComboBox<ScheduleCreator> vtuberComboBox;

    @FXML
    private DatePicker streamDatePicker;

    @FXML
    private TextField startTimeField;

    @FXML
    private TextField endTimeField;

    @FXML
    private Label formErrorLabel;

    @FXML
    private Label formFeedbackLabel;

    private List<Schedule> allStreams = new ArrayList<Schedule>();
    private int nextPreviewId = -1;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Temporary UI demo input until the business layer supplies the schedule.
        LocalDate firstDate = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        List<Schedule> streams = new ArrayList<Schedule>();
        streams.add(new Schedule(1, 2, "Pixel quest: chapter two",
                toTimestamp(firstDate, LocalTime.of(20, 0)), "Twitch", "Kai Ren",
                toTimestamp(firstDate, LocalTime.of(22, 0)), ScheduleStatus.UPCOMING));
        streams.add(new Schedule(2, 1, "Cozy co-op night",
                toTimestamp(firstDate.plusDays(1), LocalTime.of(19, 0)), "YouTube", "Luna Vale",
                toTimestamp(firstDate.plusDays(1), LocalTime.of(21, 0)), ScheduleStatus.UPCOMING));
        streams.add(new Schedule(3, 3, "Sunday sketchbook",
                toTimestamp(firstDate.plusDays(2), LocalTime.of(16, 0)), "YouTube", "Miko Bloom",
                toTimestamp(firstDate.plusDays(2), LocalTime.of(18, 0)), ScheduleStatus.UPCOMING));
        showStreams(streams);
        List<ScheduleCreator> creators = new ArrayList<ScheduleCreator>();
        creators.add(new ScheduleCreator(1, "Luna Vale", "YouTube"));
        creators.add(new ScheduleCreator(2, "Kai Ren", "Twitch"));
        creators.add(new ScheduleCreator(3, "Miko Bloom", "YouTube"));
        showCreators(creators);
        clearForm();
    }

    /**
     * Replaces the schedule with the supplied streams, in caller order.
     * The caller chooses which upcoming/published streams to supply.
     * Call on the JavaFX application thread after FXML loading.
     * Supply non-null streams with unique IDs and non-null title/platform/start/status.
     * Creator names and end timestamps may be null. Additions remain local preview changes.
     */
    public void showStreams(List<Schedule> streams) {
        allStreams = new ArrayList<Schedule>(streams);
        // Remove the previous displayed rows once, before the loop.
        streamRows.getChildren().clear();

        String streamText = " streams";
        if (streams.size() == 1) {
            streamText = " stream";
        }
        scheduleSummaryLabel.setText(streams.size() + streamText);

        boolean empty = streams.isEmpty();
        emptyScheduleLabel.setVisible(empty);
        emptyScheduleLabel.setManaged(empty);
        if (empty) {
            return;
        }

        for (Schedule stream : allStreams) {
            addStreamRow(stream);
        }
    }

    /** Supplies typed creator/platform choices after FXML loading. */
    public void showCreators(List<ScheduleCreator> creators) {
        vtuberComboBox.setValue(null);
        vtuberComboBox.getItems().clear();
        for (ScheduleCreator creator : creators) {
            vtuberComboBox.getItems().add(creator);
        }
    }

    /**
     * Validates the schedule form and adds a stream to this page's local preview.
     * Dates and times are interpreted as UTC; no database write is performed.
     */
    @FXML
    private void handleAddStream() {
        String title = streamTitleField.getText().trim();
        ScheduleCreator creator = vtuberComboBox.getValue();
        String startText = startTimeField.getText().trim();
        String endText = endTimeField.getText().trim();

        // Stop at the first invalid input and show the user how to correct it.
        if (title.isEmpty()) {
            showFormError("Enter a stream title.");
            return;
        }
        if (creator == null || !vtuberComboBox.getItems().contains(creator)) {
            showFormError("Choose a VTuber from the list.");
            return;
        }

        LocalDate date;
        try {
            // Commit typed text too, so an invalid edit cannot reuse an old date.
            streamDatePicker.commitValue();
            date = streamDatePicker.getValue();
        } catch (DateTimeParseException exception) {
            showFormError("Choose a valid date using the calendar.");
            return;
        }
        if (date == null) {
            showFormError("Choose a stream date.");
            return;
        }
        if (startText.isEmpty()) {
            showFormError("Enter a start time in HH:mm (UTC).");
            return;
        }

        LocalTime startTime;
        LocalTime endTime = null;
        // Parse the required start time and the optional end time using strict HH:mm.
        try {
            startTime = LocalTime.parse(startText, STREAM_TIME);
            if (!endText.isEmpty()) {
                endTime = LocalTime.parse(endText, STREAM_TIME);
            }
        } catch (DateTimeParseException exception) {
            showFormError("Use a valid 24-hour time in HH:mm (00:00 to 23:59).");
            return;
        }
        if (endTime != null && !endTime.isAfter(startTime)) {
            showFormError("End time must be later than start time on the same day.");
            return;
        }
        // Interpret the form's date and time as UTC for the shared Schedule model.
        LocalDateTime startsAt = LocalDateTime.of(date, startTime);
        Timestamp scheduledAt = Timestamp.from(startsAt.toInstant(ZoneOffset.UTC));
        List<String> errors = ScheduleController.validateScheduleInput(title, scheduledAt, creator.getPlatform());
        if (!errors.isEmpty()) {
            showFormError(String.join("\n", errors));
            return;
        }
        if (!startsAt.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            showFormError("Choose a future start date and time (UTC).");
            return;
        }

        Timestamp endsAt = null;
        if (endTime != null) {
            endsAt = toTimestamp(date, endTime);
        }
        // Choose an unused negative ID for this unsaved preview entry.
        while (hasScheduleId(nextPreviewId)) {
            nextPreviewId--;
        }
        Schedule stream = new Schedule(nextPreviewId, creator.getVtuberId(), title,
                scheduledAt, creator.getPlatform(), creator.getDisplayName(), endsAt, ScheduleStatus.UPCOMING);
        nextPreviewId--;
        // Display the new local entry, then reset the form and show confirmation.
        allStreams.add(stream);
        showStreams(allStreams);
        clearForm();
        formFeedbackLabel.setText("Stream added to this screen.");
        formFeedbackLabel.setVisible(true);
        formFeedbackLabel.setManaged(true);
    }

    @FXML
    private void handleClearForm() {
        clearForm();
    }

    private void clearForm() {
        streamTitleField.clear();
        vtuberComboBox.setValue(null);
        streamDatePicker.setValue(null);
        streamDatePicker.getEditor().clear();
        startTimeField.clear();
        endTimeField.clear();
        formErrorLabel.setText("");
        formErrorLabel.setVisible(false);
        formErrorLabel.setManaged(false);
        formFeedbackLabel.setVisible(false);
        formFeedbackLabel.setManaged(false);
    }

    private void showFormError(String message) {
        formErrorLabel.setText(message);
        formErrorLabel.setVisible(true);
        formErrorLabel.setManaged(true);
        formFeedbackLabel.setVisible(false);
        formFeedbackLabel.setManaged(false);
    }

    private static Timestamp toTimestamp(LocalDate date, LocalTime time) {
        return Timestamp.from(LocalDateTime.of(date, time).toInstant(ZoneOffset.UTC));
    }

    private boolean hasScheduleId(int id) {
        for (Schedule stream : allStreams) {
            if (stream.getScheduleId() == id) {
                return true;
            }
        }
        return false;
    }

    private String formatTimeRange(Schedule stream) {
        String text = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC).format(STREAM_TIME);
        if (stream.getEndsAt() != null) {
            text = text + "\u2013" + stream.getEndsAt().toInstant().atZone(ZoneOffset.UTC).format(STREAM_TIME);
        }
        return text + " UTC";
    }

    private void addStreamRow(Schedule stream) {
        Label titleLabel = new Label(stream.getTitle());
        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("bold-label");

        String creatorName = stream.getVtuberName();
        if (creatorName == null || creatorName.isBlank()) {
            creatorName = "VTuber " + stream.getVtuberId();
        }
        Label creatorLabel = new Label(creatorName
                + " \u00b7 " + stream.getPlatform());
        creatorLabel.getStyleClass().add("muted-text");

        VBox streamDetails = new VBox(4, titleLabel, creatorLabel);
        streamDetails.setMinWidth(0);
        HBox.setHgrow(streamDetails, Priority.ALWAYS);

        Label dateLabel = new Label(stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC).format(STREAM_DATE));
        Label timeLabel = new Label(formatTimeRange(stream));
        timeLabel.getStyleClass().add("muted-text");

        VBox dateAndTime = new VBox(4, dateLabel, timeLabel);
        dateAndTime.setMinWidth(145);
        dateAndTime.setPrefWidth(145);
        dateAndTime.setMaxWidth(145);

        HBox row = new HBox(12, streamDetails, dateAndTime);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(72);
        row.getStyleClass().add("stream-line");
        streamRows.getChildren().add(row);
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(
            getClass().getResource("/fxml/Manager-Review-proposals.fxml")
        );
        Node clickedButton = (Node) event.getSource();
        Scene currentScene = clickedButton.getScene();
        currentScene.setRoot(root);

    }

    @FXML
    private void handleOpenManageVtubers(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(
            getClass().getResource("/fxml/Manager_Manage_vtuber.fxml")
        );
        Node clickedButton = (Node) event.getSource();
        Scene currentScene = clickedButton.getScene();
        currentScene.setRoot(root);
    }
}
