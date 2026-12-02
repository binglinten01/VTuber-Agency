package com.vtuberagency.ui;

import com.vtuberagency.model.FanPollView;
import com.vtuberagency.model.PollOptionView;
import java.io.IOException;
import java.net.URL;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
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

/** Fan poll presentation and request coordination. Database policy belongs to PollOperations. */
public class Fan_pollsController implements Initializable {
    private static final DateTimeFormatter CLOSE_DISPLAY =
            DateTimeFormatter.ofPattern("MMM d, uuuu · HH:mm 'UTC'", Locale.ENGLISH)
                    .withZone(ZoneOffset.UTC);

    /** Supply an authenticated, followed-only read and a validated vote operation. */
    public interface PollOperations {
        List<FanPollView> load() throws Exception;
        FanPollView vote(int pollId, int optionId) throws Exception;
    }

    /** A definite refusal, such as a closed poll. Other failures may have an unknown outcome. */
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

    private final PollOperations operations;
    private final List<FanPollView> previewPolls = new ArrayList<FanPollView>();
    private List<FanPollView> displayedPolls = new ArrayList<FanPollView>();
    private final Set<Integer> uncertainPollIds = new HashSet<Integer>();
    private Task<?> activeTask;
    private Integer submittingPollId;

    /** FXML's no-argument path uses controller-local samples. */
    public Fan_pollsController() { this(null); }

    /** Configure with FXMLLoader's controller factory before load() for saved data. */
    public Fan_pollsController(PollOperations operations) { this.operations = operations; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showFanProfile(operations == null ? "Jamie Lee" : null);
        if (operations == null) {
            // Temporary followed-creator preview; these IDs are examples, not saved IDs.
            LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
            previewPolls.add(new FanPollView(41, 1, "Luna Vale",
                    "What should we play next?", tomorrow.atTime(18, 0).toInstant(ZoneOffset.UTC),
                    true, List.of(new PollOptionView(101, "Cozy farming sim", 30),
                            new PollOptionView(102, "Horror puzzle game", 20)), null));
            previewPolls.add(new FanPollView(42, 1, "Luna Vale",
                    "Which music stream would you like?",
                    tomorrow.plusDays(2).atTime(18, 0).toInstant(ZoneOffset.UTC),
                    true, List.of(new PollOptionView(201, "Acoustic covers", 8),
                            new PollOptionView(202, "Original songs", 5),
                            new PollOptionView(203, "Game soundtracks", 7)), null));
        }
        refreshPolls();
    }

