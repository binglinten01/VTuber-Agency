package com.vtuberagency.ui;

import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.sql.Timestamp;
import javafx.concurrent.Task;
import javafx.event.EventHandler;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.Instant;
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

/** Frontend poll view; persistence awaits the backend contract in CREATOR-BACKEND-TODO.md. */
public class Vtuber_pollsController implements Initializable {
    private static final DateTimeFormatter DATE_INPUT = DateTimeFormatter
            .ofPattern("MM/dd/uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter END_TIME_INPUT = DateTimeFormatter
            .ofPattern("HH:mm", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);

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

    /** UI dependency contract; no default backend implementation is supplied here. */
    public interface PollOperations {
        Result load() throws Exception;
        Change publish(String question, String first, String second, Timestamp deadline) throws Exception;
        Change close(int pollId) throws Exception;
    }
    @FXML private Button refreshButton;
    @FXML private Label creatorNameLabel;
    @FXML private Label creatorHeadingLabel;
    @FXML private Label creatorAvatarLabel;
    private final PollOperations suppliedOperations;
    private PollOperations operations;
    private User pageUser;
    private Task<?> activeTask;
    private boolean closed;
    private boolean requiresRefresh = true;
    public Vtuber_pollsController() { this(null); }
    public Vtuber_pollsController(PollOperations operations) { suppliedOperations = operations; }

    private List<Poll> displayedPolls = new ArrayList<Poll>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        pollDatePicker.setConverter(new PollDateConverter());
        try {
            pageUser = SessionContext.requireVtuber();
            operations = suppliedOperations;
            if (operations == null) {
                showPollsError("Saved fan polls are not available yet.");
                return;
            }
            refreshPolls();
        } catch (SecurityException ex) {
            showPollsError("Sign in as a VTuber to manage fan polls.");
        }
    }

    /**
     * Replaces single-choice snapshots in caller order, copying list entries.
     * Call on the JavaFX thread after FXML loading. Supply non-null list/objects/strings/options,
     * with nonnegative option counts whose sum fits long. The caller supplies this creator's saved polls.
     * Rendering does not save or change votes.
     */
    public void showPolls(List<Poll> polls) {
        displayedPolls = new ArrayList<Poll>(polls);
        clearFormFeedback();
        renderPolls();
    }

    private void renderPolls() {
        pollCards.getChildren().clear();
        if (displayedPolls.isEmpty()) {
            showPollStatus("No fan polls yet.", false, false);
            return;
        }
        pollsStatusBox.setVisible(false);
        pollsStatusBox.setManaged(false);
        pollsProgress.setVisible(false);
        pollsProgress.setManaged(false);
        pollCards.setVisible(true);
        pollCards.setManaged(true);
        updateControls();
        String pollWord = " polls";
        if (displayedPolls.size() == 1) {
            pollWord = " poll";
        }
        pollCountLabel.setText(displayedPolls.size() + pollWord);
        for (Poll poll : displayedPolls) {
            pollCards.getChildren().add(createPollCard(poll));
        }
    }

    private VBox createPollCard(Poll poll) {
        Label badge = new Label(poll.getStatus());
        badge.getStyleClass().add("youtube-chip");
        Label question = new Label(poll.getQuestion());
        question.setMinWidth(0);
        question.setWrapText(true);
        question.getStyleClass().add("bold-label");
        long totalVotes = 0;
        if (poll.getTotalVotes() != null) totalVotes = poll.getTotalVotes();
        String voteWord = " votes";
        if (totalVotes == 1) {
            voteWord = " vote";
        }
        Label summary = new Label(totalVotes + voteWord + " · " + poll.getClosesText());
        summary.setMinWidth(0);
        summary.setWrapText(true);
        summary.getStyleClass().add("muted-text");
        if (poll.getTotalVotes() == null) summary.setText("Results unavailable · " + poll.getClosesText());
        VBox options = new VBox(12);
        options.setMinWidth(0);
        for (Option option : poll.getOptions()) {
            if (option.getVotes() == null) options.getChildren().add(new Label(option.getText()));
            else options.getChildren().add(createPollOptionRow(option, totalVotes));
        }
        VBox card = new VBox(12, badge, question, summary, options);
        card.setMinWidth(0);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.getStyleClass().add("card");
        if (poll.getOptions().size() < 2) {
            Label warning = new Label("Incomplete poll: fewer than two saved options.");
            warning.setWrapText(true);
            card.getChildren().add(warning);
        }
        if (poll.isOpen()) {
            Button closeButton = new Button("Close poll");
            closeButton.setId("closePoll-" + poll.getId());
            closeButton.setOnAction(new CloseHandler(poll));
            card.getChildren().add(closeButton);
        }
        return card;
    }

