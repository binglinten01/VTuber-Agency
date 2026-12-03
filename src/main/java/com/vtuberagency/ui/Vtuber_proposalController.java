package com.vtuberagency.ui;

import com.vtuberagency.controller.ProposalController;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.ProposalStatus;
import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Frontend proposal view; persistence awaits the backend contract in CREATOR-BACKEND-TODO.md. */
public class Vtuber_proposalController implements Initializable {
    /** UI dependency contract; no default backend implementation is supplied here. */
    public interface ProposalOperations {
        Result load() throws Exception;
        boolean submit(String title, String description) throws Exception;
    }
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("MMM d, uuuu", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    @FXML private GridPane proposalHeader;
    @FXML private VBox proposalRows;
    @FXML private Label listSummaryLabel;
    @FXML private VBox proposalsStatusBox;
    @FXML private Label proposalsStatusLabel;
    @FXML private ProgressIndicator proposalsProgress;
    @FXML private VBox proposalDetailsBox;
    @FXML private Label detailTitleLabel;
    @FXML private Label detailStatusLabel;
    @FXML private Label detailCreatorLabel;
    @FXML private Label detailSubmittedLabel;
    @FXML private Label detailDescriptionLabel;
    @FXML private Label detailReviewNoteLabel;
    @FXML private Label detailReviewedLabel;
    @FXML private TextField proposalTitleField;
    @FXML private TextArea proposalDescriptionField;
    @FXML private Button submitProposalButton;
    @FXML private Label formFeedbackLabel;
    @FXML private Button refreshButton;
    @FXML private Label creatorNameLabel;
    @FXML private Label creatorHeadingLabel;
    @FXML private Label creatorAvatarLabel;

    private List<ContentProposal> displayedProposals = new ArrayList<ContentProposal>();
    private final ProposalOperations suppliedOperations;
    private ProposalOperations operations;
    private User pageUser;
    private Task<?> activeTask;
    private Integer selectedProposalId;
    private boolean requiresRefresh = true;
    private boolean closed;

    public Vtuber_proposalController() { this(null); }

    public Vtuber_proposalController(ProposalOperations operations) {
        this.suppliedOperations = operations;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showCreatorName(null);
        try {
            pageUser = SessionContext.requireVtuber();
            showCreatorName(pageUser.getUsername());
            operations = suppliedOperations;
            if (operations == null) {
                showProposalsError("Saved content proposals are not available yet.");
                return;
            }
            refreshProposals();
        } catch (SecurityException ex) {
            showProposalsError("Sign in as a VTuber to view and submit content proposals.");
        }
    }

    /**
     * Replaces rows from supplied objects without mutating the caller's list or objects.
     * Call on the JavaFX thread after FXML loading. IDs must be unique.
     * Supply non-null objects, titles, descriptions, creator names and valid statuses.
     * Dates and review notes may be null. Caller selects this creator's results/order.
     * Rendering does not save or change the supplied objects.
     */
    public void showProposals(List<ContentProposal> proposals) {
        displayedProposals = new ArrayList<ContentProposal>(proposals);
        proposalRows.getChildren().clear();
        clearProposalDetails();
        clearFormFeedback();
        if (displayedProposals.isEmpty()) {
            showProposalStatus("No content proposals yet.", false, false);
            return;
        }
        proposalsStatusBox.setVisible(false);
        proposalsStatusBox.setManaged(false);
        proposalsProgress.setVisible(false);
        proposalsProgress.setManaged(false);
        proposalHeader.setVisible(true);
        proposalHeader.setManaged(true);
        proposalRows.setVisible(true);
        proposalRows.setManaged(true);
        updateControls();
        String proposalWord = " proposals";
        if (displayedProposals.size() == 1) {
            proposalWord = " proposal";
        }
        listSummaryLabel.setText(displayedProposals.size() + proposalWord);
        for (ContentProposal proposal : displayedProposals) {
            if (!proposalRows.getChildren().isEmpty()) {
                Region divider = new Region();
                divider.setMinHeight(1);
                divider.setPrefHeight(1);
                divider.setMaxHeight(1);
                divider.getStyleClass().add("divider");
                proposalRows.getChildren().add(divider);
            }
            proposalRows.getChildren().add(createProposalRow(proposal));
        }
    }

    private GridPane createProposalRow(ContentProposal proposal) {
        GridPane row = new GridPane();
        row.setMinWidth(0);
        row.setMinHeight(96);
        row.setPadding(new Insets(12, 0, 12, 0));
        for (double width : new double[] {50, 22, 28}) {
            ColumnConstraints column = new ColumnConstraints();
            column.setMinWidth(0);
            column.setPercentWidth(width);
            row.getColumnConstraints().add(column);
        }
        Label title = new Label(proposal.getTitle());
        title.setMinWidth(0);
        title.setWrapText(true);
        title.getStyleClass().add("bold-label");
        Label submitted = new Label(formatDate(proposal.getSubmittedAt()));
        submitted.setWrapText(true);
        submitted.getStyleClass().add("footnote");
        VBox information = new VBox(4, title, submitted);
        information.setMinWidth(0);
        information.setAlignment(Pos.CENTER_LEFT);
        GridPane.setMargin(information, new Insets(0, 8, 0, 8));
        row.add(information, 0, 0);

        Label status = new Label();
        styleStatusLabel(status, proposal);
        status.setMinWidth(0);
        status.setWrapText(true);
        GridPane.setMargin(status, new Insets(0, 4, 0, 4));
        row.add(status, 1, 0);

        Button view = new Button("View details");
        view.setMinWidth(0);
        view.setMaxWidth(Double.MAX_VALUE);
        view.setWrapText(true);
        view.setId("viewProposal-" + proposal.getId());
        view.setAccessibleText("View details for " + proposal.getTitle());
        view.getStyleClass().add("link-action");
        view.setOnAction(new ProposalDetailsHandler(proposal.getId()));
        VBox actions = new VBox(4, view);
        actions.setMinWidth(0);
        actions.setAlignment(Pos.CENTER_LEFT);
        GridPane.setMargin(actions, new Insets(0, 4, 0, 4));
        row.add(actions, 2, 0);
        return row;
    }

    private void styleStatusLabel(Label label, ContentProposal proposal) {
        label.getStyleClass().removeAll("pending-chip", "green-chip", "red-chip");
        if (ProposalStatus.APPROVED.name().equals(proposal.getStatus())) {
            label.setText("Approved");
            label.getStyleClass().add("green-chip");
        } else if (ProposalStatus.REJECTED.name().equals(proposal.getStatus())) {
            label.setText("Rejected");
            label.getStyleClass().add("red-chip");
        } else {
            label.setText("Pending");
            label.getStyleClass().add("pending-chip");
        }
    }

    private String formatDate(Date date) {
        if (date == null) {
            return "Not available";
        }
        return DATE_FORMAT.format(date.toInstant());
    }

    public void showProposalDetails(ContentProposal proposal) {
        selectedProposalId = proposal.getId();
        detailTitleLabel.setText(proposal.getTitle());
        styleStatusLabel(detailStatusLabel, proposal);
        detailCreatorLabel.setText(proposal.getVtuber());
        detailSubmittedLabel.setText("Submitted: " + formatDate(proposal.getSubmittedAt()) + " (UTC)");
        detailDescriptionLabel.setText(proposal.getDesc());
        String note = proposal.getManagerNote();
        if (note == null || note.isBlank()) {
            note = "No review note available.";
        }
        detailReviewNoteLabel.setText(note);
        detailReviewedLabel.setText("Reviewed: " + formatDate(proposal.getReviewedAt()) + " (UTC)");
        proposalDetailsBox.setVisible(true);
        proposalDetailsBox.setManaged(true);
    }

    @FXML
    private void handleCloseDetails() {
        clearProposalDetails();
    }

    private void clearProposalDetails() {
        selectedProposalId = null;
        detailTitleLabel.setText("");
        detailStatusLabel.setText("");
        detailStatusLabel.getStyleClass().removeAll("pending-chip", "green-chip", "red-chip");
        detailCreatorLabel.setText("");
        detailSubmittedLabel.setText("");
        detailDescriptionLabel.setText("");
        detailReviewNoteLabel.setText("");
        detailReviewedLabel.setText("");
        proposalDetailsBox.setVisible(false);
        proposalDetailsBox.setManaged(false);
    }

    public void showProposalsLoading() {
        showProposalStatus("Loading content proposals…", true, false);
    }

    public void showProposalsError(String message) {
        showProposalStatus(message, false, true);
    }

    private void showProposalStatus(String message, boolean loading, boolean error) {
        if (loading || error) {
            requiresRefresh = true;
        }
        displayedProposals = new ArrayList<ContentProposal>();
        proposalRows.getChildren().clear();
        clearProposalDetails();
        clearFormFeedback();
        listSummaryLabel.setText("");
        proposalRows.setVisible(false);
        proposalRows.setManaged(false);
        proposalHeader.setVisible(false);
        proposalHeader.setManaged(false);
        proposalsStatusLabel.setText(message);
        proposalsStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            proposalsStatusLabel.getStyleClass().add("error-text");
        }
        proposalsProgress.setVisible(loading);
        proposalsProgress.setManaged(loading);
        proposalsStatusBox.setVisible(true);
        proposalsStatusBox.setManaged(true);
        updateControls();
    }

