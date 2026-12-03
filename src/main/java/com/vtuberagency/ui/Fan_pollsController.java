package com.vtuberagency.ui;

import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import java.io.IOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import javafx.concurrent.Task;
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
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Frontend poll view; saved voting awaits the backend contract in FAN-BACKEND-TODO.md. */
public class Fan_pollsController implements Initializable {
    private static final DateTimeFormatter CLOSE_DISPLAY =
            DateTimeFormatter.ofPattern("MMM d, uuuu · HH:mm 'UTC'", Locale.ENGLISH)
                    .withZone(ZoneOffset.UTC);

    public interface PollOperations {
        Result load() throws Exception;
        VoteResult vote(int pollId, int optionId) throws Exception;
    }

    /** A rejected operation reported by the supplied business dependency. */
    public static class VoteRejectedException extends Exception {
        public VoteRejectedException(String message) { super(message); }
    }

    @FXML private Label fanNameLabel;
    @FXML private Label fanProfileNameLabel;
    @FXML private Label fanAvatarLabel;
    @FXML private VBox pollRows;
    @FXML private Label pollCountLabel;
    @FXML private VBox pollsStatusBox;
    @FXML private Label pollsStatusLabel;
    @FXML private ProgressIndicator pollsProgress;
    @FXML private Button refreshButton;
    @FXML private Label pollsFeedbackLabel;

    private final PollOperations suppliedOperations;
    private PollOperations operations;
    private User pageUser;
    private List<Poll> displayedPolls = new ArrayList<Poll>();
    private final Set<Integer> uncertainPollIds = new HashSet<Integer>();
    private Task<?> activeTask;
    private Integer submittingPollId;
    private boolean closed;

    public Fan_pollsController() { this(null); }

    /** An alternate operations object supports controlled verification. */
    public Fan_pollsController(PollOperations operations) {
        this.suppliedOperations = operations;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showFanProfile(null);
        try {
            pageUser = SessionContext.requireFan();
            showFanProfile(pageUser.getUsername());
            operations = suppliedOperations;
            if (operations == null) {
                showPollsError("Saved fan polls are not available yet.");
                return;
            }
            refreshPolls();
        } catch (SecurityException ex) {
            showPollsError("Sign in as a fan to view and vote in creator polls.");
        }
    }

    public void showFanProfile(String displayName) {
        String name = displayName;
        if (name == null || name.isBlank()) {
            name = "Fan";
        }
        name = name.trim();
        fanNameLabel.setText(name);
        fanProfileNameLabel.setText(name);
        String[] words = name.split("\\s+");
        String initials = words[0].substring(0, words[0].offsetByCodePoints(0, 1));
        if (words.length > 1) {
            String last = words[words.length - 1];
            initials += last.substring(0, last.offsetByCodePoints(0, 1));
        }
        fanAvatarLabel.setText(initials.toUpperCase(Locale.ROOT));
    }

    private void applyResult(Result result) {
        showFanProfile(result.getFanName());
        displayedPolls = result.getPolls();
        submittingPollId = null;
        renderPolls();
    }

    private void renderPolls() {
        pollRows.getChildren().clear();
        for (Poll poll : displayedPolls) {
            pollRows.getChildren().add(createPollCard(poll));
        }
        int count = displayedPolls.size();
        pollCountLabel.setText(count + (count == 1 ? " poll" : " polls"));
        boolean empty = count == 0;
        setShown(pollRows, !empty);
        pollsStatusLabel.setText(empty ? "No active polls from creators you follow." : "");
        pollsStatusLabel.getStyleClass().remove("error-text");
        setShown(pollsProgress, false);
        setShown(pollsStatusBox, empty);
        updateControls();
    }

