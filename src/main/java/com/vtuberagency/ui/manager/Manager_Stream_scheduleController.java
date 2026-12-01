package com.vtuberagency.ui.manager;

import java.io.IOException;
import java.net.URL;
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

    private List<ScheduledStream> allStreams = new ArrayList<ScheduledStream>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Temporary UI demo input until the business layer supplies the schedule.
        LocalDate firstDate = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        List<ScheduledStream> streams = new ArrayList<ScheduledStream>();
        streams.add(new ScheduledStream(
                "Pixel quest: chapter two", "Kai Ren", "Twitch",
                firstDate, "20:00\u201322:00 UTC"));
        streams.add(new ScheduledStream(
                "Cozy co-op night", "Luna Vale", "YouTube",
                firstDate.plusDays(1), "19:00\u201321:00 UTC"));
        streams.add(new ScheduledStream(
                "Sunday sketchbook", "Miko Bloom", "YouTube",
                firstDate.plusDays(2), "16:00\u201318:00 UTC"));
        showStreams(streams);
        List<ScheduleCreator> creators = new ArrayList<ScheduleCreator>();
        creators.add(new ScheduleCreator("Luna Vale", "YouTube"));
        creators.add(new ScheduleCreator("Kai Ren", "Twitch"));
        creators.add(new ScheduleCreator("Miko Bloom", "YouTube"));
        showCreators(creators);
        clearForm();
    }

    /**
     * Replaces the schedule with the supplied streams, in caller order.
     * The caller chooses which upcoming/published streams to supply.
     * Call on the JavaFX application thread after FXML loading.
     * Supply a non-null list of non-null streams with non-null dates.
     */
    public void showStreams(List<ScheduledStream> streams) {
        allStreams = new ArrayList<ScheduledStream>(streams);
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

        for (ScheduledStream stream : streams) {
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

    @FXML
    private void handleAddStream() {
        String title = streamTitleField.getText().trim();
        ScheduleCreator creator = vtuberComboBox.getValue();
        String startText = startTimeField.getText().trim();
        String endText = endTimeField.getText().trim();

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
        if (!LocalDateTime.of(date, startTime).isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            showFormError("Choose a future start date and time (UTC).");
            return;
        }

        String timeText = startTime.format(STREAM_TIME);
        if (endTime != null) {
            timeText = timeText + "\u2013" + endTime.format(STREAM_TIME);
        }
        timeText = timeText + " UTC";
        ScheduledStream stream = new ScheduledStream(title, creator.getDisplayName(),
                creator.getPlatform(), date, timeText);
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

    private void addStreamRow(ScheduledStream stream) {
        Label titleLabel = new Label(stream.getTitle());
        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("bold-label");

        Label creatorLabel = new Label(stream.getVtuberName()
                + " \u00b7 " + stream.getPlatform());
        creatorLabel.getStyleClass().add("muted-text");

        VBox streamDetails = new VBox(4, titleLabel, creatorLabel);
        streamDetails.setMinWidth(0);
        HBox.setHgrow(streamDetails, Priority.ALWAYS);

        Label dateLabel = new Label(stream.getDate().format(STREAM_DATE));
        Label timeLabel = new Label(stream.getTimeText());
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
    @FXML 
    private void handleOpenDashboard(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(
            getClass().getResource("/fxml/manager-dashboard.fxml")
        );
        Node clickedButton = (Node) event.getSource();
        Scene currentScene = clickedButton.getScene();
        currentScene.setRoot(root);
    }
}