    /** UI methods run after FXML loading on the JavaFX application thread. */
    public void showFanProfile(String displayName) {
        String name = displayName == null || displayName.isBlank() ? "Fan" : displayName.trim();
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

    /** Replaces the view with an already selected, current-fan result. */
    public void showPolls(List<FanPollView> polls) {
        List<FanPollView> copy = copyPolls(polls);
        cancelActiveTask();
        displayedPolls = copy;
        uncertainPollIds.clear();
        submittingPollId = null;
        renderPolls();
    }

    private List<FanPollView> copyPolls(List<FanPollView> polls) {
        if (polls == null) throw new IllegalArgumentException("Poll results must not be null.");
        List<FanPollView> copy = new ArrayList<FanPollView>(polls);
        Set<Integer> ids = new HashSet<Integer>();
        for (FanPollView poll : copy) {
            if (poll == null || !ids.add(poll.getPollId())) {
                throw new IllegalArgumentException("Poll results need non-null, distinct IDs.");
            }
        }
        return copy;
    }

    private void renderPolls() {
        pollRows.getChildren().clear();
        for (FanPollView poll : displayedPolls) {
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
        refreshButton.setDisable(activeTask != null);
    }

    private VBox createPollCard(FanPollView poll) {
        boolean closed = !poll.isActive() || !poll.getExpiresAt().isAfter(Instant.now());
        boolean voted = poll.getVotedOptionId() != null;
        boolean uncertain = uncertainPollIds.contains(poll.getPollId());
        boolean submitting = poll.getPollId() == (submittingPollId == null ? -1 : submittingPollId);
        Label badge = new Label(closed ? "Closed" : voted ? "Voted" : "Active poll");
        badge.getStyleClass().add(closed ? "red-chip" : voted ? "green-chip" : "youtube-chip");
        Label question = rowLabel(poll.getQuestion(), "bold-label");
        Label creator = rowLabel(poll.getCreatorName(), "muted-text");
        long total = poll.getTotalVotes();
        Label summary = rowLabel(total + (total == 1 ? " vote" : " votes")
                + " · Closes " + CLOSE_DISPLAY.format(poll.getExpiresAt()), "muted-text");
        VBox options = new VBox(10);
        options.setMinWidth(0);
        for (PollOptionView option : poll.getOptions()) {
            options.getChildren().add(createOptionRow(poll, option, total, closed, voted, uncertain));
        }
        String message = submitting ? "Submitting vote…" : uncertain
                ? "Vote not confirmed. Refresh to check before trying again."
                : closed ? "Voting closed." : voted ? "Your vote is recorded." : "";
        Label feedback = rowLabel(message, uncertain ? "error-text" : "muted-text");
        feedback.setId("voteFeedback-" + poll.getPollId());
        feedback.setAccessibleText(message);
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

    private VBox createOptionRow(FanPollView poll, PollOptionView option, long total,
            boolean closed, boolean voted, boolean uncertain) {
        boolean chosen = voted && poll.getVotedOptionId().intValue() == option.getOptionId();
        Button button = new Button(chosen ? "Voted" : "Vote");
        button.setId("vote-" + poll.getPollId() + "-" + option.getOptionId());
        button.setMinWidth(72);
        button.setMinHeight(36);
        button.setAccessibleText((chosen ? "Voted for " : "Vote for ") + option.getText()
                + " in " + poll.getQuestion());
        button.setDisable(closed || voted || uncertain || activeTask != null || poll.getOptions().size() < 2);
        button.setOnAction(new VoteHandler(poll.getPollId(), option.getOptionId()));
        Label text = rowLabel(option.getText(), "muted-text");
        Label count = new Label(option.getVotes() + (option.getVotes() == 1 ? " vote" : " votes"));
        count.getStyleClass().add("muted-text");
        double share = voteShare(option.getVotes(), total);
        Label percentage = new Label(Math.round(share * 100) + "%");
        percentage.getStyleClass().add("bold-label");
        HBox top = new HBox(8, text, count, percentage, button);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        ProgressBar bar = new ProgressBar(share);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setMinWidth(0);
        bar.setPrefHeight(6);
        bar.getStyleClass().add("fan-poll-progress");
        bar.setAccessibleText(option.getText() + ": " + option.getVotes() + " of " + total + " votes");
        VBox row = new VBox(5, top, bar);
        row.setMinWidth(0);
        return row;
    }

    private double voteShare(long votes, long total) {
        return total == 0 ? 0.0 : (double) votes / total;
    }

    private Label rowLabel(String value, String style) {
        Label label = new Label(value);
        label.setMinWidth(0);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    public void showPollsLoading() { showPollStatus("Loading polls…", true, false); }

    public void showPollsError(String message) {
        showPollStatus(message == null || message.isBlank()
                ? "Could not load polls. Please try Refresh." : message, false, true);
    }

    private void showPollStatus(String message, boolean loading, boolean error) {
        cancelActiveTask();
        displayedPolls = new ArrayList<FanPollView>();
        submittingPollId = null;
        pollRows.getChildren().clear();
        pollCountLabel.setText("");
        setShown(pollRows, false);
        pollsStatusLabel.setText(message);
        pollsStatusLabel.getStyleClass().remove("error-text");
        if (error) pollsStatusLabel.getStyleClass().add("error-text");
        setShown(pollsProgress, loading);
        setShown(pollsStatusBox, true);
        refreshButton.setDisable(loading);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** One load path for page opening and Refresh. */
    public void refreshPolls() {
        if (activeTask != null) return;
        showPollsLoading();
        PollLoadTask task = new PollLoadTask();
        activeTask = task;
        start(task, "fan-polls-load");
    }

    @FXML private void handleRefresh(ActionEvent event) { refreshPolls(); }

    private void submitVote(int pollId, int optionId) {
        if (activeTask != null || uncertainPollIds.contains(pollId)) return;
        FanPollView poll = findPoll(pollId);
        if (poll == null || !poll.isActive() || !poll.getExpiresAt().isAfter(Instant.now())
                || poll.getVotedOptionId() != null || poll.getOptions().size() < 2
                || poll.getOptions().stream().noneMatch(o -> o.getOptionId() == optionId)) return;
        submittingPollId = pollId;
        PollVoteTask task = new PollVoteTask(pollId, optionId);
        activeTask = task;
        renderPolls();
        start(task, "fan-polls-vote");
    }

    private FanPollView findPoll(int pollId) {
        for (FanPollView poll : displayedPolls) {
            if (poll.getPollId() == pollId) return poll;
        }
        return null;
    }

    private void replacePoll(FanPollView replacement) {
        if (replacement == null || replacement.getVotedOptionId() == null) {
            throw new IllegalArgumentException("A confirmed vote needs the chosen option.");
        }
        List<FanPollView> updated = new ArrayList<FanPollView>(displayedPolls);
        for (int i = 0; i < updated.size(); i++) {
            if (updated.get(i).getPollId() == replacement.getPollId()) {
                updated.set(i, replacement);
                displayedPolls = updated;
                submittingPollId = null;
                renderPolls();
                focusFeedback(replacement.getPollId());
                return;
            }
        }
        throw new IllegalArgumentException("Vote result has a different poll ID.");
    }

    private void start(Task<?> task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    private void cancelActiveTask() {
        if (activeTask != null) {
            Task<?> previous = activeTask;
            activeTask = null;
            previous.cancel();
        }
    }

    private class PollLoadTask extends Task<List<FanPollView>> {
        @Override protected List<FanPollView> call() throws Exception {
            if (operations != null) return copyPolls(operations.load());
            synchronized (previewPolls) { return copyPolls(previewPolls); }
        }
        @Override protected void succeeded() {
            if (activeTask == this) {
                activeTask = null;
                showPolls(getValue());
            }
        }
        @Override protected void failed() {
            if (activeTask == this) {
                activeTask = null;
                showPollsError(null);
            }
        }
        @Override protected void cancelled() {
            if (activeTask == this) {
                activeTask = null;
                showPollsError("Loading was cancelled. Please try Refresh.");
            }
        }
    }

    private class PollVoteTask extends Task<FanPollView> {
        private final int pollId;
        private final int optionId;
        PollVoteTask(int pollId, int optionId) { this.pollId = pollId; this.optionId = optionId; }
        @Override protected FanPollView call() throws Exception {
            return operations == null ? previewVote(pollId, optionId) : operations.vote(pollId, optionId);
        }
        @Override protected void succeeded() {
            if (activeTask == this) {
                activeTask = null;
                FanPollView result = getValue();
                if (result == null || result.getPollId() != pollId
                        || result.getVotedOptionId() == null
                        || result.getVotedOptionId().intValue() != optionId) {
                    uncertainVote(pollId);
                } else {
                    replacePoll(result);
                }
            }
        }
        @Override protected void failed() {
            if (activeTask == this) {
                activeTask = null;
                if (getException() instanceof VoteRejectedException) {
                    showPollsError("Vote rejected. Refresh to see the latest poll state.");
                } else {
                    uncertainVote(pollId);
                }
            }
        }
        @Override protected void cancelled() {
            if (activeTask == this) {
                activeTask = null;
                uncertainVote(pollId);
            }
        }
    }

    private FanPollView previewVote(int pollId, int optionId) throws VoteRejectedException {
        synchronized (previewPolls) {
            for (int i = 0; i < previewPolls.size(); i++) {
                FanPollView poll = previewPolls.get(i);
                if (poll.getPollId() != pollId) continue;
                if (!poll.isActive() || !poll.getExpiresAt().isAfter(Instant.now())
                        || poll.getVotedOptionId() != null) {
                    throw new VoteRejectedException("Poll closed or already voted.");
                }
                List<PollOptionView> updated = new ArrayList<PollOptionView>();
                boolean found = false;
                for (PollOptionView option : poll.getOptions()) {
                    if (option.getOptionId() == optionId) {
                        updated.add(new PollOptionView(optionId, option.getText(),
                                Math.addExact(option.getVotes(), 1)));
                        found = true;
                    } else updated.add(option);
                }
                if (!found) throw new VoteRejectedException("Option does not belong to poll.");
                FanPollView result = new FanPollView(poll.getPollId(), poll.getVtuberId(),
                        poll.getCreatorName(), poll.getQuestion(), poll.getExpiresAt(),
                        poll.isActive(), updated, optionId);
                previewPolls.set(i, result);
                return result;
            }
            throw new VoteRejectedException("Poll no longer exists.");
        }
    }

    private void uncertainVote(int pollId) {
        uncertainPollIds.add(pollId);
        submittingPollId = null;
        renderPolls();
        focusFeedback(pollId);
    }

    private void focusFeedback(int pollId) {
        Node feedback = pollRows.lookup("#voteFeedback-" + pollId);
        if (feedback != null) feedback.requestFocus();
    }

    private class VoteHandler implements EventHandler<ActionEvent> {
        private final int pollId;
        private final int optionId;
        VoteHandler(int pollId, int optionId) { this.pollId = pollId; this.optionId = optionId; }
        @Override public void handle(ActionEvent event) { submitVote(pollId, optionId); }
    }

    @FXML private void handleOpenDiscover(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_discover_vtuber.fxml"));
        cancelActiveTask();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML private void handleOpenSchedule(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/fan_stream_schedule.fxml"));
        cancelActiveTask();
        ((Node) event.getSource()).getScene().setRoot(root);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        LogoutNavigation.logout(event, this::cancelActiveTask);
    }
}