    private VBox createPollCard(Poll poll) {
        boolean votingClosed = poll.isClosed();
        boolean uncertain = uncertainPollIds.contains(poll.getPollId());
        Label badge = new Label(votingClosed ? "Closed" : poll.hasVoted() ? "Voted" : "Active poll");
        badge.getStyleClass().add(votingClosed ? "red-chip" : poll.hasVoted() ? "green-chip" : "youtube-chip");
        Label question = rowLabel(poll.getQuestion(), "bold-label");
        String creatorName = poll.getCreatorName();
        if (creatorName == null || creatorName.isBlank()) {
            creatorName = "Creator";
        }
        Label creator = rowLabel(creatorName, "muted-text");
        String deadline = "No closing date";
        if (poll.getExpiresAt() != null) {
            deadline = "Closes " + CLOSE_DISPLAY.format(poll.getExpiresAt());
        }
        String counts = "Detailed results unavailable";
        if (poll.getTotalVotes() != null) {
            long total = poll.getTotalVotes();
            counts = total + (total == 1 ? " vote" : " votes");
        }
        Label summary = rowLabel(counts + " · " + deadline, "muted-text");
        VBox options = new VBox(10);
        options.setMinWidth(0);
        for (Option option : poll.getOptions()) {
            options.getChildren().add(createOptionRow(poll, option));
        }
        String message = "";
        if (submittingPollId != null && submittingPollId == poll.getPollId()) {
            message = "Submitting vote…";
        } else if (uncertain) {
            message = "Refresh to check this poll before trying again.";
        } else if (votingClosed) {
            message = "Voting closed.";
        } else if (poll.hasVoted()) {
            message = "Your vote is recorded.";
        } else if (poll.getOptions().size() < 2) {
            message = "Voting is unavailable for this poll.";
        }
        Label feedback = rowLabel(message, uncertain ? "error-text" : "muted-text");
        feedback.setId("voteFeedback-" + poll.getPollId());
        feedback.setFocusTraversable(!message.isEmpty());
        setShown(feedback, !message.isEmpty());
        VBox card = new VBox(10, badge, question, creator, summary, options, feedback);
        card.setId("fanPoll-" + poll.getPollId());
        card.setUserData(poll.getPollId());
        card.setMinWidth(0);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox createOptionRow(Poll poll, Option option) {
        Button button = new Button("Vote");
        button.setId("vote-" + poll.getPollId() + "-" + option.getOptionId());
        button.setMinWidth(72);
        button.setMinHeight(36);
        button.setAccessibleText("Vote for " + option.getText() + " in " + poll.getQuestion());
        button.setDisable(operations == null || !hasCurrentSession() || poll.isClosed() || poll.hasVoted()
                || uncertainPollIds.contains(poll.getPollId()) || activeTask != null
                || poll.getOptions().size() < 2);
        button.setOnAction(new VoteHandler(poll.getPollId(), option.getOptionId()));
        Label text = rowLabel(option.getText(), "muted-text");
        HBox top = new HBox(8, text);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        VBox row = new VBox(5, top);
        row.setMinWidth(0);
        if (poll.getTotalVotes() != null && option.getVotes() != null) {
            long votes = option.getVotes();
            long total = poll.getTotalVotes();
            double share = 0.0;
            if (total != 0) {
                share = (double) votes / total;
            }
            Label count = rowLabel(votes + (votes == 1 ? " vote" : " votes"), "muted-text");
            Label percentage = rowLabel(Math.round(share * 100) + "%", "bold-label");
            top.getChildren().addAll(count, percentage);
            ProgressBar bar = new ProgressBar(share);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setMinWidth(0);
            bar.setPrefHeight(6);
            bar.getStyleClass().add("fan-poll-progress");
            bar.setAccessibleText(option.getText() + ": " + votes + " of " + total + " votes");
            row.getChildren().add(bar);
        }
        top.getChildren().add(button);
        return row;
    }

    private Label rowLabel(String value, String style) {
        Label label = new Label(value);
        label.setMinWidth(0);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    private void showPollsLoading() { showPollStatus("Loading polls…", true, false); }

    private void showPollsError(String message) {
        if (message == null || message.isBlank()) {
            message = "Could not load polls. Please try Refresh.";
        }
        showPollStatus(message, false, true);
    }

    private void showPollStatus(String message, boolean loading, boolean error) {
        displayedPolls = new ArrayList<Poll>();
        submittingPollId = null;
        pollRows.getChildren().clear();
        pollCountLabel.setText("");
        setShown(pollRows, false);
        pollsStatusLabel.setText(message);
        pollsStatusLabel.getStyleClass().remove("error-text");
        if (error) {
            pollsStatusLabel.getStyleClass().add("error-text");
        }
        setShown(pollsProgress, loading);
        setShown(pollsStatusBox, true);
        refreshButton.setDisable(operations == null || loading || !hasCurrentSession());
    }

    private void showFeedback(String message, boolean error) {
        pollsFeedbackLabel.setText(message);
        pollsFeedbackLabel.getStyleClass().remove("error-text");
        if (error) {
            pollsFeedbackLabel.getStyleClass().add("error-text");
        }
        setShown(pollsFeedbackLabel, message != null && !message.isBlank());
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    public void refreshPolls() {
        if (activeTask != null || !hasCurrentSession() || operations == null) {
            return;
        }
        showFeedback(null, false);
        showPollsLoading();
        start(new PollLoadTask(operations));
    }

    @FXML private void handleRefresh(ActionEvent event) { refreshPolls(); }

    private void submitVote(int pollId, int optionId) {
        if (operations == null || activeTask != null || !hasCurrentSession() || uncertainPollIds.contains(pollId)) {
            return;
        }
        for (Poll poll : displayedPolls) {
            if (poll.getPollId() == pollId && poll.isClosed()) {
                renderPolls();
                showFeedback("Voting has closed for this poll. Refresh to see the latest polls.", true);
                return;
            }
            if (poll.getPollId() == pollId && !poll.isClosed() && !poll.hasVoted()
                    && poll.getOptions().size() >= 2) {
                for (Option option : poll.getOptions()) {
                    if (option.getOptionId() == optionId) {
                        submittingPollId = pollId;
                        showFeedback(null, false);
                        PollVoteTask task = new PollVoteTask(operations, pollId, optionId);
                        activeTask = task;
                        renderPolls();
                        FanRequestQueue.execute(task);
                        return;
                    }
                }
            }
        }
    }

    private void start(Task<?> task) {
        activeTask = task;
        updateControls();
        FanRequestQueue.execute(task);
    }

    private void updateControls() {
        refreshButton.setDisable(operations == null || activeTask != null || !hasCurrentSession());
    }

    private boolean hasCurrentSession() {
        return !closed && pageUser != null && SessionContext.getUser() == pageUser;
    }

    private boolean canComplete(Task<?> task) {
        if (activeTask != task || closed) {
            return false;
        }
        if (!hasCurrentSession()) {
            deactivate();
            showFanProfile(null);
            showPollsError("Your session changed. Sign in as a fan to view your polls.");
            return false;
        }
        return true;
    }

    private void deactivate() {
        closed = true;
        if (activeTask != null) {
            Task<?> previous = activeTask;
            activeTask = null;
            previous.cancel(false);
        }
        updateControls();
    }

    private class PollLoadTask extends Task<Result> {
        private final PollOperations requestOperations;
        PollLoadTask(PollOperations requestOperations) { this.requestOperations = requestOperations; }

        @Override protected Result call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            Result result = requestOperations.load();
            if (result == null) {
                throw new IllegalStateException("Poll results must not be null.");
            }
            return result;
        }
        @Override protected void succeeded() {
            if (canComplete(this)) {
                activeTask = null;
                uncertainPollIds.clear();
                applyResult(getValue());
            }
        }
        @Override protected void failed() {
            if (canComplete(this)) {
                activeTask = null;
                showPollsError(null);
            }
        }
    }

    private class PollVoteTask extends Task<VoteResult> {
        private final PollOperations requestOperations;
        private final int pollId;
        private final int optionId;

        PollVoteTask(PollOperations requestOperations, int pollId, int optionId) {
            this.requestOperations = requestOperations;
            this.pollId = pollId;
            this.optionId = optionId;
        }
        @Override protected VoteResult call() throws Exception {
            if (isCancelled()) {
                return null;
            }
            VoteResult result = requestOperations.vote(pollId, optionId);
            if (result == null) {
                throw new IllegalStateException("Vote result must not be null.");
            }
            return result;
        }
        @Override protected void succeeded() {
            if (!canComplete(this)) {
                return;
            }
            activeTask = null;
            VoteResult result = getValue();
            if (result.isConfirmed()) {
                uncertainPollIds.remove(pollId);
            } else {
                uncertainPollIds.add(pollId);
            }
            applyResult(result.getResult());
            showFeedback(result.isConfirmed() ? "Vote saved."
                    : "Vote not confirmed. Saved polls were reloaded. Refresh before trying again.",
                    !result.isConfirmed());
            focusFeedback(pollId);
        }
        @Override protected void failed() {
            if (!canComplete(this)) {
                return;
            }
            activeTask = null;
            uncertainPollIds.add(pollId);
            submittingPollId = null;
            renderPolls();
            if (getException() instanceof VoteRejectedException) {
                showFeedback(getException().getMessage() + " Refresh to see the latest polls.", true);
            } else {
                showFeedback("The vote may have been saved, but its result could not be confirmed. Refresh before trying again.", true);
            }
            focusFeedback(pollId);
        }
    }

    private void focusFeedback(int pollId) {
        Node feedback = pollRows.lookup("#voteFeedback-" + pollId);
        if (feedback != null) {
            feedback.requestFocus();
        }
    }

    private class VoteHandler implements EventHandler<ActionEvent> {
        private final int pollId;
        private final int optionId;
        VoteHandler(int pollId, int optionId) { this.pollId = pollId; this.optionId = optionId; }
        @Override public void handle(ActionEvent event) { submitVote(pollId, optionId); }
    }

    @FXML private void handleOpenDiscover(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_discover_vtuber.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_stream_schedule.fxml"));
        deactivate();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, new PollLogoutAction());
    }

    private class PollLogoutAction implements Runnable {
        @Override public void run() { deactivate(); }
    }

    // Presentation data only; JDBC mapping and voting rules belong in the backend.
    /** Nullable counts mean that the existing result query cannot identify individual totals. */
    public static class Option {
        private final int optionId;
        private final String text;
        private final Long votes;

        public Option(int optionId, String text, Long votes) {
            if (optionId <= 0 || text == null || text.isBlank() || (votes != null && votes < 0)) {
                throw new IllegalArgumentException("Invalid poll option.");
            }
            this.optionId = optionId;
            this.text = text;
            this.votes = votes;
        }

        public int getOptionId() { return optionId; }
        public String getText() { return text; }
        public Long getVotes() { return votes; }
    }

    /** Matches the available fields without inventing creator IDs, chosen options, or deadlines. */
    public static class Poll {
        private final int pollId;
        private final String creatorName;
        private final String question;
        private final Instant expiresAt;
        private final ArrayList<Option> options;
        private final boolean voted;
        private final Long totalVotes;

        public Poll(int pollId, String creatorName, String question, Instant expiresAt,
                List<Option> options, boolean voted) {
            if (pollId <= 0 || question == null || question.isBlank() || options == null) {
                throw new IllegalArgumentException("Invalid poll.");
            }
            this.pollId = pollId;
            this.creatorName = creatorName;
            this.question = question;
            this.expiresAt = expiresAt;
            this.options = new ArrayList<Option>();
            this.voted = voted;
            Set<Integer> ids = new HashSet<Integer>();
            long sum = 0;
            boolean countsKnown = true;
            for (Option option : options) {
                if (option == null || !ids.add(option.getOptionId())) {
                    throw new IllegalArgumentException("Poll options need distinct IDs.");
                }
                this.options.add(option);
                if (option.getVotes() == null) {
                    countsKnown = false;
                } else {
                    sum = Math.addExact(sum, option.getVotes());
                }
            }
            if (countsKnown) {
                totalVotes = sum;
            } else {
                totalVotes = null;
            }
        }

        public int getPollId() { return pollId; }
        public String getCreatorName() { return creatorName; }
        public String getQuestion() { return question; }
        public Instant getExpiresAt() { return expiresAt; }
        public ArrayList<Option> getOptions() { return new ArrayList<Option>(options); }
        public boolean hasVoted() { return voted; }
        public Long getTotalVotes() { return totalVotes; }
        public boolean isClosed() { return expiresAt != null && !expiresAt.isAfter(Instant.now()); }
    }

    public static class Result {
        private final String fanName;
        private final ArrayList<Poll> polls;

        public Result(String fanName, List<Poll> polls) {
            if (polls == null) {
                throw new IllegalArgumentException("Poll results must not be null.");
            }
            this.fanName = fanName;
            this.polls = new ArrayList<Poll>();
            Set<Integer> ids = new HashSet<Integer>();
            for (Poll poll : polls) {
                if (poll == null || !ids.add(poll.getPollId())) {
                    throw new IllegalArgumentException("Poll results need distinct IDs.");
                }
                this.polls.add(poll);
            }
        }

        public String getFanName() { return fanName; }
        public ArrayList<Poll> getPolls() { return new ArrayList<Poll>(polls); }
    }

    public static class VoteResult {
        private final boolean confirmed;
        private final Result result;

        public VoteResult(boolean confirmed, Result result) {
            if (result == null) {
                throw new IllegalArgumentException("A vote needs refreshed poll results.");
            }
            this.confirmed = confirmed;
            this.result = result;
        }

        public boolean isConfirmed() { return confirmed; }
        public Result getResult() { return result; }
    }

}
