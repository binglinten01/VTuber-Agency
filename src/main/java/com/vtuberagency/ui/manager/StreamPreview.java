package com.vtuberagency.ui.manager;

import java.time.LocalDate;

/** The display data for one scheduled stream in the dashboard preview. */
public class StreamPreview {
    private final String title;
    private final String detailsText;
    private final LocalDate date;

    public StreamPreview(String title, String detailsText, LocalDate date) {
        this.title = title;
        this.detailsText = detailsText;
        this.date = date;
    }

    public String getTitle() {
        return title;
    }

    public String getDetailsText() {
        return detailsText;
    }

    public LocalDate getDate() {
        return date;
    }
}
