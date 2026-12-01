package com.vtuberagency.ui.manager;

public class RosterPreview {
    private String displayName;
    private boolean live;

    public RosterPreview(String displayName, boolean live) {
        this.displayName = displayName;
        this.live = live;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isLive() {
        return live;
    }

    public void setLive(boolean live) {
        this.live = live;
    }
}