package com.vtuberagency.ui.fan;

import com.vtuberagency.ui.shared.ProfileController;
import com.vtuberagency.ui.shared.LogoutNavigation;
import com.vtuberagency.ui.fan.FanStreamView;
import com.vtuberagency.controller.FanController;
import com.vtuberagency.controller.ScheduleController;
import com.vtuberagency.model.Schedule;
import com.vtuberagency.model.User;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.session.SessionContext;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Fan schedule view for one selected followed VTuber, using existing business methods. */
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
    @FXML private Button viewProfileButton;
    @FXML private ComboBox<Vtuber> creatorComboBox;
    @FXML private Label selectedCreatorLabel;

    private List<FanStreamView> displayedStreams = new ArrayList<FanStreamView>();
    private User pageUser;
    private boolean busy;
    private boolean closed;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        creatorComboBox.setConverter(new CreatorNameConverter());
        showFanProfile(null);
        try {
            pageUser = SessionContext.requireFan();
            showFanProfile(pageUser.getUsername());
            refreshStreams();
        } catch (SecurityException ex) {
            showStreamsError("Sign in as a fan to view a followed VTuber's schedule.");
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
     */
    public void showStreams(List<FanStreamView> streams) {
        List<FanStreamView> copy = copyStreams(streams);
        displayedStreams = copy;
        streamRows.getChildren().clear();
        for (FanStreamView stream : displayedStreams) {
            addStreamRow(stream);
        }
        int count = displayedStreams.size();
        streamCountLabel.setText(count + (count == 1 ? " stream" : " streams"));
        boolean empty = displayedStreams.isEmpty();
        setShown(streamRows, !empty);
        streamsStatusLabel.setText(empty ? "No upcoming streams for this VTuber." : "");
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
        updateControls();
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** Reload followed choices and the selected creator; preserve selection by saved user ID. */
    public void refreshStreams() {
        if (busy || !hasCurrentSession()) {
            return;
        }
        Integer selectedId = null;
        if (creatorComboBox.getValue() != null) {
            selectedId = creatorComboBox.getValue().getUserId();
        }
        busy = true;
        selectedCreatorLabel.setText("Upcoming streams");
        showStreamsLoading();
        try {
            requirePageSession();
            ArrayList<Vtuber> creators = FanController.getFollowedVTubers();
            if (!canApplyResponse()) {
                return;
            }
            showFanProfile(pageUser.getUsername());
            creatorComboBox.getItems().setAll(creators);
            Vtuber selected = null;
            for (Vtuber creator : creators) {
                if (selectedId != null && creator.getUserId() == selectedId) {
                    selected = creator;
                    break;
                }
            }
            if (selected == null && !creators.isEmpty()) {
                selected = creators.get(0);
            }
            creatorComboBox.setValue(selected);
            if (selected == null) {
                showStreamsStatus("You are not following any VTubers yet.", false, false);
            } else {
                loadSelectedStreams();
            }
        } catch (Exception ex) {
            if (canApplyResponse()) {
                creatorComboBox.getItems().clear();
                creatorComboBox.setValue(null);
                showStreamsError("Could not load followed VTubers. Try Refresh.");
            }
        } finally {
            busy = false;
            updateControls();
        }
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        refreshStreams();
    }

    @FXML
    private void handleCreatorChanged() {
        if (busy || !hasCurrentSession()) {
            return;
        }
        busy = true;
        try {
            loadSelectedStreams();
        } finally {
            busy = false;
            updateControls();
        }
    }

    private void loadSelectedStreams() {
        Vtuber creator = creatorComboBox.getValue();
        if (creator == null || !creatorComboBox.getItems().contains(creator)) {
            selectedCreatorLabel.setText("Upcoming streams");
            showStreamsStatus("Choose a VTuber to see their upcoming streams.", false, false);
            return;
        }
        selectedCreatorLabel.setText("Upcoming streams for " + creatorName(creator));
        showStreamsLoading();
        try {
            requirePageSession();
            String stageName = creator.getStageName();
            if (stageName == null || stageName.isBlank()) {
                showStreamsError("This VTuber has no saved stage name. Try Refresh.");
                return;
            }
            ArrayList<Schedule> schedules = ScheduleController.getSchedules(stageName);
            if (!canApplyResponse()) {
                return;
            }
            ArrayList<FanStreamView> upcoming = new ArrayList<FanStreamView>();
            Instant now = Instant.now();
            for (Schedule schedule : schedules) {
                if (schedule.getScheduledAt() == null) {
                    throw new IllegalStateException("A saved stream start time is required.");
                }
                if (schedule.getScheduledAt().toInstant().isAfter(now)) {
                    upcoming.add(new FanStreamView(creatorName(creator), schedule.getTitle(),
                            schedule.getScheduledAt(), schedule.getPlatform()));
                }
            }
            showStreams(upcoming);
        } catch (Exception ex) {
            if (canApplyResponse()) {
                showStreamsError("Could not load this VTuber's streams. Try Refresh.");
            }
        }
    }

    private void requirePageSession() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Schedule requests must run on the JavaFX thread.");
        }
        if (!hasCurrentSession()) {
            throw new SecurityException("The fan session changed.");
        }
    }

    private void updateControls() {
        boolean unavailable = busy || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        viewProfileButton.setDisable(unavailable);
        creatorComboBox.setDisable(unavailable || creatorComboBox.getItems().isEmpty());
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canApplyResponse() {
        if (closed) {
            return false;
        }
        if (!hasCurrentSession()) {
            deactivate();
            creatorComboBox.getItems().clear();
            creatorComboBox.setValue(null);
            selectedCreatorLabel.setText("Upcoming streams");
            showFanProfile(null);
            showStreamsError("Your session changed. Sign in as a fan to view your schedule.");
            return false;
        }
        return true;
    }

    private void deactivate() {
        closed = true;
        updateControls();
    }

    private static String creatorName(Vtuber creator) {
        String name = creator.getStageName();
        if (name == null || name.isBlank()) {
            name = creator.getUsername();
        }
        if (name == null || name.isBlank()) {
            return "Creator";
        }
        return name.trim();
    }

    /** Readonly dropdown text; the selected object still carries its saved user ID. */
    private static class CreatorNameConverter extends StringConverter<Vtuber> {
        @Override
        public String toString(Vtuber creator) {
            if (creator == null) {
                return "";
            }
            String name = creatorName(creator);
            String username = creator.getUsername();
            if (username != null && !username.isBlank() && !name.equals(username.trim())) {
                return name + " (@" + username.trim() + ")";
            }
            return name;
        }

        @Override
        public Vtuber fromString(String text) {
            return null;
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
    private void handleOpenProfile(ActionEvent event) throws IOException {
        if (busy || !hasCurrentSession()) {
            return;
        }
        ProfileController.open(event, "/fxml/fan_stream_schedule.fxml", new PageExitAction());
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
