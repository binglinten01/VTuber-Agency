package com.vtuberagency.ui.manager;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;



public class Manager_Review_proposalsController implements Initializable {

    @FXML
    private Label detailTitleLabel;

    @FXML
    private Label creatorNameLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private Label detailStatusLabel;

    @FXML
    private VBox proposalRows;

    @FXML
    private Label listSummaryLabel;

    @FXML
    private Label emptyListLabel;

    @FXML
    private Label selectionPrompt;

    @FXML
    private VBox proposalDetailsBox;

    @FXML
    private VBox pendingReviewBox;

    @FXML
    private VBox savedDecisionBox;

    @FXML
    private Label savedReviewNoteLabel;

    @FXML
    private TextArea reviewNoteArea;

    @FXML
    private Label reviewErrorLabel;

    @FXML
    private Label reviewFeedbackLabel;

    @FXML
    private Button approveButton;

    @FXML
    private Button rejectButton;

    private Button selectedRowButton;
    private String selectedProposalId;
    private List<ProposalDetails> allProposals = new ArrayList<ProposalDetails>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Temporary Java demo input, like the dashboard's proposal list.
        // The business layer can later supply a list to showProposals instead.
        List<ProposalDetails> proposals = new ArrayList<ProposalDetails>();
        proposals.add(new ProposalDetails(
                "proposal-demo-001", "Moonlight acoustic session", "Luna Vale",
                "This description comes from a Java object."));
        proposals.add(new ProposalDetails(
                "proposal-demo-002", "Community challenge night", "Kai Ren",
                "Viewers suggest challenges for an evening community stream."));
        proposals.add(new ProposalDetails(
                "proposal-demo-003", "Autumn café collab", "Miko Bloom",
                "A cozy café collaboration with seasonal drinks and conversation.",
                "Approved"));
        proposals.add(new ProposalDetails(
                "proposal-demo-004", "Sketching among the stars", "Luna Vale",
                "A relaxed drawing stream creating space-themed artwork with viewers.",
                "Approved"));
        proposals.add(new ProposalDetails(
                "proposal-demo-005", "Midnight horror marathon", "Luna Vale",
                "A late-night marathon of horror games chosen for the community.",
                "Rejected"));
        proposals.add(new ProposalDetails(
                "proposal-demo-006", "Birthday karaoke stream", "Nova Star",
                "An evening of birthday songs selected by viewers."));
        showProposals(proposals);
    }

    /**
     * Replaces the visible rows with the supplied proposals, in list order.
     * Call after FXML loading and on the JavaFX application thread.
     * Each supplied proposal must have a unique, non-null ID.
     */
    public void showProposals(List<ProposalDetails> proposals) {
        // Own a mutable copy so actions can replace entries even for read-only input.
        allProposals = new ArrayList<ProposalDetails>(proposals);
        // Clear the displayed controls once, before creating the new rows.
        proposalRows.getChildren().clear();

        int pendingCount = 0;
        ProposalDetails proposalToSelect = null;
        Button buttonToSelect = null;

        for (ProposalDetails proposal : proposals) {
            Button rowButton = addProposalRow(proposal);

            if ("Pending".equals(proposal.getStatus())) {
                pendingCount++;
            }

            // Default to the first row; keep the previous ID when it still exists.
            if (proposalToSelect == null
                    || proposal.getId().equals(selectedProposalId)) {
                proposalToSelect = proposal;
                buttonToSelect = rowButton;
            }
        }

        String submissionText = " submissions";
        if (proposals.size() == 1) {
            submissionText = " submission";
        }
        listSummaryLabel.setText(proposals.size() + submissionText
                + " \u00b7 " + pendingCount + " pending");

        boolean empty = proposals.isEmpty();
        emptyListLabel.setVisible(empty);
        emptyListLabel.setManaged(empty);

        if (empty) {
            clearSelection();
            return;
        }

        selectProposal(proposalToSelect, buttonToSelect);
    }

    private Button addProposalRow(ProposalDetails proposal) {
        Label statusLabel = new Label(proposal.getStatus());
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.getStyleClass().add(getStatusStyle(proposal.getStatus()));

        Label titleLabel = new Label(proposal.getTitle());
        titleLabel.getStyleClass().add("bold-label");

        Label creatorLabel = new Label(proposal.getVtuberName());
        creatorLabel.getStyleClass().add("muted-text");

        VBox textBox = new VBox(3, titleLabel, creatorLabel);
        textBox.setAlignment(Pos.CENTER_LEFT);
        HBox rowContent = new HBox(14, statusLabel, textBox);
        rowContent.setAlignment(Pos.CENTER_LEFT);

        Button rowButton = new Button();
        rowButton.setMaxWidth(Double.MAX_VALUE);
        rowButton.setGraphic(rowContent);
        rowButton.getStyleClass().add("proposal-row");
        rowButton.setAccessibleText(proposal.getTitle() + ", "
                + proposal.getVtuberName() + ", " + proposal.getStatus());
        rowButton.setOnAction(new ProposalSelectionHandler(proposal, rowButton));
        proposalRows.getChildren().add(rowButton);
        return rowButton;
    }

    private String getStatusStyle(String status) {
        if ("Approved".equals(status)) {
            return "green-chip";
        } else if ("Rejected".equals(status)) {
            return "red-chip";
        } else {
            return "pending-chip";
        }
    }

    public void showProposalDetails(ProposalDetails proposal) {
        detailTitleLabel.setText(proposal.getTitle());
        creatorNameLabel.setText(proposal.getVtuberName());
        descriptionLabel.setText(proposal.getDescription());
        detailStatusLabel.setText("\u2022 " + proposal.getStatus());
        detailStatusLabel.getStyleClass().removeAll(
                "pending-chip", "green-chip", "red-chip");
        detailStatusLabel.getStyleClass().add(getStatusStyle(proposal.getStatus()));

        selectionPrompt.setVisible(false);
        selectionPrompt.setManaged(false);
        proposalDetailsBox.setVisible(true);
        proposalDetailsBox.setManaged(true);

        boolean pending = "Pending".equals(proposal.getStatus());
        approveButton.setDisable(!pending);
        rejectButton.setDisable(!pending);
        pendingReviewBox.setVisible(pending);
        pendingReviewBox.setManaged(pending);
        savedDecisionBox.setVisible(!pending);
        savedDecisionBox.setManaged(!pending);
        String note = proposal.getReviewNote();
        if (note.isEmpty()) {
            note = "No review note added.";
        }
        savedReviewNoteLabel.setText(note);
    }

    private void selectProposal(ProposalDetails proposal, Button rowButton) {
        if (selectedRowButton != null) {
            selectedRowButton.getStyleClass().remove("proposal-row-selected");
        }
        rowButton.getStyleClass().remove("proposal-row-selected");
        rowButton.getStyleClass().add("proposal-row-selected");
        selectedRowButton = rowButton;

        // A draft note must not carry over to a different proposal.
        if (!proposal.getId().equals(selectedProposalId)) {
            reviewNoteArea.clear();
            reviewErrorLabel.setVisible(false);
            reviewErrorLabel.setManaged(false);
            reviewFeedbackLabel.setVisible(false);
            reviewFeedbackLabel.setManaged(false);
        }
        selectedProposalId = proposal.getId();
        showProposalDetails(proposal);
    }

    private void clearSelection() {
        if (selectedRowButton != null) {
            selectedRowButton.getStyleClass().remove("proposal-row-selected");
        }
        selectedRowButton = null;
        selectedProposalId = null;
        detailTitleLabel.setText("");
        creatorNameLabel.setText("");
        descriptionLabel.setText("");
        detailStatusLabel.setText("");
        savedReviewNoteLabel.setText("");
        reviewNoteArea.clear();
        reviewErrorLabel.setVisible(false);
        reviewErrorLabel.setManaged(false);
        reviewFeedbackLabel.setVisible(false);
        reviewFeedbackLabel.setManaged(false);
        approveButton.setDisable(true);
        rejectButton.setDisable(true);
        pendingReviewBox.setVisible(false);
        pendingReviewBox.setManaged(false);
        savedDecisionBox.setVisible(false);
        savedDecisionBox.setManaged(false);
        proposalDetailsBox.setVisible(false);
        proposalDetailsBox.setManaged(false);
        selectionPrompt.setVisible(true);
        selectionPrompt.setManaged(true);
    }

    @FXML
    private void handleApproveProposal() {
        applyDecision("Approved");
    }

    @FXML
    private void handleRejectProposal() {
        applyDecision("Rejected");
    }

    private void applyDecision(String status) {
        int selectedIndex = -1;
        for (int index = 0; index < allProposals.size(); index++) {
            if (allProposals.get(index).getId().equals(selectedProposalId)) {
                selectedIndex = index;
                break;
            }
        }
        if (selectedIndex == -1) {
            return;
        }

        ProposalDetails selected = allProposals.get(selectedIndex);
        if (!"Pending".equals(selected.getStatus())) {
            return;
        }

        String note = reviewNoteArea.getText().trim();
        if ("Rejected".equals(status) && note.isEmpty()) {
            reviewErrorLabel.setText("Enter a reason before rejecting this proposal.");
            reviewErrorLabel.setVisible(true);
            reviewErrorLabel.setManaged(true);
            reviewFeedbackLabel.setVisible(false);
            reviewFeedbackLabel.setManaged(false);
            return;
        }

        // Preserve the ID and display data; replace the read-only snapshot.
        ProposalDetails updated = new ProposalDetails(
                selected.getId(), selected.getTitle(), selected.getVtuberName(),
                selected.getDescription(), status, note);
        allProposals.set(selectedIndex, updated);
        showProposals(allProposals);
        reviewNoteArea.clear();
        reviewErrorLabel.setVisible(false);
        reviewErrorLabel.setManaged(false);
        reviewFeedbackLabel.setText("Decision applied to this screen.");
        reviewFeedbackLabel.setVisible(true);
        reviewFeedbackLabel.setManaged(true);
    }

    // A named inner class keeps each generated row connected to its data object.
    private class ProposalSelectionHandler implements EventHandler<ActionEvent> {
        private final ProposalDetails proposal;
        private final Button rowButton;

        public ProposalSelectionHandler(ProposalDetails proposal, Button rowButton) {
            this.proposal = proposal;
            this.rowButton = rowButton;
        }

        @Override
        public void handle(ActionEvent event) {
            selectProposal(proposal, rowButton);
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
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(
            getClass().getResource("/fxml/Manager_Stream_schedule.fxml")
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
