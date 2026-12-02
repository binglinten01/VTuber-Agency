package com.vtuberagency.ui.manager;

/** One available creator/platform choice for the schedule form. */
public class ScheduleCreator {
    private final int vtuberId;
    private final String displayName;
    private final String platform;

    public ScheduleCreator(int vtuberId, String displayName, String platform) {
        this.vtuberId = vtuberId;
        this.displayName = displayName;
        this.platform = platform;
    }

    public int getVtuberId() {
        return vtuberId;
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
