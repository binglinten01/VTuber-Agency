package com.vtuberagency.ui.manager;

import java.time.LocalDate;

/** The display data for one row on the manager's stream schedule page. */
public class ScheduledStream {
    private final String title;
    private final String vtuberName;
    private final String platform;
    private final LocalDate date;
    private final String timeText;

    public ScheduledStream(String title, String vtuberName, String platform,
            LocalDate date, String timeText) {
        this.title = title;
        this.vtuberName = vtuberName;
        this.platform = platform;
        this.date = date;
        this.timeText = timeText;
    }

    public String getTitle() {
        return title;
    }

    public String getVtuberName() {
        return vtuberName;
    }

    public String getPlatform() {
        return platform;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getTimeText() {
        return timeText;
    }
}