    private void setFormDisabled(boolean disabled) {
        proposalTitleField.setDisable(disabled);
        proposalDescriptionField.setDisable(disabled);
        submitProposalButton.setDisable(disabled);
    }

    @FXML
    private void handleSubmitProposal() {
        if (submitProposalButton.isDisabled() || activeTask != null || requiresRefresh
                || !hasCurrentSession() || operations == null) {
            return;
        }
        String title = proposalTitleField.getText().trim();
        String description = proposalDescriptionField.getText().trim();
        List<String> errors = ProposalController.validateProposalInput(title, description);
        if (!errors.isEmpty()) {
            showFormFeedback(String.join("\n", errors), true);
            return;
        }
        showFormFeedback("Submitting proposal…", false);
        start(new SubmissionTask(operations, title, description));
    }

    private ContentProposal findProposal(int id) {
        for (ContentProposal proposal : displayedProposals) {
            if (proposal.getId() == id) {
                return proposal;
            }
        }
        return null;
    }

    private void showFormFeedback(String message, boolean error) {
        formFeedbackLabel.setText(message);
        formFeedbackLabel.getStyleClass().remove("error-text");
        if (error) {
            formFeedbackLabel.getStyleClass().add("error-text");
        }
        formFeedbackLabel.setVisible(true);
        formFeedbackLabel.setManaged(true);
    }

