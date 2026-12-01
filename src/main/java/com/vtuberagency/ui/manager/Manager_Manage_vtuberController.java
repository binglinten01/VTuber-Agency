package com.vtuberagency.ui.manager;

import com.vtuberagency.ui.manager.ManagedVtuber;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

public class Manager_Manage_vtuberController implements Initializable {

    @FXML
    private GridPane vtuberRosterGrid;

    @FXML
    private Label vtuberCountLabel;

    @FXML
    private Label rosterSummaryLabel;

    @FXML
    private Label rosterFooterLabel;

    @FXML
    private Label emptyRosterLabel;

    @FXML
    private Label rosterFeedbackLabel;

    @FXML
    private TextField vtuberSearchField;

    @FXML
    private VBox addVtuberForm;

    @FXML
    private TextField vtuberNameField;

    @FXML
    private ComboBox<String> vtuberPlatformComboBox;

    @FXML
    private TextField vtuberChannelField;

    @FXML
    private Label vtuberFormErrorLabel;

    private List<ManagedVtuber> allVtubers = new ArrayList<ManagedVtuber>();
    private int nextLocalId = 1;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        vtuberPlatformComboBox.getItems().add("YouTube");
        vtuberPlatformComboBox.getItems().add("Twitch");
        vtuberSearchField.textProperty().addListener(new RosterSearchListener());

