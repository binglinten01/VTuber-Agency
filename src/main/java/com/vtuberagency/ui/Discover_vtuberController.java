package com.vtuberagency.ui;

import com.vtuberagency.model.TalentStatus;
import com.vtuberagency.model.TalentStatus;
import com.vtuberagency.model.Vtuber;
import com.vtuberagency.model.Vtuber;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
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

public class Discover_vtuberController implements Initializable {
    @FXML private Label fanNameLabel;
    @FXML private Label fanProfileNameLabel;
    @FXML private Label fanAvatarLabel;
    @FXML private VBox creatorRows;
    @FXML private Label creatorSummaryLabel;
    @FXML private VBox creatorsStatusBox;
    @FXML private Label creatorsStatusLabel;
    @FXML private ProgressIndicator creatorsProgress;

    private List<Vtuber> allVtubers = new ArrayList<Vtuber>();
    private List<Integer> followedVtuberIds = new ArrayList<Integer>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Temporary UI input until teammates supply discovery results for this fan.
        showFanProfile("Jamie Lee");
        List<Vtuber> vtubers = new ArrayList<Vtuber>();
        vtubers.add(new Vtuber(1, "lunavale", "Luna Vale", "Cozy gaming · Music",
                TalentStatus.ACTIVE, null, 10, 24800));
        vtubers.add(new Vtuber(2, "kairenlive", "Kai Ren", "Adventure · Variety",
                TalentStatus.ACTIVE, null, 20, 18200));
        vtubers.add(new Vtuber(3, "mikobloom", "Miko Bloom", "Art · Just chatting",
                TalentStatus.ACTIVE, null, 10, 12600));
        List<Integer> followedIds = new ArrayList<Integer>();
        followedIds.add(1);
        showVtubers(vtubers, followedIds);
    }

    /** Supplies this page's fan name after FXML loading, on the JavaFX thread. */
    public void showFanProfile(String displayName) {
        String name = displayName;
        if (name == null || name.isBlank()) {
            name = "Fan";
        }
        name = name.trim();
        fanNameLabel.setText(name);
        fanProfileNameLabel.setText(name);
        fanAvatarLabel.setText(getInitials(name));
    }

    /**
     * Replaces this page's profiles and local follow state after FXML loading.
     * Call on the JavaFX application thread. Supply non-null lists/elements,
     * unique creator IDs and no duplicate followed IDs.
     * Profiles may come from any manager. Unknown followed IDs create no rows.
     * List containers are copied; profile objects are read without mutation.
     * Following is a local preview and resets when this page is loaded again.
     */
    public void showVtubers(List<Vtuber> vtubers, List<Integer> followedIds) {
        allVtubers = new ArrayList<Vtuber>(vtubers);
        followedVtuberIds = new ArrayList<Integer>(followedIds);
        renderVtubers();
    }

    private void renderVtubers() {
        creatorRows.getChildren().clear();
        int followingCount = 0;

        // Each pass preserves supplied order within its group.
        for (Vtuber vtuber : allVtubers) {
            if (followedVtuberIds.contains(vtuber.getUserId())) {
                addCreatorRow(vtuber);
                followingCount++;
            }
        }
        for (Vtuber vtuber : allVtubers) {
            if (!followedVtuberIds.contains(vtuber.getUserId())) {
                addCreatorRow(vtuber);
            }
        }

        String creatorText = allVtubers.size() == 1 ? " creator" : " creators";
        creatorSummaryLabel.setText(allVtubers.size() + creatorText
                + " · " + followingCount + " following");
        boolean empty = allVtubers.isEmpty();
        setShown(creatorRows, !empty);
        creatorsStatusLabel.setText(empty ? "No VTubers to discover yet." : "");
        creatorsStatusLabel.getStyleClass().remove("error-text");
        setShown(creatorsProgress, false);
        setShown(creatorsStatusBox, empty);
    }

    private void addCreatorRow(Vtuber vtuber) {
        String name = getDisplayName(vtuber);
        Label avatar = new Label(getInitials(name));
        avatar.getStyleClass().addAll("avatar", "blue");
        avatar.setMinWidth(36);

        Label nameLabel = new Label(name);
        nameLabel.setMinWidth(0);
        nameLabel.setWrapText(true);
        nameLabel.getStyleClass().add("bold-label");

        String bio = vtuber.getBio();
        if (bio == null || bio.isBlank()) {
            bio = "No bio supplied";
        }
        Label bioLabel = new Label(bio);
        bioLabel.setMinWidth(0);
        bioLabel.setWrapText(true);
        bioLabel.getStyleClass().add("muted-text");
        VBox details = new VBox(4, nameLabel, bioLabel);
        details.setMinWidth(0);
        details.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(details, Priority.ALWAYS);

        boolean following = followedVtuberIds.contains(vtuber.getUserId());
        Button followButton = new Button(following ? "Following" : "Follow");
        followButton.setId("followVtuber-" + vtuber.getUserId());
        followButton.setMinHeight(36);
        followButton.setMinWidth(90);
        followButton.setAccessibleText((following ? "Unfollow " : "Follow ") + name);
        followButton.setAccessibleHelp("Follow preview; changes last while this screen is open.");
        if (following) {
            followButton.getStyleClass().add("soft-action");
        }
        followButton.setOnAction(new FollowHandler(vtuber.getUserId()));

        HBox row = new HBox(12, avatar, details, followButton);
        row.setUserData(vtuber.getUserId());
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(68);
        row.setMinWidth(0);
        row.getStyleClass().add("stream-line");
        creatorRows.getChildren().add(row);
    }

    private String getDisplayName(Vtuber vtuber) {
        String name = vtuber.getStageName();
        if (name == null || name.isBlank()) {
            name = vtuber.getUsername();
        }
        if (name == null || name.isBlank()) {
            name = "VTuber " + vtuber.getUserId();
        }
        return name.trim();
    }

    /** Receives a nonblank display name, including the fallbacks above. */
    private String getInitials(String name) {
        String[] words = name.trim().split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials = initials + last.substring(0, last.offsetByCodePoints(0, 1));
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    private void toggleFollow(int vtuberId) {
        if (followedVtuberIds.contains(vtuberId)) {
            // Choose remove(Object), not remove(int index).
            followedVtuberIds.remove(Integer.valueOf(vtuberId));
        } else {
            followedVtuberIds.add(vtuberId);
        }
        renderVtubers();
        // Keep keyboard focus on the same creator after replacing/reordering rows.
        Node replacementButton = creatorRows.lookup("#followVtuber-" + vtuberId);
        if (replacementButton != null) {
            replacementButton.requestFocus();
        }
    }

    public void showVtubersLoading() {
        showVtubersStatus("Loading VTubers…", true, false);
    }

    public void showVtubersError(String message) {
        if (message == null || message.isBlank()) {
            message = "Could not load VTubers. Please try again.";
        }
        showVtubersStatus(message, false, true);
    }

    private void showVtubersStatus(String message, boolean loading, boolean error) {
        allVtubers = new ArrayList<Vtuber>();
        followedVtuberIds = new ArrayList<Integer>();
        creatorRows.getChildren().clear();
        setShown(creatorRows, false);
        creatorSummaryLabel.setText("");
        creatorsStatusLabel.setText(message);
        creatorsStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            creatorsStatusLabel.getStyleClass().add("error-text");
        }
        setShown(creatorsProgress, loading);
        setShown(creatorsStatusBox, true);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private class FollowHandler implements EventHandler<ActionEvent> {
        private final int vtuberId;

        public FollowHandler(int vtuberId) {
            this.vtuberId = vtuberId;
        }

        @Override
        public void handle(ActionEvent event) {
            toggleFollow(vtuberId);
        }
    }

    @FXML
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_stream_schedule.fxml"));
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_polls.fxml"));
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }
}