    private double voteShare(long optionVotes, long totalVotes) {
        if (totalVotes == 0) {
            return 0.0;
        }
        return (double) optionVotes / totalVotes;
    }

    private VBox createPollOptionRow(Option option, long totalVotes) {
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
        displayedPolls = new ArrayList<Poll>();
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
        requiresRefresh = requiresRefresh || loading || error;
        updateControls();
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
        if (publishPollButton.isDisabled() || !canWrite()) {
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
        start(new ChangeTask(operations, question, firstOption, secondOption,
                Timestamp.from(closesAt.toInstant(ZoneOffset.UTC)), 0));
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

    private boolean currentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }
    private boolean canWrite() { return operations != null && currentSession() && activeTask == null && !requiresRefresh; }
    private void updateControls() {
        boolean busy = operations == null || activeTask != null || !currentSession();
        refreshButton.setDisable(busy);
        setFormDisabled(busy || requiresRefresh);
        pollCards.setDisable(busy || requiresRefresh);
    }
    @FXML private void handleRefresh() { refreshPolls(); }
    public void refreshPolls() {
        if (operations == null || !currentSession() || activeTask != null) return;
        showPollsLoading();
        start(new LoadTask(operations));
    }
    private void start(Task<?> task) {
        activeTask = task;
        updateControls();
        FanRequestQueue.execute(task);
    }
    private boolean canComplete(Task<?> task) {
        if (closed || activeTask != task) return false;
        if (!currentSession()) {
            deactivate();
            creatorNameLabel.setText("Creator");
            creatorHeadingLabel.setText("Creator");
            creatorAvatarLabel.setText("C");
            showPollsError("Your session changed. Sign in again.");
            return false;
        }
        return true;
    }
    private void applyResult(Result result) {
        requiresRefresh = false;
        String name = result.getCreatorName();
        if (name == null || name.isBlank()) name = "Creator";
        creatorNameLabel.setText(name);
        creatorHeadingLabel.setText(name);
        creatorAvatarLabel.setText(name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT));
        showPolls(result.getPolls());
        updateControls();
    }
    private void deactivate() {
        closed = true;
        if (activeTask != null) { activeTask.cancel(false); activeTask = null; }
        updateControls();
    }
    protected boolean confirmClose(Poll poll) {
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Close this poll? Fans will no longer be able to vote.", ButtonType.OK, ButtonType.CANCEL);
        dialog.setHeaderText(poll.getQuestion());
        if (pollCards.getScene() != null && pollCards.getScene().getWindow() != null)
            dialog.initOwner(pollCards.getScene().getWindow());
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    private class CloseHandler implements EventHandler<ActionEvent> {
        private final Poll poll;
        CloseHandler(Poll poll) { this.poll = poll; }
        @Override public void handle(ActionEvent event) {
            if (canWrite() && poll.isOpen() && confirmClose(poll) && canWrite())
                start(new ChangeTask(operations, null, null, null, null, poll.getId()));
        }
    }
    private class LoadTask extends Task<Result> {
        private final PollOperations request;
        LoadTask(PollOperations request) { this.request = request; }
        @Override protected Result call() throws Exception {
            if (isCancelled()) return null;
            Result result = request.load();
            if (result == null) throw new IllegalStateException("Poll results must not be null.");
            return result;
        }
        @Override protected void succeeded() {
            if (canComplete(this)) { activeTask = null; applyResult(getValue()); }
        }
        @Override protected void failed() {
            if (canComplete(this)) { activeTask = null; showPollsError("Could not load polls. Try Refresh."); }
        }
    }
    private class ChangeTask extends Task<Change> {
        private final PollOperations request;
        private final String question, first, second;
        private final Timestamp deadline;
        private final int closeId;
        ChangeTask(PollOperations request, String question, String first, String second, Timestamp deadline, int closeId) {
            this.request = request; this.question = question; this.first = first; this.second = second;
            this.deadline = deadline == null ? null : Timestamp.from(deadline.toInstant()); this.closeId = closeId;
        }
        @Override protected Change call() throws Exception {
            if (isCancelled()) return null;
            Change change;
            if (closeId > 0) change = request.close(closeId);
            else change = request.publish(question, first, second, deadline);
            if (!isCancelled()) {
                try { change.setResult(request.load()); } catch (Exception ex) { /* Preserve write outcome. */ }
            }
            return change;
        }
        @Override protected void succeeded() {
            if (!canComplete(this)) return;
            activeTask = null;
            Change change = getValue();
            if (change.isConfirmed() && closeId == 0) clearForm();
            if (change.getResult() != null) applyResult(change.getResult());
            else showPollsError("Could not reload polls. Try Refresh.");
            requiresRefresh = !change.isConfirmed() || change.getResult() == null;
            updateControls();
            String message = change.getMessage();
            if (change.isConfirmed() && change.getResult() == null)
                message += " The list could not refresh. Refresh before another change.";
            showFormFeedback(message, requiresRefresh);
        }
        @Override protected void failed() {
            if (!canComplete(this)) return;
            activeTask = null;
            requiresRefresh = true;
            updateControls();
            showFormFeedback("Change not confirmed. Your draft is kept. Refresh and check saved polls before trying again.", true);
        }
    }
    private class PollLogoutAction implements Runnable {
        @Override public void run() { deactivate(); }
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
        LogoutNavigation.logout(event, new PollLogoutAction());
    }

    // UI data and presentation outcomes only. No JDBC, persistence, or business-rule implementation.
    public static class Option {
        private final String text;
        private final Long votes;
        public Option(String text, Long votes) { this.text = text; this.votes = votes; }
        public String getText() { return text; }
        public Long getVotes() { return votes; }
    }
    public static class Poll {
        private final int id;
        private final String question;
        private final Timestamp deadline;
        private final boolean active;
        private final ArrayList<Option> options;
        private final Long total;
        public Poll(int id, String question, Timestamp deadline, boolean active) {
            this(id, question, deadline, active, new ArrayList<Option>(), null);
        }
        public Poll(int id, String question, Timestamp deadline, boolean active, List<Option> options, Long total) {
            this.options = new ArrayList<Option>(options);
            this.total = total;
            this.id = id; this.question = question;
            this.deadline = deadline == null ? null : Timestamp.from(deadline.toInstant());
            this.active = active;
        }
        public int getId() { return id; }
        public String getQuestion() { return question; }
        public String getClosesText() {
            if (deadline == null) return "No closing date";
            return "Closes " + deadline.toInstant().atZone(java.time.ZoneOffset.UTC)
                    .format(java.time.format.DateTimeFormatter.ofPattern("MMM d, uuuu, HH:mm 'UTC'", java.util.Locale.ENGLISH));
        }
        public String getStatus() {
            if (!active) return "Closed";
            if (!isOpen()) return "Expired";
            return "Active";
        }
        public boolean isOpen() { return active && (deadline == null || deadline.toInstant().isAfter(Instant.now())); }
        public Long getTotalVotes() { return total; }
        public ArrayList<Option> getOptions() { return new ArrayList<Option>(options); }
    }
    public static class Result {
        private final String creatorName;
        private final ArrayList<Poll> polls;
        public Result(String creatorName, List<Poll> polls) {
            this.creatorName = creatorName; this.polls = new ArrayList<Poll>(polls);
        }
        public String getCreatorName() { return creatorName; }
        public ArrayList<Poll> getPolls() { return new ArrayList<Poll>(polls); }
    }
    public static class Change {
        private final boolean confirmed;
        private final String message;
        private Result result;
        public Change(boolean confirmed, String message) { this.confirmed = confirmed; this.message = message; }
        public boolean isConfirmed() { return confirmed; }
        public String getMessage() { return message; }
        public Result getResult() { return result; }
        public void setResult(Result result) { this.result = result; }
    }

}
