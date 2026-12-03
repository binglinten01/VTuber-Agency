package com.vtuberagency.ui;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Supplied poll results and local creation preview. No database operations. */
public class Vtuber_pollsController implements Initializable {
    private static final DateTimeFormatter DATE_INPUT = DateTimeFormatter
            .ofPattern("MM/dd/uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter END_TIME_INPUT = DateTimeFormatter
            .ofPattern("HH:mm", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter CLOSE_DISPLAY = DateTimeFormatter
            .ofPattern("MMM d, uuuu, HH:mm 'UTC'", Locale.ENGLISH);

    @FXML private VBox pollCards;
    @FXML private Label pollCountLabel;
    @FXML private VBox pollsStatusBox;
    @FXML private Label pollsStatusLabel;
    @FXML private ProgressIndicator pollsProgress;
    @FXML private TextField pollQuestionField;
    @FXML private TextField firstOptionField;
    @FXML private TextField secondOptionField;
    @FXML private DatePicker pollDatePicker;
    @FXML private TextField pollEndTimeField;
    @FXML private Button publishPollButton;
    @FXML private Label formFeedbackLabel;

    private List<FanPollPreview> displayedPolls = new ArrayList<FanPollPreview>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        pollDatePicker.setConverter(new PollDateConverter());
        // Temporary single-choice snapshots, following the other creator pages.
        LocalDate firstDate = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        List<FanPollPreview> polls = new ArrayList<FanPollPreview>();
        List<PollOptionPreview> gameOptions = new ArrayList<PollOptionPreview>();
        gameOptions.add(new PollOptionPreview("Cozy farming sim", 30));
        gameOptions.add(new PollOptionPreview("Horror puzzle game", 20));
        polls.add(new FanPollPreview("What should we play next?",
                firstDate.atTime(18, 0).format(CLOSE_DISPLAY), gameOptions));

        List<PollOptionPreview> musicOptions = new ArrayList<PollOptionPreview>();
        musicOptions.add(new PollOptionPreview("Acoustic covers", 8));
        musicOptions.add(new PollOptionPreview("Original songs", 5));
        musicOptions.add(new PollOptionPreview("Game soundtracks", 7));
        polls.add(new FanPollPreview("Which music stream would you like?",
                firstDate.plusDays(2).atTime(18, 0).format(CLOSE_DISPLAY), musicOptions));
        showPolls(polls);
    }

    /**
     * Replaces single-choice snapshots in caller order, copying list entries.
     * Call on the JavaFX thread after FXML loading. Supply non-null list/objects/strings/options,
     * with nonnegative option counts whose sum fits long. The caller selects active creator polls.
     * Form additions remain local preview changes, even when actual results are supplied.
     */
    public void showPolls(List<FanPollPreview> polls) {
        displayedPolls = new ArrayList<FanPollPreview>(polls);
        clearFormFeedback();
        renderPolls();
    }

    private void renderPolls() {
        pollCards.getChildren().clear();
        if (displayedPolls.isEmpty()) {
            showPollStatus("No active fan polls.", false, false);
            return;
        }
        pollsStatusBox.setVisible(false);
        pollsStatusBox.setManaged(false);
        pollsProgress.setVisible(false);
        pollsProgress.setManaged(false);
        pollCards.setVisible(true);
        pollCards.setManaged(true);
        setFormDisabled(false);
        String pollWord = " polls";
        if (displayedPolls.size() == 1) {
            pollWord = " poll";
        }
        pollCountLabel.setText(displayedPolls.size() + pollWord);
        for (FanPollPreview poll : displayedPolls) {
            pollCards.getChildren().add(createPollCard(poll));
        }
    }

    private VBox createPollCard(FanPollPreview poll) {
        Label badge = new Label("Active poll");
        badge.getStyleClass().add("youtube-chip");
        Label question = new Label(poll.getQuestion());
        question.setMinWidth(0);
        question.setWrapText(true);
        question.getStyleClass().add("bold-label");
        long totalVotes = poll.getTotalVotes();
        String voteWord = " votes";
        if (totalVotes == 1) {
            voteWord = " vote";
        }
        Label summary = new Label(totalVotes + voteWord + " · Closes " + poll.getClosesText());
        summary.setMinWidth(0);
        summary.setWrapText(true);
        summary.getStyleClass().add("muted-text");
        VBox options = new VBox(12);
        options.setMinWidth(0);
        for (PollOptionPreview option : poll.getOptions()) {
            options.getChildren().add(createPollOptionRow(option, totalVotes));
        }
        VBox card = new VBox(12, badge, question, summary, options);
        card.setMinWidth(0);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.getStyleClass().add("card");
        return card;
    }

    private double voteShare(long optionVotes, long totalVotes) {
        if (totalVotes == 0) {
            return 0.0;
        }
        return (double) optionVotes / totalVotes;
    }

    private VBox createPollOptionRow(PollOptionPreview option, long totalVotes) {
        double share = voteShare(option.getVotes(), totalVotes);
        String percentageText = Math.round(share * 100) + "%";
        Label text = new Label(option.getText());
        text.setMinWidth(0);
        text.setWrapText(true);
        text.getStyleClass().add("muted-text");
        Label percentage = new Label(percentageText);
        percentage.setMinWidth(Region.USE_PREF_SIZE);
        percentage.getStyleClass().addAll("footnote", "bold-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox heading = new HBox(8, text, spacer, percentage);
        heading.setAlignment(Pos.CENTER_LEFT);
        heading.setMinWidth(0);
        ProgressBar progress = new ProgressBar(share);
        progress.setMinHeight(6);
        progress.setPrefHeight(6);
        progress.setMaxHeight(6);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("poll-progress");
        progress.setAccessibleText(option.getText() + ": " + option.getVotes()
                + " of " + totalVotes + " votes, " + percentageText);
        VBox row = new VBox(4, heading, progress);
        row.setMinWidth(0);
        return row;
    }

    public void showPollsLoading() {
        showPollStatus("Loading your fan polls…", true, false);
    }

    public void showPollsError(String message) {
        showPollStatus(message, false, true);
    }

    private void showPollStatus(String message, boolean loading, boolean error) {
        displayedPolls = new ArrayList<FanPollPreview>();
        pollCards.getChildren().clear();
        pollCards.setVisible(false);
        pollCards.setManaged(false);
        pollCountLabel.setText("");
        clearFormFeedback();
        pollsStatusLabel.setText(message);
        pollsStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            pollsStatusLabel.getStyleClass().add("error-text");
        }
        pollsProgress.setVisible(loading);
        pollsProgress.setManaged(loading);
        pollsStatusBox.setVisible(true);
        pollsStatusBox.setManaged(true);
        setFormDisabled(loading || error);
    }

    private void setFormDisabled(boolean disabled) {
        pollQuestionField.setDisable(disabled);
        firstOptionField.setDisable(disabled);
        secondOptionField.setDisable(disabled);
        pollDatePicker.setDisable(disabled);
        pollEndTimeField.setDisable(disabled);
        publishPollButton.setDisable(disabled);
    }

    @FXML
    private void handlePublishPoll() {
        if (publishPollButton.isDisabled()) {
            return;
        }
        String question = pollQuestionField.getText().trim();
        String firstOption = firstOptionField.getText().trim();
        String secondOption = secondOptionField.getText().trim();
        String endTimeText = pollEndTimeField.getText().trim();
        List<String> errors = new ArrayList<String>();
        if (question.isBlank()) {
            errors.add("Question is required.");
        }
        if (firstOption.isBlank() || secondOption.isBlank()) {
            errors.add("Enter both poll options.");
        } else if (firstOption.equalsIgnoreCase(secondOption)) {
            errors.add("Enter two different poll options.");
        }
        if (endTimeText.isBlank()) {
            errors.add("End time is required (UTC).");
        }
        if (!errors.isEmpty()) {
            showFormFeedback(String.join("\n", errors), true);
            return;
        }
        LocalDate date;
        try {
            // Commit typed edits so invalid text cannot reuse an older selected date.
            pollDatePicker.commitValue();
            date = pollDatePicker.getValue();
        } catch (DateTimeParseException exception) {
            showFormFeedback("Enter a valid date in MM/DD/YYYY or use the calendar.", true);
            return;
        }
        if (date == null) {
            showFormFeedback("Choose a poll end date.", true);
            return;
        }
        LocalTime endTime;
        try {
            endTime = LocalTime.parse(endTimeText, END_TIME_INPUT);
        } catch (DateTimeParseException exception) {
            showFormFeedback("Enter an end time in 24-hour HH:mm (UTC), from 00:00 to 23:59.", true);
            return;
        }
        LocalDateTime closesAt = LocalDateTime.of(date, endTime);
        if (!closesAt.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            showFormFeedback("Choose a future end date and time (UTC).", true);
            return;
        }
        List<PollOptionPreview> options = new ArrayList<PollOptionPreview>();
        options.add(new PollOptionPreview(firstOption, 0));
        options.add(new PollOptionPreview(secondOption, 0));
        FanPollPreview poll = new FanPollPreview(question, closesAt.format(CLOSE_DISPLAY), options);
        displayedPolls.add(poll);
        renderPolls();
        clearForm();
        showFormFeedback("Added to preview only; not published. Changes last until you leave this page.", false);
    }

    private void clearForm() {
        pollQuestionField.clear();
        firstOptionField.clear();
        secondOptionField.clear();
        pollDatePicker.setValue(null);
        pollDatePicker.getEditor().clear();
        pollEndTimeField.clear();
        clearFormFeedback();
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

    /** Strict calendar text conversion, matching the My streams date input. */
    private static class PollDateConverter extends StringConverter<LocalDate> {
        @Override
        public String toString(LocalDate date) {
            if (date == null) {
                return "";
            }
            return date.format(DATE_INPUT);
        }

        @Override
        public LocalDate fromString(String text) {
            if (text == null || text.isBlank()) {
                return null;
            }
            return LocalDate.parse(text.trim(), DATE_INPUT);
        }
    }

    @FXML
    private void handleOpenProposals(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/vtuber_proposal.fxml"));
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
