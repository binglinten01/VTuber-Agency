
package com.vtuberagency.ui.manager;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import java.util.List;


public class Manager_dashboardController implements Initializable {

    private static final int STREAM_VISIBLE_ROWS = 3;
    private static final int STREAM_ROW_HEIGHT = 72;
    private static final DateTimeFormatter STREAM_MONTH =
            DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
    private static final DateTimeFormatter STREAM_DAY =
            DateTimeFormatter.ofPattern("dd", Locale.ENGLISH);

    @FXML
    private Label greetingLabel;

    @FXML
    private Label managerNameLabel;
    // Grid used to display content proposals.
    @FXML
    private GridPane proposalGrid;
    // Pagination controls for the proposal grid.
    @FXML
    private Button nextProposalsButton;

    @FXML
    private Label proposalPageLabel;
    
    @FXML
    private Button previousProposalsButton;
    
    @FXML
    private VBox streamRows;

    @FXML
    private ScrollPane streamScrollPane;

    @FXML
    private Label emptyStreamsLabel;
    @FXML
    private VBox rosterRows;
    // Stores the current page index, starting from 0.
    private int currentPage = 0;
    // Determines the maximum number of proposals displayed per page.
    private int pageSize = 2;
    // Stores all proposals, including those not currently displayed.
    private List<ProposalRow> allProposals = List.of();

    @Override //main operation
    public void initialize(URL url, ResourceBundle rb) {
        showManagerName("NAME");
    //// Create a list of demo proposals and display them in the proposal grid.    
    List<ProposalRow> proposals = List.of(
        new ProposalRow(
            "proposal-demo-001", "Moonlight acoustic session",
            "Music", "Luna Vale", "Nov 5, 2026"
        ),
        new ProposalRow(
            "proposal-demo-002", "Community challenge night",
            "Gaming", "Kai Ren", "Nov 4, 2026"
        ),
        new ProposalRow(
            "proposal-demo-003", "Sunday sketchbook planning",
            "Art", "Miko Bloom", "Nov 3, 2026"
        )
    );
    
    // Store the complete proposal list for pagination.
    allProposals = proposals;
    // Display the first page of proposals.
    renderCurrentPage();
    // Demo data until the business layer supplies the upcoming schedule.
    LocalDate firstStreamDate = LocalDate.now(ZoneOffset.UTC).plusDays(1);
    showStreams(List.of(
        new StreamPreview("Pixel quest: chapter two",
                "Kai Ren · 20:00–22:00 UTC", firstStreamDate),
        new StreamPreview("Cozy co-op night",
                "Luna Vale · 19:00–21:00 UTC", firstStreamDate.plusDays(1)),
        new StreamPreview("Sunday sketchbook",
                "Miko Bloom · 16:00–18:00 UTC", firstStreamDate.plusDays(2)),
        new StreamPreview("Sunday sketchbook",
                "Miko Bloom · 16:00–18:00 UTC", firstStreamDate.plusDays(2))    
    ));
    List<RosterPreview> members = List.of(
        new RosterPreview("Luna Vale", true),
        new RosterPreview("Kai Ren", true),
        new RosterPreview("Miko Bloom", false),
        new RosterPreview("Astra Noir", true),
        new RosterPreview("Nori Wave", false),
        new RosterPreview("Hana Fox", false),
        new RosterPreview("Rei Sol", true),
        new RosterPreview("Yuna Mist", false)
    );
    showRoster(members);
    }
    
    // Updates the manager's name in the dashboard labels.
    public void showManagerName(String displayName) {
        greetingLabel.setText("Welcome, " + displayName);
        managerNameLabel.setText(displayName);
    }
    
    
    // Displays the supplied proposals in the proposal grid.
    private void showProposal(List<ProposalRow> proposals) {
        // Remove old data rows while keeping the header.
        proposalGrid.getChildren().removeIf(node -> {
            Integer row = GridPane.getRowIndex(node);
            return row != null && row > 0;
        });

        int gridRow = 1;
        // Add each proposal to the grid and move to the next row.
        for (ProposalRow proposal : proposals) {
            addProposalRow(proposal, gridRow);
            gridRow++;
        }
    }
    
    /**
     * Displays all supplied scheduled streams in a viewport up to three rows tall.
     * Call on the JavaFX application thread after FXML loading.
     */
    public void showStreams(List<StreamPreview> streams) {
        streamRows.getChildren().clear();

        boolean empty = streams.isEmpty();
        emptyStreamsLabel.setVisible(empty);
        emptyStreamsLabel.setManaged(empty);
        streamScrollPane.setVisible(!empty);
        streamScrollPane.setManaged(!empty);
        streamScrollPane.setPrefHeight(
                Math.min(STREAM_VISIBLE_ROWS, streams.size()) * STREAM_ROW_HEIGHT);
        streamScrollPane.setVvalue(0);

        for (int index = 0; index < streams.size(); index++) {
            StreamPreview stream = streams.get(index);
            streamRows.getChildren().add(
                    createStreamRow(stream, index == streams.size() - 1));
        }
    }

