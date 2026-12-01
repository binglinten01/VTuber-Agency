package com.vtuberagency.ui.manager;

/** The display data for one proposal row in the manager dashboard. */
public final class ProposalRow {
    private final String id;
    private final String title;
    private final String category;
    private final String vtuberName;
    private final String submittedText;

    public ProposalRow(String id, String title, String category,
            String vtuberName, String submittedText) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.vtuberName = vtuberName;
        this.submittedText = submittedText;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getVtuberName() {
        return vtuberName;
    }

    public String getSubmittedText() {
        return submittedText;
    }
}