        // Temporary display input until the business layer supplies the roster.
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
        LocalDate firstDate = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        List<ManagedVtuber> vtubers = new ArrayList<ManagedVtuber>();
        vtubers.add(new ManagedVtuber("vtuber-demo-001", "Luna Vale", "YouTube",
                "lunavale", "24.8K", firstDate.plusDays(1).format(dateFormat) + " \u00b7 19:00"));
        vtubers.add(new ManagedVtuber("vtuber-demo-002", "Kai Ren", "Twitch",
                "kairenlive", "18.2K", firstDate.format(dateFormat) + " \u00b7 20:00"));
        vtubers.add(new ManagedVtuber("vtuber-demo-003", "Miko Bloom", "YouTube",
                "mikobloom", "12.6K", firstDate.plusDays(2).format(dateFormat) + " \u00b7 16:00"));
        showVtubers(vtubers);
    }

    /**
     * Replaces the supplied roster while keeping the current search filter.
     * Call on the JavaFX application thread after FXML loading.
     * Supply non-null objects/strings with unique, non-null IDs and nonblank names.
     */
    public void showVtubers(List<ManagedVtuber> vtubers) {
        allVtubers = new ArrayList<ManagedVtuber>(vtubers);
        rosterFeedbackLabel.setVisible(false);
        rosterFeedbackLabel.setManaged(false);
        renderVtubers();
    }

    private void renderVtubers() {
        // This grid contains data rows only; the heading is a separate FXML grid.
        vtuberRosterGrid.getChildren().clear();
        vtuberRosterGrid.getRowConstraints().clear();
        String query = vtuberSearchField.getText().trim().toLowerCase(Locale.ROOT);
        int gridRow = 0;
        for (ManagedVtuber vtuber : allVtubers) {
            if (matchesSearch(vtuber, query)) {
                addVtuberRow(vtuber, gridRow);
                gridRow++;
            }
        }

        vtuberCountLabel.setText("All VTubers \u00b7 " + allVtubers.size());
        String creatorText = " creators";
        if (gridRow == 1) {
            creatorText = " creator";
        }
        if (query.isEmpty()) {
            rosterSummaryLabel.setText(gridRow + creatorText);
        } else {
            rosterSummaryLabel.setText(gridRow + " matching" + creatorText);
        }
        rosterFooterLabel.setText("Showing " + gridRow + " of "
                + allVtubers.size() + " VTubers");
        boolean empty = gridRow == 0;
        emptyRosterLabel.setVisible(empty);
        emptyRosterLabel.setManaged(empty);
        if (allVtubers.isEmpty()) {
            emptyRosterLabel.setText("No VTubers in this roster. Add one to get started.");
        } else {
            emptyRosterLabel.setText("No VTubers match this search.");
        }
    }

    private boolean matchesSearch(ManagedVtuber vtuber, String query) {
        String channel = normalizeHandle(vtuber.getChannelHandle()).toLowerCase(Locale.ROOT);
        return vtuber.getDisplayName().toLowerCase(Locale.ROOT).contains(query)
                || channel.contains(query)
                || ("@" + channel).contains(query)
                || vtuber.getPlatform().toLowerCase(Locale.ROOT).contains(query);
    }

    private void addVtuberRow(ManagedVtuber vtuber, int gridRow) {
        RowConstraints rowSize = new RowConstraints();
        rowSize.setMinHeight(74);
        vtuberRosterGrid.getRowConstraints().add(rowSize);
        Region background = new Region();
        background.getStyleClass().add("roster-row-background");
        vtuberRosterGrid.add(background, 0, gridRow, 4, 1);

        Label avatar = new Label(getInitials(vtuber.getDisplayName()));
        avatar.setMaxHeight(36);
        avatar.getStyleClass().add("avatar");
        avatar.getStyleClass().add("blue");
        Label name = new Label(vtuber.getDisplayName());
        name.setWrapText(true);
        name.getStyleClass().add("bold-label");
        HBox nameCell = new HBox(10, avatar, name);
        nameCell.setAlignment(Pos.CENTER_LEFT);
        nameCell.getStyleClass().add("roster-cell");
        nameCell.setMinWidth(0);

        Label channel = new Label(vtuber.getChannelHandle() + " \u00b7 " + vtuber.getAudienceText());
        channel.setWrapText(true);
        channel.getStyleClass().add("muted-text");
        VBox channelCell = new VBox(5, new Label(vtuber.getPlatform()), channel);
        channelCell.setAlignment(Pos.CENTER_LEFT);
        channelCell.getStyleClass().add("roster-cell");
        channelCell.setMinWidth(0);

        Label nextStream = new Label(vtuber.getNextStreamText());
        nextStream.setWrapText(true);
        VBox streamCell = new VBox(nextStream);
        streamCell.setAlignment(Pos.CENTER_LEFT);
        streamCell.getStyleClass().add("roster-cell");
        streamCell.setMinWidth(0);

        Button removeButton = new Button("Remove");
        removeButton.getStyleClass().add("reject");
        removeButton.setAccessibleText("Remove " + vtuber.getDisplayName() + " from this roster");
        removeButton.setOnAction(new RemoveVtuberHandler(vtuber.getId()));
        HBox actionCell = new HBox(removeButton);
        actionCell.setAlignment(Pos.CENTER_LEFT);
        actionCell.getStyleClass().add("roster-cell");
        vtuberRosterGrid.add(nameCell, 0, gridRow);
        vtuberRosterGrid.add(channelCell, 1, gridRow);
        vtuberRosterGrid.add(streamCell, 2, gridRow);
        vtuberRosterGrid.add(actionCell, 3, gridRow);
    }

    private String getInitials(String displayName) {
        String[] words = displayName.trim().split("\\s+");
        String initials = words[0].substring(0, 1);
        if (words.length > 1) {
            initials = initials + words[words.length - 1].substring(0, 1);
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    @FXML
    private void handleOpenAddVtuber() {
        clearAddForm();
        rosterFeedbackLabel.setVisible(false);
        rosterFeedbackLabel.setManaged(false);
        addVtuberForm.setVisible(true);
        addVtuberForm.setManaged(true);
        vtuberNameField.requestFocus();
    }

    @FXML
    private void handleCancelAddVtuber() {
        clearAddForm();
        addVtuberForm.setVisible(false);
        addVtuberForm.setManaged(false);
    }

    @FXML
    private void handleClearSearch() {
        vtuberSearchField.clear();
    }

    @FXML
    private void handleSaveVtuber() {
        String name = vtuberNameField.getText().trim();
        String platform = vtuberPlatformComboBox.getValue();
        String handle = normalizeHandle(vtuberChannelField.getText());
        if (name.isEmpty()) {
            showFormError("Enter a display name.");
            return;
        }
        if (platform == null || !vtuberPlatformComboBox.getItems().contains(platform)) {
            showFormError("Choose a platform from the list.");
            return;
        }
        if (!isValidHandle(handle)) {
            showFormError("Enter a channel handle without spaces, a URL, or extra @ signs.");
            return;
        }
        for (ManagedVtuber vtuber : allVtubers) {
            if (vtuber.getPlatform().equalsIgnoreCase(platform)
                    && normalizeHandle(vtuber.getChannelHandle()).equalsIgnoreCase(handle)) {
                showFormError("That channel is already in this roster.");
                return;
            }
        }

        ManagedVtuber vtuber = new ManagedVtuber(createLocalId(), name, platform,
                handle, "Audience not supplied", "No stream supplied");
        allVtubers.add(vtuber);
        // Show the new entry even if the previous search would have hidden it.
        if (vtuberSearchField.getText().isEmpty()) {
            renderVtubers();
        } else {
            // Clearing the text notifies the search listener, which renders once.
            vtuberSearchField.clear();
        }
        handleCancelAddVtuber();
        showFeedback(name + " added to this screen.");
    }

    private String normalizeHandle(String handle) {
        String normalized = handle.trim();
        if (normalized.startsWith("@")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private boolean isValidHandle(String handle) {
        if (handle.isEmpty()) {
            return false;
        }
        for (int index = 0; index < handle.length(); index++) {
            char character = handle.charAt(index);
            if (Character.isWhitespace(character) || character == '/'
                    || character == '\\' || character == '@') {
                return false;
            }
        }
        return true;
    }

    private String createLocalId() {
        String id = "local-vtuber-" + nextLocalId;
        while (containsId(id)) {
            nextLocalId++;
            id = "local-vtuber-" + nextLocalId;
        }
        nextLocalId++;
        return id;
    }

    private boolean containsId(String id) {
        for (ManagedVtuber vtuber : allVtubers) {
            if (vtuber.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void removeVtuber(String id) {
        for (int index = 0; index < allVtubers.size(); index++) {
            ManagedVtuber vtuber = allVtubers.get(index);
            if (vtuber.getId().equals(id)) {
                allVtubers.remove(index);
                renderVtubers();
                showFeedback(vtuber.getDisplayName() + " removed from this screen.");
                return;
            }
        }
    }

    private void clearAddForm() {
        vtuberNameField.clear();
        vtuberPlatformComboBox.setValue(null);
        vtuberChannelField.clear();
        vtuberFormErrorLabel.setText("");
        vtuberFormErrorLabel.setVisible(false);
        vtuberFormErrorLabel.setManaged(false);
    }

    private void showFormError(String message) {
        vtuberFormErrorLabel.setText(message);
        vtuberFormErrorLabel.setVisible(true);
        vtuberFormErrorLabel.setManaged(true);
    }

    private void showFeedback(String message) {
        rosterFeedbackLabel.setText(message);
        rosterFeedbackLabel.setVisible(true);
        rosterFeedbackLabel.setManaged(true);
    }

    private class RemoveVtuberHandler implements EventHandler<ActionEvent> {
        private final String vtuberId;

        public RemoveVtuberHandler(String vtuberId) {
            this.vtuberId = vtuberId;
        }

        @Override
        public void handle(ActionEvent event) {
            removeVtuber(vtuberId);
        }
    }

    private class RosterSearchListener implements InvalidationListener {
        @Override
        public void invalidated(Observable observable) {
            renderVtubers();
        }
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
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(
            getClass().getResource("/fxml/Manager_Stream_schedule.fxml")
        );
        Node clickedButton = (Node) event.getSource();
        Scene currentScene = clickedButton.getScene();
        currentScene.setRoot(root);
    }
}
