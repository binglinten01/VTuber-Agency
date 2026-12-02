package com.vtuberagency.model;

/** One option in a fan-specific poll result. */
public final class PollOptionView {
    private final int optionId;
    private final String text;
    private final long votes;

    public PollOptionView(int optionId, String text, long votes) {
        if (optionId <= 0 || text == null || text.isBlank() || votes < 0) {
            throw new IllegalArgumentException("An option needs an ID, text, and nonnegative votes.");
        }
        this.optionId = optionId;
        this.text = text.trim();
        this.votes = votes;
    }

    public int getOptionId() { return optionId; }
    public String getText() { return text; }
    public long getVotes() { return votes; }
}
