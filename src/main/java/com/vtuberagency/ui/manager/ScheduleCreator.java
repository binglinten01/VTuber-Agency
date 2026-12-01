package com.vtuberagency.ui.manager;

/** One available creator/platform choice for the schedule form. */
public class ScheduleCreator {
    private final String displayName;
    private final String platform;

    public ScheduleCreator(String displayName, String platform) {
        this.displayName = displayName;
        this.platform = platform;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPlatform() {
        return platform;
    }

    @Override
    public String toString() {
        return displayName + " \u00b7 " + platform;
    }
}
