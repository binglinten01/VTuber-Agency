package com.vtuberagency.ui.fan;

import java.sql.Timestamp;

/** The four display fields returned by the existing followed-schedules query. */
public class FanStreamView {
    private final String creatorName;
    private final String title;
    private final Timestamp scheduledAt;
    private final String platform;

    public FanStreamView(String creatorName, String title, Timestamp scheduledAt, String platform) {
        if (scheduledAt == null) {
            throw new IllegalArgumentException("A stream start time is required.");
        }
        this.creatorName = creatorName;
        this.title = title;
        this.scheduledAt = Timestamp.from(scheduledAt.toInstant());
        this.platform = platform;
    }

    public String getCreatorName() {
        return creatorName;
    }

    public String getTitle() {
        return title;
    }

    public Timestamp getScheduledAt() {
        return Timestamp.from(scheduledAt.toInstant());
    }

    public String getPlatform() {
        return platform;
    }
}