    private HBox createStreamRow(StreamPreview stream, boolean lastRow) {
        Label month = new Label(stream.getDate().format(STREAM_MONTH)
                .toUpperCase(Locale.ENGLISH));
        month.getStyleClass().add("day-month");

        Label day = new Label(stream.getDate().format(STREAM_DAY));
        day.getStyleClass().add("day-number");

        VBox dateTile = new VBox(month, day);
        dateTile.setAlignment(Pos.CENTER);
        dateTile.getStyleClass().add("day-tile");

        Label title = new Label(stream.getTitle());
        title.getStyleClass().add("bold-label");
        title.setWrapText(true);

        Label details = new Label(stream.getDetailsText());
        details.getStyleClass().add("muted-text");
        details.setWrapText(true);

        VBox text = new VBox(2, title, details);
        text.setAlignment(Pos.CENTER_LEFT);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label status = new Label("Sched");
        status.getStyleClass().add("green-chip");

        HBox row = new HBox(9, dateTile, text, status);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(STREAM_ROW_HEIGHT);
        row.getStyleClass().add(lastRow ? "stream-last" : "stream-line");
        return row;
    }
    
    private void renderCurrentPage() {
    //no proposal case
    if (allProposals.isEmpty()) {
        currentPage = 0;
        showProposal(List.of());
        nextProposalsButton.setDisable(true);
        previousProposalsButton.setDisable(true);
        proposalPageLabel.setText("No proposals");
        return;
    }    
    
    // Calculate the starting index of the current page.
    int startIndex = currentPage * pageSize;
    // Calculate the ending index without exceeding the proposal list size
    int endIndex = Math.min(startIndex + pageSize, allProposals.size());
    // Extract only the proposals belonging to the current page
    List<ProposalRow> visibleProposals =
            allProposals.subList(startIndex, endIndex);
    showProposal(visibleProposals);
    
    nextProposalsButton.setDisable(endIndex >= allProposals.size());
    
    previousProposalsButton.setDisable(currentPage <= 0);
    
    proposalPageLabel.setText("Page " + (currentPage + 1));
    }
    
    private void advancePageIndex() {
        currentPage++;
    }
    
    /** Displays the supplied roster on the JavaFX application thread. */
    public void showRoster(List<RosterPreview> members) {
        rosterRows.getChildren().clear();

        if (members.isEmpty()) {
            Label empty = new Label("No VTubers in the roster.");
            empty.getStyleClass().add("muted-text");
            rosterRows.getChildren().add(empty);
            return;
        }

        for (RosterPreview member : members) {
            addRosterMember(member);
        }
    }

    private void addRosterMember(RosterPreview member) {
        Label name = new Label(member.getDisplayName());
        name.getStyleClass().add("bold-label");
        name.setWrapText(true);

        Label status = new Label();
        if (member.isLive()) {
            status.setText("live");
            status.getStyleClass().add("green-chip");
        } else {
            status.setText("offline");
            status.getStyleClass().add("red-chip");
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(10, name, spacer, status);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(56);
        row.getStyleClass().add("roster-line");
        rosterRows.getChildren().add(row);
    }

    private void addProposalRow(ProposalRow proposal, int gridRow) {
        Label title = new Label(proposal.getTitle());
        title.getStyleClass().add("bold-label");
        title.setWrapText(true);

        Label category = new Label(proposal.getCategory());
        category.getStyleClass().add("muted-text");

        VBox titleCell = new VBox(2, title, category);
        titleCell.setMinHeight(66);
        titleCell.setAlignment(Pos.CENTER_LEFT);

        Label submitted = new Label(proposal.getSubmittedText());
        submitted.getStyleClass().add("muted-text");

        Label status = new Label("Pending");
        status.getStyleClass().add("pending-chip");

        Label action = new Label("Not wired yet");
        action.getStyleClass().add("muted-text");

        proposalGrid.add(titleCell, 0, gridRow);
        proposalGrid.add(new Label(proposal.getVtuberName()), 1, gridRow);
        proposalGrid.add(submitted, 2, gridRow);
        proposalGrid.add(status, 3, gridRow);
        proposalGrid.add(action, 4, gridRow);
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
    private void handleNextProposals(){
        int nextStartIndex = (currentPage + 1) * pageSize;
        if (nextStartIndex < allProposals.size()) {
        advancePageIndex();
        renderCurrentPage();
        }
    }
    
    @FXML
    private void handlePreviousProposals(){
        if (currentPage > 0) {
        currentPage--;
        renderCurrentPage();
}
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
