package com.vtuberagency.ui;

import com.vtuberagency.database.FanFunction;
import com.vtuberagency.database.VTuberFunction;
import com.vtuberagency.ui.Fan_pollsController.PollOperations;
import com.vtuberagency.ui.Fan_pollsController.VoteRejectedException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Frontend mapping and request coordination using only existing backend operations. */
public final class ExistingFanPollOperations implements PollOperations {
    private final int fanId;
    private final String fallbackName;
    private final Set<Integer> recordedPollIds = new HashSet<Integer>();

    ExistingFanPollOperations(int fanId, String fallbackName) {
        this.fanId = fanId;
        this.fallbackName = fallbackName;
    }

    @Override
    public Result load() throws SQLException {
        String fanName = readFanName();
        ArrayList<Poll> headers = new ArrayList<Poll>();
        // Detach headers before issuing option/result queries on the shared connection.
        try (ResultSet rows = requireRows(FanFunction.getActivePolls(fanId));
             Statement statement = rows.getStatement()) {
            while (rows.next()) {
                Timestamp deadline = rows.getTimestamp("expires_at");
                Instant expiresAt = null;
                if (deadline != null) {
                    expiresAt = deadline.toInstant();
                }
                headers.add(new Poll(rows.getInt("poll_id"), rows.getString("stage_name"),
                        rows.getString("question"), expiresAt, new ArrayList<Option>(), false));
            }
        }
        ArrayList<Poll> polls = new ArrayList<Poll>();
        for (Poll header : headers) {
            ArrayList<Option> options = readOptions(header.getPollId());
            boolean voted = recordedPollIds.contains(header.getPollId())
                    || FanFunction.hasVoted(fanId, header.getPollId());
            if (voted) {
                recordedPollIds.add(header.getPollId());
            }
            polls.add(new Poll(header.getPollId(), header.getCreatorName(), header.getQuestion(),
                    header.getExpiresAt(), options, voted));
        }
        return new Result(fanName, polls);
    }

    private String readFanName() throws SQLException {
        try (ResultSet rows = requireRows(FanFunction.getFanProfile(fanId));
             Statement statement = rows.getStatement()) {
            if (!rows.next()) {
                throw new SQLException("Fan profile not found.");
            }
            String name = rows.getString("display_name");
            if (name == null || name.isBlank()) {
                name = rows.getString("username");
            }
            if (name == null || name.isBlank()) {
                name = fallbackName;
            }
            return name;
        }
    }

    private ArrayList<Option> readOptions(int pollId) throws SQLException {
        ArrayList<Option> options = new ArrayList<Option>();
        try (ResultSet rows = requireRows(FanFunction.getPollOptions(pollId));
             Statement statement = rows.getStatement()) {
            while (rows.next()) {
                options.add(new Option(rows.getInt("option_id"), rows.getString("option_text"), null));
            }
        }
        // Results are grouped by exact text, so repeated labels cannot be assigned individual counts.
        for (int i = 0; i < options.size(); i++) {
            for (int j = i + 1; j < options.size(); j++) {
                if (options.get(i).getText().equals(options.get(j).getText())) {
                    return options;
                }
            }
        }
        long[] counts = new long[options.size()];
        boolean[] matched = new boolean[options.size()];
        try (ResultSet rows = requireRows(VTuberFunction.getPollResults(pollId));
             Statement statement = rows.getStatement()) {
            while (rows.next()) {
                String text = rows.getString("option_text");
                long votes = rows.getLong("votes");
                if (rows.wasNull() || votes < 0) {
                    throw new SQLException("Invalid poll result count.");
                }
                boolean found = false;
                for (int i = 0; i < options.size(); i++) {
                    if (options.get(i).getText().equals(text)) {
                        if (matched[i]) {
                            throw new SQLException("Duplicate poll result group.");
                        }
                        counts[i] = votes;
                        matched[i] = true;
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    throw new SQLException("Poll results no longer match the options.");
                }
            }
        }
        ArrayList<Option> countedOptions = new ArrayList<Option>();
        for (int i = 0; i < options.size(); i++) {
            if (!matched[i]) {
                throw new SQLException("A poll option has no result group.");
            }
            Option option = options.get(i);
            countedOptions.add(new Option(option.getOptionId(), option.getText(), counts[i]));
        }
        return countedOptions;
    }

    @Override
    public VoteResult vote(int pollId, int optionId) throws Exception {
        Result current = load();
        Poll selected = null;
        for (Poll poll : current.getPolls()) {
            if (poll.getPollId() == pollId) {
                selected = poll;
                break;
            }
        }
        if (selected == null || selected.isClosed() || selected.getOptions().size() < 2) {
            throw new VoteRejectedException("This poll is no longer available for voting.");
        }
        boolean validOption = false;
        for (Option option : selected.getOptions()) {
            if (option.getOptionId() == optionId) {
                validOption = true;
                break;
            }
        }
        if (!validOption) {
            throw new VoteRejectedException("That option is no longer available.");
        }
        // The backend's false result also covers SQL errors; database uniqueness remains its responsibility.
        if (selected.hasVoted() || FanFunction.hasVoted(fanId, pollId)) {
            recordedPollIds.add(pollId);
            throw new VoteRejectedException("Your vote is already recorded for this poll.");
        }
        boolean saved = FanFunction.voteInPoll(fanId, pollId, optionId);
        if (saved) {
            recordedPollIds.add(pollId);
        }
        // Never retry a false write automatically: it can have an uncertain outcome.
        return new VoteResult(saved, load());
    }

    private ResultSet requireRows(ResultSet rows) throws SQLException {
        if (rows == null) {
            throw new SQLException("The backend could not load fan polls.");
        }
        return rows;
    }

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
