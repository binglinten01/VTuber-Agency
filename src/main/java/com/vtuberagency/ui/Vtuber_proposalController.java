package com.vtuberagency.ui;

import com.vtuberagency.controller.ProposalController;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.ProposalStatus;
import java.io.IOException;
import java.net.URL;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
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

/** Creator proposal display and local preview interactions. No database writes. */
public class Vtuber_proposalController implements Initializable {
    private static final String PREVIEW_CREATOR = "Luna Vale";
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

    private List<ContentProposal> displayedProposals = new ArrayList<ContentProposal>();
    private int nextPreviewId = -1;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        List<ContentProposal> proposals = new ArrayList<ContentProposal>();
        proposals.add(new ContentProposal(1, "Moonlight Acoustic Session",
                "An acoustic music stream with songs chosen by the community.",
                PREVIEW_CREATOR, new Date()));
        ContentProposal approved = new ContentProposal(2, "Sketching Among the Stars",
                "A community drawing stream featuring space-themed artwork.",
                PREVIEW_CREATOR, new Date());
        approved.setStatus(ProposalStatus.APPROVED);
        proposals.add(approved);
        ContentProposal rejected = new ContentProposal(3, "Midnight Horror Marathon",
                "A late-night horror stream with community game suggestions.",
                PREVIEW_CREATOR, new Date());
        rejected.setStatus(ProposalStatus.REJECTED);
        proposals.add(rejected);
        showProposals(proposals);
    }

    /**
     * Replaces rows from supplied objects without mutating the caller's list or objects.
     * Call on the JavaFX thread after FXML loading. IDs must be unique.
     * Supply non-null objects, titles, descriptions, creator names and valid statuses.
     * Dates and review notes may be null. Caller selects this creator's results/order.
     * Submit/Delete remain local preview actions; this is not a persistence adapter.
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
        setFormDisabled(false);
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
        if (ProposalStatus.PENDING.name().equals(proposal.getStatus())) {
            Button delete = new Button("Delete");
            delete.setMinWidth(0);
            delete.setMaxWidth(Region.USE_PREF_SIZE);
            delete.setWrapText(true);
            delete.setId("deleteProposal-" + proposal.getId());
            delete.setAccessibleText("Remove " + proposal.getTitle() + " from this preview");
            delete.getStyleClass().addAll("reject", "proposal-delete");
            delete.setOnAction(new DeleteProposalHandler(proposal.getId()));
            actions.getChildren().add(delete);
        }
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
        setFormDisabled(loading || error);
    }

    private void setFormDisabled(boolean disabled) {
        proposalTitleField.setDisable(disabled);
        proposalDescriptionField.setDisable(disabled);
        submitProposalButton.setDisable(disabled);
    }

    @FXML
    private void handleSubmitProposal() {
        if (submitProposalButton.isDisabled()) {
            return;
        }
        String title = proposalTitleField.getText().trim();
        String description = proposalDescriptionField.getText().trim();
        List<String> errors = ProposalController.validateProposalInput(title, description);
        if (!errors.isEmpty()) {
            showFormFeedback(String.join("\n", errors), true);
            return;
        }
        while (findProposal(nextPreviewId) != null) {
            nextPreviewId--;
        }
        ContentProposal proposal = new ContentProposal(nextPreviewId, title,
                description, PREVIEW_CREATOR, new Date());
        nextPreviewId--;
        displayedProposals.add(proposal);
        showProposals(displayedProposals);
        showProposalDetails(proposal);
        proposalTitleField.clear();
        proposalDescriptionField.clear();
        showFormFeedback("Added to this preview. It has not been sent for review.", false);
    }

    private ContentProposal findProposal(int id) {
        for (ContentProposal proposal : displayedProposals) {
            if (proposal.getId() == id) {
                return proposal;
            }
        }
        return null;
    }

    private void deletePreviewProposal(int id) {
        ContentProposal proposal = findProposal(id);
        if (proposal == null || !ProposalStatus.PENDING.name().equals(proposal.getStatus())) {
            return;
        }
        displayedProposals.remove(proposal);
        showProposals(displayedProposals);
        showFormFeedback("Removed from this preview. Stored proposals were not changed.", false);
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

    private class DeleteProposalHandler implements EventHandler<ActionEvent> {
        private final int proposalId;

        public DeleteProposalHandler(int proposalId) {
            this.proposalId = proposalId;
        }

        @Override
        public void handle(ActionEvent event) {
            deletePreviewProposal(proposalId);
        }
    }

    @FXML
    private void handleOpenPolls(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_polls.fxml"));
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_content.fxml"));
        Node clickedButton = (Node) event.getSource();
        clickedButton.getScene().setRoot(root);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event);
    }
}
