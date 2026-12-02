package com.vtuberagency.ui;

import com.vtuberagency.model.Schedule;
import com.vtuberagency.model.ScheduleStatus;
import java.io.IOException;
import java.net.URL;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class Stream_scheduleController implements Initializable {
    private static final DateTimeFormatter STREAM_DATE =
            DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH);
    private static final DateTimeFormatter STREAM_TIME =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TILE_MONTH =
            DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);

    @FXML private Label fanNameLabel;
    @FXML private Label fanProfileNameLabel;
    @FXML private Label fanAvatarLabel;
    @FXML private VBox streamRows;
    @FXML private Label streamCountLabel;
    @FXML private VBox streamsStatusBox;
    @FXML private Label streamsStatusLabel;
    @FXML private ProgressIndicator streamsProgress;
    @FXML private Button refreshButton;

    private List<Schedule> displayedStreams = new ArrayList<Schedule>();
    private final List<Schedule> previewStreams = new ArrayList<Schedule>();
    private final Callable<List<Schedule>> streamLoader;
    private ScheduleLoadTask activeLoad;

    /** Used by the existing FXML navigation for the local sample preview. */
    public Stream_scheduleController() {
        this(null);
    }

    /**
     * Configure through FXMLLoader's controller factory BEFORE load().
     * A non-null loader is invoked once per opening/Refresh, on a background thread.
     * It must return a non-null list of non-null Schedule objects, already filtered
     * for the captured authenticated fan and ordered by the business layer.
     * Throw on failure; an empty list means a successful read with no matches.
     * The loader must own/close its resources and never access JavaFX controls.
     * Null selects the local preview. Supply the fan name after FXML loading.
     */
    public Stream_scheduleController(Callable<List<Schedule>> streamLoader) {
        this.streamLoader = streamLoader;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showFanProfile(streamLoader == null ? "Jamie Lee" : null);
        if (streamLoader == null) {
            // Temporary, already-filtered UI input: Luna is the sample followed creator.
            LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
            previewStreams.add(new Schedule(1, 1, "Moonlight acoustic session",
                    Timestamp.from(tomorrow.atTime(19, 0).toInstant(ZoneOffset.UTC)),
                    "YouTube", "Luna Vale",
                    Timestamp.from(tomorrow.atTime(20, 30).toInstant(ZoneOffset.UTC)),
                    ScheduleStatus.UPCOMING));
            previewStreams.add(new Schedule(2, 1, "Cozy games and community chat",
                    Timestamp.from(tomorrow.plusDays(2).atTime(18, 0).toInstant(ZoneOffset.UTC)),
                    "Twitch", "Luna Vale", null, ScheduleStatus.UPCOMING));
        }
        refreshStreams();
    }

    /** All public display/refresh methods are called on the JavaFX application thread. */
    public void showFanProfile(String displayName) {
        String name = textOr(displayName, "Fan");
        fanNameLabel.setText(name);
        fanProfileNameLabel.setText(name);
        String[] words = name.split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials += last.substring(0, last.offsetByCodePoints(0, 1));
        }
        fanAvatarLabel.setText(initials.toUpperCase(Locale.ROOT));
    }

    /**
     * Replaces rows in supplied order, without filtering follows/status/date.
     * Copies the list container, not Schedule objects or their mutable Timestamps.
     * A direct supplied result supersedes any pending read for this page.
     */
    public void showStreams(List<Schedule> streams) {
        List<Schedule> copy = copyStreams(streams);
        cancelPendingLoad();
        displayedStreams = copy;
        streamRows.getChildren().clear();
        for (Schedule stream : displayedStreams) {
            addStreamRow(stream);
        }
        int count = displayedStreams.size();
        streamCountLabel.setText(count + (count == 1 ? " stream" : " streams"));
        boolean empty = displayedStreams.isEmpty();
        setShown(streamRows, !empty);
        streamsStatusLabel.setText(empty ? "No upcoming streams from creators you follow." : "");
        streamsStatusLabel.getStyleClass().remove("error-text");
        setShown(streamsProgress, false);
        setShown(streamsStatusBox, empty);
        refreshButton.setDisable(false);
    }

    private void addStreamRow(Schedule stream) {
        ZonedDateTime start = stream.getScheduledAt() == null
                ? null : stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC);
        Label month = new Label(start == null ? "TBC"
                : start.format(TILE_MONTH).toUpperCase(Locale.ROOT));
        month.getStyleClass().add("day-month");
        Label day = new Label(start == null ? "—" : Integer.toString(start.getDayOfMonth()));
        day.getStyleClass().add("day-number");
        VBox tile = new VBox(month, day);
        tile.setAlignment(Pos.CENTER);
        tile.setMinWidth(44);
        tile.setMaxWidth(44);
        tile.getStyleClass().addAll("day-tile", "soft-action");

        Label title = rowLabel(textOr(stream.getTitle(), "Untitled stream"), "bold-label");
        Label creator = rowLabel(textOr(stream.getVtuberName(), "VTuber " + stream.getVtuberId())
                + " · " + textOr(stream.getPlatform(), "Platform to be confirmed"), "muted-text");
        Label date = rowLabel(formatStreamTime(stream), "muted-text");
        VBox details = new VBox(4, title, creator, date);
        details.setAlignment(Pos.CENTER_LEFT);
        details.setMinWidth(0);
        details.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(details, Priority.ALWAYS);

        Label status = new Label();
        status.setMinWidth(Label.USE_PREF_SIZE);
        if (stream.getStatus() == ScheduleStatus.UPCOMING) {
            status.setText("Scheduled");
            status.getStyleClass().add("green-chip");
        } else if (stream.getStatus() == ScheduleStatus.LIVE) {
            status.setText("Live");
            status.getStyleClass().add("green-chip");
        } else if (stream.getStatus() == ScheduleStatus.CANCELLED) {
            status.setText("Cancelled");
            status.getStyleClass().add("red-chip");
        } else {
            status.setText("Unknown");
            status.getStyleClass().add("pending-chip");
        }
        HBox row = new HBox(12, tile, details, status);
        row.setUserData(stream.getScheduleId());
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(88);
        row.setMinWidth(0);
        row.getStyleClass().add("stream-line");
        streamRows.getChildren().add(row);
    }

    private Label rowLabel(String text, String style) {
        Label label = new Label(text);
        label.setMinWidth(0);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    private String formatStreamTime(Schedule stream) {
        if (stream.getScheduledAt() == null) {
            return "Time to be confirmed";
        }
        ZonedDateTime start = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC);
        String text = start.format(STREAM_DATE) + " · " + start.format(STREAM_TIME);
        if (stream.getEndsAt() != null) {
            ZonedDateTime end = stream.getEndsAt().toInstant().atZone(ZoneOffset.UTC);
            text += " – ";
            if (!start.toLocalDate().equals(end.toLocalDate())) {
                text += end.format(STREAM_DATE) + " · ";
            }
            text += end.format(STREAM_TIME);
        }
        return text + " UTC";
    }

    private String textOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private List<Schedule> copyStreams(List<Schedule> streams) {
        List<Schedule> copy = new ArrayList<Schedule>(Objects.requireNonNull(streams));
        for (Schedule stream : copy) {
            Objects.requireNonNull(stream, "Schedule results must not contain null.");
        }
        return copy;
    }

    public void showStreamsLoading() {
        showStreamsStatus("Loading streams…", true, false);
    }

    public void showStreamsError(String message) {
        showStreamsStatus(textOr(message, "Could not load streams. Please try Refresh."), false, true);
    }

    private void showStreamsStatus(String message, boolean loading, boolean error) {
        cancelPendingLoad();
        displayedStreams = new ArrayList<Schedule>();
        streamRows.getChildren().clear();
        setShown(streamRows, false);
        streamCountLabel.setText("");
        streamsStatusLabel.setText(message);
        streamsStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            streamsStatusLabel.getStyleClass().add("error-text");
        }
        setShown(streamsProgress, loading);
        setShown(streamsStatusBox, true);
        refreshButton.setDisable(loading);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** Requests fresh results from the configured source; ignores overlapping requests. */
    public void refreshStreams() {
        if (activeLoad != null) {
            return;
        }
        showStreamsLoading();
        activeLoad = new ScheduleLoadTask(new ArrayList<Schedule>(previewStreams));
        Thread worker = new Thread(activeLoad, "fan-schedule-load");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        refreshStreams();
    }

    private void cancelPendingLoad() {
        if (activeLoad != null) {
            ScheduleLoadTask previous = activeLoad;
            activeLoad = null;
            previous.cancel();
        }
    }

    private class ScheduleLoadTask extends Task<List<Schedule>> {
        private final List<Schedule> previewSnapshot;

        private ScheduleLoadTask(List<Schedule> previewSnapshot) {
            this.previewSnapshot = previewSnapshot;
        }

        @Override
        protected List<Schedule> call() throws Exception {
            // No controls are touched here. A null/bad result is a failure, not empty success.
            return copyStreams(streamLoader == null ? previewSnapshot : streamLoader.call());
        }

        @Override
        protected void succeeded() {
            if (activeLoad == this) {
                activeLoad = null;
                showStreams(getValue());
            }
        }

        @Override
        protected void failed() {
            if (activeLoad == this) {
                activeLoad = null;
                showStreamsError(null);
            }
        }

        @Override
        protected void cancelled() {
            if (activeLoad == this) {
                activeLoad = null;
                showStreamsError("Loading was cancelled. Please try Refresh.");
            }
        }
    }

    @FXML
    private void handleOpenDiscover(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_discover_vtuber.fxml"));
        cancelPendingLoad();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_polls.fxml"));
        cancelPendingLoad();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }
}
