package com.vtuberagency.ui;

import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

    private List<FanStreamView> displayedStreams = new ArrayList<FanStreamView>();
    private final Callable<Result> suppliedLoader;
    private Callable<Result> scheduleLoader;
    private User pageUser;
    private ScheduleLoadTask activeLoad;
    private boolean closed;

    /** Normal FXML navigation awaits a typed backend read dependency. */
    public Stream_scheduleController() {
        this(null);
    }

    /**
     * An alternate read source can be supplied through an FXMLLoader controller factory.
     * It must return detached, ordered upcoming streams for the captured fan or throw.
     */
    public Stream_scheduleController(Callable<Result> scheduleLoader) {
        this.suppliedLoader = scheduleLoader;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showFanProfile(null);
        try {
            pageUser = SessionContext.requireFan();
            showFanProfile(pageUser.getUsername());
            scheduleLoader = suppliedLoader;
            if (scheduleLoader == null) {
                showStreamsError("Saved followed streams are not available yet.");
                return;
            }
            refreshStreams();
        } catch (SecurityException ex) {
            showStreamsError("Sign in as a fan to view streams from creators you follow.");
        }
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
     * Replaces rows in supplied order, without filtering follows or dates.
     * Copies the list container; FanStreamView protects its timestamp with copies.
     * A direct supplied result supersedes any pending read for this page.
     */
    public void showStreams(List<FanStreamView> streams) {
        List<FanStreamView> copy = copyStreams(streams);
        cancelPendingLoad();
        displayedStreams = copy;
        streamRows.getChildren().clear();
        for (FanStreamView stream : displayedStreams) {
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
        updateControls();
    }

    private void addStreamRow(FanStreamView stream) {
        ZonedDateTime start = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC);
        Label month = new Label(start.format(TILE_MONTH).toUpperCase(Locale.ROOT));
        month.getStyleClass().add("day-month");
        Label day = new Label(Integer.toString(start.getDayOfMonth()));
        day.getStyleClass().add("day-number");
        VBox tile = new VBox(month, day);
        tile.setAlignment(Pos.CENTER);
        tile.setMinWidth(44);
        tile.setMaxWidth(44);
        tile.getStyleClass().addAll("day-tile", "soft-action");

        Label title = rowLabel(textOr(stream.getTitle(), "Untitled stream"), "bold-label");
        Label creator = rowLabel(textOr(stream.getCreatorName(), "Creator")
                + " · " + textOr(stream.getPlatform(), "Platform to be confirmed"), "muted-text");
        Label date = rowLabel(formatStreamTime(stream), "muted-text");
        VBox details = new VBox(4, title, creator, date);
        details.setAlignment(Pos.CENTER_LEFT);
        details.setMinWidth(0);
        details.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox row = new HBox(12, tile, details);
        row.setUserData(stream);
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

    private String formatStreamTime(FanStreamView stream) {
        ZonedDateTime start = stream.getScheduledAt().toInstant().atZone(ZoneOffset.UTC);
        String text = start.format(STREAM_DATE) + " · " + start.format(STREAM_TIME);
        return text + " UTC";
    }

    private String textOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private List<FanStreamView> copyStreams(List<FanStreamView> streams) {
        if (streams == null) {
            throw new IllegalArgumentException("Stream results must not be null.");
        }
        List<FanStreamView> copy = new ArrayList<FanStreamView>();
        for (FanStreamView stream : streams) {
            if (stream == null) {
                throw new IllegalArgumentException("Stream results must not contain null.");
            }
            copy.add(stream);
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
        displayedStreams = new ArrayList<FanStreamView>();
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
        refreshButton.setDisable(scheduleLoader == null || loading || !hasCurrentSession());
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** Requests fresh results from the configured source; ignores overlapping requests. */
    public void refreshStreams() {
        if (activeLoad != null || !hasCurrentSession() || scheduleLoader == null) {
            return;
        }
        showStreamsLoading();
        activeLoad = new ScheduleLoadTask(scheduleLoader);
        updateControls();
        FanRequestQueue.execute(activeLoad);
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        refreshStreams();
    }

    private void cancelPendingLoad() {
        if (activeLoad != null) {
            ScheduleLoadTask previous = activeLoad;
            activeLoad = null;
            previous.cancel(false);
        }
    }

    private void updateControls() {
        refreshButton.setDisable(scheduleLoader == null || activeLoad != null || !hasCurrentSession());
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canComplete(ScheduleLoadTask task) {
        if (activeLoad != task || closed) {
            return false;
        }
        if (!hasCurrentSession()) {
            deactivate();
            showFanProfile(null);
            showStreamsError("Your session changed. Sign in as a fan to view your schedule.");
            return false;
        }
        return true;
    }

    private void deactivate() {
        closed = true;
        cancelPendingLoad();
        updateControls();
    }

    private class ScheduleLoadTask extends Task<Result> {
        private final Callable<Result> requestLoader;

        private ScheduleLoadTask(Callable<Result> requestLoader) {
            this.requestLoader = requestLoader;
        }

        @Override
        protected Result call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            Result result = requestLoader.call();
            if (result == null) {
                throw new IllegalStateException("Schedule results must not be null.");
            }
            return result;
        }

        @Override
        protected void succeeded() {
            if (canComplete(this)) {
                activeLoad = null;
                Result result = getValue();
                showFanProfile(result.getFanName());
                showStreams(result.getStreams());
            }
        }

        @Override
        protected void failed() {
            if (canComplete(this)) {
                activeLoad = null;
                showStreamsError(null);
            }
        }

        @Override
        protected void cancelled() {
            if (canComplete(this)) {
                activeLoad = null;
                showStreamsError("Loading was cancelled. Please try Refresh.");
            }
        }
    }

    @FXML
    private void handleOpenDiscover(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_discover_vtuber.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_polls.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new ScheduleLogoutAction());
    }

    private class ScheduleLogoutAction implements Runnable {
        @Override
        public void run() {
            deactivate();
        }
    }

    // UI data container only; receives already mapped stream display objects.
    /** Keeps the fan name and stream list together as one completed read. */
    public static class Result {
        private final String fanName;
        private final ArrayList<FanStreamView> streams;

        public Result(String fanName, List<FanStreamView> streams) {
            if (streams == null) {
                throw new IllegalArgumentException("Stream results must not be null.");
            }
            this.fanName = fanName;
            this.streams = new ArrayList<FanStreamView>();
            for (FanStreamView stream : streams) {
                if (stream == null) {
                    throw new IllegalArgumentException("Stream results must not contain null.");
                }
                this.streams.add(stream);
            }
        }

        public String getFanName() {
            return fanName;
        }

        public ArrayList<FanStreamView> getStreams() {
            return new ArrayList<FanStreamView>(streams);
        }
    }

}
