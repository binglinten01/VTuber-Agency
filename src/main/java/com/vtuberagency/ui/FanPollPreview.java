package com.vtuberagency.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A single-choice poll snapshot for display, not a shared database model. */
public class FanPollPreview {
    private final String question;
    private final String closesText;
    private final List<PollOptionPreview> options;

    public FanPollPreview(String question, String closesText, List<PollOptionPreview> options) {
        this.question = question;
        this.closesText = closesText;
        this.options = new ArrayList<PollOptionPreview>(options);
    }

    public String getQuestion() {
        return question;
    }

    public String getClosesText() {
        return closesText;
    }

    public List<PollOptionPreview> getOptions() {
        return Collections.unmodifiableList(options);
    }

    /** For single-choice results, the total is the sum of all option counts. */
    public long getTotalVotes() {
        long total = 0;
        for (PollOptionPreview option : options) {
            total += option.getVotes();
        }
        return total;
    }
}
