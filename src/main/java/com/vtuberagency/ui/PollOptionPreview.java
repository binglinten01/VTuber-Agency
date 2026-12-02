package com.vtuberagency.ui;

/** Supplied display values for one option; does not record or change votes. */
public class PollOptionPreview {
    private final String text;
    private final long votes;

    public PollOptionPreview(String text, long votes) {
        this.text = text;
        this.votes = votes;
    }

    public String getText() {
        return text;
    }

    public long getVotes() {
        return votes;
    }
}
