package com.vtuberagency.ui.manager;

public class ProposalDetails {
    private final String id;
    private final String title;
    private final String vtuberName;
    private final String description;
    private final String status;
    private final String reviewNote;

    public ProposalDetails(String id, String title,
            String vtuberName, String description) {
        this(id, title, vtuberName, description, "Pending");
    }

    public ProposalDetails(String id, String title,
            String vtuberName, String description, String status) {
        this(id, title, vtuberName, description, status, "");
    }

    public ProposalDetails(String id, String title,
            String vtuberName, String description, String status, String reviewNote) {
        this.id = id;
        this.title = title;
        this.vtuberName = vtuberName;
        this.description = description;
        this.status = status;
        this.reviewNote = reviewNote;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getVtuberName() {
        return vtuberName;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public String getReviewNote() {
        return reviewNote;
    }
}
