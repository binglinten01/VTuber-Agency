package com.vtuberagency.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A complete poll snapshot for one fan; never performs a database operation. */
public final class FanPollView {
    private final int pollId;
    private final int vtuberId;
    private final String creatorName;
    private final String question;
    private final Instant expiresAt;
    private final boolean active;
    private final List<PollOptionView> options;
    private final Integer votedOptionId;
    private final long totalVotes;

    public FanPollView(int pollId, int vtuberId, String creatorName, String question,
            Instant expiresAt, boolean active, List<PollOptionView> options, Integer votedOptionId) {
        if (pollId <= 0 || vtuberId <= 0 || question == null || question.isBlank()
                || expiresAt == null || options == null) {
            throw new IllegalArgumentException("A poll needs IDs, a question, a deadline, and options.");
        }
        this.pollId = pollId;
        this.vtuberId = vtuberId;
        this.creatorName = creatorName == null || creatorName.isBlank()
                ? "VTuber " + vtuberId : creatorName.trim();
        this.question = question.trim();
        this.expiresAt = expiresAt;
        this.active = active;
        List<PollOptionView> copy = new ArrayList<PollOptionView>(options);
        Set<Integer> ids = new HashSet<Integer>();
        long sum = 0;
        for (PollOptionView option : copy) {
            if (option == null || !ids.add(option.getOptionId())) {
                throw new IllegalArgumentException("Poll options must be non-null with distinct IDs.");
            }
            sum = Math.addExact(sum, option.getVotes());
        }
        if (votedOptionId != null && !ids.contains(votedOptionId)) {
            throw new IllegalArgumentException("The recorded choice must belong to this poll.");
        }
        this.options = Collections.unmodifiableList(copy);
        this.votedOptionId = votedOptionId;
        this.totalVotes = sum;
    }

    public int getPollId() { return pollId; }
    public int getVtuberId() { return vtuberId; }
    public String getCreatorName() { return creatorName; }
    public String getQuestion() { return question; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isActive() { return active; }
    public List<PollOptionView> getOptions() { return options; }
    public Integer getVotedOptionId() { return votedOptionId; }
    public long getTotalVotes() { return totalVotes; }
}
