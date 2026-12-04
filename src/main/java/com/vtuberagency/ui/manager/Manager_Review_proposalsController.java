package com.vtuberagency.ui.manager;

import com.vtuberagency.ui.shared.LogoutNavigation;
import com.vtuberagency.ui.shared.ProfileController;
import com.vtuberagency.controller.ProposalController;
import com.vtuberagency.controller.ProposalController.ReviewOperations;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.ProposalStatus;
import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.ProgressIndicator;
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

    @FXML private Button refreshButton;
    @FXML private Button viewProfileButton;
    @FXML private Label proposalsStatusLabel;
    @FXML private ProgressIndicator proposalsProgress;
    @FXML private Label pageFeedbackLabel;
    @FXML private Label managerNameLabel;

    private Button selectedRowButton;
    // Keep the selected ID across row rebuilds; null means nothing is selected.
    private Integer selectedProposalId;
    private List<ContentProposal> allProposals = new ArrayList<ContentProposal>();
    private final ReviewOperations suppliedOperations;
    private ReviewOperations operations;
    private User pageUser;
    private Task<?> activeTask;
    private boolean busy;
    private boolean requiresReload;
    private boolean closed;

    /** Default FXML navigation uses the authenticated backend. */
    public Manager_Review_proposalsController() {
        this(null);
    }

    /** Allows alternate implementations of the review operations. */
    public Manager_Review_proposalsController(ReviewOperations operations) {
        this.suppliedOperations = operations;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showProposals(List.of());
        try {
            pageUser = SessionContext.requireManager();
            managerNameLabel.setText(pageUser.getUsername());
            operations = suppliedOperations == null ? ProposalController.forCurrentManager() : suppliedOperations;
            refreshProposals();
        } catch (SecurityException ex) {
            managerNameLabel.setText("Manager");
            showLoadError("Sign in as a manager to review proposals.");
            refreshButton.setDisable(true);
        }
    }

    /**
     * Replaces the visible rows with the supplied proposals, in list order.
     * Call after FXML loading and on the JavaFX application thread.
     * Supply non-null proposals with unique int IDs and valid non-null statuses.
     * Review notes and dates may be null. Rendering never saves or mutates supplied objects.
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
        approveButton.setDisable(!pending || busy || requiresReload || closed);
        rejectButton.setDisable(!pending || busy || requiresReload || closed);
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

    /** Saves the selected pending proposal before removing it from the pending queue. */
    private void applyDecision(ProposalStatus status) {
        if (selectedProposalId == null || busy || requiresReload || !hasCurrentSession()) {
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

        setShown(reviewErrorLabel, false);
        setShown(pageFeedbackLabel, false);
        setBusy(true);
        ProposalReviewTask task = new ProposalReviewTask(selected.getId(), status, note);
        activeTask = task;
        start(task);
    }

    /** Page opening, Refresh, and a confirmed save share the pending-only read path. */
    public void refreshProposals() {
        if (busy || operations == null || !hasCurrentSession()) return;
        showProposals(List.of());
        setShown(emptyListLabel, false);
        listSummaryLabel.setText("");
        proposalsStatusLabel.setText("Loading pending proposals…");
        proposalsStatusLabel.getStyleClass().remove("error-text");
        setShown(proposalsStatusLabel, true);
        setShown(proposalsProgress, true);
        setBusy(true);
        ProposalLoadTask task = new ProposalLoadTask();
        activeTask = task;
        start(task);
    }

    @FXML private void handleRefresh() {
        setShown(pageFeedbackLabel, false);
        refreshProposals();
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canComplete(Task<?> task) {
        if (activeTask != task || closed) return false;
        if (!hasCurrentSession()) {
            deactivate();
            return false;
        }
        return true;
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        viewProfileButton.setDisable(busy || !hasCurrentSession());
        refreshButton.setDisable(busy);
        proposalRows.setDisable(busy);
        reviewNoteArea.setDisable(busy);
        boolean pending = false;
        for (ContentProposal proposal : allProposals) {
            if (selectedProposalId != null && proposal.getId() == selectedProposalId) {
                pending = ProposalStatus.PENDING.name().equals(proposal.getStatus());
                break;
            }
        }
        approveButton.setDisable(busy || requiresReload || closed || !pending);
        rejectButton.setDisable(busy || requiresReload || closed || !pending);
    }

    private void showLoadError(String message) {
        showProposals(List.of());
        setShown(emptyListLabel, false);
        listSummaryLabel.setText("");
        proposalsStatusLabel.setText(message);
        if (!proposalsStatusLabel.getStyleClass().contains("error-text"))
            proposalsStatusLabel.getStyleClass().add("error-text");
        setShown(proposalsStatusLabel, true);
        setShown(proposalsProgress, false);
        setBusy(false);
    }

    private void showUnconfirmedReview() {
        requiresReload = true;
        setBusy(false);
        reviewErrorLabel.setText("Review not confirmed. Refresh to check the latest state before trying again.");
        setShown(reviewErrorLabel, true);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private void start(Task<?> task) {
        Thread thread = new Thread(task, "manager-proposal-operation");
        thread.setDaemon(true);
        thread.start();
    }

    private void deactivate() {
        closed = true;
        if (activeTask != null) {
            Task<?> previous = activeTask;
            activeTask = null;
            previous.cancel();
        }
    }

    private class ProposalLoadTask extends Task<List<ContentProposal>> {
        @Override protected List<ContentProposal> call() {
            if (isCancelled()) return List.of();
            return List.copyOf(operations.loadPending());
        }
        @Override protected void succeeded() {
            if (!canComplete(this)) return;
            activeTask = null;
            requiresReload = false;
            setShown(proposalsStatusLabel, false);
            setShown(proposalsProgress, false);
            showProposals(getValue());
            setBusy(false);
        }
        @Override protected void failed() {
            if (!canComplete(this)) return;
            activeTask = null;
            showLoadError("Could not load pending proposals. Try Refresh.");
        }
    }

    private class ProposalReviewTask extends Task<Boolean> {
        private final int proposalId;
        private final ProposalStatus status;
        private final String note;

        ProposalReviewTask(int proposalId, ProposalStatus status, String note) {
            this.proposalId = proposalId;
            this.status = status;
            this.note = note;
        }
        @Override protected Boolean call() {
            if (isCancelled()) return false;
            return status == ProposalStatus.APPROVED
                    ? operations.approve(proposalId, note) : operations.reject(proposalId, note);
        }
        @Override protected void succeeded() {
            if (!canComplete(this)) return;
            activeTask = null;
            if (!Boolean.TRUE.equals(getValue())) {
                showUnconfirmedReview();
                return;
            }
            allProposals.removeIf(proposal -> proposal.getId() == proposalId);
            showProposals(allProposals);
            reviewNoteArea.clear();
            pageFeedbackLabel.setText(status == ProposalStatus.APPROVED
                    ? "Proposal approved and saved." : "Proposal rejected and saved.");
            setShown(pageFeedbackLabel, true);
            setBusy(false);
            refreshProposals();
        }
        @Override protected void failed() {
            if (!canComplete(this)) return;
            activeTask = null;
            showUnconfirmedReview();
        }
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
        deactivate();
        Node clickedButton = (Node) event.getSource();
        Scene currentScene = clickedButton.getScene();
        currentScene.setRoot(root);
    }

    @FXML
    private void handleOpenProfile(ActionEvent event) throws IOException {
        if (busy || !hasCurrentSession()) {
            return;
        }
        ProfileController.open(event, "/fxml/Manager-Review-proposals.fxml", new PageExitAction());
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
