package com.vtuberagency.ui.manager;

import com.vtuberagency.ui.LogoutNavigation;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.ProposalStatus;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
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
    // Keep the selected ID across row rebuilds; null means nothing is selected.
    private Integer selectedProposalId;
    private List<ContentProposal> allProposals = new ArrayList<ContentProposal>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Temporary display data until the business layer supplies actual proposals.
        // The business layer can later supply a list to showProposals instead.
        Date submittedAt = new Date();
        List<ContentProposal> proposals = new ArrayList<ContentProposal>();
        proposals.add(new ContentProposal(
                1, "Moonlight acoustic session",
                "This description comes from a Java object.", "Luna Vale", submittedAt));
        proposals.add(new ContentProposal(
                2, "Community challenge night",
                "Viewers suggest challenges for an evening community stream.", "Kai Ren", submittedAt));
        proposals.add(new ContentProposal(
                3, "Autumn café collab",
                "A cozy café collaboration with seasonal drinks and conversation.",
                "Miko Bloom", submittedAt, ProposalStatus.APPROVED, null, null));
        proposals.add(new ContentProposal(
                4, "Sketching among the stars",
                "A relaxed drawing stream creating space-themed artwork with viewers.",
                "Luna Vale", submittedAt, ProposalStatus.APPROVED, null, null));
        proposals.add(new ContentProposal(
                5, "Midnight horror marathon",
                "A late-night marathon of horror games chosen for the community.",
                "Luna Vale", submittedAt, ProposalStatus.REJECTED, null, null));
        proposals.add(new ContentProposal(
                6, "Birthday karaoke stream",
                "An evening of birthday songs selected by viewers.", "Nova Star", submittedAt));
        showProposals(proposals);
    }

    /**
     * Replaces the visible rows with the supplied proposals, in list order.
     * Call after FXML loading and on the JavaFX application thread.
     * Supply non-null proposals with unique int IDs and valid non-null statuses.
     * Review notes and dates may be null. Decisions replace local entries only;
     * the supplied list and its objects are not modified or saved to the database.
     */
    public void showProposals(List<ContentProposal> proposals) {
        // Own a mutable copy so actions can replace entries even for read-only input.
        allProposals = new ArrayList<ContentProposal>(proposals);
        // Clear the displayed controls once, before creating the new rows.
        proposalRows.getChildren().clear();

        int pendingCount = 0;
        ContentProposal proposalToSelect = null;
        Button buttonToSelect = null;

        for (ContentProposal proposal : allProposals) {
            Button rowButton = addProposalRow(proposal);

            if (ProposalStatus.PENDING.name().equals(proposal.getStatus())) {
                pendingCount++;
            }

            // Default to the first row; keep the previous ID when it still exists.
            if (proposalToSelect == null
                    || (selectedProposalId != null && proposal.getId() == selectedProposalId)) {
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

    /** Builds one clickable row and returns its button for selection tracking. */
    private Button addProposalRow(ContentProposal proposal) {
        Label statusLabel = new Label(getStatusText(proposal.getStatus()));
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.getStyleClass().add(getStatusStyle(proposal.getStatus()));

        Label titleLabel = new Label(proposal.getTitle());
        titleLabel.getStyleClass().add("bold-label");

        Label creatorLabel = new Label(proposal.getVtuber());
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
                + proposal.getVtuber() + ", " + getStatusText(proposal.getStatus()));
        rowButton.setOnAction(new ProposalSelectionHandler(proposal, rowButton));
        proposalRows.getChildren().add(rowButton);
        return rowButton;
    }

    /** Converts the model's uppercase status name into a readable label. */
    private String getStatusText(String status) {
        if (ProposalStatus.APPROVED.name().equals(status)) {
            return "Approved";
        } else if (ProposalStatus.REJECTED.name().equals(status)) {
            return "Rejected";
        } else {
            return "Pending";
        }
    }

    /** Chooses the CSS class used by both row and detail status labels. */
    private String getStatusStyle(String status) {
        if (ProposalStatus.APPROVED.name().equals(status)) {
            return "green-chip";
        } else if (ProposalStatus.REJECTED.name().equals(status)) {
            return "red-chip";
        } else {
            return "pending-chip";
        }
    }

    /** Displays proposal details and switches between review and decision views. */
    public void showProposalDetails(ContentProposal proposal) {
        detailTitleLabel.setText(proposal.getTitle());
        creatorNameLabel.setText(proposal.getVtuber());
        descriptionLabel.setText(proposal.getDesc());
        detailStatusLabel.setText("\u2022 " + getStatusText(proposal.getStatus()));
        // Remove the previous status color before applying the current one.
        detailStatusLabel.getStyleClass().removeAll(
                "pending-chip", "green-chip", "red-chip");
        detailStatusLabel.getStyleClass().add(getStatusStyle(proposal.getStatus()));

        selectionPrompt.setVisible(false);
        selectionPrompt.setManaged(false);
        proposalDetailsBox.setVisible(true);
        proposalDetailsBox.setManaged(true);

        // Pending proposals show review controls; decided proposals show their note.
        boolean pending = ProposalStatus.PENDING.name().equals(proposal.getStatus());
        approveButton.setDisable(!pending);
        rejectButton.setDisable(!pending);
        pendingReviewBox.setVisible(pending);
        pendingReviewBox.setManaged(pending);
        savedDecisionBox.setVisible(!pending);
        savedDecisionBox.setManaged(!pending);
        String note = proposal.getManagerNote();
        if (note == null || note.isBlank()) {
            note = "No review note added.";
        }
        savedReviewNoteLabel.setText(note);
    }

    /** Moves the row highlight and records which proposal is shown in the details. */
    private void selectProposal(ContentProposal proposal, Button rowButton) {
        if (selectedRowButton != null) {
            selectedRowButton.getStyleClass().remove("proposal-row-selected");
        }
        rowButton.getStyleClass().remove("proposal-row-selected");
        rowButton.getStyleClass().add("proposal-row-selected");
        selectedRowButton = rowButton;

        // A draft note must not carry over to a different proposal.
        if (selectedProposalId == null || proposal.getId() != selectedProposalId) {
            reviewNoteArea.clear();
            reviewErrorLabel.setVisible(false);
            reviewErrorLabel.setManaged(false);
            reviewFeedbackLabel.setVisible(false);
            reviewFeedbackLabel.setManaged(false);
        }
        selectedProposalId = proposal.getId();
        showProposalDetails(proposal);
    }

    /** Clears stale details and disables review actions when the list is empty. */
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
        applyDecision(ProposalStatus.APPROVED);
    }

    @FXML
    private void handleRejectProposal() {
        applyDecision(ProposalStatus.REJECTED);
    }

    /**
     * Applies a decision to the selected pending proposal in this page's local list.
     * Rejection requires a reason; no database write is performed.
     */
    private void applyDecision(ProposalStatus status) {
        if (selectedProposalId == null) {
            return;
        }
        // Find the selected ID in the current list, which may have been replaced.
        int selectedIndex = -1;
        for (int index = 0; index < allProposals.size(); index++) {
            if (allProposals.get(index).getId() == selectedProposalId) {
                selectedIndex = index;
                break;
            }
        }
        if (selectedIndex == -1) {
            return;
        }

        ContentProposal selected = allProposals.get(selectedIndex);
        // Prevent another decision on an already approved or rejected proposal.
        if (!ProposalStatus.PENDING.name().equals(selected.getStatus())) {
            return;
        }

        // A rejection needs an explanation; an approval note is optional.
        String note = reviewNoteArea.getText().trim();
        if (status == ProposalStatus.REJECTED && note.isEmpty()) {
            reviewErrorLabel.setText("Enter a reason before rejecting this proposal.");
            reviewErrorLabel.setVisible(true);
            reviewErrorLabel.setManaged(true);
            reviewFeedbackLabel.setVisible(false);
            reviewFeedbackLabel.setManaged(false);
            return;
        }

        // Replace the local entry rather than modifying the caller's shared object.
        ContentProposal updated = new ContentProposal(
                selected.getId(), selected.getTitle(), selected.getDesc(),
                selected.getVtuber(), selected.getSubmittedAt(), status, note, new Date());
        allProposals.set(selectedIndex, updated);
        // Rebuild rows and counts while retaining the selection by proposal ID.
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
        private final ContentProposal proposal;
        private final Button rowButton;

        public ProposalSelectionHandler(ContentProposal proposal, Button rowButton) {
            this.proposal = proposal;
            this.rowButton = rowButton;
        }

        @Override
        public void handle(ActionEvent event) {
            selectProposal(proposal, rowButton);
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
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event);
    }
}