    private void clearFormFeedback() {
        formFeedbackLabel.setText("");
        formFeedbackLabel.getStyleClass().remove("error-text");
        formFeedbackLabel.setVisible(false);
        formFeedbackLabel.setManaged(false);
    }

    private class ProposalDetailsHandler implements EventHandler<ActionEvent> {
        private final int proposalId;

        public ProposalDetailsHandler(int proposalId) {
            this.proposalId = proposalId;
        }

        @Override
        public void handle(ActionEvent event) {
            ContentProposal proposal = findProposal(proposalId);
            if (proposal != null) {
                showProposalDetails(proposal);
            }
        }
    }

    private void showCreatorName(String name) {
        if (name == null || name.isBlank()) {
            name = "Creator";
        }
        name = name.trim();
        creatorNameLabel.setText(name);
        creatorHeadingLabel.setText(name);
        String[] words = name.split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials += last.substring(0, last.offsetByCodePoints(0, 1));
        }
        creatorAvatarLabel.setText(initials.toUpperCase(Locale.ROOT));
    }

    public void refreshProposals() {
        if (activeTask != null || !hasCurrentSession() || operations == null) {
            return;
        }
        LoadTask task = new LoadTask(operations, selectedProposalId);
        showProposalsLoading();
        start(task);
    }

    @FXML private void handleRefresh() { refreshProposals(); }

    private void start(Task<?> task) {
        activeTask = task;
        updateControls();
        FanRequestQueue.execute(task);
    }

    private void updateControls() {
        boolean unavailable = operations == null || activeTask != null || !hasCurrentSession();
        refreshButton.setDisable(unavailable);
        proposalRows.setDisable(unavailable);
        setFormDisabled(unavailable || requiresRefresh);
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canComplete(Task<?> task) {
        if (closed || activeTask != task) {
            return false;
        }
        if (!hasCurrentSession()) {
            deactivate();
            showCreatorName(null);
            showProposalsError("Your session changed. Sign in as a VTuber to view your proposals.");
            return false;
        }
        return true;
    }

    private void applyResult(Result result) {
        requiresRefresh = false;
        showCreatorName(result.getCreatorName());
        showProposals(result.getProposals());
    }

    private void deactivate() {
        closed = true;
        if (activeTask != null) {
            Task<?> task = activeTask;
            activeTask = null;
            task.cancel(false);
        }
        updateControls();
    }

    private class LoadTask extends Task<Result> {
        private final ProposalOperations requestOperations;
        private final Integer selection;

        LoadTask(ProposalOperations operations, Integer selection) {
            requestOperations = operations;
            this.selection = selection;
        }

        @Override protected Result call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            Result result = requestOperations.load();
            if (result == null) {
                throw new IllegalStateException("Proposal results must not be null.");
            }
            return result;
        }

        @Override protected void succeeded() {
            if (!canComplete(this)) {
                return;
            }
            activeTask = null;
            applyResult(getValue());
            if (selection != null) {
                ContentProposal proposal = findProposal(selection);
                if (proposal != null) {
                    showProposalDetails(proposal);
                }
            }
        }

        @Override protected void failed() {
            if (canComplete(this)) {
                activeTask = null;
                showProposalsError("Could not load your proposals. Try Refresh.");
            }
        }
    }

    private class SubmissionTask extends Task<Submission> {
        private final ProposalOperations requestOperations;
        private final String title;
        private final String description;

        SubmissionTask(ProposalOperations operations, String title, String description) {
            requestOperations = operations;
            this.title = title;
            this.description = description;
        }

        @Override protected Submission call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            boolean saved = requestOperations.submit(title, description);
            if (!saved || isCancelled()) {
                return new Submission(saved, null);
            }
            try {
                return new Submission(true, requestOperations.load());
            } catch (Exception ex) {
                return new Submission(true, null);
            }
        }

        @Override protected void succeeded() {
            if (!canComplete(this)) {
                return;
            }
            activeTask = null;
            Submission submission = getValue();
            if (!submission.isSaved()) {
                showUnconfirmedSubmission();
                return;
            }
            proposalTitleField.clear();
            proposalDescriptionField.clear();
            if (submission.getResult() == null) {
                showProposalsError("Could not reload your proposals. Try Refresh.");
                showFormFeedback("Proposal saved, but the list could not be refreshed. Refresh before submitting another idea.", true);
            } else {
                applyResult(submission.getResult());
                showFormFeedback("Proposal saved for review.", false);
            }
        }

        @Override protected void failed() {
            if (canComplete(this)) {
                activeTask = null;
                showUnconfirmedSubmission();
            }
        }
    }

    private void showUnconfirmedSubmission() {
        requiresRefresh = true;
        updateControls();
        showFormFeedback("Submission not confirmed. Your draft is kept. Refresh and check your history before trying again.", true);
    }

    @FXML
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_polls.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_content.fxml"));
        deactivate();
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new ProposalLogoutAction());
    }

    private class ProposalLogoutAction implements Runnable {
        @Override public void run() { deactivate(); }
    }

    // UI data and presentation outcomes only. No JDBC, persistence, or business-rule implementation.
    public static class Result {
        private final String creatorName;
        private final ArrayList<ContentProposal> proposals;

        public Result(String creatorName, List<ContentProposal> proposals) {
            if (proposals == null) {
                throw new IllegalArgumentException("Proposal results must not be null.");
            }
            this.creatorName = creatorName;
            this.proposals = new ArrayList<ContentProposal>();
            for (ContentProposal proposal : proposals) {
                if (proposal == null || proposal.getId() <= 0) {
                    throw new IllegalArgumentException("A saved proposal ID is required.");
                }
                this.proposals.add(proposal);
            }
        }

        public String getCreatorName() { return creatorName; }
        public ArrayList<ContentProposal> getProposals() { return new ArrayList<ContentProposal>(proposals); }
    }

    /** A confirmed insert may be followed by an unavailable history read. */
    public static class Submission {
        private final boolean saved;
        private final Result result;

        public Submission(boolean saved, Result result) {
            this.saved = saved;
            this.result = result;
        }

        public boolean isSaved() { return saved; }
        public Result getResult() { return result; }
    }

}
